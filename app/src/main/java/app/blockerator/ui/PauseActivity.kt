package app.blockerator.ui

import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.animation.ValueAnimator
import android.os.Bundle
import android.os.CountDownTimer
import androidx.activity.addCallback
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import app.blockerator.R
import app.blockerator.data.Prefs
import app.blockerator.service.GuardService
import app.blockerator.databinding.ActivityPauseBinding

/**
 * "Make it difficult": a short breathing pause every time Instagram is opened.
 * Breaks the automatic thumb-to-icon reflex and offers the replacement habit instead.
 */
class PauseActivity : AppCompatActivity() {

    private lateinit var b: ActivityPauseBinding
    private lateinit var prefs: Prefs
    private var timer: CountDownTimer? = null
    private var breathing: ObjectAnimator? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        b = ActivityPauseBinding.inflate(layoutInflater)
        setContentView(b.root)
        b.root.padForSystemBars()
        prefs = Prefs.get(this)

        b.notNowButton.setOnClickListener { goHome(); finish() }
        b.continueButton.setOnClickListener {
            val now = System.currentTimeMillis()
            prefs.pausePassedAt = now
            prefs.lastTargetSeenAt = now
            finish()
        }
        onBackPressedDispatcher.addCallback(this) { goHome(); finish() }

        val used = minutesOf(prefs.usedTodayMs)
        b.usageText.text = getString(R.string.pause_usage, used)
        val replacement = prefs.replacementHabit
        b.replacementText.isVisible = replacement.isNotEmpty()
        b.replacementText.text = getString(R.string.pause_replacement, replacement)

        breathing = ObjectAnimator.ofPropertyValuesHolder(
            b.breathCircle,
            PropertyValuesHolder.ofFloat("scaleX", 0.6f, 1f),
            PropertyValuesHolder.ofFloat("scaleY", 0.6f, 1f),
        ).apply {
            duration = 4_000
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            start()
        }
        startCountdown(prefs.pauseSeconds.coerceAtLeast(1))
    }

    override fun onDestroy() {
        timer?.cancel()
        GuardService.onGateClosed()
        breathing?.cancel()
        super.onDestroy()
    }

    private fun startCountdown(seconds: Int) {
        b.continueButton.isEnabled = false
        timer = object : CountDownTimer(seconds * 1000L, 250) {
            override fun onTick(left: Long) {
                b.continueButton.text = getString(R.string.pause_wait, (left / 1000) + 1)
                b.breathText.setText(
                    if ((left / 4000) % 2 == 0L) R.string.pause_breathe_out else R.string.pause_breathe_in
                )
            }
            override fun onFinish() {
                b.continueButton.isEnabled = true
                b.continueButton.setText(R.string.pause_continue)
                b.breathText.setText(R.string.pause_question)
            }
        }.start()
    }
}
