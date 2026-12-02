package cz.uhk.macroflow.training.plan

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Plánovač silového týdne (docs/adr/0143). */
class PowerWeekTest {

    @Test fun weekStartsMondayAndHasSevenDays() {
        val wed = LocalDate.of(2026, 12, 2)
        val d = PowerWeek.dates(wed)
        assertEquals(LocalDate.of(2026, 11, 30), d.first())
        assertEquals(LocalDate.of(2026, 12, 6), d.last())
        assertEquals("30. 11. – 6. 12.", PowerWeek.range(wed))
        assertEquals(d, PowerWeek.dates(LocalDate.of(2026, 12, 6)))   // neděle patří do stejného týdne
    }

    @Test fun unknownTypeIsRest() {
        assertEquals("rest", PowerWeek.type(null).key)
        assertEquals("rest", PowerWeek.type("run").key)
        assertEquals("push", PowerWeek.type("PUSH").key)
    }

    @Test fun summaryUsesCzechPlurals() {
        assertEquals("Zatím nic naplánováno", PowerWeek.summary(List(7) { "rest" }))
        assertEquals("1 trénink · 6 dní volna", PowerWeek.summary(listOf("push") + List(6) { "rest" }))
        assertEquals("3 tréninky · 4 dny volna", PowerWeek.summary(listOf("push", "rest", "pull", "rest", "legs", "rest", null)))
        assertEquals("7 tréninků · bez volna", PowerWeek.summary(List(7) { "full" }))
    }

    @Test fun countsAndMuscles() {
        val c = PowerWeek.counts(listOf("push", "push", "legs", "rest", null, "full", "rest"))
        assertEquals(listOf("push" to 2, "legs" to 1, "full" to 1), c.map { it.first.key to it.second })
        assertTrue(PowerWeek.muscles("push").contains("triceps"))
        assertTrue(PowerWeek.muscles("rest").startsWith("Regenerace"))
        assertEquals(PowerWeek.DAY_KEYS.size, PowerWeek.DAY_LONG.size)
    }
}
