package cz.uhk.macroflow.pokemon.party

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import kotlin.random.Random

class PartyScoreTest {

    private fun day(
        kcal: Double = 2300.0, protein: Double = 150.0, planned: Boolean = true, done: Boolean = true, cardio: Double = 0.0,
        steps: Int = 8000, water: Int = 2500, ritual: Boolean = true, sleep: Double? = null
    ) = PartyScore.DayInput(kcal, 2300.0, protein, 150.0, planned, done, cardio, steps, 8000, water, 2500, ritual, sleep)

    @Test fun `perfektni den bez kardia a spanku`() {
        val p = PartyScore.day(day())
        assertEquals(5 + 4 + 3 + 0 + 3 + 2 + 1, p.base)
        assertEquals(18, p.total)
    }

    @Test fun `maximum je 20 a spanek jen doplni chybejici body`() {
        assertEquals(20, PartyScore.DAY_MAX)
        assertEquals(20, PartyScore.day(day(cardio = 25.0, sleep = 8.0)).total)        // 20 + 2 → strop 20
        assertEquals(20, PartyScore.day(day(sleep = 7.5)).total)                       // 18 + 2
        assertEquals(19, PartyScore.day(day(sleep = 6.5)).total)                       // 18 + 1
    }

    @Test fun `energie je plna v pasmu 10 procent a nula za 30 procenty`() {
        assertEquals(5, PartyScore.energy(2100.0, 2300.0))
        assertEquals(5, PartyScore.energy(2530.0, 2300.0))
        assertEquals(0, PartyScore.energy(1500.0, 2300.0))   // hladovění se neodměňuje
        assertEquals(0, PartyScore.energy(3100.0, 2300.0))
        assertEquals(2, PartyScore.energy(1840.0, 2300.0))   // −20 %
        assertEquals(0, PartyScore.energy(0.0, 2300.0))      // nic nezapsáno
    }

    @Test fun `bilkoviny od poloviny cile, nad cil uz nic`() {
        assertEquals(0, PartyScore.protein(70.0, 150.0))
        assertEquals(2, PartyScore.protein(110.0, 150.0))
        assertEquals(4, PartyScore.protein(143.0, 150.0))
        assertEquals(4, PartyScore.protein(300.0, 150.0))
    }

    @Test fun `den volna v planu dava body za silovy trenink`() {
        assertEquals(3, PartyScore.strength(planned = false, done = false))
        assertEquals(0, PartyScore.strength(planned = true, done = false))
        assertEquals(3, PartyScore.strength(planned = true, done = true))
    }

    @Test fun `kroky voda a kardio po stupnich`() {
        assertEquals(listOf(0, 1, 2, 3), listOf(2000, 3000, 6000, 8000).map { PartyScore.steps(it, 8000) })
        assertEquals(listOf(0, 1, 2), listOf(1000, 1600, 2500).map { PartyScore.water(it, 2500) })
        assertEquals(listOf(0, 1, 2), listOf(5.0, 12.0, 30.0).map { PartyScore.cardio(it) })
    }

    @Test fun `idealni kroky z profilu`() {
        assertEquals(8000, PartyScore.idealSteps(22, "MAINTAIN"))
        assertEquals(10000, PartyScore.idealSteps(30, "CUT"))
        assertEquals(7000, PartyScore.idealSteps(65, "BULK"))
    }

    @Test fun `tyden je pondeli az nedele`() {
        val sat = LocalDate.of(2026, 12, 12)
        assertEquals("2026-W50", PartyWeek.key(sat))
        assertEquals(LocalDate.of(2026, 12, 7), PartyWeek.monday(sat))
        assertEquals(LocalDate.of(2026, 12, 13), PartyWeek.days(sat).last())
        assertEquals("2027-W01", PartyWeek.key(LocalDate.of(2027, 1, 4)))
    }

    private val mon = LocalDate.of(2026, 12, 7)
    private fun full(uid: String, pts: Int, joined: LocalDate = mon, paused: Set<String> = emptySet()) =
        PartyEval.Member(uid, uid, PartyWeek.days(mon).associate { it.toString() to pts }, joined, paused)

