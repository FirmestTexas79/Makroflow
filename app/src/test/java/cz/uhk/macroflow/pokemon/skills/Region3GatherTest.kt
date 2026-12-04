package cz.uhk.macroflow.pokemon.skills

import cz.uhk.macroflow.pokemon.BiomeRegistry
import cz.uhk.macroflow.pokemon.BiomeType
import cz.uhk.macroflow.pokemon.cave.RootBridge
import cz.uhk.macroflow.pokemon.cave.RootCamp
import cz.uhk.macroflow.pokemon.cave.RootForest
import cz.uhk.macroflow.pokemon.cave.RootQuarry
import cz.uhk.macroflow.pokemon.cave.RootSignal
import cz.uhk.macroflow.pokemon.cave.RootSlopeCamp
import cz.uhk.macroflow.pokemon.cave.RootTemple
import cz.uhk.macroflow.pokemon.cave.RootThreshold
import cz.uhk.macroflow.pokemon.zone.ZoneOne
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Těžba, Kácení, hmyz (docs/adr/0149) a Rybaření (docs/adr/0151) v Hlubině: tři nové druhy ke každému povolání a Ražba Řádu. */
class Region3GatherTest {
    private val spots = GatherSpot.entries.filter { it.code in 42..56 }
    private val actions = RootQuarry.ACTION_NODES + RootSlopeCamp.ACTION_NODES + RootSignal.ACTION_NODES + RootForest.ACTION_NODES +
        RootCamp.ACTION_NODES + RootTemple.ACTION_NODES + RootThreshold.ACTION_NODES + RootBridge.ACTION_NODES

    @Test fun threeNewKindsPerSkillAfterRegionTwo() {
        for (skill in listOf(Skill.MINING, Skill.LOGGING, Skill.BUG_CATCHING, Skill.FISHING, Skill.ORCHARD)) {
            val new = spots.filter { it.skill == skill }
            assertEquals(listOf(300, 380, 460), new.map { it.required })
            assertEquals(listOf(1440L, 1620L, 1800L), new.map { it.baseSeconds })
            assertEquals(listOf(200, 240, 285), new.map { it.xp })
            val old = GatherSpot.entries.filter { it.skill == skill && it.code < 42 }
            assertTrue(new.first().required > old.maxOf { it.required })
            assertEquals(3, new.map { it.resource }.toSet().size)
        }
        assertEquals(spots.map { it.node }.toSet(), GatherSpot.REGION3_NODES)
        assertEquals(setOf("ROOT_QUARRY"), spots.filter { it.skill == Skill.MINING }.map { it.biome }.toSet())
        assertEquals(GatherSpot.entries.size, GatherSpot.entries.map { it.code }.toSet().size)
        // Hlubinné nástroje (síla 380) stačí na prostřední místo, na nejtěžší je potřeba level nebo sada
        for ((tool, skill) in listOf(Gear.DEEP_PICKAXE to Skill.MINING, Gear.DEEP_AXE to Skill.LOGGING, Gear.DEEP_NET to Skill.BUG_CATCHING)) {
            val reach = spots.filter { it.skill == skill && Gathering.efficiency(tool.power, 1, 0.0) >= it.required }
            assertEquals(2, reach.size)
            assertTrue(spots.filter { it.skill == skill }.all { Gathering.efficiency(tool.power, 41, 0.0) >= it.required })
        }
    }

