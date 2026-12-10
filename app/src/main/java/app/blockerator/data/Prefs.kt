package app.blockerator.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import app.blockerator.core.History
import java.time.LocalDate
import kotlin.math.max

/** All settings and today's usage, stored in SharedPreferences (on-device only). */
class Prefs private constructor(private val sp: SharedPreferences) {

    // ---------- Settings ----------

    var enabled: Boolean
        get() = sp.getBoolean(K_ENABLED, true)
        set(v) = sp.edit { putBoolean(K_ENABLED, v) }

    /** Minutes of free scrolling per day before the first challenge. */
    var freeMinutes: Int
        get() = sp.getInt(K_FREE, 5)
        set(v) = sp.edit { putInt(K_FREE, v) }

    /** Every this many minutes after that, a harder challenge. */
    var stepMinutes: Int
        get() = sp.getInt(K_STEP, 5)
        set(v) = sp.edit { putInt(K_STEP, v) }

    /** Seconds of mindful pause when opening the app. 0 = off. */
    var pauseSeconds: Int
        get() = sp.getInt(K_PAUSE, 10)
        set(v) = sp.edit { putInt(K_PAUSE, v) }

    var dailyGoalMinutes: Int
        get() = sp.getInt(K_GOAL, 20)
        set(v) = sp.edit { putInt(K_GOAL, v) }

    /** The first-run setup has been completed. */
    var setupDone: Boolean
        get() = sp.getBoolean(K_SETUP_DONE, false)
        set(v) = sp.edit { putBoolean(K_SETUP_DONE, v) }

    /** The user already tried to grant these once (to show restricted-settings help). */
    var attemptedOverlay: Boolean
        get() = sp.getBoolean(K_TRIED_OVERLAY, false)
        set(v) = sp.edit { putBoolean(K_TRIED_OVERLAY, v) }

    var attemptedUsage: Boolean
        get() = sp.getBoolean(K_TRIED_USAGE, false)
        set(v) = sp.edit { putBoolean(K_TRIED_USAGE, v) }

    /** Commitment device: changing settings needs a hard challenge first. */
    var strictMode: Boolean
        get() = sp.getBoolean(K_STRICT, false)
        set(v) = sp.edit { putBoolean(K_STRICT, v) }

    /** What the user wants to do instead of scrolling. */
    var replacementHabit: String
        get() = sp.getString(K_REPLACEMENT, "") ?: ""
        set(v) = sp.edit { putString(K_REPLACEMENT, v) }

    /**
     * Apps that are timed and gated. Time in all of them adds up to one daily budget,
     * so hopping from one feed to another doesn't reset anything.
     */
    var targetPackages: Set<String>
        get() = sp.getStringSet(K_TARGETS, null) ?: DEFAULT_TARGETS
        set(v) = sp.edit { putStringSet(K_TARGETS, v.toSet()) }

    // ---------- Today's usage ----------

    val usedTodayMs: Long
        get() { rollOverIfNewDay(); return sp.getLong(K_USED, 0L) }

    fun addUsage(ms: Long) {
        rollOverIfNewDay()
        sp.edit { putLong(K_USED, sp.getLong(K_USED, 0L) + max(0L, ms)) }
    }

    /** Highest challenge level solved today. */
    var solvedLevel: Int
        get() { rollOverIfNewDay(); return sp.getInt(K_SOLVED, 0) }
        set(v) { rollOverIfNewDay(); sp.edit { putInt(K_SOLVED, v) } }

    /** Last moment the user was actually in the blocked app (or just passed a gate). */
    var lastTargetSeenAt: Long
        get() = sp.getLong(K_LAST_SEEN, 0L)
        set(v) = sp.edit { putLong(K_LAST_SEEN, v) }

    /** Last time the user waited out the mindful pause and chose to continue. */
    var pausePassedAt: Long
        get() = sp.getLong(K_PAUSE_PASSED, 0L)
        set(v) = sp.edit { putLong(K_PAUSE_PASSED, v) }

    /** Minutes per finished day (today not included). */
    fun history(): Map<LocalDate, Int> {
        rollOverIfNewDay()
        return History.decode(sp.getString(K_HISTORY, null))
    }

