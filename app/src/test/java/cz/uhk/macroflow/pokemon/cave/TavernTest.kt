package cz.uhk.macroflow.pokemon.cave

import cz.uhk.macroflow.pokemon.BiomeRegistry
import cz.uhk.macroflow.pokemon.BiomeType
import cz.uhk.macroflow.pokemon.cooking.Cooking
import cz.uhk.macroflow.pokemon.zone.ZoneOne
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Hostinec U Plného kotle v Ozvěně – Vaření (docs/adr/0145). */
class TavernTest {
    private val ho = Tavern.MAP

    @Test fun dvereVedouZOzvenyDoHostinceAZpet() {
        assertEquals(ho.nodes.map { it.id }.toSet(), ho.reachableFrom(ho.exitNode))
        assertEquals("OZVENA", ho.parentBiome)
        assertEquals(OzvenaCity.TAVERN_NODE, ho.mountainNode)
        assertTrue(OzvenaCity.TAVERN_NODE in OzvenaCity.ACTION_NODES)
        assertTrue(OzvenaCity.MAP.tapAreas.containsKey(OzvenaCity.TAVERN_NODE))
        assertTrue(ho.node(Tavern.ENTRY_NODE)!!.y > 330)
        assertEquals(BiomeType.TAVERN, BiomeRegistry.definition(BiomeType.TAVERN)!!.type)
        assertEquals(2, ZoneOne.zoneOf("TAVERN"))
    }

    @Test fun osmStaniciSKlepnutim() {
        assertEquals(Cooking.MAX_STATIONS, Tavern.STATIONS.size)
        Tavern.ACTION_NODES.forEach { assertTrue(it, ho.node(it) != null); assertTrue(it, ho.tapAreas.containsKey(it)) }
        Tavern.STATIONS.indices.forEach { assertEquals(it, Tavern.stationOf(Tavern.stationNode(it))) }
        assertNull(Tavern.stationOf(Tavern.INNKEEPER_NODE))
        assertNull(Tavern.stationOf("ho_st9"))
    }

    @Test fun uzlyHostinceNekolidujiSJinymiMapami() {
        val ostatni = BiomeType.values().filter { it != BiomeType.TAVERN }.mapNotNull { BiomeRegistry.definition(it) }
            .flatMap { d -> d.graph.map { n -> n.id } }.toSet()
        val kolize = ho.nodes.map { it.id }.filter { it in ostatni }
        assertTrue("kolize: $kolize", kolize.isEmpty())
    }
}
