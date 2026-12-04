package cz.uhk.macroflow.pokemon.transition

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocationTransitionsTest {
    private val sizes = listOf(120 to 267, 120 to 200, 96 to 214)

    /** Lokace s vlastní scénou (docs/adr/0042, 0130). Patra Věže Řádu Váhy sdílí jednu. */
    private val all = listOf(
        "TOWN", "MEADOW", "FOREST", "MOUNTAINS", "SKY_PASS", "HIDDEN_GROVE", "SMITHY",
        "OZVENA", "ASH_PLAIN", "QUIET_ORCHARD", "ECHO_CANYON", "MISTY_LAKE", "SAND_TOMB", "SWAMP", "ARENA_HALL", "ALCH_TOWER",
        "ROOT_CAMP", "ROOT_WATCH", "ROOT_SIGNAL", "ROOT_BRIDGE", "ROOT_SLOPECAMP", "ROOT_NAMELESS", "ROOT_TEMPLE",
        "ROOT_FOREST", "ROOT_THRESHOLD", "ROOT_TRUNK", "ROOT_HEART", "TOWER_LOBBY", "ANCIENT_JUNGLE"
    )

    @Test fun everyTargetHasItsOwnScene() {
        val kinds = all.map { LocationTransitions.forBiome(it, 120, 267)!!::class }
        assertEquals(all.size, kinds.toSet().size)
        assertEquals(null, LocationTransitions.forBiome("CAVE_OPEN", 120, 267))
        assertTrue(LocationTransitions.hasScene("TOWER_ICE"))
        assertTrue(!LocationTransitions.hasScene("MINES"))
    }

    /** Na začátku je vidět stará mapa, v coveredAt je obrazovka celá zakrytá, na konci zase celá volná. */
    @Test fun coversFullyThenOpens() {
        for ((w, h) in sizes) for (b in all) {
            val s = LocationTransitions.forBiome(b, w, h)!!
            assertTrue("$b ${w}x$h začátek", s.coverage(0) < 0.05f)
            assertTrue("$b ${w}x$h zakryto", s.coverage(s.coveredAt) == 1f)
            assertTrue("$b ${w}x$h drží zakryto", s.coverage(s.openAt) == 1f)
            assertTrue("$b ${w}x$h konec", s.coverage(s.end) == 0f)
            assertTrue(b, s.coveredAt < s.openAt && s.openAt < s.end)
        }
    }

    @Test fun coverageGrowsThenShrinks() {
        for (b in all) {
            val s = LocationTransitions.forBiome(b, 120, 267)!!
            val half = s.coverage(s.coveredAt / 2)
            assertTrue("$b v půlce zakrývání ($half)", half in 0.05f..0.97f)
            val opening = s.coverage((s.coveredAt + s.end) / 2 + 150)
            assertTrue("$b při otevírání ($opening)", opening in 0.02f..0.97f)
        }
    }
}
