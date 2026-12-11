package cz.uhk.macroflow.pokemon.skills

import cz.uhk.macroflow.pokemon.alchemy.Alchemy
import cz.uhk.macroflow.pokemon.cave.CaveMap
import cz.uhk.macroflow.pokemon.cooking.Dish
import cz.uhk.macroflow.pokemon.cooking.Spice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Kořenářství v Hlubině (docs/adr/0147). */
class RootcraftTest {
    private val spades = listOf(Gear.OLD_SPADE, Gear.COPPER_SPADE, Gear.SILVER_SPADE, Gear.GOLD_SPADE)
    private val spots = listOf(GatherSpot.HAIR_ROOTS, GatherSpot.TUBER_BED, GatherSpot.SLEEPER_ROOT, GatherSpot.HEART_SHOOT)
    private val roots = listOf(Resource.ROOT_HAIR, Resource.ROOT_GLOWTUBER, Resource.ROOT_SLEEPER, Resource.ROOT_HEARTSHOOT)
    private val maps: List<Pair<CaveMap, Set<String>>> = listOf(
        cz.uhk.macroflow.pokemon.cave.RootCamp.MAP to cz.uhk.macroflow.pokemon.cave.RootCamp.ACTION_NODES,
        cz.uhk.macroflow.pokemon.cave.RootWatch.MAP to cz.uhk.macroflow.pokemon.cave.RootWatch.ACTION_NODES,
        cz.uhk.macroflow.pokemon.cave.RootBridge.MAP to cz.uhk.macroflow.pokemon.cave.RootBridge.ACTION_NODES,
        cz.uhk.macroflow.pokemon.cave.RootTrunk.MAP to cz.uhk.macroflow.pokemon.cave.RootTrunk.ACTION_NODES)

    @Test fun fourSpotsDeeperAndDeeper() {
        assertEquals(spots, GatherSpot.entries.filter { it.skill == Skill.ROOTCRAFT })
        assertEquals(listOf("ROOT_CAMP", "ROOT_WATCH", "ROOT_BRIDGE", "ROOT_TRUNK"), spots.map { it.biome })
        for ((i, s) in spots.withIndex()) {
            assertEquals(roots[i], s.resource)
            assertEquals(100, s.catchTable.sumOf { it.second })
            assertTrue(s.catchTable.all { it.first in roots })
            assertEquals(s.resource, s.catchTable.maxByOrNull { it.second }!!.first)
            assertEquals(GearSlot.SPADE, s.toolSlot)
            assertTrue(GatherLayout.PLACES.containsKey(s))
            val (map, actions) = maps[i]
            assertNotNull(map.nodes.find { it.id == s.node })
            assertTrue(map.edges.any { s.node == it.first || s.node == it.second })
            assertTrue(s.node in actions)
            assertTrue(map.tapAreas.containsKey(s.node))
            assertTrue(s.node !in map.encounterNodes)
            assertTrue(s.node in GatherSpot.ROOT_NODES)
            assertEquals(map.artW to map.artH, GatherLayout.imageSize(s.biome))
        }
        // Srdeční výhonek jen u kmene a vzácně na mostě
        assertEquals(setOf(GatherSpot.SLEEPER_ROOT, GatherSpot.HEART_SHOOT), spots.filter { s -> s.catchTable.any { it.first == Resource.ROOT_HEARTSHOOT } }.toSet())
        assertTrue(spots.zipWithNext().all { (a, b) -> b.required > a.required && b.baseSeconds > a.baseSeconds && b.xp > a.xp })
        assertEquals(listOf(38, 39, 40, 41), spots.map { it.code })
        assertEquals(GatherSpot.entries.size, GatherSpot.entries.map { it.code }.toSet().size)
        for (r in roots) assertEquals(144, SkillArt.resourceIcon(r).size)
    }

