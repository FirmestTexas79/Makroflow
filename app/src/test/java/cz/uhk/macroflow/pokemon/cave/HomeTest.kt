package cz.uhk.macroflow.pokemon.cave

import cz.uhk.macroflow.pokemon.BiomeRegistry
import cz.uhk.macroflow.pokemon.BiomeType
import cz.uhk.macroflow.pokemon.home.Trophies
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Domov ve Městě – pokoj s trofejemi za rekordy (docs/adr/0195). */
class HomeTest {
    private val dm = Home.MAP

    @Test fun dvereVedouZMestaDomuAZpet() {
        assertEquals(dm.nodes.map { it.id }.toSet(), dm.reachableFrom(dm.exitNode))
        assertEquals("TOWN", dm.parentBiome)
        assertEquals(Home.DOOR_NODE, dm.mountainNode)
        assertTrue(BiomeRegistry.TOWN_GRAPH.any { it.id == Home.DOOR_NODE })
        assertEquals(BiomeType.HOME, BiomeRegistry.definition(BiomeType.HOME)!!.type)
        assertTrue(dm.encounterNodes.isEmpty())
    }

    @Test fun mistaSKlepnutim() {
        Home.ACTION_NODES.forEach { assertTrue(it, dm.node(it) != null); assertTrue(it, dm.tapAreas.containsKey(it)) }
        assertEquals(Home.SHELF_NODE, dm.tapAreaAt(88f, 40f))
        assertEquals(Home.CHEST_NODE, dm.tapAreaAt(28f, 124f))
    }

    @Test fun slotyPolicePasujiNaTrofeje() {
        assertEquals(Trophies.SHELF_SLOTS, Home.SLOTS.size)
        Home.SLOTS.forEach { (x, y) ->
            assertTrue(x - Home.TROPHY_W / 2 >= 0 && x + Home.TROPHY_W / 2 <= dm.artW)
            assertTrue(y - Home.TROPHY_H >= 0 && y < 80)                       // na zadní zdi
        }
    }

    @Test fun uzlyDomovaNekolidujiSJinymiMapami() {
        val ostatni = BiomeType.values().filter { it != BiomeType.HOME }.mapNotNull { BiomeRegistry.definition(it) }
            .flatMap { d -> d.graph.map { n -> n.id } }.toSet()
        val kolize = dm.nodes.map { it.id }.filter { it in ostatni }
        assertTrue("kolize: $kolize", kolize.isEmpty())
    }

    @Test fun hlaskyParťaka() {
        assertTrue(Home.partnerLine("Ignar", 0).startsWith("Ignar"))
        assertTrue(Home.celebration("Ignar", listOf("Bench press: 80 kg × 5, 12. 12."), 15).contains("15 XP"))
        assertTrue(Home.celebration("Ignar", listOf("a", "b"), 0).startsWith("Na polici přibyly trofeje!"))
    }
}