    @Test fun `rank z procenta maxima party`() {
        val sun = mon.plusDays(6)
        assertEquals(PartyRank.GOLD, PartyEval.party(listOf(full("a", 18), full("b", 17)), mon, sun).rank)
        assertEquals(PartyRank.SILVER, PartyEval.party(listOf(full("a", 18), full("b", 11)), mon, sun).rank)
        assertEquals(PartyRank.BRONZE, PartyEval.party(listOf(full("a", 12), full("b", 9)), mon, sun).rank)
        assertEquals(PartyRank.NONE, PartyEval.party(listOf(full("a", 5)), mon, sun).rank)
    }

    @Test fun `pripojeni v pulce tydne a pauza snizi maximum`() {
        val sun = mon.plusDays(6)
        val late = full("b", 20, joined = mon.plusDays(4))            // pá–ne = 3 dny
        assertEquals(60, PartyEval.memberMax(late, PartyWeek.days(mon), sun))
        val sick = full("c", 20, paused = setOf(mon.toString(), mon.plusDays(1).toString()))
        assertEquals(100, PartyEval.memberMax(sick, PartyWeek.days(mon), sun))
        assertEquals(1.0, PartyEval.party(listOf(late, sick), mon, sun).share, 1e-9)
    }

    @Test fun `cerny pasazer truhlu nedostane`() {
        val party = listOf(full("a", 20), full("b", 20), full("lazy", 3))
        assertEquals(PartyRank.SILVER, PartyEval.chestFor("a", party, mon))   // 43 z 60 = 72 %
        assertEquals(PartyRank.NONE, PartyEval.chestFor("lazy", party, mon))
    }

    @Test fun `kaskada nikdy neni prazdna a sedi s pravdepodobnostmi`() {
        val rng = Random(7)
        val n = 200_000
        val counts = HashMap<Chest.Tier, Int>()
        repeat(n) { val t = Chest.rollTier(PartyRank.GOLD, rng); counts[t] = (counts[t] ?: 0) + 1 }
        for (t in Chest.Tier.entries) assertEquals(Chest.probability(PartyRank.GOLD, t), (counts[t] ?: 0).toDouble() / n, 0.004)
        assertEquals(1.0, Chest.Tier.entries.sumOf { Chest.probability(PartyRank.BRONZE, it) }, 1e-9)
        assertTrue(Chest.probability(PartyRank.GOLD, Chest.Tier.LEGENDARY) > Chest.probability(PartyRank.BRONZE, Chest.Tier.LEGENDARY))
    }

    @Test fun `truhla ma garantovany obsah a legendarni duplikat jde na mince`() {
        assertEquals(null, Chest.open(PartyRank.NONE, emptyList()))
        val rngLegend = object : Random() { override fun nextBits(bitCount: Int) = 0 }   // vždy nejnižší hod = legendární
        val loot = Chest.open(PartyRank.BRONZE, emptyList(), rngLegend)!!
        assertEquals(Chest.Tier.LEGENDARY, loot.tier)
        assertEquals(Chest.Line(Chest.COINS, Chest.DUPLICATE_COINS), loot.roll)
        assertEquals("poke_ball", loot.guaranteed.first().itemId)
        val hat = Chest.open(PartyRank.GOLD, listOf("hat_tophat"), rngLegend)!!
        assertEquals(Chest.Line("hat_tophat", 1), hat.roll)
    }

    @Test fun `odpocet do pondelni pulnoci`() {
        // sobota 12. 12. 2026 12:50:18 → pondělí 14. 12. 0:00
        assertEquals("1 d 11:09:42", PartyWeek.countdown(java.time.LocalDateTime.of(2026, 12, 12, 12, 50, 18)))
        assertEquals("00:00:01", PartyWeek.countdown(java.time.LocalDateTime.of(2026, 12, 13, 23, 59, 59)))
        assertEquals("7 d 00:00:00", PartyWeek.countdown(java.time.LocalDateTime.of(2026, 12, 14, 0, 0, 0)))
    }
}
