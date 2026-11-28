package cz.uhk.macroflow.pokemon.cave

import cz.uhk.macroflow.pokemon.BiomeType
import cz.uhk.macroflow.pokemon.wild.WildLevels
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Mlžné jezero pod Ozvěnou (docs/adr/0122). */
class MistyLakeTest {
    private val jezero = MistyLake.MAP

    @Test fun celeJezeroJeDosazitelneASchodyVedouDoOzveny() {
        assertEquals(jezero.nodes.map { it.id }.toSet(), jezero.reachableFrom(jezero.exitNode))
        assertEquals("OZVENA", jezero.parentBiome)
        assertEquals(OzvenaCity.LAKE_NODE, jezero.mountainNode)
        assertTrue(OzvenaCity.LAKE_NODE in OzvenaCity.ACTION_NODES)
        assertTrue(jezero.node(MistyLake.ENTRY_NODE)!!.y < 50)                      // schody jsou nahoře
        assertTrue(OzvenaCity.MAP.node(OzvenaCity.LAKE_NODE)!!.y > 590)              // branka je dole u propasti
        // molo je daleko v jezeře, dál než břeh
        assertTrue(jezero.node(MistyLake.FISH_NODE)!!.y > 200)
    }

    @Test fun mistaMajiOblastKlepnutiATexty() {
        (MistyLake.ACTION_NODES + jezero.encounterNodes).forEach {
            assertTrue(it, jezero.node(it) != null); assertTrue(it, jezero.tapAreas.containsKey(it))
        }
        jezero.encounterNodes.forEach { assertTrue(it, MistyLake.emptyEncounterText(it) != null) }
        assertNotEquals(MistyLake.fisherLine(1), MistyLake.fisherLine(2))
        assertTrue(MistyLake.WRECK_TEXT.isNotBlank())
    }

    @Test fun mlhaRanoAVecer() {
        assertTrue(MistyLake.thickMist(7)); assertTrue(MistyLake.thickMist(19))
        assertTrue(!MistyLake.thickMist(13)); assertTrue(!MistyLake.thickMist(2))
    }

    @Test fun divociMakromoniJsouNaUrovniKanonu() {
        assertEquals(WildLevels.range(BiomeType.ECHO_CANYON), WildLevels.range(BiomeType.MISTY_LAKE))
    }
}
