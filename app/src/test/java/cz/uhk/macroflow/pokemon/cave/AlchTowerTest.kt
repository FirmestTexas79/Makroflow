package cz.uhk.macroflow.pokemon.cave

import cz.uhk.macroflow.pokemon.BiomeRegistry
import cz.uhk.macroflow.pokemon.BiomeType
import cz.uhk.macroflow.pokemon.zone.ZoneOne
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Přízemí Charmirřiny věže – meziprostor Alchymie (docs/adr/0129). */
class AlchTowerTest {
    private val vez = AlchTower.MAP

    @Test fun dvereVedouZBazinyDoVezeAZpet() {
        assertEquals(vez.nodes.map { it.id }.toSet(), vez.reachableFrom(vez.exitNode))
        assertEquals("SWAMP", vez.parentBiome)
        assertEquals(Swamp.DOOR_NODE, vez.mountainNode)
        assertTrue(Swamp.DOOR_NODE in Swamp.ACTION_NODES)
        assertTrue(vez.node(AlchTower.ENTRY_NODE)!!.y > 330)                   // dveře dole
        assertEquals(BiomeType.ALCH_TOWER, BiomeRegistry.definition(BiomeType.ALCH_TOWER)!!.type)
        assertEquals(2, ZoneOne.zoneOf("ALCH_TOWER"))
    }

    @Test fun charmirraUzNestojiVenku() {
        assertTrue(Swamp.MAP.nodes.none { it.id == "charmirra" })
        assertTrue(AlchTower.CHARMIRRA_NODE in AlchTower.ACTION_NODES)
        assertTrue(AlchTower.CAULDRON_NODE in AlchTower.ACTION_NODES)
    }

    @Test fun mistaMajiOblastKlepnutiATexty() {
        AlchTower.ACTION_NODES.forEach { assertTrue(it, vez.node(it) != null); assertTrue(it, vez.tapAreas.containsKey(it)) }
        assertEquals(3, AlchTower.PEDESTALS.size)
        AlchTower.PEDESTALS.forEach { (x, y) -> assertTrue(x in 0 until vez.artW && y in 0 until vez.artH) }
    }

    /** Přepínač uzlů v mapě je společný pro celou hru – názvy se nesmí opakovat. */
    @Test fun uzlyVezeNekolidujiSJinymiMapami() {
        val ostatni = BiomeType.values().filter { it != BiomeType.ALCH_TOWER }.mapNotNull { BiomeRegistry.definition(it) }
            .flatMap { d -> d.graph.map { n -> n.id } }.toSet()
        val kolize = vez.nodes.map { it.id }.filter { it in ostatni }
        assertTrue("kolize: $kolize", kolize.isEmpty())
    }
}
