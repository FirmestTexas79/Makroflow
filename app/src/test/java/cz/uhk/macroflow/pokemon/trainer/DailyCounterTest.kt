package cz.uhk.macroflow.pokemon.trainer

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

/** Denní stropy mincí v aréně (docs/adr/0200). */
class DailyCounterTest {

    private val today = LocalDate.of(2026, 12, 17)

    @Test
    fun countsOnlyToday() {
        assertEquals(0, DailyCounter.count(null, today))
        assertEquals(0, DailyCounter.count("2026-12-16|4", today))
        assertEquals(3, DailyCounter.count("2026-12-17|3", today))
        assertEquals(0, DailyCounter.count("nesmysl", today))
        assertEquals(0, DailyCounter.count("2026-12-17|x", today))
    }

    @Test
    fun nextStartsOverOnNewDay() {
        assertEquals("2026-12-17|1", DailyCounter.next(null, today))
        assertEquals("2026-12-17|1", DailyCounter.next("2026-12-16|5", today))
        assertEquals("2026-12-17|4", DailyCounter.next("2026-12-17|3", today))
    }

    @Test
    fun capsMatchAudit() {
        // pět placených hodnocených výher a tři duchové denně
        var s: String? = null
        repeat(Ranked.PAID_WINS_PER_DAY) { s = DailyCounter.next(s, today) }
        assertEquals(Ranked.PAID_WINS_PER_DAY, DailyCounter.count(s, today))
        assertEquals(5, Ranked.PAID_WINS_PER_DAY)
        assertEquals(3, Arena.GHOST_PAID_MAX)
    }
}
