package app.blockerator.ui

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import app.blockerator.data.Prefs
import app.blockerator.guard.Guard
import app.blockerator.guard.Permissions
import app.blockerator.guard.AppInfo
import app.blockerator.guard.InstalledApps
import app.blockerator.ui.screens.AppsScreen
import app.blockerator.ui.screens.GuideScreen
import app.blockerator.ui.screens.HomeScreen
import app.blockerator.ui.screens.SETUP_INVISIBLE
import app.blockerator.ui.screens.SETUP_PERMISSIONS
import app.blockerator.ui.screens.SETUP_WELCOME
import app.blockerator.ui.screens.SettingsScreen
import app.blockerator.ui.screens.SetupLimits
import app.blockerator.ui.screens.SetupScreen
import app.blockerator.ui.theme.BlockeratorTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private enum class Screen { SETUP, HOME, SETTINGS, GUIDE, APPS }

class MainActivity : ComponentActivity() {

    private val prefs by lazy { Prefs.get(this) }
    private val handler = Handler(Looper.getMainLooper())

    private var screen by mutableStateOf(Screen.HOME)
    private var setupStep by mutableIntStateOf(SETUP_WELCOME)
    /** Bumped whenever the screen should re-read settings and permissions. */
    private var refresh by mutableIntStateOf(0)

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { finishEnable() }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        prefs.firstDay // remember the install day for streaks
        screen = savedInstanceState?.getString(KEY_SCREEN)?.let { Screen.valueOf(it) }
            ?: if (prefs.setupDone) Screen.HOME else Screen.SETUP
        setupStep = savedInstanceState?.getInt(KEY_STEP) ?: SETUP_WELCOME
        setContent { BlockeratorTheme { Root() } }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_SCREEN, screen.name)
        outState.putInt(KEY_STEP, setupStep)
    }

    override fun onResume() {
        super.onResume()
        refresh++
        Guard.sync(this)
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    @Composable
    private fun Root() {
        // Keep "today" fresh while the app is open.
        LaunchedEffect(Unit) {
            while (true) { delay(30_000); refresh++ }
        }
        val tick = refresh
        when (screen) {
            Screen.SETUP -> SetupRoot(tick)
            Screen.HOME -> {
                // Strict mode: Settings and the app list open only after a hard challenge.
                var unlockTarget by remember { mutableStateOf(Screen.SETTINGS) }
                val strictUnlock = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
                    if (it.resultCode == RESULT_OK) screen = unlockTarget
                }
                fun openGuarded(target: Screen) {
                    if (prefs.strictMode) {
                        unlockTarget = target
                        strictUnlock.launch(
                            Intent(this, ChallengeActivity::class.java)
                                .putExtra(ChallengeActivity.EXTRA_PURPOSE, ChallengeActivity.PURPOSE_SETTINGS)
                        )
                    } else {
                        screen = target
                    }
                }
                HomeScreen(
                    state = remember(tick) { UiState.home(this) },
                    onSettings = { openGuarded(Screen.SETTINGS) },
                    onApps = { openGuarded(Screen.APPS) },
                    onFix = { setupStep = SETUP_PERMISSIONS; screen = Screen.SETUP },
                    onResume = { prefs.enabled = true; Guard.sync(this); refresh++ },
                    onShuffle = { shuffleSpot() },
                    onGuide = { screen = Screen.GUIDE },
                )
            }
            Screen.SETTINGS -> {
                BackHandler { screen = Screen.HOME }
                SettingsScreen(
                    values = remember(tick) { UiState.settings(this) },
                    onChange = {
                        val wasEnabled = prefs.enabled
                        UiState.save(this, it)
                        if (it.enabled != wasEnabled) Guard.sync(this)
                        refresh++
                    },
                    permissionsOk = remember(tick) { Permissions.allGranted(this) },
                    onPermissions = { setupStep = SETUP_PERMISSIONS; screen = Screen.SETUP },
                    appsCount = remember(tick) { prefs.targetPackages.size },
                    onApps = { screen = Screen.APPS },
                    showLanguage = Permissions.canPickAppLanguage(),
                    onLanguage = { Permissions.openAppLanguageSettings(this) },
                    onBack = { screen = Screen.HOME },
                )
            }
            Screen.APPS -> {
                BackHandler { if (prefs.targetPackages.isNotEmpty()) screen = Screen.HOME }
                AppsScreen(
                    apps = installedApps(),
                    selected = remember(tick) { prefs.targetPackages },
                    onToggle = ::toggleApp,
                    onBack = { screen = Screen.HOME },
                )
            }
            Screen.GUIDE -> {
                BackHandler { screen = Screen.HOME }
                GuideScreen(
                    checked = remember(tick) { prefs.checklist },
                    onToggle = { key, on ->
                        prefs.checklist = if (on) prefs.checklist + key else prefs.checklist - key
                        refresh++
                    },
                    apps = remember(tick) { UiState.blockedApps(this) },
                    onNotifications = { Permissions.openAppNotificationSettings(this, it) },
                    onBack = { screen = Screen.HOME },
                )
            }
        }
    }

    @Composable
    private fun SetupRoot(tick: Int) {
        BackHandler(enabled = setupStep > SETUP_WELCOME || prefs.setupDone) {
            if (prefs.setupDone) screen = Screen.HOME else setupStep--
        }
        SetupScreen(
            apps = installedApps(),
            selectedApps = remember(tick) { prefs.targetPackages },
            onToggleApp = ::toggleApp,
            step = setupStep,
            onStep = {
                // Came here from "Fix it"? Going back returns home instead of replaying setup.
                if (prefs.setupDone && it < setupStep) screen = Screen.HOME
                else setupStep = it.coerceAtLeast(SETUP_WELCOME)
            },
            limits = remember(tick) { SetupLimits(prefs.freeMinutes, prefs.stepMinutes, prefs.dailyGoalMinutes) },
            onLimits = {
                prefs.freeMinutes = it.free
                prefs.stepMinutes = it.step
                prefs.dailyGoalMinutes = it.goal
                refresh++
            },
            permissions = remember(tick) { UiState.permissions(this) },
            onAllowOverlay = {
                prefs.attemptedOverlay = true
                Permissions.openOverlaySettings(this)
                comeBackWhen { Permissions.canDrawOverlays(this) }
            },
            onAllowUsage = {
                prefs.attemptedUsage = true
                Permissions.openUsageAccessSettings(this)
                comeBackWhen { Permissions.hasUsageAccess(this) }
            },
            onOpenAppInfo = { Permissions.openAppInfo(this) },
            onEnableProtection = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !Permissions.hasNotifications(this)) {
                    notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    finishEnable()
                }
            },
            hidingSpot = remember(tick) { prefs.hidingSpot },
            onShuffle = { shuffleSpot() },
            onFinish = {
                prefs.setupDone = true
                screen = Screen.HOME
                refresh++
            },
        )
    }

    /** Installed apps, loaded once in the background; null until ready. */
    @Composable
    private fun installedApps(): List<AppInfo>? {
        val apps by produceState(appsCache) {
            if (value == null) value = withContext(Dispatchers.IO) { InstalledApps.load(this@MainActivity) }
            appsCache = value
        }
        return apps
    }

    private var appsCache: List<AppInfo>? = null

    private fun toggleApp(pkg: String, on: Boolean) {
        prefs.targetPackages = if (on) prefs.targetPackages + pkg else prefs.targetPackages - pkg
        refresh++
    }

    private fun finishEnable() {
        prefs.enabled = true
        Guard.sync(this)
        if (prefs.setupDone) {
            screen = Screen.HOME
        } else {
            if (prefs.hidingSpot.isEmpty()) prefs.hidingSpot = UiState.newHidingSpot(this, "")
            setupStep = SETUP_INVISIBLE
        }
        refresh++
    }

    private fun shuffleSpot() {
        prefs.hidingSpot = UiState.newHidingSpot(this, prefs.hidingSpot)
        refresh++
    }

    /**
     * While the user is in Android's settings, watch for the switch to flip and then bring
     * Blockerator back to the front, so nobody has to find their way back.
     */
    private fun comeBackWhen(granted: () -> Boolean) {
        handler.removeCallbacksAndMessages(null)
        val started = SystemClock.uptimeMillis()
        val check = object : Runnable {
            override fun run() {
                if (granted()) {
                    if (!lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                        // Allowed from the background once "Display over other apps" is on.
                        runCatching {
                            startActivity(
                                Intent(this@MainActivity, MainActivity::class.java).addFlags(
                                    Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or
                                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                                )
                            )
                        }
                    }
                    refresh++
                    return
                }
                if (SystemClock.uptimeMillis() - started < WATCH_TIMEOUT_MS) handler.postDelayed(this, 500)
            }
        }
        handler.postDelayed(check, 500)
    }

    private companion object {
        const val KEY_SCREEN = "screen"
        const val KEY_STEP = "step"
        const val WATCH_TIMEOUT_MS = 3 * 60 * 1000L
    }
}
