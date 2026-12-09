package app.blockerator.ui

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import app.blockerator.R
import app.blockerator.data.Prefs
import app.blockerator.databinding.ActivitySettingsBinding
import com.google.android.material.slider.Slider

class SettingsActivity : AppCompatActivity() {

    private lateinit var b: ActivitySettingsBinding
    private lateinit var prefs: Prefs

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        b = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(b.root)
        b.root.padForSystemBars()
        prefs = Prefs.get(this)

        b.enabledSwitch.isChecked = prefs.enabled
        b.enabledSwitch.setOnCheckedChangeListener { _, v -> prefs.enabled = v }

        bindSlider(b.freeSlider, prefs.freeMinutes, { prefs.freeMinutes = it }) {
            b.freeLabel.text = getString(R.string.settings_free, it)
        }
        bindSlider(b.stepSlider, prefs.stepMinutes, { prefs.stepMinutes = it }) {
            b.stepLabel.text = getString(R.string.settings_step, it)
        }
        bindSlider(b.pauseSlider, prefs.pauseSeconds, { prefs.pauseSeconds = it }) {
            b.pauseLabel.text =
                if (it == 0) getString(R.string.settings_pause_off) else getString(R.string.settings_pause, it)
        }
        bindSlider(b.goalSlider, prefs.dailyGoalMinutes, { prefs.dailyGoalMinutes = it }) {
            b.goalLabel.text = getString(R.string.settings_goal, it)
        }

        b.reelsSwitch.isChecked = prefs.reelsOnly
        b.reelsSwitch.setOnCheckedChangeListener { _, v -> prefs.reelsOnly = v }
        b.strictSwitch.isChecked = prefs.strictMode
        b.strictSwitch.setOnCheckedChangeListener { _, v -> prefs.strictMode = v }

        b.replacementInput.setText(prefs.replacementHabit)
        b.doneButton.setOnClickListener { finish() }
    }

    override fun onPause() {
        prefs.replacementHabit = b.replacementInput.text?.toString()?.trim().orEmpty()
        super.onPause()
    }

    private fun bindSlider(slider: Slider, initial: Int, save: (Int) -> Unit, label: (Int) -> Unit) {
        val step = slider.stepSize.toInt().coerceAtLeast(1)
        val from = slider.valueFrom.toInt()
        val to = slider.valueTo.toInt()
        val snapped = (from + ((initial - from) / step) * step).coerceIn(from, to)
        slider.value = snapped.toFloat()
        label(snapped)
        slider.addOnChangeListener { _, value, _ ->
            val v = value.toInt()
            save(v)
            label(v)
        }
    }
}
