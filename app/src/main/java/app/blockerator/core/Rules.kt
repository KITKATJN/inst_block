package app.blockerator.core

import java.time.LocalDate
import kotlin.math.max
import kotlin.math.min

/**
 * The escalation rules.
 *
 * With the defaults (5 free minutes, a new level every 5 minutes):
 *  - 0–5 min:   scroll freely
 *  - 5 min:     level 1 challenge (e.g. 2 + 4)
 *  - 10 min:    level 2 challenge (e.g. 37 − 8)
 *  - 15 min:    level 3 ... and so on, always harder.
 */
object Rules {
    const val MINUTE_MS = 60_000L

    /** The level of challenge the user must have solved to keep using the app. 0 = none yet. */
    fun requiredLevel(usedMs: Long, freeMinutes: Int, stepMinutes: Int): Int {
        val free = max(0, freeMinutes) * MINUTE_MS
        val step = max(1, stepMinutes) * MINUTE_MS
        if (usedMs < free) return 0
        return 1 + ((usedMs - free) / step).toInt()
    }

    /** Usage (ms today) at which the next challenge appears, given the highest level solved today. */
    fun nextChallengeAtMs(solvedLevel: Int, freeMinutes: Int, stepMinutes: Int): Long =
        max(0, freeMinutes) * MINUTE_MS + max(0, solvedLevel).toLong() * max(1, stepMinutes) * MINUTE_MS

    /** Higher levels ask for several correct answers in a row. */
    fun problemsForLevel(level: Int): Int = when {
        level <= 3 -> 1
        level <= 5 -> 2
        else -> 3
    }

    /** Every wrong answer locks the answer button a bit longer. */
    fun wrongAnswerCooldownMs(wrongCount: Int): Long = min(30_000L, max(0, wrongCount) * 3_000L)

    /**
     * Days in a row (including today) spent at or under [goalMinutes].
     * Days without a record count as 0 minutes (the app wasn't opened).
     * Counting never goes back further than [firstDay] (the day the app was installed).
     */
    fun streak(
        history: Map<LocalDate, Int>,
        goalMinutes: Int,
        today: LocalDate,
        todayMinutes: Int,
        firstDay: LocalDate,
    ): Int {
        if (todayMinutes > goalMinutes) return 0
        var count = 1
        var day = today.minusDays(1)
        while (!day.isBefore(firstDay)) {
            if ((history[day] ?: 0) > goalMinutes) break
            count++
            day = day.minusDays(1)
        }
        return count
    }
}
