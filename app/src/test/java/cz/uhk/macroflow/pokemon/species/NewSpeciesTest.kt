package cz.uhk.macroflow.pokemon.species

import cz.uhk.macroflow.pokemon.MakromonGrowthManager
import cz.uhk.macroflow.pokemon.wild.MoveDex
import cz.uhk.macroflow.pokemon.wild.MovePool
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Noví Makromoni (docs/adr/0084): vývoj, učení útoků a typ podpisového útoku. */
class NewSpeciesTest {

    private val NEW = listOf("033", "036", "037", "038", "039", "040", "041", "042", "043", "044", "045", "047")

    @Test
    fun everyNewSpeciesLearnsMovesThatResolve() {
        NEW.forEach { id ->
            val learned = MakromonGrowthManager.getProfile(id)!!.movesLearnedAt
            assertTrue("$id se nic neučí", learned.isNotEmpty())
            learned.forEach { assertNotNull("$id: ${it.move.name} není v MoveDex", MoveDex.get(it.move.name)) }
            SpeciesRegistry.byId(id)!!.moves().forEach { assertNotNull("$id: ${it.name}", MoveDex.get(it.name)) }
        }
    }

    @Test
    fun evolvedFormsLearnOnlyAfterEvolving() {
        // vyvinutý druh má startovní útoky (level 1) a pak se učí až po vývoji (docs/adr/0176)
        fun after(id: String) = MakromonGrowthManager.getProfile(id)!!.movesLearnedAt.filter { it.level > 1 }
        assertEquals("045", SpeciesRegistry.byId("044")!!.evolves!!.to)
        val lvl = SpeciesRegistry.byId("044")!!.evolves!!.level
        assertTrue(after("045").all { it.level >= lvl })
        assertTrue(after("041").all { it.level > 12 })
        for ((from, to) in listOf("036" to "037", "038" to "039")) {
            val evo = SpeciesRegistry.byId(from)!!.evolves!!
            assertEquals(to, evo.to)
            assertTrue("$to se učí před vývojem", after(to).all { it.level >= evo.level })
        }
        // Krystalos umí i to, co se naučil jako Gemak
        assertTrue(MovePool.pool("045", 14).any { it.name == "DIG" })
    }

    @Test
    fun signatureMoveMatchesSpeciesType() {
        NEW.mapNotNull { SpeciesRegistry.byId(it) }.filter { it.type != null }.forEach { sp ->
            assertEquals(sp.id, sp.type, sp.moves().first().type)
        }
    }
}
