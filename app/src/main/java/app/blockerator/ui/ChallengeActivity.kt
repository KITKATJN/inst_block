package app.blockerator.ui

import android.content.Intent
import android.os.Bundle
import android.os.CountDownTimer
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import androidx.activity.addCallback
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import app.blockerator.R
import app.blockerator.core.ChallengeGenerator
import app.blockerator.core.Problem
import app.blockerator.core.Rules
import app.blockerator.data.Prefs
import app.blockerator.service.GuardService
import app.blockerator.databinding.ActivityChallengeBinding
import kotlin.math.max

/**
 * Shown on top of Instagram when the time limit is reached ("gate"), or before changing
 * settings in strict mode. Solve the problem(s) to continue; the next one will be harder.
 */
class ChallengeActivity : AppCompatActivity() {

    private lateinit var b: ActivityChallengeBinding
    private lateinit var prefs: Prefs
    private val generator = ChallengeGenerator()

    private var isGate = true
    private var level = 1
    private var required = 1
    private var solved = 0
    private var wrong = 0
    private lateinit var problem: Problem
    private var cooldown: CountDownTimer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        b = ActivityChallengeBinding.inflate(layoutInflater)
        setContentView(b.root)
        b.root.padForSystemBars()
        prefs = Prefs.get(this)

        b.submitButton.setOnClickListener { submit() }
        b.answerInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) { submit(); true } else false
        }
        b.leaveButton.setOnClickListener { leave() }
        onBackPressedDispatcher.addCallback(this) { leave() }

        setup(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        setup(intent)
    }

    override fun onDestroy() {
        cooldown?.cancel()
        GuardService.onGateClosed()
        super.onDestroy()
    }

    private fun setup(intent: Intent) {
        isGate = intent.getStringExtra(EXTRA_PURPOSE) != PURPOSE_SETTINGS
        val usedMin = minutesOf(prefs.usedTodayMs)
        level = if (isGate) {
            max(1, Rules.requiredLevel(prefs.usedTodayMs, prefs.freeMinutes, prefs.stepMinutes))
        } else {
            STRICT_LEVEL
        }
        required = Rules.problemsForLevel(level)
        solved = 0
        wrong = 0

        b.title.text = if (isGate) getString(R.string.challenge_title_gate, usedMin)
        else getString(R.string.challenge_title_settings)
        b.subtitle.text = if (isGate) getString(R.string.challenge_subtitle_gate)
        else getString(R.string.challenge_subtitle_settings)
        b.levelText.text = getString(R.string.challenge_level, level)
        b.leaveButton.setText(if (isGate) R.string.challenge_leave else R.string.challenge_cancel)
        nextProblem()
    }

    private fun nextProblem() {
        problem = generator.generate(level)
        b.problemText.text = getString(R.string.challenge_problem, problem.text)
        b.progressText.text = getString(R.string.challenge_progress, solved + 1, required)
        b.answerInput.text = null
        b.answerInput.requestFocus()
        b.answerInput.post {
            getSystemService(InputMethodManager::class.java)
                ?.showSoftInput(b.answerInput, InputMethodManager.SHOW_IMPLICIT)
        }
    }

    private fun submit() {
        if (!b.submitButton.isEnabled) return
        val value = b.answerInput.text?.toString()?.trim()?.toIntOrNull() ?: return
        if (value == problem.answer) {
            solved++
            if (solved >= required) {
                success()
            } else {
                feedback(R.string.challenge_correct_more, R.color.good)
                nextProblem()
            }
        } else {
            wrong++
            solved = 0 // a mistake restarts the series
            feedback(R.string.challenge_wrong, R.color.bad)
            nextProblem()
            startCooldown(Rules.wrongAnswerCooldownMs(wrong))
        }
    }

    private fun feedback(text: Int, color: Int) {
        b.feedbackText.setText(text)
        b.feedbackText.setTextColor(ContextCompat.getColor(this, color))
    }

    private fun startCooldown(ms: Long) {
        cooldown?.cancel()
        b.submitButton.isEnabled = false
        cooldown = object : CountDownTimer(ms, 250) {
            override fun onTick(left: Long) {
                b.submitButton.text = getString(R.string.challenge_wait, (left / 1000) + 1)
            }
            override fun onFinish() {
                b.submitButton.isEnabled = true
                b.submitButton.setText(R.string.challenge_submit)
            }
        }.start()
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
        if (isGate) {
            goHome()
        } else {
            setResult(RESULT_CANCELED)
        }
        finish()
    }

    companion object {
        const val EXTRA_PURPOSE = "purpose"
        const val PURPOSE_SETTINGS = "settings"
        private const val STRICT_LEVEL = 5
    }
}