    @Test fun spadesClimbAndOpenTheDeeperPatches() {
        for (i in 1 until spades.size) assertTrue(spades[i].power > spades[i - 1].power)
        assertEquals(spades + Gear.DEEP_SPADE + Gear.MAKRO_SPADE, Gear.fitting(GearSlot.SPADE))
        assertEquals(listOf(GearSlot.SPADE), GearSlot.of(GearTab.TOOLS3))
        fun reachable(g: Gear, level: Int) = spots.filter { Gathering.efficiency(g.power, level, 0.0) >= it.required }
        assertEquals(listOf(GatherSpot.HAIR_ROOTS), reachable(Gear.OLD_SPADE, 1))
        assertTrue(GatherSpot.TUBER_BED in reachable(Gear.COPPER_SPADE, 9))
        assertTrue(GatherSpot.SLEEPER_ROOT in reachable(Gear.SILVER_SPADE, 11))
        assertTrue(GatherSpot.HEART_SHOOT in reachable(Gear.GOLD_SPADE, 1))
        // každý rýč chce kořen, který jde vykopat rýčem o stupeň horším
        assertTrue(GearCrafting.recipe(Gear.COPPER_SPADE)!!.containsKey(Resource.ROOT_HAIR.itemId))
        assertTrue(GearCrafting.recipe(Gear.SILVER_SPADE)!!.containsKey(Resource.ROOT_GLOWTUBER.itemId))
        assertTrue(GearCrafting.recipe(Gear.GOLD_SPADE)!!.containsKey(Resource.ROOT_SLEEPER.itemId))
        for (g in spades) assertEquals(256, GearArt.gearIcon(g).size)
        assertEquals(256, GearArt.ghost(GearSlot.SPADE).size)
        assertEquals(256, SkillArt.skillIcon(Skill.ROOTCRAFT).size)
        assertEquals(listOf(84, 85, 86, 87, 88, 89, 90, 91), (spades + GearSet.ROOTCRAFTER.pieces).map { it.code })
        assertEquals(Gear.entries.size, Gear.entries.map { it.code }.toSet().size)
        assertTrue(ItemInfo.sources(Gear.OLD_SPADE.id).first().where.contains("Stanice 8"))
    }

    @Test fun setTreesAwardsAndUses() {
        val set = GearSet.ROOTCRAFTER
        assertEquals(GearCrafting.ROOT_SET, set.pieces)
        for (g in set.pieces) {
            assertTrue(GearCrafting.recipe(g)!!.keys.any { Resource.from(it) in roots })
            assertEquals(256, GearArt.gearIcon(g).size)
            assertTrue(GearCrafting.xp(g) > 0)
        }
        assertTrue(set.bonusText.contains("kořenářství"))
        assertNotNull(SkillTree.node("rootc_master"))
        assertNotNull(SkillTree.node("rootc_ii_master"))
        assertTrue(SkillTree.of(Skill.ROOTCRAFT).size >= 10)
        assertTrue(Awards.byCategory(AwardCategory.ROOTCRAFT).size == 4)
        // kořeny jdou do kotle u Charmirry (kruh II a III) a koření z nich do hostince
        val inAlchemy = Alchemy.Passive.entries.filter { p -> p.materials.keys.any { it in roots } }
        assertEquals(roots.toSet(), inAlchemy.flatMap { it.materials.keys }.filter { it in roots }.toSet())
        assertTrue(inAlchemy.all { it.ring >= 2 })
        assertEquals(listOf(Spice.HORSERADISH, Spice.GLOW_GINGER), Spice.forSkill(Skill.ROOTCRAFT))
        assertTrue(Dish.entries.any { it.spices == setOf(Spice.HORSERADISH) })
    }

    @Test fun patchesHaveThreeStages() {
        for (r in roots) for (st in 0..2) assertEquals(RootArt.PATCH_W * RootArt.PATCH_H, RootArt.patch(r, st)!!.size)
        assertEquals(HerbArt.PATCH_W to HerbArt.PATCH_H, RootArt.PATCH_W to RootArt.PATCH_H)       // kreslí je HerbPatchView
        assertEquals(null, RootArt.patch(Resource.HERB_MARIGOLD, 2))
    }
}
