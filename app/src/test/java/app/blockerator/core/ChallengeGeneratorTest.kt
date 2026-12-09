package app.blockerator.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ChallengeGeneratorTest {
    private val gen = ChallengeGenerator(Random(42))

    @Test
    fun `answers match the displayed expression and are positive`() {
        for (level in 1..10) repeat(500) {
            val p = gen.generate(level)
            assertEquals(p.text, evalSafe(p.text), p.answer)
            assertTrue("${p.text} = ${p.answer}", p.answer > 0)
        }
    }

    @Test
    fun `level one is a simple single digit sum`() {
        repeat(200) {
            val p = gen.generate(1)
            assertTrue(p.text.matches(Regex("""\d \+ \d""")))
            assertTrue(p.answer in 2..18)
        }
    }

    @Test
    fun `difficulty grows with level`() {
        fun avg(level: Int) = (1..300).map { gen.generate(level).answer }.average()
        assertTrue(avg(1) < avg(4))
        assertTrue(avg(4) < avg(6))
        assertTrue(avg(6) < avg(7))
    }

    private fun evalSafe(text: String): Int = Evaluator(text).parse()

    private class Evaluator(text: String) {
        private val tokens = Regex("""\d+|[+−×()]""").findAll(text).map { it.value }.toList()
        private var pos = 0
        fun parse(): Int = expr()
        private fun expr(): Int {
            var v = term()
            while (pos < tokens.size && (tokens[pos] == "+" || tokens[pos] == "−")) {
                val op = tokens[pos++]; val r = term(); v = if (op == "+") v + r else v - r
            }
            return v
        }
        private fun term(): Int {
            var v = atom()
            while (pos < tokens.size && tokens[pos] == "×") { pos++; v *= atom() }
            return v
        }
        private fun atom(): Int {
            val t = tokens[pos++]
            if (t == "(") { val v = expr(); pos++; return v }
            return t.toInt()
        }
    }
}
