package app.blockerator.ui

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import app.blockerator.R
import app.blockerator.core.Rules
import app.blockerator.data.Prefs
import app.blockerator.databinding.ActivityMainBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlin.random.Random

class MainActivity : AppCompatActivity() {

    private lateinit var b: ActivityMainBinding
    private lateinit var prefs: Prefs

    private val strictUnlock = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (it.resultCode == RESULT_OK) openSettings()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        b = ActivityMainBinding.inflate(layoutInflater)
        setContentView(b.root)
        b.root.padForSystemBars()
        prefs = Prefs.get(this)
        prefs.firstDay // remember the install day for streaks

        b.enableButton.setOnClickListener { showDisclosure() }
        b.settingsButton.setOnClickListener {
            if (prefs.strictMode) {
                strictUnlock.launch(
                    Intent(this, ChallengeActivity::class.java)
                        .putExtra(ChallengeActivity.EXTRA_PURPOSE, ChallengeActivity.PURPOSE_SETTINGS)
                )
            } else {
                openSettings()
            }
        }
        b.shuffleButton.setOnClickListener { shuffleHidingSpot() }
        b.guideButton.setOnClickListener { startActivity(Intent(this, HabitActivity::class.java)) }
    }

    override fun onResume() {
        super.onResume()
        render()
    }

    private fun openSettings() = startActivity(Intent(this, SettingsActivity::class.java))

    /** Google Play requires a clear disclosure before asking for the accessibility permission. */
    private fun showDisclosure() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.disclosure_title)
            .setMessage(R.string.disclosure_body)
            .setPositiveButton(R.string.disclosure_agree) { _, _ ->
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
            .setNegativeButton(R.string.disclosure_decline, null)
            .show()
    }

    private fun render() {
        val guardOn = isGuardEnabled()
        val active = guardOn && prefs.enabled
        b.statusTitle.setText(if (active) R.string.status_on else R.string.status_off)
        b.statusBody.setText(
            when {
                !guardOn -> R.string.status_off_body
                !prefs.enabled -> R.string.status_paused_body
                else -> R.string.status_on_body
            }
        )
        b.enableButton.isVisible = !guardOn

        // Today
        val usedMin = minutesOf(prefs.usedTodayMs)
        val goal = prefs.dailyGoalMinutes
        b.todayMinutes.text = getString(R.string.today_minutes, usedMin)
        val nextAt = minutesOf(Rules.nextChallengeAtMs(prefs.solvedLevel, prefs.freeMinutes, prefs.stepMinutes))
        b.todayNext.text = getString(R.string.today_next, nextAt, prefs.solvedLevel + 1)
        b.goalProgress.max = goal
        b.goalProgress.setProgressCompat(usedMin.coerceAtMost(goal), false)
        b.todayGoal.text = getString(
            if (usedMin <= goal) R.string.today_goal_ok else R.string.today_goal_over, goal
        )

        // Streak & last 7 days
        val today = LocalDate.now()
        val history = prefs.history()
        val streak = Rules.streak(history, goal, today, usedMin, prefs.firstDay)
        b.streakText.text = resources.getQuantityString(R.plurals.streak_days, streak, streak)
        val yesterday = today.minusDays(1)
        val missedYesterday = !yesterday.isBefore(prefs.firstDay) && (history[yesterday] ?: 0) > goal
        b.streakNote.setText(if (missedYesterday) R.string.streak_never_miss_twice else R.string.streak_note)
        b.weekText.text = (6 downTo 0).joinToString("\n") { daysAgo ->
            val day = today.minusDays(daysAgo.toLong())
            val minutes = if (daysAgo == 0) usedMin else history[day] ?: 0
            val name = day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())
            val mark = when {
                day.isBefore(prefs.firstDay) -> "·"
                minutes <= goal -> "✓"
                else -> "✗"
            }
            val bar = "▮".repeat((minutes / 5).coerceAtMost(12))
            "%s  %-4s %3d min  %s".format(mark, name, minutes, bar)
        }

        // Make it invisible
        val spot = prefs.hidingSpot
        b.hideSpot.text = spot.ifEmpty { getString(R.string.hide_spot_empty) }
        val stale = spot.isNotEmpty() &&
            System.currentTimeMillis() - prefs.hidingSpotSetAt > 7L * 24 * 60 * 60 * 1000
        b.hideStale.isVisible = stale
    }

    private fun shuffleHidingSpot() {
        val pages = resources.getStringArray(R.array.hide_pages)
        val folders = resources.getStringArray(R.array.hide_folders)
        val corners = resources.getStringArray(R.array.hide_positions)
        var spot: String
        do {
            spot = getString(
                R.string.hide_spot_format,
                pages[Random.nextInt(pages.size)],
                folders[Random.nextInt(folders.size)],
                corners[Random.nextInt(corners.size)],
            )
        } while (spot == prefs.hidingSpot)
        prefs.hidingSpot = spot
        render()
    }
}
