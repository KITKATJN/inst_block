package app.blockerator.service

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.inputmethod.InputMethodManager
import androidx.core.content.ContextCompat
import app.blockerator.core.Rules
import app.blockerator.data.Prefs
import app.blockerator.ui.ChallengeActivity
import app.blockerator.ui.PauseActivity

/**
 * Watches which app is in the foreground. While a blocked app (Instagram) is open it counts
 * the time and, when the limit is reached, puts a math challenge on top of it.
 *
 * It only reads the package name of the foreground window (and, in the experimental
 * Reels-only mode, the view ids of Instagram's screen). Nothing is stored or sent anywhere.
 */
class GuardService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var prefs: Prefs
    private lateinit var power: PowerManager
    private var ignoredPackages: Set<String> = emptySet()

    private var inTarget = false
    private var enteredAt = 0L
    private var pauseRequired = false
    private var lastTick = 0L
    private var lastGateLaunch = 0L
    private var reelsCheckedAt = 0L
    private var reelsCached = false

    private val ticker = object : Runnable {
        override fun run() {
            tick()
            if (inTarget) handler.postDelayed(this, TICK_MS)
        }
    }

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> leaveTarget()
                // Unlocking straight into Instagram sends no window event, so check by hand.
                Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> recheckForeground()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        prefs = Prefs.get(this)
        power = getSystemService(PowerManager::class.java)
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        ignoredPackages = buildIgnoredPackages()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        // Protected system broadcasts: only the system can send them.
        ContextCompat.registerReceiver(this, screenReceiver, filter, ContextCompat.RECEIVER_EXPORTED)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        onForeground(pkg)
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        if (instance === this) instance = null
        handler.removeCallbacksAndMessages(null)
        runCatching { unregisterReceiver(screenReceiver) }
        super.onDestroy()
    }

    /** Looks at the active window directly, for moments that may not send a window event. */
    private fun recheckForeground() {
        handler.postDelayed({
            rootInActiveWindow?.packageName?.toString()?.let { onForeground(it) }
        }, RECHECK_DELAY_MS)
    }

    private fun onForeground(pkg: String) {
        // Keyboards and the notification shade float over apps; they don't mean "left".
        if (pkg in ignoredPackages) return
        val isTarget = prefs.enabled && pkg in Prefs.TARGET_PACKAGES
        when {
            isTarget && !inTarget -> enterTarget()
            !isTarget && inTarget -> leaveTarget()
        }
    }

    private fun enterTarget() {
        val now = System.currentTimeMillis()
        inTarget = true
        enteredAt = now
        lastTick = now
        // A fresh visit (not just a quick hop to the share sheet) gets the mindful pause.
        pauseRequired = prefs.pauseSeconds > 0 && now - prefs.lastTargetSeenAt > REENTRY_GRACE_MS
        handler.removeCallbacks(ticker)
        handler.post(ticker)
    }

    private fun leaveTarget() {
        inTarget = false
        handler.removeCallbacks(ticker)
    }

    private fun tick() {
        if (!inTarget) return
        val now = System.currentTimeMillis()
        if (!power.isInteractive || !prefs.enabled) {
            leaveTarget(); return
        }
        // Double-check the foreground app in case a window event was missed.
        val activePkg = rootInActiveWindow?.packageName?.toString()
        if (activePkg != null && activePkg !in ignoredPackages && activePkg !in Prefs.TARGET_PACKAGES) {
            leaveTarget(); return
        }

        val elapsed = (now - lastTick).coerceIn(0L, MAX_TICK_GAP_MS)
        lastTick = now

        if (pauseRequired && prefs.pausePassedAt < enteredAt) {
            launchGate(PauseActivity::class.java, now); return
        }
        pauseRequired = false

        if (challengeNeeded()) {
            launchGate(ChallengeActivity::class.java, now); return
        }

        if (!prefs.reelsOnly || reelsVisible()) prefs.addUsage(elapsed)
        prefs.lastTargetSeenAt = now

        if (challengeNeeded()) launchGate(ChallengeActivity::class.java, now)
    }

    private fun challengeNeeded(): Boolean =
        Rules.requiredLevel(prefs.usedTodayMs, prefs.freeMinutes, prefs.stepMinutes) > prefs.solvedLevel

    private fun launchGate(activity: Class<*>, now: Long) {
        if (now - lastGateLaunch < GATE_RELAUNCH_MS) return
        lastGateLaunch = now
        val intent = Intent(this, activity).addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        )
        runCatching { startActivity(intent) }
    }

    /** Experimental: Instagram's Reels viewer uses view ids starting with "clips_viewer". */
    private fun reelsVisible(): Boolean {
        val now = SystemClock.uptimeMillis()
        if (now - reelsCheckedAt < REELS_CHECK_MS) return reelsCached
        reelsCheckedAt = now
        val root = rootInActiveWindow ?: return reelsCached
        reelsCached = containsReels(root)
        return reelsCached
    }

    private fun containsReels(root: AccessibilityNodeInfo): Boolean {
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        var visited = 0
        while (queue.isNotEmpty() && visited < MAX_NODES) {
            val node = queue.removeFirst()
            visited++
            val id = node.viewIdResourceName
            if (id != null && REELS_ID_MARKERS.any { id.contains(it) } && node.isVisibleToUser) return true
            for (i in 0 until node.childCount) node.getChild(i)?.let { queue.add(it) }
        }
        return false
    }

    private fun buildIgnoredPackages(): Set<String> {
        val imes = runCatching {
            getSystemService(InputMethodManager::class.java).enabledInputMethodList.map { it.packageName }
        }.getOrDefault(emptyList())
        return setOf("com.android.systemui", "android") + imes
    }

    companion object {
        /** Set while the service is connected; same process, main thread only. */
        @Volatile private var instance: GuardService? = null

        /** Called by the gate screens when they close, so timing resumes right away. */
        fun onGateClosed() {
            instance?.recheckForeground()
        }

        private const val RECHECK_DELAY_MS = 600L
        private const val TICK_MS = 1_000L
        private const val MAX_TICK_GAP_MS = 2_000L
        private const val GATE_RELAUNCH_MS = 1_500L
        private const val REENTRY_GRACE_MS = 30_000L
        private const val REELS_CHECK_MS = 1_500L
        private const val MAX_NODES = 600
        private val REELS_ID_MARKERS = listOf(":id/clips_viewer", ":id/clips_video", ":id/reel_viewer")
    }
}
