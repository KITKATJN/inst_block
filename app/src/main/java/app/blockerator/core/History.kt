package app.blockerator.core

import java.time.LocalDate

/** Compact "2026-12-08=12,2026-12-07=30" encoding of minutes-per-day. */
object History {
    const val KEEP_DAYS = 90

    fun decode(raw: String?): Map<LocalDate, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        return raw.split(',').mapNotNull { entry ->
            val parts = entry.split('=')
            if (parts.size != 2) return@mapNotNull null
            val day = runCatching { LocalDate.parse(parts[0]) }.getOrNull() ?: return@mapNotNull null
            val minutes = parts[1].toIntOrNull() ?: return@mapNotNull null
            day to minutes
        }.toMap()
    }

    fun encode(history: Map<LocalDate, Int>): String =
        history.entries
            .sortedByDescending { it.key }
            .take(KEEP_DAYS)
            .joinToString(",") { "${it.key}=${it.value}" }
}
