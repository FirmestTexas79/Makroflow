package cz.uhk.macroflow.pokemon.debug

import cz.uhk.macroflow.pokemon.BiomeType
import cz.uhk.macroflow.pokemon.quests.QuestRegistry
import cz.uhk.macroflow.pokemon.story.Finale
import cz.uhk.macroflow.pokemon.story.StoryProgress
import cz.uhk.macroflow.pokemon.story.Trpitel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DebugStoryTest {

    @Test
    fun everyQuestLineIsARealQuest() {
        DebugStory.ALL.mapNotNull { it.questId }.forEach { assertNotNull("quest $it", QuestRegistry.byId(it)) }
    }

    @Test
    fun stepsAreSyncedStoryFlags() {
        // kroky se nastavují přes StoryFlags – musí se synchronizovat, jinak by je reset nesmazal z Firebase
        DebugStory.ALL.flatMap { it.steps }.forEach { assertTrue("krok ${it.key}", StoryProgress.isStoryKey(it.key)) }
    }

    @Test
    fun everyLineCanBeCompletedOrIsSpecial() {
        DebugStory.ALL.forEach { assertTrue(it.id, it.canComplete) }
    }

    @Test
    fun godInTheTreeResetsChoiceAndEndings() {
        val lines = DebugStory.linesFor(BiomeType.ROOT_TRUNK)
        val t = lines.single { it.id == DebugStory.TRPITEL.id }
        assertTrue(t.resetFlags.containsAll(Trpitel.KEYS))
        assertTrue(t.resetFlags.containsAll(Finale.KEYS))
        assertTrue(Finale.LAY_DAY_KEY in t.resetPrefs)
        assertEquals(Trpitel.MET_KEY, t.nextStep { false }?.key)
        assertNull(t.nextStep { true })
    }

    @Test
    fun storyMapsHaveLines() {
        listOf(BiomeType.TOWN, BiomeType.MEADOW, BiomeType.MOUNTAINS, BiomeType.FOREST, BiomeType.HIDDEN_GROVE, BiomeType.MINES,
            BiomeType.SKY_PASS, BiomeType.QUIET_ORCHARD, BiomeType.OZVENA, BiomeType.ARENA_HALL, BiomeType.TOWER_ARCHIVE,
            BiomeType.ROOT_SIGNAL, BiomeType.ROOT_BRIDGE, BiomeType.ROOT_SLOPECAMP, BiomeType.ROOT_FOREST, BiomeType.ROOT_THRESHOLD,
            BiomeType.ROOT_TRUNK, BiomeType.ROOT_HEART
        ).forEach { assertTrue(it.name, DebugStory.linesFor(it).isNotEmpty()) }
    }

    @Test
    fun lanternLineFollowsLanterns() {
        assertTrue(DebugStory.linesFor(BiomeType.ROOT_CAMP).any { it.id == DebugStory.LANTERNS.id })
        assertTrue(DebugStory.linesFor(BiomeType.TOWN).none { it.id == DebugStory.LANTERNS.id })
    }
}
