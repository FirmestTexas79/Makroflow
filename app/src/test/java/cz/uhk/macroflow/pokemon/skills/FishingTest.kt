package cz.uhk.macroflow.pokemon.skills

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** Rybaření: kaňon, rybník v Ozvěně a molo Mlžného jezera (docs/adr/0120, 0122). */
class FishingTest {
    private val rods = listOf(Gear.OLD_ROD, Gear.COPPER_ROD, Gear.SILVER_ROD, Gear.GOLD_ROD)
    private val spots = listOf(GatherSpot.SHALLOWS, GatherSpot.PARK_POND, GatherSpot.LAKE_PIER)
    private val maps = mapOf(
        "ECHO_CANYON" to (cz.uhk.macroflow.pokemon.cave.EchoCanyon.MAP to cz.uhk.macroflow.pokemon.cave.EchoCanyon.ACTION_NODES),
        "OZVENA" to (cz.uhk.macroflow.pokemon.cave.OzvenaCity.MAP to cz.uhk.macroflow.pokemon.cave.OzvenaCity.ACTION_NODES),
        "MISTY_LAKE" to (cz.uhk.macroflow.pokemon.cave.MistyLake.MAP to cz.uhk.macroflow.pokemon.cave.MistyLake.ACTION_NODES))
    private val fish = listOf(Resource.FISH_PERCH, Resource.FISH_TROUT, Resource.FISH_GRAYLING)

    @Test fun threeSpotsWithDifferentOdds() {
        assertEquals(spots, GatherSpot.entries.filter { it.skill == Skill.FISHING && it.code < 51 })      // Hlubina: Region3GatherTest
        assertEquals(listOf(80, 15, 5), GatherSpot.SHALLOWS.catchTable.map { it.second })
        assertEquals(listOf(55, 35, 10), GatherSpot.PARK_POND.catchTable.map { it.second })
        assertEquals(listOf(30, 30, 40), GatherSpot.LAKE_PIER.catchTable.map { it.second })
        for (s in spots) {
            assertEquals(fish, s.catchTable.map { it.first })
            assertEquals(100, s.catchTable.sumOf { it.second })
            assertEquals(GearSlot.ROD, s.toolSlot)
            assertTrue(GatherLayout.PLACES.containsKey(s))
            val (map, actions) = maps.getValue(s.biome)
            assertNotNull(map.nodes.find { it.id == s.node })
            assertTrue(s.node in actions)
            // klepnutí na splávek vede na místo
            assertTrue(map.tapAreas.containsKey(s.node))
        }
        // každé místo v jiné lokaci
        assertEquals(listOf("ECHO_CANYON", "OZVENA", "MISTY_LAKE"), spots.map { it.biome })
        // vzdálenější místa chtějí víc efektivity
        assertEquals(listOf(10, 40, 90), spots.map { it.required })
        for (f in fish) { assertTrue(f.isFish); assertEquals(144, SkillArt.resourceIcon(f).size) }
        // jiné sběrné místo dál dává jen svou surovinu
        assertEquals(listOf(Resource.ORE_COPPER to 100), GatherSpot.COPPER.catchTable)
    }

    @Test fun splitFollowsTheOdds() {
        val got = Gathering.split(GatherSpot.SHALLOWS.catchTable, 10_000, Random(7))
        assertEquals(10_000, got.values.sum())
        assertTrue((got[Resource.FISH_PERCH] ?: 0) in 7700..8300)
        assertTrue((got[Resource.FISH_TROUT] ?: 0) in 1300..1700)
        assertTrue((got[Resource.FISH_GRAYLING] ?: 0) in 350..650)
        val pool = Gathering.split(GatherSpot.LAKE_PIER.catchTable, 10_000, Random(3))
        assertTrue((pool[Resource.FISH_GRAYLING] ?: 0) > (pool[Resource.FISH_PERCH] ?: 0))
        assertEquals(mapOf(Resource.LOG_OAK to 3), Gathering.split(GatherSpot.OAK.catchTable, 3))
        assertEquals("2× Kaňonový okoun, 1× Duhový lipan", Gathering.gotText(linkedMapOf(Resource.FISH_PERCH to 2, Resource.FISH_GRAYLING to 1)))
    }

    @Test fun rodsClimbAndReachTheHarderSpots() {
        for (i in 1 until rods.size) assertTrue(rods[i].power > rods[i - 1].power)
        assertEquals(rods + Gear.DEEP_ROD + Gear.MAKRO_ROD, Gear.fitting(GearSlot.ROD))
        fun reachable(r: Gear, level: Int) = spots.filter { Gathering.efficiency(r.power, level, 0.0) >= it.required }
        assertEquals(listOf(GatherSpot.SHALLOWS), reachable(Gear.OLD_ROD, 1))
        assertTrue(GatherSpot.PARK_POND in reachable(Gear.COPPER_ROD, 9))
        assertTrue(GatherSpot.LAKE_PIER in reachable(Gear.SILVER_ROD, 16))
        assertTrue(GearCrafting.recipe(Gear.COPPER_ROD)!!.containsKey(Resource.FISH_PERCH.itemId))
        assertTrue(GearCrafting.recipe(Gear.GOLD_ROD)!!.containsKey(Resource.FISH_GRAYLING.itemId))
        for (r in rods) assertEquals(256, GearArt.gearIcon(r).size)
        assertEquals(256, GearArt.ghost(GearSlot.ROD).size)
        assertEquals(256, SkillArt.skillIcon(Skill.FISHING).size)
    }

    @Test fun fisherSetUsesFishFruitAndRegionOne() {
        val set = GearSet.FISHER
        assertEquals(GearCrafting.FISHER_SET, set.pieces)
        for (g in set.pieces) {
            val r = GearCrafting.recipe(g)!!
            assertTrue(r.keys.any { Resource.from(it)?.isFish == true })
            assertTrue(r.keys.any { Resource.from(it)?.isFruit == true })
            assertEquals(256, GearArt.gearIcon(g).size)
        }
        assertTrue(set.bonusText.contains("rybaření"))
        assertNotNull(SkillTree.node("fishg_master"))
    }
}
