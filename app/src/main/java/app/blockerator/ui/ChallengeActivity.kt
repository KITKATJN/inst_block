package app.blockerator.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.blockerator.R
import app.blockerator.core.ChallengeGenerator
import app.blockerator.core.Problem
import app.blockerator.core.Rules
import app.blockerator.data.Prefs
import app.blockerator.ui.screens.ChallengeScreen
import app.blockerator.ui.screens.ChallengeUi
import app.blockerator.ui.theme.BlockeratorTheme
import kotlinx.coroutines.delay
import kotlin.math.max

/**
 * Shown on top of a blocked app when the time limit is reached, or before Settings in strict mode.
 * Solve the problem(s) to continue; the next challenge will be harder.
 */
class ChallengeActivity : ComponentActivity() {

    private val prefs by lazy { Prefs.get(this) }
    private val generator = ChallengeGenerator()

    private var isGate = true
    private var level by mutableIntStateOf(1)
    private var required by mutableIntStateOf(1)
    private var solved by mutableIntStateOf(0)
    private var wrong by mutableIntStateOf(0)
    private var problem by mutableStateOf(Problem("", 0))
    private var input by mutableStateOf("")
    private var feedback by mutableStateOf<String?>(null)
    private var feedbackGood by mutableStateOf(false)
    private var cooldownUntil by mutableLongStateOf(0L)
    private var cooldownSeconds by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setup(intent)
        setContent {
            BlockeratorTheme(dark = true) {
                BackHandler { leave() }
                LaunchedEffect(cooldownUntil) {
                    while (true) {
                        val left = cooldownUntil - System.currentTimeMillis()
                        cooldownSeconds = if (left > 0) ((left + 999) / 1000).toInt() else 0
                        if (left <= 0) break
                        delay(200)
                    }
                }
                val usedMin = (prefs.usedTodayMs / 60_000L).toInt()
                ChallengeScreen(
                    ui = ChallengeUi(
                        level = level,
                        title = if (isGate) getString(R.string.challenge_title_gate, usedMin)
                        else getString(R.string.challenge_title_settings),
                        subtitle = getString(
                            if (isGate) R.string.challenge_subtitle_gate else R.string.challenge_subtitle_settings
                        ),
                        problem = problem.text,
                        solved = solved,
                        required = required,
                        input = input,
                        feedback = feedback,
                        feedbackGood = feedbackGood,
                        cooldownSeconds = cooldownSeconds,
                        wrongCount = wrong,
                        leaveLabel = getString(if (isGate) R.string.challenge_leave else R.string.challenge_cancel),
                    ),
                    onDigit = { if (input.length < 7) input += it },
                    onBackspace = { input = input.dropLast(1) },
                    onSubmit = ::submit,
                    onLeave = ::leave,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // The guard may re-send the same gate; only reset if something actually changed.
        val purposeChanged = (intent.getStringExtra(EXTRA_PURPOSE) != PURPOSE_SETTINGS) != isGate
        if (purposeChanged || levelFor(intent) != level) {
            setIntent(intent)
            setup(intent)
        }
    }

    private fun levelFor(intent: Intent): Int =
        if (intent.getStringExtra(EXTRA_PURPOSE) == PURPOSE_SETTINGS) STRICT_LEVEL
        else max(1, Rules.requiredLevel(prefs.usedTodayMs, prefs.freeMinutes, prefs.stepMinutes))

    private fun setup(intent: Intent) {
        isGate = intent.getStringExtra(EXTRA_PURPOSE) != PURPOSE_SETTINGS
        level = levelFor(intent)
        required = Rules.problemsForLevel(level)
        solved = 0
        feedback = null
        problem = generator.generate(level)
        input = ""
    }

    private fun submit() {
        val value = input.toIntOrNull() ?: return
        if (System.currentTimeMillis() < cooldownUntil) return
        if (value == problem.answer) {
            solved++
            if (solved >= required) {
                success(); return
            }
            feedback = getString(R.string.challenge_correct_more)
            feedbackGood = true
        } else {
            wrong++
            solved = 0 // a mistake restarts the series
            feedback = getString(R.string.challenge_wrong)
            feedbackGood = false
            cooldownUntil = System.currentTimeMillis() + Rules.wrongAnswerCooldownMs(wrong)
        }
        problem = generator.generate(level)
        input = ""
    }

    private fun success() {
        if (isGate) {
            prefs.solvedLevel = max(prefs.solvedLevel, level)
            prefs.lastTargetSeenAt = System.currentTimeMillis()
        } else {
            setResult(RESULT_OK)
        }
        finish()
    }

    private fun leave() {
        if (isGate) goHome() else setResult(RESULT_CANCELED)
        finish()
    }

    companion object {
        const val EXTRA_PURPOSE = "purpose"
        const val PURPOSE_SETTINGS = "settings"
        private const val STRICT_LEVEL = 5
    }
}
