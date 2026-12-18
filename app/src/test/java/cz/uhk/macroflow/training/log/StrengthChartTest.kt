package cz.uhk.macroflow.training.log

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StrengthChartTest {

    private val today = 20_440  // 18. 12. 2025 – na konkrétním dni nezáleží
    private fun set(day: Int, kg: Double, reps: Int = 8) = LoggedSet(day = day, exerciseId = "bench", weightKg = kg, reps = reps)

    @Test fun jedenTreninkNestaci() {
        assertNull(StrengthChart.build(listOf(set(today - 3, 80.0)), today))
        assertNull(StrengthChart.build(emptyList(), today))
    }

    @Test fun treninkyMimoOknoSeNepocitaji() {
        val old = listOf(set(today - 200, 60.0), set(today - 150, 65.0), set(today - 100, 70.0))
        assertNull(StrengthChart.build(old + set(today - 2, 80.0), today))
    }

    @Test fun rostouciSila() {
        val sets = (0 until 12).map { w -> set(today - 77 + w * 7, 70.0 + w * 1.25) }
        val d = StrengthChart.build(sets, today)!!
        assertEquals(12, d.sessions.size)
        assertEquals(today - 77, d.fromDay)
        assertEquals(today, d.toDay)
        assertEquals(78, d.line.size)                       // každý den od prvního tréninku do dneška
        assertTrue(d.line.last().e1rm > d.line.first().e1rm)
        d.sessions.forEach { assertTrue(it.e1rm in d.yMin..d.yMax) }
        d.line.forEach { assertTrue(it.lower >= d.yMin - 1e-9 && it.upper <= d.yMax + 1e-9) }
        assertTrue(d.yTicks.first() == d.yMin && d.yTicks.last() == d.yMax && d.yTicks.size in 3..6)
        assertTrue(d.summary, d.summary.startsWith("Od ") && d.summary.contains("12 tréninků") && d.summary.contains("+"))
    }

    @Test fun plneOknoPiseDvanactTydnu() {
        val sets = (0 until 13).map { w -> set(today - 90 + w * 7, 80.0) }
        val d = StrengthChart.build(sets, today)!!
        assertEquals(today - StrengthChart.WEEKS * 7 + 1, d.fromDay)
        assertTrue(d.summary, d.summary.startsWith("Za 12 týdnů"))
        // starší tréninky zlepšují odhad, ale v grafu jsou jen body z okna
        assertTrue(d.sessions.all { it.day >= d.fromDay })
    }

    @Test fun rozcvickaSeNepocita() {
        val sets = listOf(set(today - 10, 80.0), set(today - 3, 82.5),
            LoggedSet(day = today - 6, exerciseId = "bench", weightKg = 40.0, reps = 10, kind = SetKind.WARMUP))
        assertEquals(2, StrengthChart.build(sets, today)!!.sessions.size)
    }

    @Test fun krokMrizky() {
        assertEquals(1.0, StrengthChart.niceStep(0.4), 0.0)
        assertEquals(2.5, StrengthChart.niceStep(1.7), 0.0)
        assertEquals(5.0, StrengthChart.niceStep(4.1), 0.0)
        assertEquals(25.0, StrengthChart.niceStep(21.0), 0.0)
        assertEquals("3. 10.", StrengthChart.date(java.time.LocalDate.of(2026, 10, 3).toEpochDay().toInt()))
    }
}
