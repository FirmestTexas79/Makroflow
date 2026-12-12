package cz.uhk.macroflow.pokemon.wild

import cz.uhk.macroflow.pokemon.BiomeType
import cz.uhk.macroflow.pokemon.PokemonLevelCalc
import cz.uhk.macroflow.pokemon.legend.SpecialBattle
import cz.uhk.macroflow.pokemon.species.SpeciesRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Vyvážení po průchodu hrou (docs/adr/0135). */
class WildBalanceTest {

    private val region2 = listOf(BiomeType.ASH_PLAIN, BiomeType.QUIET_ORCHARD, BiomeType.ECHO_CANYON, BiomeType.MISTY_LAKE, BiomeType.SAND_TOMB, BiomeType.SWAMP)
    private val hlubina = BiomeType.values().filter { it.name.startsWith("ROOT_") && it != BiomeType.ROOT_CAMP }

    @Test fun everyWildLevelIsReachableByPlayer() {
        BiomeType.values().forEach { b -> assertTrue(b.name, WildLevels.range(b).last <= PokemonLevelCalc.MAX_LEVEL) }
        SpecialBattle.values().filter { it.kind == SpecialBattle.Kind.BOSS }.forEach { assertTrue(it.name, it.level <= PokemonLevelCalc.MAX_LEVEL) }
    }

    @Test fun hlubinaFollowsRegionTwoWithoutWall() {
        val r2max = region2.maxOf { WildLevels.range(it).last }
        val entry = WildLevels.range(BiomeType.ROOT_WATCH)
        assertTrue("vstup ${entry.first} vs region 2 $r2max", entry.first in r2max + 1..r2max + 6)
        val deepest = hlubina.maxOf { WildLevels.range(it).last }
        assertTrue(SpecialBattle.DRAKIRRA_FINAL.level in deepest + 3..deepest + 8)
        assertTrue(SpecialBattle.OBJEKT_019.level >= r2max)
    }

    @Test fun matureEvolvesOnlyFromRegionTwo() {
        assertEquals("007", WildLevels.mature("007", 6))          // Hvozd: pořád Flori
        assertEquals("007", WildLevels.mature("007", WildLevels.MATURE_FROM - 1))
        assertEquals("009", WildLevels.mature("007", 35))         // Hlubina: Florindra, ne jelínek
        assertEquals("008", WildLevels.mature("008", WildLevels.MATURE_FROM - 1))
        assertEquals("008", WildLevels.mature("008", 15))         // Florindra až od lv 25 (vývoj na 20, docs/adr/0177)
        assertEquals("009", WildLevels.mature("008", 25))
        assertEquals("019", WildLevels.mature("019", 35))         // bez vývoje beze změny
        // nikdy neskončí u neexistujícího druhu a pod hranicí nic nemění
        SpeciesRegistry.ALL.forEach { sp ->
            (1..PokemonLevelCalc.MAX_LEVEL).forEach { lv ->
                val m = WildLevels.mature(sp.id, lv)
                assertTrue("${sp.id} lv $lv → $m", SpeciesRegistry.byId(m) != null)
                if (m != sp.id) assertTrue(lv >= WildLevels.MATURE_FROM)
            }
        }
    }

    @Test fun xpCurveKeepsFirstThirtyLevelsAndFlattensAfter() {
        assertEquals(65_500, PokemonLevelCalc.xpForLevel(30))
        val steps = (2..PokemonLevelCalc.MAX_LEVEL).map { PokemonLevelCalc.xpForLevel(it) - PokemonLevelCalc.xpForLevel(it - 1) }
        assertTrue(steps.zipWithNext().all { (a, b) -> b > a })
        assertEquals(100, (PokemonLevelCalc.xpForLevel(32) - PokemonLevelCalc.xpForLevel(31)) - (PokemonLevelCalc.xpForLevel(31) - PokemonLevelCalc.xpForLevel(30)))
        assertEquals(PokemonLevelCalc.MAX_LEVEL, PokemonLevelCalc.levelFromXp(Int.MAX_VALUE / 2))
    }
}
