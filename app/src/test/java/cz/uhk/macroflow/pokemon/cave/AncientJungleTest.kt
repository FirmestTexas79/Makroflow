package cz.uhk.macroflow.pokemon.cave

import cz.uhk.macroflow.pokemon.zone.ZoneOne
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Prales Prastarého – hrobka před 2000 lety (docs/adr/0153). */
class AncientJungleTest {
    @Test fun portalLinksTombAndJungle() {
        val m = AncientJungle.MAP
        assertEquals("SAND_TOMB", m.parentBiome)
        assertEquals(SandTomb.PORTAL_NODE, m.mountainNode)
        assertTrue(SandTomb.MAP.node(SandTomb.PORTAL_NODE) != null)
        assertTrue(SandTomb.PORTAL_NODE in SandTomb.MAP.reachableFrom(SandTomb.MAP.exitNode))
        assertTrue(SandTomb.PORTAL_NODE in SandTomb.ACTION_NODES)
        assertEquals(m.nodes.map { it.id }.toSet(), m.reachableFrom(m.exitNode))
        assertTrue(m.encounterNodes.isEmpty())
        assertEquals(2, ZoneOne.zoneOf("ANCIENT_JUNGLE"))
        assertEquals(60, AncientJungle.UNLOCK_LEVEL)
        assertTrue(SandTomb.PORTAL_LOCKED_TEXT.contains("lv 60"))
    }

    @Test fun everyActionHasTextOrHandler() {
        for (n in AncientJungle.ACTION_NODES) assertTrue(n, AncientJungle.MAP.node(n) != null)
        for (n in AncientJungle.TEXTS.keys) assertTrue(n, AncientJungle.MAP.tapAreas.containsKey(n))
        assertTrue(AncientJungle.CREATURE_LINES.size >= 3)
        assertEquals(AncientJungle.CREATURE_FRAMES, AncientJungle.CREATURE_FRAME_MS.size)
        assertTrue(AncientJungle.CREATURE_FRAME_MS.all { it in 100..1000 })
    }
}