    @Test fun everySpotHasNodeTapPlaceAndArt() {
        for (s in spots) {
            val map = BiomeRegistry.definition(BiomeType.valueOf(s.biome))!!.cave!!
            val n = map.node(s.node)
            assertTrue("${s.node} v mapě ${s.biome}", n != null)
            assertTrue("${s.node} dosažitelný", s.node in map.reachableFrom(map.exitNode))
            assertTrue("${s.node} oblast klepnutí", map.tapAreas.containsKey(s.node))
            assertTrue("${s.node} není setkání", s.node !in map.encounterNodes)
            assertTrue("${s.node} je akce", s.node in actions)
            val p = GatherLayout.PLACES.getValue(s)
            assertEquals(map.artW to map.artH, GatherLayout.imageSize(s.biome))
            assertTrue("${s.node} kousek od místa", kotlin.math.hypot((n!!.x - p.baseX).toDouble(), (n.y - p.baseY).toDouble()) < (if (s.skill == Skill.FISHING) 48 else 32) * p.artScale)
            assertEquals(144, SkillArt.resourceIcon(s.resource).size)
            if (s.skill == Skill.BUG_CATCHING || s.skill == Skill.FISHING) assertEquals(null, GearArt.spot(s))
            else assertEquals(when (s.skill) { Skill.MINING -> 24 * 20; Skill.ORCHARD -> 32 * 40; else -> 24 * 32 }, GearArt.spot(s)!!.first.size)
            if (s.skill == Skill.ORCHARD) for (st in 0..3) assertEquals(FruitArt.TINY_W * FruitArt.TINY_H, FruitArt.tiny(s.resource, st).size)
        }
    }

    /** Sady Hlubiny (docs/adr/0150): nové suroviny mají využití a sady jsou o stupeň silnější než v regionu 2. */
    @Test fun deepSetsUseTheNewResources() {
        val newRes = spots.map { it.resource }.toSet()
        val sets = listOf(Triple(GearSet.DEEP_MINER, GearSet.MINER, Skill.MINING), Triple(GearSet.FOG_LOGGER, GearSet.LUMBERJACK, Skill.LOGGING),
            Triple(GearSet.GLOWBUG, GearSet.BUG_HUNTER, Skill.BUG_CATCHING), Triple(GearSet.DEEP_FISHER, GearSet.FISHER, Skill.FISHING),
            Triple(GearSet.DEEP_ORCHARD, GearSet.ORCHARD, Skill.ORCHARD))
        val used = mutableSetOf<Resource>()
        for ((set, old, skill) in sets) {
            assertEquals(listOf(GearSlot.HELMET, GearSlot.CHEST, GearSlot.LEGS, GearSlot.BOOTS), set.pieces.map { it.slot })
            for ((g, o) in set.pieces.zip(old.pieces)) {
                assertEquals(256, GearArt.gearIcon(g).size)
                assertTrue(GearCrafting.xp(g) > GearCrafting.xp(o))
                assertTrue((g.xpBonus[skill] ?: 0.0) > (o.xpBonus[skill] ?: 0.0))
                val recipe = GearCrafting.recipe(g)!!.keys.map { Resource.from(it)!! }
                assertTrue(recipe.first() in newRes && GatherSpot.entries.first { it.resource == recipe.first() }.skill == skill)
                used += recipe
            }
            assertTrue(set.bonusText.startsWith("+15 % XP za ") && !set.bonusText.contains("kácení i"))
            assertEquals(set, GearSet.of(set.pieces.first()))
        }
        assertEquals(newRes, used.filter { it in newRes }.toSet())
        assertEquals((101..120).toList(), sets.flatMap { it.first.pieces }.map { it.code })
        assertEquals(Gear.entries.size, Gear.entries.map { it.code }.toSet().size)
        assertTrue(GearSet.MINER.bonusText.contains("za těžbu,"))
    }

    @Test fun quarryIsBehindTheWatchDoor() {
        val m = RootQuarry.MAP
        assertEquals("ROOT_WATCH", m.parentBiome)
        assertTrue(cz.uhk.macroflow.pokemon.cave.RootWatch.MAP.node(RootQuarry.DOOR_NODE) != null)
        assertEquals(m.nodes.map { it.id }.toSet(), m.reachableFrom(m.exitNode))
        for ((node, base) in RootQuarry.VEINS) assertEquals(base, GatherLayout.PLACES.getValue(GatherSpot.fromNode(node)!!).let { it.baseX to it.baseY })
        assertEquals(3, ZoneOne.zoneOf("ROOT_QUARRY"))
        assertTrue(RootQuarry.DOOR_TEXT.contains("ťukání"))
    }
}
