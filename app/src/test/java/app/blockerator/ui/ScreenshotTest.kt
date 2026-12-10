package app.blockerator.ui

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import app.blockerator.R
import app.blockerator.data.Prefs
import app.blockerator.guard.AppInfo
import app.blockerator.ui.screens.AppsScreen
import app.blockerator.ui.screens.ChallengeScreen
import app.blockerator.ui.screens.ChallengeUi
import app.blockerator.ui.screens.GuideScreen
import app.blockerator.ui.screens.HomeScreen
import app.blockerator.ui.screens.PauseScreen
import app.blockerator.ui.screens.PauseUi
import app.blockerator.ui.screens.SETUP_APPS
import app.blockerator.ui.screens.SETUP_INVISIBLE
import app.blockerator.ui.screens.SETUP_LIMITS
import app.blockerator.ui.screens.SETUP_PERMISSIONS
import app.blockerator.ui.screens.SETUP_WELCOME
import app.blockerator.ui.screens.SettingsScreen
import app.blockerator.ui.screens.SetupLimits
import app.blockerator.ui.screens.SetupScreen
import app.blockerator.ui.theme.BlockeratorTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.DayOfWeek
import java.time.format.TextStyle

/**
 * Renders every screen to app/build/screenshots/ so the UI can be reviewed without a phone.
 * Doubles as a smoke test: a screen that crashes while composing fails the build.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h880dp-xxhdpi")
class ScreenshotTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun snap(name: String, dark: Boolean = false, content: @Composable () -> Unit) {
        rule.mainClock.autoAdvance = false
        rule.setContent { BlockeratorTheme(dark = dark) { content() } }
        rule.mainClock.advanceTimeBy(2_500)
        val view = rule.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val dir = File("build/screenshots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    // Fake data, but in the language of the test (see @Config(qualifiers = "+de") below).
    private val res get() = RuntimeEnvironment.getApplication().resources
    private val locale get() = res.configuration.locales[0]
    private val spot get() = res.getString(
        R.string.spot_format,
        res.getStringArray(R.array.hide_pages)[0], // last home screen page
        res.getStringArray(R.array.hide_folders)[1], // "Taxes"
        res.getStringArray(R.array.hide_positions)[0], // as the last icon
    )

    private val home get() = HomeState(
        protection = Protection.ON,
        usedMinutes = 14,
        goalMinutes = 20,
        nextChallengeAt = 15,
        nextLevel = 3,
        nextExample = UiState.example(3),
        streak = 4,
        missedYesterday = false,
        week = listOf(32, 18, 9, 12, 16, 7, 14).mapIndexed { i, minutes ->
            val day = DayOfWeek.THURSDAY.plus(i.toLong())
            DayBar(day.getDisplayName(TextStyle.SHORT, locale), minutes, isToday = i == 6, counted = true)
        },
        hidingSpot = spot,
        spotStale = false,
        apps = listOf(AppInfo(Prefs.INSTAGRAM, "Instagram"), AppInfo("com.zhiliaoapp.musically", "TikTok"),
            AppInfo("com.google.android.youtube", "YouTube")),
    )

    private val installed = listOf(
        "Calendar" to "com.google.android.calendar", "Camera" to "com.android.camera",
        "Chrome" to "com.android.chrome", "Instagram" to Prefs.INSTAGRAM, "Maps" to "com.google.android.apps.maps",
        "Reddit" to "com.reddit.frontpage", "Spotify" to "com.spotify.music", "TikTok" to "com.zhiliaoapp.musically",
        "WhatsApp" to "com.whatsapp", "YouTube" to "com.google.android.youtube",
    ).map { AppInfo(it.second, it.first) }

    private val limits = SetupLimits(5, 5, 20)

    @Composable
    private fun Setup(step: Int, perms: PermissionState = PermissionState(false, false, false), spot: String = "") =
        SetupScreen(
            apps = installed, selectedApps = setOf(Prefs.INSTAGRAM), onToggleApp = { _, _ -> },
            step = step, onStep = {}, limits = limits, onLimits = {}, permissions = perms,
            onAllowOverlay = {}, onAllowUsage = {}, onOpenAppInfo = {}, onEnableProtection = {},
            hidingSpot = spot, onShuffle = {}, onFinish = {},
        )

    @Test fun setup1Welcome() = snap("01_setup_welcome") { Setup(SETUP_WELCOME) }
    @Test fun setup2Apps() = snap("02_setup_apps") { Setup(SETUP_APPS) }
    @Test fun setup2Limits() = snap("02b_setup_limits") { Setup(SETUP_LIMITS) }
    @Test fun setup3Permissions() = snap("03_setup_permissions") {
        Setup(SETUP_PERMISSIONS, PermissionState(overlay = true, usage = false, showRestrictedHelp = false))
    }
    @Test fun setup3PermissionsRestricted() = snap("04_setup_permissions_restricted") {
        Setup(SETUP_PERMISSIONS, PermissionState(overlay = false, usage = false, showRestrictedHelp = true))
    }
    @Test fun setup4Invisible() = snap("05_setup_invisible") { Setup(SETUP_INVISIBLE, spot = home.hidingSpot) }

    @Test fun homeLight() = snap("06_home") {
        HomeScreen(home, onSettings = {}, onFix = {}, onResume = {}, onShuffle = {}, onGuide = {}, onApps = {})
    }
    @Test fun homeDark() = snap("07_home_dark", dark = true) {
        HomeScreen(home.copy(usedMinutes = 26, nextLevel = 5, nextChallengeAt = 25, nextExample = UiState.example(5)),
            onSettings = {}, onFix = {}, onResume = {}, onShuffle = {}, onGuide = {}, onApps = {})
    }
    @Test fun homeBroken() = snap("08_home_broken") {
        HomeScreen(home.copy(protection = Protection.BROKEN), onSettings = {}, onFix = {}, onResume = {}, onShuffle = {}, onGuide = {}, onApps = {})
    }

    @Test fun challenge() = snap("09_challenge", dark = true) {
        ChallengeScreen(
            ChallengeUi(
                level = 4, title = "20 minutes of scrolling today",
                subtitle = "Solve it to keep going. The next one will be harder.",
                problem = "7 × 23", solved = 1, required = 2, input = "16", feedback = "Correct! One more…",
                feedbackGood = true, cooldownSeconds = 0, wrongCount = 0, leaveLabel = "I'm done for now",
            ),
            onDigit = {}, onBackspace = {}, onSubmit = {}, onLeave = {},
        )
    }

    @Test fun pause() = snap("10_pause", dark = true) {
        PauseScreen(PauseUi("Instagram", 12, "read one page", 0), inhale = true, onNotNow = {}, onContinue = {})
    }

    @Test fun settings() = snap("11_settings") {
        SettingsScreen(
            SettingsValues(true, 5, 5, 10, 20, false, "read one page"),
            onChange = {}, permissionsOk = true, onPermissions = {},
            appsCount = 3, onApps = {}, showLanguage = true, onLanguage = {}, onBack = {},
        )
    }

    @Test fun guide() = snap("12_guide") {
        GuideScreen(setOf("off_home", "notifications"), onToggle = { _, _ -> }, apps = home.apps, onNotifications = {}, onBack = {})
    }

    @Test fun apps() = snap("13_apps") {
        AppsScreen(installed, setOf(Prefs.INSTAGRAM, "com.zhiliaoapp.musically"), onToggle = { _, _ -> }, onBack = {})
    }

    // ---- Translations: same screens in German, Russian and Chinese ----

    @Test @Config(qualifiers = "+de") fun homeGerman() = snap("20_de_home") {
        HomeScreen(home, onSettings = {}, onFix = {}, onResume = {}, onShuffle = {}, onGuide = {}, onApps = {})
    }
    @Test @Config(qualifiers = "+ru") fun homeRussian() = snap("21_ru_home") {
        HomeScreen(home, onSettings = {}, onFix = {}, onResume = {}, onShuffle = {}, onGuide = {}, onApps = {})
    }
    @Test @Config(qualifiers = "+zh-rCN") fun homeChinese() = snap("22_zh_home") {
        HomeScreen(home, onSettings = {}, onFix = {}, onResume = {}, onShuffle = {}, onGuide = {}, onApps = {})
    }
    @Test @Config(qualifiers = "+ru") fun permissionsRussian() = snap("23_ru_permissions") {
        Setup(SETUP_PERMISSIONS, PermissionState(overlay = false, usage = false, showRestrictedHelp = true))
    }
    @Test @Config(qualifiers = "+de") fun welcomeGerman() = snap("24_de_welcome") { Setup(SETUP_WELCOME) }
    @Test @Config(qualifiers = "+zh-rCN") fun settingsChinese() = snap("25_zh_settings") {
        SettingsScreen(
            SettingsValues(true, 5, 5, 10, 20, false, ""),
            onChange = {}, permissionsOk = true, onPermissions = {},
            appsCount = 3, onApps = {}, showLanguage = true, onLanguage = {}, onBack = {},
        )
    }
}