    val firstDay: LocalDate
        get() {
            val stored = sp.getString(K_FIRST_DAY, null)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            if (stored != null) return stored
            val today = LocalDate.now()
            sp.edit { putString(K_FIRST_DAY, today.toString()) }
            return today
        }

    @Synchronized
    fun rollOverIfNewDay(today: LocalDate = LocalDate.now()) {
        val todayKey = today.toString()
        val storedKey = sp.getString(K_DAY, null)
        if (storedKey == todayKey) return
        sp.edit {
            if (storedKey != null) {
                val minutes = (sp.getLong(K_USED, 0L) / 60_000L).toInt()
                val history = History.decode(sp.getString(K_HISTORY, null)).toMutableMap()
                runCatching { LocalDate.parse(storedKey) }.getOrNull()?.let { history[it] = minutes }
                putString(K_HISTORY, History.encode(history))
            }
            putString(K_DAY, todayKey)
            putLong(K_USED, 0L)
            putInt(K_SOLVED, 0)
        }
    }

    // ---------- "Make it invisible" ----------

    var hidingSpot: String
        get() = sp.getString(K_SPOT, "") ?: ""
        set(v) = sp.edit { putString(K_SPOT, v); putLong(K_SPOT_AT, System.currentTimeMillis()) }

    val hidingSpotSetAt: Long get() = sp.getLong(K_SPOT_AT, 0L)

    var checklist: Set<String>
        get() = sp.getStringSet(K_CHECKLIST, emptySet()) ?: emptySet()
        set(v) = sp.edit { putStringSet(K_CHECKLIST, v.toSet()) }

    companion object {
        const val INSTAGRAM = "com.instagram.android"

        val DEFAULT_TARGETS = setOf(INSTAGRAM)

        /** Feeds that are hard to put down; shown first in the app picker when installed. */
        val SUGGESTED = setOf(
            INSTAGRAM,
            "com.instagram.barcelona", // Threads
            "com.zhiliaoapp.musically", // TikTok
            "com.ss.android.ugc.trill", // TikTok (Asia)
            "com.ss.android.ugc.aweme", // Douyin
            "com.google.android.youtube",
            "com.facebook.katana",
            "com.snapchat.android",
            "com.twitter.android",
            "com.reddit.frontpage",
            "com.pinterest",
            "com.vkontakte.android",
            "video.like", // Likee
            "com.xingin.xhs", // Xiaohongshu / RED
            "com.smile.gifmaker", // Kuaishou
            "tv.danmaku.bili", // Bilibili
            "com.sina.weibo",
            "tv.twitch.android.app",
            "com.tumblr",
            "com.ninegag.android.app",
        )

        private const val K_ENABLED = "enabled"
        private const val K_FREE = "free_minutes"
        private const val K_STEP = "step_minutes"
        private const val K_PAUSE = "pause_seconds"
        private const val K_GOAL = "daily_goal_minutes"
        private const val K_TARGETS = "target_packages"
        private const val K_SETUP_DONE = "setup_done"
        private const val K_TRIED_OVERLAY = "tried_overlay"
        private const val K_TRIED_USAGE = "tried_usage"
        private const val K_STRICT = "strict_mode"
        private const val K_REPLACEMENT = "replacement_habit"
        private const val K_DAY = "day"
        private const val K_USED = "used_today_ms"
        private const val K_SOLVED = "solved_level"
        private const val K_LAST_SEEN = "last_target_seen_at"
        private const val K_PAUSE_PASSED = "pause_passed_at"
        private const val K_HISTORY = "history"
        private const val K_FIRST_DAY = "first_day"
        private const val K_SPOT = "hiding_spot"
        private const val K_SPOT_AT = "hiding_spot_at"
        private const val K_CHECKLIST = "checklist"

        @Volatile private var instance: Prefs? = null

        fun get(context: Context): Prefs = instance ?: synchronized(this) {
            instance ?: Prefs(
                context.applicationContext.getSharedPreferences("blockerator", Context.MODE_PRIVATE)
            ).also { instance = it }
        }
    }
}
