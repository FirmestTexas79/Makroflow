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

    @Test fun dishesHaveUniqueSpiceSets() {
        assertEquals(37, Dish.entries.size)
        assertEquals(Dish.entries.size, Dish.entries.map { it.spices }.toSet().size)
        assertEquals(1, Dish.BREAD.code)                                      // kódy jsou uložené – staré jídla drží místo
        assertTrue(Dish.entries.all { it.tier in 1..4 })
        Dish.entries.forEach { assertEquals(it, Dish.fromCode(it.code)) }
        assertNull(Dish.fromCode(0))
    }

    /** Každé povolání má vlastní skupinu: jedno běžné a jedno vzácné koření, jinde nepadají. */
    @Test fun everySkillHasItsOwnSpicePool() {
        val skills = Spice.entries.map { it.source }.toSet()
        assertEquals(9, skills.size)
        assertTrue(Skill.COOKING !in skills)
        for (sk in skills) {
            val pool = Spice.forSkill(sk)
            assertEquals(sk.label, 2, pool.size)
            assertEquals(1, pool.count { it.rare })
            val (rare, basic) = pool.first { it.rare } to pool.first { !it.rare }
            assertEquals(basic.timed, rare.timed)
            if (basic.timed) assertTrue(rare.perHour < basic.perHour) else assertTrue(rare.chance < basic.chance)
        }
        assertTrue(Spice.entries.all { it.resource.isSpice })
        // Pěstování a Archeologie za kus, ostatní podle času sběru
        assertTrue(Spice.entries.filter { it.source == Skill.HARVESTING || it.source == Skill.ARCHAEOLOGY }.all { !it.timed && it.chance in 0.01..0.5 })
        assertTrue(Spice.entries.filter { it.source != Skill.HARVESTING && it.source != Skill.ARCHAEOLOGY }.all { it.timed && it.perHour in 0.1..3.0 })
        assertEquals(listOf(Spice.SALT, Spice.CUMIN, Spice.PEPPER).map { it.source }.toSet(), setOf(Skill.MINING, Skill.HARVESTING, Skill.LOGGING))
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

    /** Každé běžné koření má svoje jídlo z jednoho koření; vzácné jen v kombinacích; každé koření je v nějakém jídle. */
    @Test fun spicesAndDishes() {
        Spice.entries.filter { !it.rare }.forEach { s -> assertTrue(s.label, Dish.entries.any { it.spices == setOf(s) }) }
        Spice.entries.filter { it.rare }.forEach { s ->
            assertTrue(s.label, Dish.entries.none { it.spices == setOf(s) })
            assertTrue(s.label, Dish.entries.any { s in it.spices })
        }
        // první kombinace ze soli, pepře a kmínu
        assertTrue(Cooking.candidates(setOf(Spice.SALT, Spice.PEPPER, Spice.CUMIN)).contains(Dish.MINERS_GOULASH))
        assertTrue(Cooking.candidates(setOf(Spice.CUMIN, Spice.PEPPER)).contains(Dish.FARM_SAUSAGE))
    }

    @Test fun stationUpgrades() {
        for (u in Cooking.Upgrade.entries) {
            val costs = (0 until Cooking.MAX_UPGRADE).map { u.cost(it) }
            assertTrue(costs.all { it.size in 2..3 })
            assertTrue(costs.take(5).all { c -> c.keys.none { it.rare } })
            assertTrue(costs.drop(5).all { c -> c.keys.count { it.rare } == 1 })
            assertTrue(u.cost(Cooking.MAX_UPGRADE).isEmpty())
            assertEquals(0.0, u.bonus(0), 1e-9)
            assertEquals(u.per * Cooking.MAX_UPGRADE, u.bonus(99), 1e-9)
            // přes všech 10 levelů se spotřebuje každé běžné koření
            assertEquals(Spice.entries.count { !it.rare }, costs.flatMap { it.keys }.filter { !it.rare }.toSet().size)
        }
        assertEquals(mapOf(Spice.SALT to 5, Spice.CUMIN to 5), Cooking.Upgrade.FIRE.cost(0))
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
        val known = setOf(Dish.PRETZEL, Dish.PEPPER_GOULASH, Dish.FARM_SAUSAGE)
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
        // sůl podle času: 2 ks za hodinu → 1000 kusů po 6 min (100 h) ≈ 200 soli
        val n = Cooking.rollSpices(Spice.SALT, 1000, 0.0, Random(7), secPerPiece = 360)
        assertTrue("$n", n in 160..240)
        // pomalé místo nedá méně koření za hodinu než rychlé: 100 h po 12 min (500 kusů)
        val slow = Cooking.rollSpices(Spice.SALT, 500, 0.0, Random(9), secPerPiece = 720)
        assertTrue("$slow", slow in 160..240)
        assertTrue(Cooking.rollSpices(Spice.SALT, 1000, 1.0, Random(7), secPerPiece = 360) > n)
        assertEquals(0, Cooking.rollSpices(Spice.SALT, 0, secPerPiece = 360))
        // kmín za bobuli 15 %
        val c = Cooking.rollSpices(Spice.CUMIN, 2000, 0.0, Random(3))
        assertTrue("$c", c in 250..350)
    }

    @Test fun stationLevels() {
        assertEquals(Cooking.MAX_STATIONS, Cooking.STATION_LEVEL.size)
        assertTrue(Cooking.STATION_LEVEL.toList().zipWithNext().all { (a, b) -> a < b })
    }

    @Test fun portionsAndRanks() {
        assertEquals(8, Cooking.portionsToRank(1))
        assertTrue(Cooking.portionsToRank(29) in 500..580)
        assertEquals(120L, Cooking.portionSeconds(Dish.BREAD, 1))
        assertEquals(360L, Cooking.portionSeconds(Dish.HERO_FEAST, 1))
        assertTrue(Cooking.portionSeconds(Dish.BREAD, 30) in 270L..300L)                // rank 30 ≈ 2,4×
        assertEquals(60L, Cooking.portionSeconds(Dish.BREAD, 1, speed = 1.0))
        // AFK strop: 5 h s porcí po 2 min a stropem 4 h → 120 porcí
        assertEquals(120, Cooking.portionsDone(5 * 3600L, 120, 4 * 3600L))
        assertEquals(0, Cooking.portionsDone(-5, 120, 3600))
        val cost = Cooking.rankUpCost(Dish.MINERS_GOULASH, 1)
        assertEquals(setOf(cz.uhk.macroflow.pokemon.skills.Resource.FLOUR, cz.uhk.macroflow.pokemon.skills.Resource.ORE_COPPER,
            cz.uhk.macroflow.pokemon.skills.Resource.BERRY_GREEN, cz.uhk.macroflow.pokemon.skills.Resource.LOG_OAK), cost.keys)
        assertTrue(Cooking.rankUpCost(Dish.BREAD, 20).values.all { it > Cooking.rankUpCost(Dish.BREAD, 1).values.max() })
        assertTrue(Spice.entries.none { it.ingredient.isSpice || it.ingredient == cz.uhk.macroflow.pokemon.skills.Resource.FLOUR })
        assertTrue(Cooking.portionXp(Dish.HERO_FEAST) > Cooking.portionXp(Dish.BREAD))
    }

    @Test fun stationShop() {
        assertEquals(Cooking.MAX_STATIONS, Cooking.STATION_COINS.size)
        assertTrue(Cooking.STATION_COINS.toList().zipWithNext().all { (a, b) -> a < b })
        assertTrue((1 until Cooking.MAX_STATIONS).all { Cooking.stationCost(it).values.all { n -> n > 0 } })
        assertEquals(3, Cooking.Upgrade.entries.size)
    }

    /** Vaření v měřítku příjmu (audit ekonomiky, docs/adr/0200): ~300 mincí denně u hráče, který vše zapisuje. */
    @Test fun cookingFitsIncome() {
        // stanice vařící 12 h chleba (rank 1) sní nejvýš ~1,5 dne příjmu
        val portions = Cooking.portionsDone(12 * 3600L, Cooking.portionSeconds(Dish.BREAD, 1), 12 * 3600L)
        assertTrue("${portions * Cooking.FLOUR_PRICE}", portions * Cooking.FLOUR_PRICE <= 450)
        // všechny stanice dohromady nejvýš ~2 měsíce příjmu
        assertTrue("${Cooking.STATION_COINS.sum()}", Cooking.STATION_COINS.sum() <= 21_000)
    }

    @Test fun dishBonuses() {
        assertTrue(Dish.entries.all { it.boosts.isNotEmpty() })
        val b = Cooking.bonuses(mapOf(Dish.BREAD to 10, Dish.PRETZEL to 30, Dish.FISHERS_POT to 30, Dish.ANCIENT_DISH to 0))
        assertEquals(0.10, b.of(Boost.MON_XP), 1e-9)
        assertEquals(0.30, b.of(Boost.XP, Skill.MINING), 1e-9)
        assertEquals(6, b.hours(Boost.AFK_ALL))
        assertEquals(0.0, b.of(Boost.ATTACK), 1e-9)
        // Královská hostina rank 20 = +10 % ke všem ostatním
        val k = Cooking.bonuses(mapOf(Dish.BREAD to 10, Dish.KINGS_FEAST to 20))
        assertEquals(0.11, k.of(Boost.MON_XP), 1e-9)
        assertEquals(0.0, k.of(Boost.ALL_DISHES), 1e-9)
        assertEquals("+30 % XP Těžby", Cooking.boostText(Dish.PRETZEL, 30))
        assertEquals("+6 h AFK hodiny sběru", Cooking.boostText(Dish.FISHERS_POT, 30))
        // zapojení do dovedností
        val st = cz.uhk.macroflow.pokemon.skills.SkillState(cook = b)
        val base = cz.uhk.macroflow.pokemon.skills.SkillState()
        assertTrue(st.xpMultiplier(Skill.MINING) > base.xpMultiplier(Skill.MINING))
        assertEquals(6, st.afkCapHours(Skill.FISHING) - base.afkCapHours(Skill.FISHING))
        assertEquals(0, st.afkCapHours(Skill.COOKING) - base.afkCapHours(Skill.COOKING))
    }

    @Test fun timerText() {
        assertEquals("9:41", Cooking.timer(581))
        assertEquals("0:07", Cooking.timer(7))
        assertEquals("1:05:09", Cooking.timer(3909))
        assertEquals("0:00", Cooking.timer(-3))
    }
}
