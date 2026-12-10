package app.blockerator.guard

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context

/** Finds the app in the foreground from "Usage access" events. */
class ForegroundDetector(context: Context) {

    private val usm = context.getSystemService(UsageStatsManager::class.java)
    private var queriedUntil = 0L
    private var latestResume = 0L

    /** Package of the activity resumed most recently. */
    var current: String? = null
        private set

    fun poll(now: Long = System.currentTimeMillis()): String? {
        val manager = usm ?: return current
        // First call: look back far enough to know what's open right now.
        val begin = if (queriedUntil == 0L) now - LOOKBACK_MS else queriedUntil - OVERLAP_MS
        val events = runCatching { manager.queryEvents(begin, now) }.getOrNull() ?: return current
        val event = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.eventType == ACTIVITY_RESUMED && event.timeStamp >= latestResume) {
                latestResume = event.timeStamp
                current = event.packageName
            }
        }
        queriedUntil = now
        return current
    }

    private companion object {
        /** UsageEvents.Event.ACTIVITY_RESUMED (same value as the old MOVE_TO_FOREGROUND). */
        const val ACTIVITY_RESUMED = 1
        const val LOOKBACK_MS = 3 * 60 * 60 * 1000L
        const val OVERLAP_MS = 2_000L
    }
}
