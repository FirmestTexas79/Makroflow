package cz.uhk.macroflow.pokemon.cave

import cz.uhk.macroflow.pokemon.BiomeType
import cz.uhk.macroflow.pokemon.wild.WildLevels
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Bludná bažina za Mlžným jezerem a věž Charmirry (docs/adr/0125). */
class SwampTest {
    private val bazina = Swamp.MAP

    @Test fun celaBazinaJeDosazitelnaALodkaVedeNaJezero() {
        assertEquals(bazina.nodes.map { it.id }.toSet(), bazina.reachableFrom(bazina.exitNode))
        assertEquals("MISTY_LAKE", bazina.parentBiome)
        assertEquals(MistyLake.BOAT_NODE, bazina.mountainNode)
        assertTrue(MistyLake.BOAT_NODE in MistyLake.ACTION_NODES)
        assertTrue(MistyLake.MAP.node(MistyLake.BOAT_NODE) != null)
        assertEquals(MistyLake.MAP.nodes.map { it.id }.toSet(), MistyLake.MAP.reachableFrom(MistyLake.MAP.exitNode))
        assertTrue(bazina.node(Swamp.ENTRY_NODE)!!.y < 50)                    // loďka přistává nahoře
        assertTrue(bazina.node(Swamp.DOOR_NODE)!!.y > 280)                    // věž stojí dole
    }

    @Test fun mistaMajiOblastKlepnutiATexty() {
        (Swamp.ACTION_NODES + bazina.encounterNodes).forEach {
            assertTrue(it, bazina.node(it) != null); assertTrue(it, bazina.tapAreas.containsKey(it))
        }
        bazina.encounterNodes.forEach { assertTrue(it, Swamp.emptyEncounterText(it) != null) }
        assertNotEquals(Swamp.line(1), Swamp.line(2))
        assertTrue(Swamp.INTRO.contains("Elixír života"))
    }

    /** Přepínač uzlů v mapě je společný pro celou hru: „vez“ v bažině otevírala Věž v Ozvěně. */
    @Test fun uzlyBazinyNekolidujiSJinymiMapami() {
        val ostatni = listOf(OzvenaCity.MAP, EchoCanyon.MAP, MistyLake.MAP, SandTomb.MAP, AshPlain.MAP, QuietOrchard.MAP, Smithy.MAP, ArenaHall.MAP)
            .flatMap { m -> m.nodes.map { it.id } }.toSet()
        val kolize = bazina.nodes.map { it.id }.filter { it in ostatni }
        assertTrue("kolize: $kolize", kolize.isEmpty())
        assertEquals("vez_charmirry", Swamp.DOOR_NODE)
    }

    @Test fun divociMakromoniJsouNaUrovniJezera() {
        assertEquals(WildLevels.range(BiomeType.MISTY_LAKE), WildLevels.range(BiomeType.SWAMP))
    }
}
