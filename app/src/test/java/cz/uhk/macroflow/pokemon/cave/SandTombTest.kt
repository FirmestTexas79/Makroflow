package cz.uhk.macroflow.pokemon.cave

import cz.uhk.macroflow.pokemon.skills.DigSites
import cz.uhk.macroflow.pokemon.skills.GatherLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Písečná hrobka (docs/adr/0123). */
class SandTombTest {
    private val m = SandTomb.MAP

    @Test fun wholeTombReachableAndEntryFromCanyon() {
        assertEquals(m.nodes.map { it.id }.toSet(), m.reachableFrom(m.exitNode))
        assertEquals("ECHO_CANYON", m.parentBiome)
        assertEquals(EchoCanyon.TOMB_NODE, m.mountainNode)
        assertTrue(EchoCanyon.TOMB_NODE in EchoCanyon.ACTION_NODES)
        assertTrue(EchoCanyon.MAP.node(EchoCanyon.TOMB_NODE)!!.y > 360)            // štěrbina dole v kaňonu
    }

    @Test fun everyDigSiteHasNodeTapAreaAndPlace() {
        // naleziště jsou v hrobce (dig_1–8) a od ADR 0153 i v Pralese Prastarého (dig_9–11)
        assertEquals(DigSites.ALL.map { it.node }.toSet(), SandTomb.DIG_NODES + AncientJungle.DIG_NODES)
        for (s in DigSites.ALL) {
            val inTomb = s.node in SandTomb.DIG_NODES
            val map = if (inTomb) m else AncientJungle.MAP
            val n = map.node(s.node)!!
            val p = GatherLayout.PLACES.getValue(s)
            assertEquals(n.x, p.baseX); assertEquals(n.y - SandTomb.PIT_DY, p.baseY)
            assertTrue(map.tapAreas.containsKey(s.node))
            assertTrue(s.node in (if (inTomb) SandTomb.ACTION_NODES else AncientJungle.ACTION_NODES))
        }
        assertTrue(SandTomb.sariaLine(1) != SandTomb.sariaLine(2))
    }
}
