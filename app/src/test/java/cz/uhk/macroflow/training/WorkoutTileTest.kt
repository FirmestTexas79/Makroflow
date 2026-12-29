package cz.uhk.macroflow.training

import org.junit.Assert.assertEquals
import org.junit.Test

class WorkoutTileTest {
    private fun of(plan: String? = "Nohy", start: Int? = 14 * 60, now: Int = 20 * 60, sets: Int = 0, running: Int? = null, done: Boolean = false) =
        WorkoutTile.of(plan, start, now, sets, running, done)

    @Test fun `po planovanem case bez zapisu neni hotovo`() {
        assertEquals("TRÉNINK", of().label)
        assertEquals("od 14:00 · zatím nezapsáno", of().sub)
    }

    @Test fun `stavy podle toho, co se opravdu cvicilo`() {
        assertEquals("DNES ZAPSÁNO", of(sets = 1).label)
        assertEquals("5 sérií", of(sets = 5, done = true).title)
        assertEquals("HOTOVO", of(done = true).label)
        assertEquals("PRÁVĚ CVIČÍŠ", of(running = 12).label)
        assertEquals("v 14:00 · za 2 h 0 min", of(now = 12 * 60).sub)
        assertEquals("Klepni a začni", of(start = null).sub)
        assertEquals("VOLNO", of(plan = null, start = null).label)
    }
}
