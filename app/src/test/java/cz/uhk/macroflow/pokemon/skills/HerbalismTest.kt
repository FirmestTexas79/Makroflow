package cz.uhk.macroflow.pokemon.skills

import cz.uhk.macroflow.pokemon.alchemy.Alchemy
import cz.uhk.macroflow.pokemon.skills.ui.HerbPatchView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Bylinkářství v Bludné bažině (docs/adr/0144). */
class HerbalismTest {
    private val sickles = listOf(Gear.OLD_SICKLE, Gear.COPPER_SICKLE, Gear.SILVER_SICKLE, Gear.GOLD_SICKLE)
    private val spots = listOf(GatherSpot.PEAT_BOG, GatherSpot.MARIGOLD_BANK, GatherSpot.GLOWCAP_RING, GatherSpot.WISP_GLADE)
    private val herbs = listOf(Resource.HERB_PEATMOSS, Resource.HERB_MARIGOLD, Resource.HERB_GLOWCAP, Resource.HERB_WISPBLOOM)
    private val swamp = cz.uhk.macroflow.pokemon.cave.Swamp

    @Test fun fourSpotsInTheSwamp() {
        assertEquals(spots, GatherSpot.entries.filter { it.skill == Skill.HERBALISM })
        for ((i, s) in spots.withIndex()) {
            assertEquals("SWAMP", s.biome)
            assertEquals(herbs[i], s.resource)
            assertEquals(100, s.catchTable.sumOf { it.second })
            assertTrue(s.catchTable.all { it.first.isHerb })
            // hlavní bylina místa je ta nejčastější
            assertEquals(s.resource, s.catchTable.maxByOrNull { it.second }!!.first)
            assertEquals(GearSlot.SICKLE, s.toolSlot)
            assertTrue(GatherLayout.PLACES.containsKey(s))
            assertNotNull(swamp.MAP.nodes.find { it.id == s.node })
            assertTrue(swamp.MAP.edges.any { s.node == it.first || s.node == it.second })
            assertTrue(s.node in swamp.ACTION_NODES)
            assertTrue(swamp.MAP.tapAreas.containsKey(s.node))
            assertTrue(s.node !in swamp.MAP.encounterNodes)
        }
        // hlouběji v bažině vyšší efektivita, delší kus a víc XP
        assertEquals(spots.map { it.required }.sorted(), spots.map { it.required })
        assertTrue(spots.zipWithNext().all { (a, b) -> b.baseSeconds > a.baseSeconds && b.xp > a.xp })
        // kódy jsou trvalé a jedinečné
        assertEquals(listOf(25, 26, 27, 28), spots.map { it.code })
        assertEquals(GatherSpot.entries.size, GatherSpot.entries.map { it.code }.toSet().size)
        for (h in herbs) assertEquals(144, SkillArt.resourceIcon(h).size)
    }

    @Test fun sicklesClimbAndReachTheDeeperPatches() {
        for (i in 1 until sickles.size) assertTrue(sickles[i].power > sickles[i - 1].power)
        assertEquals(sickles + Gear.DEEP_SICKLE + Gear.MAKRO_SICKLE, Gear.fitting(GearSlot.SICKLE))
        assertEquals(GearTab.TOOLS2, GearSlot.SICKLE.tab)
        fun reachable(g: Gear, level: Int) = spots.filter { Gathering.efficiency(g.power, level, 0.0) >= it.required }
        assertEquals(listOf(GatherSpot.PEAT_BOG), reachable(Gear.OLD_SICKLE, 1))
        assertTrue(GatherSpot.MARIGOLD_BANK in reachable(Gear.COPPER_SICKLE, 6))
        assertTrue(GatherSpot.GLOWCAP_RING in reachable(Gear.SILVER_SICKLE, 6))
        assertTrue(GatherSpot.WISP_GLADE in reachable(Gear.GOLD_SICKLE, 1))
        // každý srp chce bylinu, kterou jde useknout srpem o stupeň horším
        assertTrue(GearCrafting.recipe(Gear.COPPER_SICKLE)!!.containsKey(Resource.HERB_PEATMOSS.itemId))
        assertTrue(GearCrafting.recipe(Gear.SILVER_SICKLE)!!.containsKey(Resource.HERB_MARIGOLD.itemId))
        assertTrue(GearCrafting.recipe(Gear.GOLD_SICKLE)!!.containsKey(Resource.HERB_GLOWCAP.itemId))
        for (g in sickles) assertEquals(256, GearArt.gearIcon(g).size)
        assertEquals(256, GearArt.ghost(GearSlot.SICKLE).size)
        assertEquals(256, SkillArt.skillIcon(Skill.HERBALISM).size)
        assertEquals(listOf(61, 62, 63, 64, 65, 66, 67, 68), (sickles + GearSet.HERBALIST.pieces).map { it.code })
        assertEquals(Gear.entries.size, Gear.entries.map { it.code }.toSet().size)
    }

    @Test fun herbalistSetTreeAndAlchemy() {
        val set = GearSet.HERBALIST
        assertEquals(GearCrafting.HERB_SET, set.pieces)
        for (g in set.pieces) {
            assertTrue(GearCrafting.recipe(g)!!.keys.any { Resource.from(it)?.isHerb == true })
            assertEquals(256, GearArt.gearIcon(g).size)
            assertTrue(GearCrafting.xp(g) > 0)
        }
        assertTrue(set.bonusText.contains("bylinkářství"))
        assertNotNull(SkillTree.node("herbal_master"))
        assertNotNull(SkillTree.node("herbal_ii_master"))
        assertTrue(SkillTree.of(Skill.HERBALISM).size >= 10)
        // byliny jdou do kotle u Charmirry
        val inAlchemy = Alchemy.Passive.entries.flatMap { it.materials.keys }.filter { it.isHerb }.toSet()
        assertEquals(setOf(Resource.HERB_PEATMOSS, Resource.HERB_MARIGOLD, Resource.HERB_WISPBLOOM, Resource.HERB_GLOWCAP), inAlchemy)
        assertTrue(Awards.ALL.any { it.id == "herbalism_20" })
    }

    @Test fun patchGrowsWithProgress() {
        assertEquals(2, HerbPatchView.stage(-1f))      // bez sběru zralý trs
        assertEquals(0, HerbPatchView.stage(0.1f))     // čerstvě posečeno
        assertEquals(1, HerbPatchView.stage(0.5f))
        assertEquals(2, HerbPatchView.stage(0.9f))
        for (r in herbs) for (st in 0..2) assertEquals(HerbArt.PATCH_W * HerbArt.PATCH_H, HerbArt.patch(r, st).size)
    }
}
