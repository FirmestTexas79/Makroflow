package cz.uhk.macroflow.pokemon.daily

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class DailyRewardsTest {

    private val goals = listOf("makra" to true, "check-in" to true, "voda" to false, "trénink" to true, "jídla" to false, "kroky" to true)
    private fun input(ranked: Int = 3, ghosts: Int = 1, spar: Int = 0, party: Boolean = true, raid: Int = 1, trained: Boolean = false,
                      mon: Boolean = true, g: List<Pair<String, Boolean>> = goals) =
        DailyRewards.Input(mon, ranked, 5, ghosts, 3, spar, 3, party, raid, 2, 1, trained, g)

    private fun List<DailyRewards.Row>.of(k: DailyRewards.Kind) = first { it.kind == k }

    @Test fun pocitadlaAZbytky() {
        val r = DailyRewards.rows(input())
        assertEquals("3 / 5", r.of(DailyRewards.Kind.RANKED).count)
        assertTrue(r.of(DailyRewards.Kind.RANKED).note.contains("2 výhry"))
        assertEquals("1 / 3", r.of(DailyRewards.Kind.GHOSTS).count)
        assertTrue(r.of(DailyRewards.Kind.SPARRING).note.contains("3×"))
        assertEquals("1 / 2", r.of(DailyRewards.Kind.RAID).count)
        assertTrue(r.of(DailyRewards.Kind.RAID).note.contains("trénink dnes přidá 1"))
        assertEquals("4 / 6", r.of(DailyRewards.Kind.GOALS).count)
        assertEquals("Chybí: voda, jídla", r.of(DailyRewards.Kind.GOALS).note)
        assertTrue(r.none { it.exhausted })
    }

    @Test fun vycerpaneLimity() {
        val r = DailyRewards.rows(input(ranked = 7, ghosts = 3, spar = 3, raid = 3, trained = true, g = goals.map { it.first to true }))
        assertEquals("5 / 5", r.of(DailyRewards.Kind.RANKED).count)
        assertTrue(r.all { it.exhausted })
        assertEquals("3 / 3", r.of(DailyRewards.Kind.RAID).count)
        assertEquals("Všechny cíle dnes splněné", r.of(DailyRewards.Kind.GOALS).note)
    }

    @Test fun najezdBezTreninkuNeniVycerpany() {
        val r = DailyRewards.rows(input(raid = 2, trained = false)).of(DailyRewards.Kind.RAID)
        assertFalse(r.exhausted)
        assertTrue(r.note, r.note.contains("trénink dnes přidá ještě 1"))
    }

    @Test fun bezMakromonaABezParty() {
        val r = DailyRewards.rows(input(mon = false, party = false))
        assertTrue(r.of(DailyRewards.Kind.RANKED).locked)
        assertTrue(r.of(DailyRewards.Kind.SPARRING).locked)
        assertEquals("–", r.of(DailyRewards.Kind.RAID).count)
        assertFalse(r.of(DailyRewards.Kind.RAID).locked)  // klepnutí otevře partu
        assertTrue(r.of(DailyRewards.Kind.RAID).note.contains("partou"))
    }

    @Test fun paticka() {
        assertEquals("Dnes zatím nic získáno", DailyRewards.footer(0, 0))
        assertEquals("Dnes získáno: 145 mincí a 38 XP", DailyRewards.footer(145, 38))
        assertEquals("Dnes získáno: 3 mince a 0 XP", DailyRewards.footer(3, 0))
        assertEquals("7 h 48 min", DailyRewards.resetIn(LocalDateTime.of(2026, 12, 18, 16, 12)))
    }

    @Test fun soucetDne() {
        val d1 = LocalDate.of(2026, 12, 17); val d2 = d1.plusDays(1)
        var (cur, prev) = DailyTally.add(null, null, d1, 25, 0)
        DailyTally.add(cur, prev, d1, 10, 8).let { cur = it.first; prev = it.second }
        assertEquals(DailyTally.Day("2026-12-17", 35, 8), DailyTally.today(cur, d1))
        assertNull(DailyTally.lastDay(cur, prev, d1))
        // nový den: dnešek zatím nula, ale včerejšek je k dispozici pro zprávu i před prvním zápisem
        assertEquals(0, DailyTally.today(cur, d2).coins)
        assertEquals(35, DailyTally.lastDay(cur, prev, d2)!!.coins)
        DailyTally.add(cur, prev, d2, 5, 0).let { cur = it.first; prev = it.second }
        assertEquals("2026-12-17|35|8", prev)
        assertEquals(35, DailyTally.lastDay(cur, prev, d2)!!.coins)
        assertEquals("Včera: 35 mincí a 8 XP. Denní limity jsou zase na začátku.", DailyTally.recap(DailyTally.lastDay(cur, prev, d2)!!, d2))
    }

    @Test fun prazdnyDenNeprepiseMinuly() {
        val d1 = LocalDate.of(2026, 12, 15); val d3 = d1.plusDays(3)
        val (cur, prev) = DailyTally.add(null, null, d1, 40, 12)
        // 16. 12. se otevřelo jen s nulou (např. XP 0) – den bez zisku minulý den nepřepíše
        val (cur2, prev2) = DailyTally.add(cur, prev, d1.plusDays(1), 0, 0)
        val (cur3, prev3) = DailyTally.add(cur2, prev2, d3, 1, 0)
        assertEquals("2026-12-15|40|12", prev3)
        assertEquals("Minule (15. 12.): 40 mincí a 12 XP. Denní limity jsou zase na začátku.",
            DailyTally.recap(DailyTally.lastDay(cur3, prev3, d3)!!, d3))
        assertNull(DailyTally.parse("nesmysl"))
    }
}
