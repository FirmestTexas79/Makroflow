package cz.uhk.macroflow.pokemon.alchemy

import cz.uhk.macroflow.pokemon.MakromonType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class AlchemyTest {
    private val life = Alchemy.Life()
    private fun shelf(vararg t: Int) = List(Alchemy.MAX_SLOTS) { t.getOrElse(it) { 0 } }

    @Test
    fun twentyTiersWithNames() {
        assertEquals(Alchemy.TIERS, Alchemy.NAMES.size)
        assertEquals("Elixír mudrců", Alchemy.name(20))
        assertEquals(1.0, Alchemy.rate(1), 1e-9)
        assertEquals(2.0.let { Math.pow(it, 19.0) }, Alchemy.rate(20), 1e-3)
    }

    @Test
    fun brewingPlacesFlasksUntilShelfIsFull() {
        var st = Alchemy.State()
        val t = Alchemy.tick(st, Alchemy.BASE_BREW_S * 3 + 0.1, life)
        assertEquals(3, t.brewed)
        assertEquals(3, t.st.shelf.count { it == 1 })
        st = st.copy(shelf = shelf(*IntArray(Alchemy.BASE_SLOTS) { 1 }))
        val full = Alchemy.tick(st, 100.0, life)
        assertEquals(0, full.brewed)
        assertEquals(1.0, full.st.brew, 1e-9)                          // kotel čeká, dokud se neuvolní místo
    }

    @Test
    fun pourMergesSameMovesAndSwaps() {
        val st = Alchemy.State(shelf = shelf(3, 3, 5))
        val m = Alchemy.pour(st, 0, 1, Random(1)) as Alchemy.Pour.Merged
        assertEquals(4, m.tier); assertEquals(listOf(0, 4, 5), m.st.shelf.take(3))
        val mv = Alchemy.pour(st, 2, 4) as Alchemy.Pour.Moved
        assertEquals(5, mv.st.shelf[4]); assertEquals(0, mv.st.shelf[2])
        val sw = Alchemy.pour(st, 0, 2) as Alchemy.Pour.Moved
        assertEquals(5, sw.st.shelf[0]); assertEquals(3, sw.st.shelf[2])
        assertEquals(Alchemy.Pour.Nothing, Alchemy.pour(st, 3, 0))      // prázdné místo nic nenalije
        assertEquals(Alchemy.Pour.Nothing, Alchemy.pour(st, 0, Alchemy.BASE_SLOTS + 2))   // mimo polici
    }

    @Test
    fun twoElixirsOfSagesMakeElixirOfLifeOnce() {
        val st = Alchemy.State(shelf = shelf(20, 20))
        val e = Alchemy.pour(st, 0, 1) as Alchemy.Pour.Elixir
        assertTrue(e.st.elixir)
        assertEquals(0, e.st.shelf.count { it > 0 })
        assertEquals(Alchemy.Pour.Nothing, Alchemy.pour(st.copy(elixir = true), 0, 1))
        assertNull(Alchemy.autoMerge(st))                                // učeň Elixíry mudrců neslévá
    }

    @Test
    fun doubleDistillationIsCapped() {
        assertEquals(0.0, Alchemy.doubleChance(0), 1e-9)
        assertTrue(Alchemy.doubleChance(10_000) < 0.15)
    }

    @Test
    fun apprenticeMergesLowestPair() {
        val st = Alchemy.State(shelf = shelf(4, 2, 4, 2), levels = List(Alchemy.Up.entries.size) { if (it == Alchemy.Up.APPRENTICE.ordinal) 1 else 0 })
        val (next, at) = Alchemy.autoMerge(st, Random(3))!!
        assertTrue(next.shelf[at] == 3 || next.shelf[at] == 4)
        assertEquals(2, next.shelf.count { it == 4 })
        val t = Alchemy.tick(st.copy(apprentice = 0.1), 0.2, life, Random(3))
        assertEquals(1, t.merged.size)
    }

    @Test
    fun productionIsSumOfFlasksTimesMultiplier() {
        val st = Alchemy.State(shelf = shelf(1, 2, 3))
        assertEquals(1.0 + 2 + 4, Alchemy.perSecond(st, life), 1e-9)
        val cat = st.copy(levels = List(Alchemy.Up.entries.size) { if (it == Alchemy.Up.CATALYST.ordinal) 5 else 0 })
        assertEquals(7.0 * 1.5, Alchemy.perSecond(cat, life), 1e-9)
        assertEquals(70.0, Alchemy.perSecond(st.copy(reborns = 1), life), 1e-9)     // Kámen mudrců ×10
        // jen použitelná místa (lahvička za hranou police se nepočítá)
        val beyond = Alchemy.State(shelf = List(Alchemy.MAX_SLOTS) { if (it == Alchemy.MAX_SLOTS - 1) 5 else 0 })
        assertEquals(0.0, Alchemy.perSecond(beyond, life), 1e-9)
    }

    @Test
    fun unlockingAndShelfLimit() {
        val st = Alchemy.State(esence = 1e12)
        assertNull(Alchemy.buy(st, Alchemy.Up.SHELF))
        val open = st.copy(earned = 1e12)
        val (all, n) = Alchemy.buyMax(open, Alchemy.Up.SHELF)
        assertEquals(Alchemy.MAX_SLOTS - Alchemy.BASE_SLOTS, n)
        assertEquals(Alchemy.MAX_SLOTS, Alchemy.slots(all))
        val (tier, k) = Alchemy.buyMax(open.copy(esence = 1e30), Alchemy.Up.TIER)
        assertEquals(4, k); assertEquals(5, Alchemy.brewTier(tier))
        assertEquals(7, Alchemy.brewTier(tier.copy(reborns = 3)))      // Ouroboros +2
    }

    @Test
    fun offlineBrewsIntoFreeSlotsAndEarnsFraction() {
        val st = Alchemy.State(shelf = shelf(3))
        val (next, gain) = Alchemy.offline(st, life, 3_600_000L)
        assertEquals(4.0 * 3600 * 0.1, gain, 1e-6)
        assertEquals(Alchemy.BASE_SLOTS, next.shelf.count { it > 0 })
        val (_, capped) = Alchemy.offline(st, life, 72 * 3_600_000L)
        assertEquals(4.0 * 24 * 3600 * 0.1, capped, 1e-6)
    }

    @Test
    fun rebornKeepsPassivesAndElixir() {
        val st = Alchemy.State(esence = 2e10, passives = mapOf("olej" to 1), elixir = true, shelf = shelf(9, 9))
        assertTrue(Alchemy.canReborn(st))
        val r = Alchemy.reborn(st)!!
        assertEquals(1, r.reborns); assertEquals(0.0, r.esence, 0.0)
        assertEquals(mapOf("olej" to 1), r.passives); assertTrue(r.elixir)
        assertEquals(0, r.shelf.count { it > 0 })
        assertEquals(listOf(Alchemy.Relic.STONE), Alchemy.relics(r))
        assertFalse(Alchemy.canReborn(r))
    }

    @Test
    fun bonusesSumAndCapAndAlembicDoubles() {
        val st = Alchemy.State(passives = mapOf("olej" to 1, "ochrana" to 5, "odvar" to 1, "velmistr" to 5))
        val b = Alchemy.bonuses(st)
        assertEquals(0.9, b.damageMult(MakromonType.WATER), 1e-9)
        assertEquals(0.25, b.ward, 1e-9)
        assertEquals(0.20, b.xp, 1e-9)
        val b2 = Alchemy.bonuses(st.copy(reborns = 2))
        assertEquals(0.50, b2.ward, 1e-9)
        assertEquals(0.40, b2.xp, 1e-9)
        assertEquals(0.8, b2.damageMult(MakromonType.WATER), 1e-9)
        assertEquals(1.0, b2.damageMult(MakromonType.FIRE), 1e-9)
    }

    @Test
    fun passivesUseRegionTwoResources() {
        // region 2 + kořeny z Hlubiny (docs/adr/0147) v kruzích II a III
        val region2 = setOf("fruit_", "fish_", "dig_", "herb_", "root_")
        Alchemy.Passive.entries.flatMap { it.materials.keys }.forEach { r -> assertTrue(r.itemId, region2.any { r.itemId.startsWith(it) }) }
        assertEquals(39, Alchemy.Passive.entries.size)
    }

    @Test
    fun ringsDoubleTheForge() {
        val forge = cz.uhk.macroflow.pokemon.forge.Forge.Passive.entries.groupingBy { it.ring }.eachCount()
        val alch = Alchemy.Passive.entries.groupingBy { it.ring }.eachCount()
        (1..3).forEach { assertEquals(2 * forge[it]!!, alch[it]) }                     // dvakrát víc bonusů v každém kruhu
        assertEquals(Alchemy.Passive.entries.size, Alchemy.Passive.entries.map { it.id }.toSet().size)
        assertEquals((12..50).toList(), Alchemy.Passive.entries.map { it.icon })      // ikony jdou za sebou v atlasu
        val p = Alchemy.Passive.FURY
        assertFalse(Alchemy.ringOpen(Alchemy.State(), p)); assertTrue(Alchemy.ringOpen(Alchemy.State(reborns = 1), p))
        assertFalse(Alchemy.ringOpen(Alchemy.State(reborns = 2), Alchemy.Passive.PHOENIX))
    }

    @Test
    fun ringBonusesAndCaps() {
        val st = Alchemy.State(reborns = 3, passives = mapOf("zurivost" to 5, "titani" to 1, "bdelost" to 1, "cepel" to 1, "krev" to 1,
            "fenix" to 1, "olej" to 1, "mlha" to 1, "dilo" to 1, "regen" to 1))
        val b = Alchemy.bonuses(st)
        assertEquals(Alchemy.ATTACK_CAP, b.attack, 1e-9)                                  // (0,30 + 0,20) × 2 → strop
        assertEquals(0.9, b.wardFor(cz.uhk.macroflow.pokemon.status.EffectKind.SLEEP), 1e-9)
        assertEquals(0.40, b.onHit[cz.uhk.macroflow.pokemon.status.EffectKind.POISON]!!, 1e-9)
        assertEquals(0.40, b.lifesteal, 1e-9); assertEquals(0.5, b.revive, 1e-9); assertEquals(0.08, b.regen, 1e-9)
        assertEquals(1 - 0.60, b.damageMult(MakromonType.WATER), 1e-9)                    // (0,1 + 0,2) × 2 × 2 → strop 60 %
    }

    @Test
    fun shelfEncodingRoundTrips() {
        val s = shelf(1, 0, 20, 7)
        assertEquals(s, Alchemy.decodeShelf(Alchemy.encodeShelf(s)))
        assertEquals(List(Alchemy.MAX_SLOTS) { 0 }, Alchemy.decodeShelf(null))
    }

    @Test
    fun currencyFormatting() {
        assertEquals("esence", Alchemy.amount(12.0).first.label)
        assertEquals("12 345", Alchemy.amount(12_345.0).second)
        assertEquals(Alchemy.Coin.SILVER, Alchemy.amount(2e8).first)
        assertNotNull(Alchemy.rebornCost(Alchemy.State()))
    }
}
