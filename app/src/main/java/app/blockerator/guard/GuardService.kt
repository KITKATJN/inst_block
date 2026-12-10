package app.blockerator.guard

import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import app.blockerator.R
import app.blockerator.core.Rules
import app.blockerator.data.Prefs
import app.blockerator.ui.ChallengeActivity
import app.blockerator.ui.MainActivity
import app.blockerator.ui.PauseActivity

/**
 * Runs while protection is on. Once a second (only while the screen is on) it checks which app
 * is in front. While a blocked app is open it counts the time and, when needed, puts the
 * breathing pause or a math challenge on top of it.
 */
class GuardService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var prefs: Prefs
    private lateinit var power: PowerManager
    private lateinit var keyguard: KeyguardManager
    private lateinit var detector: ForegroundDetector

    private var ticking = false
    private var inTarget = false
    private var currentTarget: String? = null
    private var enteredAt = 0L
    private var pauseRequired = false
    private var lastTick = 0L
    private var lastGateLaunch = 0L
    private var shownMinutes = -1

    private val ticker = object : Runnable {
        override fun run() {
            tick()
            if (ticking) handler.postDelayed(this, TICK_MS)
        }
    }

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> stopTicking()
                Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> startTicking()
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        prefs = Prefs.get(this)
        power = getSystemService(PowerManager::class.java)
        keyguard = getSystemService(KeyguardManager::class.java)
        detector = ForegroundDetector(this)
        createChannel()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        // Protected system broadcasts: only the system can send them.
        ContextCompat.registerReceiver(this, screenReceiver, filter, ContextCompat.RECEIVER_EXPORTED)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, buildNotification(), type)
        if (!Guard.shouldRun(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (power.isInteractive) startTicking()
        return START_STICKY
    }

    override fun onDestroy() {
        stopTicking()
        runCatching { unregisterReceiver(screenReceiver) }
        super.onDestroy()
    }

    private fun startTicking() {
        if (ticking) return
        ticking = true
        lastTick = System.currentTimeMillis()
        handler.post(ticker)
    }

    private fun stopTicking() {
        ticking = false
        inTarget = false
        handler.removeCallbacks(ticker)
    }

    private fun tick() {
        val now = System.currentTimeMillis()
        if (!prefs.enabled || !Permissions.hasUsageAccess(this)) {
            stopSelf(); return
        }
        val unlocked = power.isInteractive && !keyguard.isKeyguardLocked
        val pkg = if (unlocked) detector.poll(now) else null
        val isTarget = pkg != null && pkg in prefs.targetPackages

        if (isTarget && !inTarget) {
            inTarget = true
            currentTarget = pkg
            enteredAt = now
            lastTick = now
            // A fresh visit (not a quick hop to the share sheet) gets the breathing pause.
            pauseRequired = prefs.pauseSeconds > 0 && now - prefs.lastTargetSeenAt > REENTRY_GRACE_MS
        } else if (isTarget) {
            currentTarget = pkg // hopped straight from one blocked app to another
        } else {
            inTarget = false
        }

        if (inTarget) onTargetTick(now)
        updateNotification()
    }

    private fun onTargetTick(now: Long) {
        val elapsed = (now - lastTick).coerceIn(0L, MAX_TICK_GAP_MS)
        lastTick = now

        if (pauseRequired && prefs.pausePassedAt < enteredAt) {
            launchGate(PauseActivity::class.java, now); return
        }
        pauseRequired = false

        if (challengeNeeded()) {
            launchGate(ChallengeActivity::class.java, now); return
        }
        prefs.addUsage(elapsed)
        prefs.lastTargetSeenAt = now
        if (challengeNeeded()) launchGate(ChallengeActivity::class.java, now)
    }

    private fun challengeNeeded(): Boolean =
        Rules.requiredLevel(prefs.usedTodayMs, prefs.freeMinutes, prefs.stepMinutes) > prefs.solvedLevel

    private fun launchGate(activity: Class<*>, now: Long) {
        if (now - lastGateLaunch < GATE_RELAUNCH_MS) return
        lastGateLaunch = now
        val intent = Intent(this, activity).putExtra(EXTRA_APP, currentTarget).addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        )
        // Allowed from the background because the user granted "Display over other apps".
        runCatching { startActivity(intent) }
    }

    // ---------- Notification ----------

    private fun createChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID, getString(R.string.notif_channel), NotificationManager.IMPORTANCE_MIN
        ).apply {
            description = getString(R.string.notif_channel_desc)
            setShowBadge(false)
        }
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val minutes = (prefs.usedTodayMs / 60_000L).toInt()
        shownMinutes = minutes
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val targets = prefs.targetPackages
        val title = if (targets.size == 1) {
            getString(R.string.notif_title_one, InstalledApps.label(this, targets.first()))
        } else {
            resources.getQuantityString(R.plurals.notif_title_many, targets.size, targets.size)
        }
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(resources.getQuantityString(R.plurals.notif_text, minutes, minutes))
            .setContentIntent(open)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()
    }

    private fun updateNotification() {
        val minutes = (prefs.usedTodayMs / 60_000L).toInt()
        if (minutes == shownMinutes) return
        runCatching {
            getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, buildNotification())
        }
    }

    companion object {
        /** Package of the blocked app the gate is shown over. */
        const val EXTRA_APP = "app"

        private const val CHANNEL_ID = "guard"
        private const val NOTIFICATION_ID = 1
        private const val TICK_MS = 1_000L
        private const val MAX_TICK_GAP_MS = 2_000L
        private const val GATE_RELAUNCH_MS = 1_500L
        private const val REENTRY_GRACE_MS = 30_000L
    }
}
