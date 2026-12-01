package cz.uhk.macroflow.pokemon.skills

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AwardsTest {

    @Test fun idsAreUniqueAndEveryCategoryHasAwards() {
        assertEquals(Awards.ALL.size, Awards.ALL.map { it.id }.toSet().size)
        for (c in AwardCategory.entries) assertTrue("kategorie $c je prázdná", Awards.byCategory(c).isNotEmpty())
        for (a in Awards.ALL) {
            assertTrue(a.id, a.title.isNotBlank() && a.description.isNotBlank())
            assertTrue(a.id, a.target > 0 || a.id == "species_all")
        }
    }

    @Test fun nothingIsDoneAtStart() {
        val f = AwardFacts(speciesTotal = 30)
        for (a in Awards.ALL) assertTrue(a.id, !Awards.isDone(a, f))
    }

    @Test fun progressCountsUp() {
        val f = AwardFacts(caught = 60, shinyCaught = 1, speciesCaught = 30, speciesTotal = 30,
            gathered = mapOf(Resource.ORE_COPPER.itemId to 40), skillLevels = mapOf(Skill.MINING to 20))
        assertTrue(Awards.isDone(Awards.find("catch_50")!!, f))
        assertFalse(Awards.isDone(Awards.find("catch_500")!!, f))
        assertTrue(Awards.isDone(Awards.find("shiny_1")!!, f))
        assertTrue(Awards.isDone(Awards.find("species_all")!!, f))
        assertTrue(Awards.isDone(Awards.find("mining_20")!!, f))
        assertEquals(0.4f, Awards.fraction(Awards.find("copper_100")!!, f), 0.001f)
        assertEquals(30, Awards.target(Awards.find("species_all")!!, f))
    }

    @Test fun totalLevelCountsMissingSkillsAsOne() {
        assertEquals(Skill.entries.size, AwardFacts().totalLevel)
        assertEquals(Skill.entries.size + 9, AwardFacts(skillLevels = mapOf(Skill.CATCHING to 10)).totalLevel)
    }

    /** Medaile 32 × 32 (docs/adr/0137): získaná má stuhu kategorie, nezískaná je jen tmavý otisk bez stuhy. */
    @Test fun medalsHaveRibbonAndImprintsDoNot() {
        for (a in Awards.ALL) {
            val on = AwardArt.medal(a, true)
            val off = AwardArt.medal(a, false, 0.5f)
            assertEquals(AwardArt.SIZE * AwardArt.SIZE, on.size)
            assertEquals(AwardArt.SIZE * AwardArt.SIZE, off.size)
            val sym = AwardArt.symbol(a.symbol)
            assertEquals(144, sym.size)
            assertTrue("${a.id}: prázdný symbol", sym.count { it != 0 } > 12)
            val rib = AwardArt.ribbon(a.category).toSet()
            assertTrue(a.id, on.count { it in rib } > 20)
            assertTrue(a.id, off.none { it in rib })
            assertTrue(a.id, on.count { it != 0 } > 450)
        }
        // každá kategorie má jinou stuhu
        assertEquals(AwardCategory.entries.size, AwardCategory.entries.map { AwardArt.ribbon(it)[1] }.toSet().size)
    }

    /** Ocenění regionu 2 a 3 (docs/adr/0137). */
    @Test fun journeyAwardsCountStoryFlags() {
        val none = AwardFacts()
        assertFalse(Awards.isDone(Awards.find("region2")!!, none))
        val f = AwardFacts(flags = (AwardKeys.REGION2 + AwardKeys.MASTERS + AwardKeys.ENDINGS.take(1) + AwardKeys.OBJ019).toSet(),
            skillLevels = mapOf(Skill.FISHING to 51), grandMasters = 1,
            finds = Artifact.COLOSSUS.associateWith { Quality.PERFECT }, revived = true)
        for (id in listOf("region2", "masters", "ending", "objekt_019", "mastery_51", "grandmaster", "colossus", "revive", "perfect_5", "find_1"))
            assertTrue(id, Awards.isDone(Awards.find(id)!!, f))
        assertFalse(Awards.isDone(Awards.find("hlubina")!!, f))
        assertEquals(11, AwardKeys.HLUBINA.size)
        assertEquals(7, AwardKeys.REGION2.size)
        assertEquals(cz.uhk.macroflow.pokemon.story.Masters.KEYS, AwardKeys.MASTERS.toSet())
        assertEquals(cz.uhk.macroflow.pokemon.story.Finale.End.entries.map { it.key }, AwardKeys.ENDINGS)
        // všechno, na čem Výprava stojí, se synchronizuje s cloudem
        (AwardKeys.REGION2 + AwardKeys.HLUBINA + AwardKeys.MASTERS + AwardKeys.TOWER_SECRETS + AwardKeys.ENDINGS + AwardKeys.OBJ019 + AwardKeys.DRAKIRRA)
            .forEach { assertTrue(it, cz.uhk.macroflow.pokemon.story.StoryProgress.isStoryKey(it)) }
    }
}
