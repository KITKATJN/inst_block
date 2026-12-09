package app.blockerator.core

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class RulesTest {
    private val min = Rules.MINUTE_MS

    @Test
    fun `no challenge during free minutes`() {
        assertEquals(0, Rules.requiredLevel(0, 5, 5))
        assertEquals(0, Rules.requiredLevel(5 * min - 1, 5, 5))
    }

    @Test
    fun `level rises every step after the free minutes`() {
        assertEquals(1, Rules.requiredLevel(5 * min, 5, 5))
        assertEquals(1, Rules.requiredLevel(10 * min - 1, 5, 5))
        assertEquals(2, Rules.requiredLevel(10 * min, 5, 5))
        assertEquals(3, Rules.requiredLevel(15 * min, 5, 5))
        assertEquals(4, Rules.requiredLevel(22 * min, 10, 4))
    }

    @Test
    fun `next challenge time matches required level`() {
        for (solved in 0..6) {
            val at = Rules.nextChallengeAtMs(solved, 5, 5)
            assertEquals(solved, Rules.requiredLevel(at - 1, 5, 5))
            assertEquals(solved + 1, Rules.requiredLevel(at, 5, 5))
        }
    }

    @Test
    fun `streak counts back until a bad day or the install day`() {
        val today = LocalDate.of(2026, 12, 9)
        val history = mapOf(
            today.minusDays(1) to 10,
            today.minusDays(2) to 0,
            today.minusDays(3) to 45, // over goal
            today.minusDays(4) to 5,
        )
        assertEquals(3, Rules.streak(history, 20, today, 12, today.minusDays(30)))
        assertEquals(0, Rules.streak(history, 20, today, 25, today.minusDays(30)))
        assertEquals(2, Rules.streak(history, 20, today, 0, today.minusDays(1)))
        assertEquals(1, Rules.streak(emptyMap(), 20, today, 0, today))
    }

    @Test
    fun `history round trips`() {
        val h = mapOf(LocalDate.of(2026, 12, 8) to 12, LocalDate.of(2026, 12, 7) to 30)
        assertEquals(h, History.decode(History.encode(h)))
        assertEquals(emptyMap<LocalDate, Int>(), History.decode("garbage,2026-13-01=4"))
    }
}
