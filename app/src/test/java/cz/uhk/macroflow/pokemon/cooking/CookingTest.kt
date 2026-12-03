package cz.uhk.macroflow.pokemon.cooking

import cz.uhk.macroflow.pokemon.skills.Skill
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class CookingTest {

    private fun combos(k: Int): List<Set<Spice>> {
        val all = Spice.entries
        val out = mutableListOf<Set<Spice>>()
        fun go(start: Int, acc: List<Spice>) {
            if (acc.size == k) { out += acc.toSet(); return }
            for (i in start until all.size) go(i + 1, acc + all[i])
        }
        go(0, emptyList())
        return out
    }

    @Test fun twentyFourDishesWithUniqueSpiceSets() {
        assertEquals(24, Dish.entries.size)
        assertEquals(24, Dish.entries.map { it.spices }.toSet().size)
        assertTrue(Dish.entries.all { it.tier in 1..4 })
        Dish.entries.forEach { assertEquals(it, Dish.fromCode(it.code)) }
        assertNull(Dish.fromCode(0))
    }

    @Test fun everySpiceComesFromAnotherSkill() {
        assertEquals(8, Spice.entries.map { it.source }.toSet().size)
        assertTrue(Spice.entries.none { it.source == Skill.COOKING })
        assertTrue(Spice.entries.all { it.resource.isSpice && it.chance in 0.01..0.5 })
        Spice.entries.forEach { assertEquals(it, Spice.forSkill(it.source)) }
        assertEquals(setOf(Spice.SALT, Spice.DILL), Spice.fromMask(Spice.mask(setOf(Spice.SALT, Spice.DILL))))
    }

    @Test fun saltMakesBread() {
        assertEquals(listOf(Dish.BREAD), Cooking.candidates(setOf(Spice.SALT)))
        assertEquals(Dish.BREAD, Cooking.roll(setOf(Spice.SALT)))
        assertEquals(1.0, Cooking.odds(setOf(Spice.SALT)).single().second, 1e-9)
    }

    /** Kandidáti: podmnožina vloženého koření, nejvýš o jedno koření méně → u čtyř koření nejvýš 5 jídel. */
    @Test fun candidateRule() {
        for (k in 1..4) for (c in combos(k)) {
            val cand = Cooking.candidates(c)
            assertTrue("$c → $cand", cand.size <= k + 1)
            cand.forEach { d -> assertTrue(c.containsAll(d.spices)); assertTrue(d.tier >= k - 1) }
        }
        assertEquals(setOf(Dish.BREAD, Dish.CUMIN_SOUP, Dish.PRETZEL), Cooking.candidates(setOf(Spice.SALT, Spice.CUMIN)).toSet())
        assertTrue(Cooking.candidates(emptySet()).isEmpty())
    }

    /** Každé jídlo jde objevit přesně ze svého koření a tam má největší šanci. */
    @Test fun everyDishIsDiscoverable() {
        for (d in Dish.entries) {
            val o = Cooking.odds(d.spices).toMap()
            assertTrue(d.label, (o[d] ?: 0.0) > 0.0)
            assertEquals(1.0, o.values.sum(), 1e-9)
        }
        // přesná shoda ×2 – u Sůl + Kmín je preclík (60 × 2) proti chlebu (100) a polévce (100)
        val o = Cooking.odds(setOf(Spice.SALT, Spice.CUMIN)).toMap()
        assertEquals(120.0 / 320.0, o.getValue(Dish.PRETZEL), 1e-9)
    }

    @Test fun luckFavorsRarerDishes() {
        val c = setOf(Spice.SALT, Spice.CUMIN, Spice.PEPPER)
        val plain = Cooking.odds(c).toMap().getValue(Dish.MINERS_GOULASH)
        val lucky = Cooking.odds(c, luck = 0.5).toMap().getValue(Dish.MINERS_GOULASH)
        assertTrue(lucky > plain)
        val known = setOf(Dish.PRETZEL, Dish.PEPPER_GOULASH)
        assertEquals(Cooking.odds(c).toMap().getValue(Dish.MINERS_GOULASH), Cooking.newChance(c, known), 1e-9)
    }

    @Test fun costAndTimeGrowWithSpices() {
        assertEquals(listOf(1, 2, 4, 8), (1..4).map { Cooking.costEach(it) })
        assertEquals(listOf(600L, 1800L, 5400L, 14400L), (1..4).map { Cooking.discoverSeconds(it) })
        assertEquals(500L, Cooking.discoverSeconds(1, speed = 0.2))
        assertTrue(Cooking.discoverXp(Dish.HERO_FEAST, true) > Cooking.discoverXp(Dish.PRETZEL, true))
        assertTrue(Cooking.discoverXp(Dish.BREAD, false) < Cooking.discoverXp(Dish.BREAD, true))
    }

    @Test fun stationTimer() {
        val s = Cooking.Station(0, Cooking.Mode.DISCOVER, Spice.SALT.bit, Dish.BREAD.code, since = 1000, seconds = 600)
        assertEquals(300, s.remaining(1300))
        assertEquals(0.5f, s.progress(1300), 1e-6f)
        assertTrue(!s.done(1599) && s.done(1600))
        assertEquals(setOf(Spice.SALT), s.chosen)
    }

    @Test fun spiceRollsAreRoughlyTheChance() {
        val n = Cooking.rollSpices(Spice.SALT, 5000, 0.0, Random(7))
        assertTrue("$n", n in 150..260)                                  // 4 % z 5000 = 200
        assertTrue(Cooking.rollSpices(Spice.SALT, 5000, 1.0, Random(7)) > n)
        assertEquals(0, Cooking.rollSpices(Spice.SALT, 0))
    }

    @Test fun stationLevels() {
        assertEquals(Cooking.MAX_STATIONS, Cooking.STATION_LEVEL.size)
        assertTrue(Cooking.STATION_LEVEL.toList().zipWithNext().all { (a, b) -> a < b })
    }
}
