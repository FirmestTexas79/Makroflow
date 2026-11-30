package cz.uhk.macroflow.pokemon.story

import cz.uhk.macroflow.pokemon.skills.Artifact
import cz.uhk.macroflow.pokemon.species.SpeciesRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Oživení Axlu u lebky Prastarého (docs/adr/0128). */
class RevivalTest {
    private val all = Artifact.COLOSSUS.size

    @Test fun `obrad potrebuje celou kostru i elixir`() {
        assertEquals(Revival.State.MISSING, Revival.state(all - 1, true, false))
        assertEquals(Revival.State.MISSING, Revival.state(all, false, false))
        assertEquals(Revival.State.READY, Revival.state(all, true, false))
    }

    @Test fun `ozivit jde jen jednou`() {
        assertEquals(Revival.State.DONE, Revival.state(all, true, true))
        assertEquals(Revival.State.DONE, Revival.state(0, false, true))
    }

    @Test fun `ozivenec je Axlu a ma lebecku`() {
        assertEquals("AXLU", SpeciesRegistry.byId(Revival.SPECIES)!!.name)
        val f = listOf(File("src/main/res/drawable-nodpi/axlu_skull.png"), File("app/src/main/res/drawable-nodpi/axlu_skull.png"))
        assertTrue(f.any { it.exists() })
    }
}
