package cz.uhk.macroflow.pokemon.cave

import cz.uhk.macroflow.pokemon.BiomeRegistry
import cz.uhk.macroflow.pokemon.BiomeType
import cz.uhk.macroflow.pokemon.SpawnManager
import cz.uhk.macroflow.pokemon.skills.GatherLayout
import cz.uhk.macroflow.pokemon.skills.GatherSpot
import cz.uhk.macroflow.pokemon.skills.Gathering
import cz.uhk.macroflow.pokemon.skills.Gear
import cz.uhk.macroflow.pokemon.skills.Skill
import cz.uhk.macroflow.pokemon.zone.ZoneOne
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Rudná štola – Těžba v regionu 2 (docs/adr/0146). */
class OreShaftTest {
    private val m = OreShaft.MAP

    @Test fun shaftReachableFromCanyonCave() {
        assertEquals(m.nodes.map { it.id }.toSet(), m.reachableFrom(m.exitNode))
        assertEquals("ECHO_CANYON", m.parentBiome)
        assertEquals(EchoCanyon.SHAFT_NODE, m.mountainNode)
        assertTrue(EchoCanyon.SHAFT_NODE in EchoCanyon.ACTION_NODES)
        assertTrue(EchoCanyon.SHAFT_NODE !in EchoCanyon.MAP.encounterNodes)
        assertEquals(2, ZoneOne.zoneOf("ORE_SHAFT"))
        assertEquals(m, BiomeRegistry.definition(BiomeType.ORE_SHAFT)!!.cave)
        assertEquals(BiomeType.ORE_SHAFT, SpawnManager.spawnBiome(BiomeType.ORE_SHAFT))       // vlastní divocí Makromoni
    }

    @Test fun threeVeinsAfterGoldWithNodesAndPlaces() {
        val veins = GatherSpot.entries.filter { it.biome == "ORE_SHAFT" }
        assertEquals(listOf(GatherSpot.COBALT, GatherSpot.OBSIDIAN, GatherSpot.STAR), veins)
        assertTrue(veins.all { it.skill == Skill.MINING && it.required > GatherSpot.GOLD.required })
        for (s in veins) {
            val n = m.node(s.node)!!
            val p = GatherLayout.PLACES.getValue(s)
            assertEquals(OreShaft.VEINS.getValue(s.node), p.baseX to p.baseY)
            assertTrue("${s.node} pod žílou", n.y > p.baseY && n.y - p.baseY <= 10)
            assertTrue(m.tapAreas.containsKey(s.node) && s.node in OreShaft.ACTION_NODES)
        }
        // zlatým krumpáčem (síla 150) na Lv 50 kobalt jde, hvězdná ruda ne; obsidiánovým (280) na Lv 1 ano
        assertTrue(Gathering.efficiency(Gear.GOLD_PICKAXE.power, 50, 0.0) >= GatherSpot.COBALT.required)
        assertTrue(Gathering.efficiency(Gear.GOLD_PICKAXE.power, 50, 0.0) < GatherSpot.STAR.required)
        assertTrue(Gathering.efficiency(Gear.OBSIDIAN_PICKAXE.power, 1, 0.0) >= GatherSpot.STAR.required)
    }
}
