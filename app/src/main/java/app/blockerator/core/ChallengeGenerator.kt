package app.blockerator.core

import kotlin.random.Random

data class Problem(val text: String, val answer: Int)

/** Math problems that get harder with every level. Answers are always positive integers. */
class ChallengeGenerator(private val random: Random = Random.Default) {

    fun generate(level: Int): Problem = when (level.coerceAtLeast(1)) {
        1 -> {
            val a = r(1, 9); val b = r(1, 9)
            Problem("$a + $b", a + b)
        }
        2 -> {
            val a = r(12, 49); val b = r(3, 9)
            if (random.nextBoolean()) Problem("$a + $b", a + b) else Problem("$a − $b", a - b)
        }
        3 -> {
            val a = r(23, 99); val b = r(11, a - 1)
            if (random.nextBoolean()) Problem("$a + $b", a + b) else Problem("$a − $b", a - b)
        }
        4 -> {
            val a = r(3, 9); val b = r(12, 29)
            Problem("$a × $b", a * b)
        }
        5 -> {
            val a = r(3, 9); val b = r(13, 39); val c = r(11, 99)
            Problem("$a × $b + $c", a * b + c)
        }
        6 -> {
            val a = r(12, 25); val b = r(12, 25); val c = r(11, 99)
            Problem("$a × $b − $c", a * b - c)
        }
        else -> {
            val a = r(101, 499); val b = r(101, 499); val c = r(3, 9); val d = r(101, 599)
            Problem("($a + $b) × $c − $d", (a + b) * c - d)
        }
    }

    private fun r(lo: Int, hi: Int) = random.nextInt(lo, hi + 1)
}
