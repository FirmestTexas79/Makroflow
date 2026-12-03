package cz.uhk.macroflow.pokemon.skills

import cz.uhk.macroflow.pokemon.BiomeRegistry
import cz.uhk.macroflow.pokemon.BiomeType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Těžba, Kácení a hmyz v regionu 2 (docs/adr/0146): tři nové druhy ke každému povolání. */
class Region2GatherTest {
    private val spots = GatherSpot.entries.filter { it.code in 29..37 }

    @Test fun threeNewKindsPerSkillAfterRegionOne() {
        for (skill in listOf(Skill.MINING, Skill.LOGGING, Skill.BUG_CATCHING)) {
            val new = spots.filter { it.skill == skill }
            assertEquals(listOf(110, 170, 250), new.map { it.required })
            val old = GatherSpot.entries.filter { it.skill == skill && it.code < 29 }
            assertTrue(new.first().required > old.maxOf { it.required })
        }
        assertEquals(spots.map { it.node }.toSet(), GatherSpot.REGION2_NODES)
    }

    @Test fun everySpotHasNodeTapPlaceAndArt() {
        for (s in spots) {
            val map = BiomeRegistry.definition(BiomeType.valueOf(s.biome))!!.cave!!
            val n = map.node(s.node)
            assertTrue("${s.node} v mapě ${s.biome}", n != null)
            assertTrue("${s.node} dosažitelný", s.node in map.reachableFrom(map.exitNode))
            assertTrue("${s.node} oblast klepnutí", map.tapAreas.containsKey(s.node))
            val p = GatherLayout.PLACES.getValue(s)
            assertEquals(map.artW to map.artH, GatherLayout.imageSize(s.biome))
            assertTrue("${s.node} kousek od místa", kotlin.math.hypot((n!!.x - p.baseX).toDouble(), (n.y - p.baseY).toDouble()) < 32)
            assertTrue(GearArt.resourceIcon(s.resource) != null)
            if (s.skill != Skill.BUG_CATCHING) assertTrue(GearArt.spot(s) != null)
        }
    }

    @Test fun newToolsReachTheHardestSpot() {
        for ((tool, spot) in listOf(Gear.OBSIDIAN_PICKAXE to GatherSpot.STAR, Gear.OBSIDIAN_AXE to GatherSpot.DRAGON_TREE, Gear.COBALT_NET to GatherSpot.SCARABS)) {
            assertEquals(spot.toolSlot, tool.slot)
            assertTrue(Gathering.efficiency(tool.power, 1, 0.0) >= spot.required)
            assertTrue(tool in GearCrafting.TOOLS)
        }
    }

    @Test fun region2SetsHaveIconsRecipesAndSetBonus() {
        for ((set, skill) in listOf(GearSet.MINER to Skill.MINING, GearSet.LUMBERJACK to Skill.LOGGING, GearSet.BUG_HUNTER to Skill.BUG_CATCHING)) {
            assertEquals(listOf(GearSlot.HELMET, GearSlot.CHEST, GearSlot.LEGS, GearSlot.BOOTS), set.pieces.map { it.slot })
            for (g in set.pieces) {
                assertEquals(256, GearArt.gearIcon(g).size)
                assertTrue(GearCrafting.recipe(g)!!.isNotEmpty() && GearCrafting.xp(g) > 0)
                assertTrue((g.xpBonus[skill] ?: 0.0) >= 0.25)
            }
            assertEquals(200, set.pieces.last().efficiencyBonus[skill])
            assertTrue(set.hasBonus)
        }
    }
}
