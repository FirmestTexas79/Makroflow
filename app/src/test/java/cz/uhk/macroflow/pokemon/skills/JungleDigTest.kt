package cz.uhk.macroflow.pokemon.skills

import cz.uhk.macroflow.pokemon.cave.AncientJungle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Archeologie v Pralese Prastarého (docs/adr/0153): tři naleziště, 15 nálezů, dvě sady nálezů a Set poutníka časem. */
class JungleDigTest {
    private val sites = listOf(GatherSpot.DIG_RIVERBANK, GatherSpot.DIG_OFFERING, GatherSpot.DIG_FLANK)

    @Test fun sitesContinueAfterTheHeartOfTheTomb() {
        assertEquals(sites, DigSites.ALL.takeLast(3))
        assertEquals(GatherSpot.DIG_RIVERBANK, DigSites.next(GatherSpot.DIG_HEART))
        assertEquals(listOf(57, 58, 59), sites.map { it.code })
        assertEquals(listOf(300, 380, 460), sites.map { it.required })
        assertTrue(sites.first().required > GatherSpot.DIG_HEART.required)
        assertEquals(listOf(Resource.DIG_CLAY, Resource.DIG_SEAL, Resource.DIG_STARGLASS), sites.map { it.resource })
        assertTrue(Archaeology.prospectCost(DigSites.index(GatherSpot.DIG_FLANK)) > Archaeology.prospectCost(DigSites.index(GatherSpot.DIG_HEART)))
    }

    @Test fun everySiteIsOnTheJungleMap() {
        val m = AncientJungle.MAP
        assertEquals(AncientJungle.DIG_NODES, sites.map { it.node }.toSet())
        for (s in sites) {
            val n = m.node(s.node)!!
            assertTrue(s.node in m.reachableFrom(m.exitNode))
            assertTrue(s.node in AncientJungle.ACTION_NODES)
            val (tx, ty, _) = m.tapAreas.getValue(s.node)
            val p = GatherLayout.PLACES.getValue(s)
            assertEquals(n.x to n.y - cz.uhk.macroflow.pokemon.cave.SandTomb.PIT_DY, p.baseX to p.baseY)
            assertEquals(p.baseX to p.baseY, tx to ty)
            assertTrue(s.placeLabel.startsWith("Prales Prastarého"))
            assertTrue(cz.uhk.macroflow.pokemon.skills.ui.ArchMenus.where(s).startsWith("v Pralese"))
        }
        assertEquals(m.artW to m.artH, GatherLayout.imageSize("ANCIENT_JUNGLE"))
        assertTrue(cz.uhk.macroflow.pokemon.skills.ui.ArchMenus.where(GatherSpot.DIG_RIBS).startsWith("v hrobce"))
    }

    @Test fun fiveFindsPerSiteWithArtAndSets() {
        for (s in sites) {
            assertEquals(Rarity.entries, Artifact.of(s).map { it.rarity })
            assertTrue(Artifact.of(s).none { it.category == ArtCategory.COLOSSUS })
            for (a in Artifact.of(s)) assertEquals(24 * 24, DigArt.find(a).size)
        }
        for (r in listOf(Resource.DIG_CLAY, Resource.DIG_SEAL, Resource.DIG_STARGLASS)) {
            assertTrue(r.isDig)
            assertEquals(144, SkillArt.resourceIcon(r).size)
        }
        val jungle = sites.flatMap { Artifact.of(it) }.toSet()
        assertTrue(ArtifactSet.LIVING_ONE.members.all { it in jungle })
        assertTrue(ArtifactSet.THEN_AND_NOW.members.any { it in jungle } && ArtifactSet.THEN_AND_NOW.members.any { it !in jungle })
        assertEquals(listOf(ArtifactSet.LIVING_ONE), ArtifactSet.complete(ArtifactSet.LIVING_ONE.members.toSet()))
    }

    @Test fun timeWandererSetIsAStepAboveTheArchaeologist() {
        val set = GearSet.TIME_WANDERER
        assertEquals((121..124).toList(), set.pieces.map { it.code })
        assertEquals(listOf(GearSlot.HELMET, GearSlot.CHEST, GearSlot.LEGS, GearSlot.BOOTS), set.pieces.map { it.slot })
        val newRes = setOf(Resource.DIG_CLAY.itemId, Resource.DIG_SEAL.itemId, Resource.DIG_STARGLASS.itemId)
        for ((g, o) in set.pieces.zip(GearSet.ARCHAEOLOGIST.pieces)) {
            assertEquals(256, GearArt.gearIcon(g).size)
            assertTrue(GearCrafting.xp(g) > GearCrafting.xp(o))
            assertTrue((g.xpBonus[Skill.ARCHAEOLOGY] ?: 0.0) > (o.xpBonus[Skill.ARCHAEOLOGY] ?: 0.0))
            assertTrue(GearCrafting.recipe(g)!!.keys.first() in newRes)
        }
        assertEquals(newRes, set.pieces.flatMap { GearCrafting.recipe(it)!!.keys }.filter { it in newRes }.toSet())
        assertTrue(set.bonusText.startsWith("+15 % XP za archeologii"))
        assertEquals(Gear.entries.size, Gear.entries.map { it.code }.toSet().size)
    }
}
