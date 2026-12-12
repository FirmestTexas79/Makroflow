package cz.uhk.macroflow.pokemon.legend

import cz.uhk.macroflow.pokemon.BiomeType
import cz.uhk.macroflow.pokemon.MakromonType
import cz.uhk.macroflow.pokemon.cosmetic.Hat
import cz.uhk.macroflow.pokemon.skills.Drops
import cz.uhk.macroflow.pokemon.skills.Gear
import cz.uhk.macroflow.pokemon.species.SpeciesRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** Přátelský sparing s Gudwinem (docs/adr/0177). */
class SparringTest {

    @Test fun `gudwin ma utoky vsech typu a level podle hrace`() {
        val types = Sparring.moves().map { it.type }.toSet()
        assertEquals(MakromonType.entries.toSet(), types)
        assertEquals(5, Sparring.level(2))
        assertEquals(37, Sparring.level(37))
        assertTrue(SpecialBattle.GUDWIN_SPARRING.friendly)
        assertFalse(SpecialBattle.BOSS_RED.friendly)
    }

    @Test fun `z gudwina pada cela legendarni sada i kucharska capka`() {
        val all = (0 until 3000).flatMap { Drops.roll("GUDWIN", 30, caught = false, rng = Random(it)) }.map { it.itemId }.toSet()
        Gear.entries.filter { it.legendary }.forEach { assertTrue(it.id, it.id in all) }
        assertTrue(Hat.CHEF.id in all)
        // chycením nic legendárního
        val caught = (0 until 500).flatMap { Drops.roll("GUDWIN", 30, caught = true, rng = Random(it)) }.map { it.itemId }
        assertFalse(Hat.CHEF.id in caught)
    }

    @Test fun `gudwin uz neni bezny ve meste`() {
        assertFalse(SpeciesRegistry.byId("030")!!.spawns.any { BiomeType.TOWN in it.biomes })
    }
}
