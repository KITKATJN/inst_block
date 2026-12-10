package app.blockerator.ui

import android.content.Context
import app.blockerator.R
import app.blockerator.core.ChallengeGenerator
import app.blockerator.core.Rules
import app.blockerator.data.Prefs
import app.blockerator.guard.AppInfo
import app.blockerator.guard.InstalledApps
import app.blockerator.guard.Permissions
import java.time.LocalDate
import java.time.format.TextStyle
import kotlin.random.Random

enum class Protection { ON, PAUSED, BROKEN }

data class HomeState(
    val protection: Protection,
    val usedMinutes: Int,
    val goalMinutes: Int,
    val nextChallengeAt: Int,
    val nextLevel: Int,
    val nextExample: String,
    val streak: Int,
    val missedYesterday: Boolean,
    val week: List<DayBar>,
    val hidingSpot: String,
    val spotStale: Boolean,
    val apps: List<AppInfo>,
)

data class PermissionState(
    val overlay: Boolean,
    val usage: Boolean,
    val showRestrictedHelp: Boolean,
)

data class SettingsValues(
    val enabled: Boolean,
    val freeMinutes: Int,
    val stepMinutes: Int,
    val pauseSeconds: Int,
    val goalMinutes: Int,
    val strict: Boolean,
    val replacement: String,
)

data class LadderRow(val atMinutes: Int, val level: Int, val example: String, val times: Int)

object UiState {

    fun home(context: Context): HomeState {
        val prefs = Prefs.get(context)
        val usedMin = (prefs.usedTodayMs / 60_000L).toInt()
        val goal = prefs.dailyGoalMinutes
        val today = LocalDate.now()
        val history = prefs.history()
        val firstDay = prefs.firstDay
        val yesterday = today.minusDays(1)
        val solved = prefs.solvedLevel
        // The app's own language (may differ from the phone's on Android 13+).
        val locale = context.resources.configuration.locales[0]
        val week = (6 downTo 0).map { daysAgo ->
            val day = today.minusDays(daysAgo.toLong())
            DayBar(
                label = day.dayOfWeek.getDisplayName(TextStyle.SHORT, locale),
                minutes = if (daysAgo == 0) usedMin else history[day] ?: 0,
                isToday = daysAgo == 0,
                counted = !day.isBefore(firstDay),
            )
        }
        val protection = when {
            !Permissions.allGranted(context) -> Protection.BROKEN
            !prefs.enabled -> Protection.PAUSED
            else -> Protection.ON
        }
        return HomeState(
            protection = protection,
            usedMinutes = usedMin,
            goalMinutes = goal,
            nextChallengeAt = (Rules.nextChallengeAtMs(solved, prefs.freeMinutes, prefs.stepMinutes) / 60_000L).toInt(),
            nextLevel = solved + 1,
            nextExample = example(solved + 1),
            streak = Rules.streak(history, goal, today, usedMin, firstDay),
            missedYesterday = !yesterday.isBefore(firstDay) && (history[yesterday] ?: 0) > goal,
            week = week,
            hidingSpot = prefs.hidingSpot,
            spotStale = prefs.hidingSpot.isNotEmpty() &&
                System.currentTimeMillis() - prefs.hidingSpotSetAt > 7L * 24 * 60 * 60 * 1000,
            apps = blockedApps(context),
        )
    }

    fun blockedApps(context: Context): List<AppInfo> =
        Prefs.get(context).targetPackages
            .map { AppInfo(it, InstalledApps.label(context, it)) }
            .sortedBy { it.label.lowercase() }

    fun permissions(context: Context): PermissionState {
        val prefs = Prefs.get(context)
        val overlay = Permissions.canDrawOverlays(context)
        val usage = Permissions.hasUsageAccess(context)
        val stuck = (prefs.attemptedOverlay && !overlay) || (prefs.attemptedUsage && !usage)
        return PermissionState(
            overlay = overlay,
            usage = usage,
            showRestrictedHelp = !(overlay && usage) && (stuck || Permissions.isSideloaded(context)),
        )
    }

    fun settings(context: Context): SettingsValues {
        val p = Prefs.get(context)
        return SettingsValues(
            enabled = p.enabled,
            freeMinutes = p.freeMinutes,
            stepMinutes = p.stepMinutes,
            pauseSeconds = p.pauseSeconds,
            goalMinutes = p.dailyGoalMinutes,
            strict = p.strictMode,
            replacement = p.replacementHabit,
        )
    }

    fun save(context: Context, v: SettingsValues) {
        val p = Prefs.get(context)
        p.enabled = v.enabled
        p.freeMinutes = v.freeMinutes
        p.stepMinutes = v.stepMinutes
        p.pauseSeconds = v.pauseSeconds
        p.dailyGoalMinutes = v.goalMinutes
        p.strictMode = v.strict
        p.replacementHabit = v.replacement
    }

    /** A stable example problem for a level (same text every time it's shown). */
    fun example(level: Int): String = ChallengeGenerator(Random(level * 31 + 7)).generate(level).text

    fun ladder(freeMinutes: Int, stepMinutes: Int, levels: Int = 5): List<LadderRow> =
        (1..levels).map { level ->
            LadderRow(
                atMinutes = freeMinutes + (level - 1) * stepMinutes,
                level = level,
                example = example(level),
                times = Rules.problemsForLevel(level),
            )
        }

    fun newHidingSpot(context: Context, previous: String): String {
        val res = context.resources
        val pages = res.getStringArray(R.array.hide_pages)
        val folders = res.getStringArray(R.array.hide_folders)
        val positions = res.getStringArray(R.array.hide_positions)
        var spot: String
        do {
            spot = context.getString(R.string.spot_format, pages.random(), folders.random(), positions.random())
        } while (spot == previous)
        return spot
    }
}
