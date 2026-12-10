package app.blockerator.ui

import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.blockerator.data.Prefs
import app.blockerator.guard.GuardService
import app.blockerator.guard.InstalledApps
import app.blockerator.ui.screens.PauseScreen
import app.blockerator.ui.screens.PauseUi
import app.blockerator.ui.theme.BlockeratorTheme
import kotlinx.coroutines.delay

/** "Make it unattractive": a short breathing pause every time a blocked app is opened. */
class PauseActivity : ComponentActivity() {

    private val prefs by lazy { Prefs.get(this) }
    private var secondsLeft by mutableIntStateOf(0)
    private var inhale by mutableStateOf(true)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val total = prefs.pauseSeconds.coerceAtLeast(1)
        secondsLeft = total
        val app = intent.getStringExtra(GuardService.EXTRA_APP) ?: Prefs.INSTAGRAM
        val ui = PauseUi(
            appLabel = InstalledApps.label(this, app),
            usedMinutes = (prefs.usedTodayMs / 60_000L).toInt(),
            replacement = prefs.replacementHabit,
            secondsLeft = total,
        )
        setContent {
            BlockeratorTheme(dark = true) {
                BackHandler { notNow() }
                LaunchedEffect(Unit) {
                    val start = SystemClock.uptimeMillis()
                    while (true) {
                        val elapsed = SystemClock.uptimeMillis() - start
                        secondsLeft = (total - (elapsed / 1000).toInt()).coerceAtLeast(0)
                        inhale = (elapsed / BREATH_MS) % 2 == 0L
                        if (secondsLeft == 0) break
                        delay(100)
                    }
                }
                PauseScreen(
                    ui = ui.copy(secondsLeft = secondsLeft),
                    inhale = inhale,
                    onNotNow = ::notNow,
                    onContinue = ::openAnyway,
                )
            }
        }
    }

    private fun notNow() {
        goHome()
        finish()
    }

    private fun openAnyway() {
        val now = System.currentTimeMillis()
        prefs.pausePassedAt = now
        prefs.lastTargetSeenAt = now
        finish()
    }

    private companion object {
        const val BREATH_MS = 4_000L
    }
}
