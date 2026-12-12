package cz.uhk.macroflow.pokemon.species

import cz.uhk.macroflow.pokemon.BiomeType
import cz.uhk.macroflow.pokemon.BiomeType.*
import cz.uhk.macroflow.pokemon.Conditions
import cz.uhk.macroflow.pokemon.Rarity
import cz.uhk.macroflow.pokemon.SpawnManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Rozložení divokých Makromonů po lokacích (docs/adr/0127). */
class SpawnLayoutTest {

    private val all = SpeciesRegistry.ALL
    private val pool = SpawnManager.allEntries

    /** Lokace s divokými setkáními a vlastní sestavou. */
    private val wild = listOf(MEADOW, WATER, FOREST, QUIET_ORCHARD, MISTY_LAKE, SWAMP,
        MOUNTAINS, ECHO_CANYON, ASH_PLAIN, CAVE_OPEN, CAVE_MAZE, MINES)

    /** Podobné lokace – v každé skupině se žádný Makromon neopakuje. */
    private val similar = listOf(
        listOf(MEADOW, FOREST, QUIET_ORCHARD),          // tráva a stromy
        listOf(WATER, MISTY_LAKE, SWAMP),               // voda
        listOf(MOUNTAINS, ECHO_CANYON, ASH_PLAIN),      // skály venku
        listOf(CAVE_OPEN, CAVE_MAZE, MINES)             // podzemí
    )

    /** Mimo rozpis: Drakirra (souboj u Kořene) se loví kdekoli. */
    private val exempt = setOf("019")

    private fun ids(b: BiomeType) = pool.filter { b in it.biomes && it.id !in exempt }.map { it.id }.toSet()

    @Test fun `kazda lokace losuje ze sve sestavy`() {
        wild.forEach { assertEquals(it.name, it, SpawnManager.spawnBiome(it)) }
        // lokace bez vlastní sestavy dál berou z rodiče
        assertEquals(MOUNTAINS, SpawnManager.spawnBiome(SKY_PASS))
        assertEquals(MEADOW, SpawnManager.spawnBiome(HIDDEN_GROVE))
        assertEquals(TOWER_ICE, SpawnManager.spawnBiome(TOWER_ICE))
    }

    @Test fun `ve dne je vsude nekdo bezny`() {
        wild.forEach { b ->
            assertTrue(b.name, pool.any { b in it.biomes && it.rarity == Rarity.COMMON && it.conditions.all { c -> c === Conditions.ALWAYS } })
            assertTrue(b.name, ids(b).size >= 3)
        }
    }

    @Test fun `podobne lokace maji ruzne Makromony`() {
        similar.forEach { group ->
            for (i in group.indices) for (j in i + 1 until group.size) {
                val both = ids(group[i]) intersect ids(group[j])
                assertTrue("${group[i]} × ${group[j]}: $both", both.isEmpty())
            }
        }
    }

    @Test fun `zadny druh neni rozhazeny po cele divocine`() {
        all.filter { it.id !in exempt }.forEach { s ->
            val biomes = s.spawns.flatMap { it.biomes }.toSet()
            assertTrue("${s.id} $biomes", biomes.size <= 3)
        }
    }

    @Test fun `kazdy druh krome strazcu ma zaznam v Makrodexu`() {
        all.filter { it.guardianOf == null }.forEach { assertTrue(it.id, it.spawns.isNotEmpty()) }
        // a kromě Axlu (jen oživení), Hunfreyho (Město), Firmika (jen dar) a Vessana (vývoj Gudwina, divoký jen v Hlubině) ho jde potkat v divočině
        val inWild = wild.flatMap { ids(it) }.toSet()
        val missing = all.filter { it.guardianOf == null && it.id !in exempt }.map { it.id }.toSet() - inWild
        assertEquals(setOf("031", "042", "048", "049"), missing)
    }

    @Test fun `Axlu v divocine neni`() {
        val axlu = SpeciesRegistry.byId("031")!!
        assertTrue(axlu.spawns.all { it.biomes.isEmpty() })
        assertEquals(Rarity.MYTHIC, axlu.spawns.single().rarity)
    }
}
