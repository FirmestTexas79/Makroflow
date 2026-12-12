package cz.uhk.macroflow.pokemon.raid

import cz.uhk.macroflow.pokemon.BattleFactory
import cz.uhk.macroflow.pokemon.Makromon
import cz.uhk.macroflow.pokemon.trainer.TrainerMon
import cz.uhk.macroflow.pokemon.trainer.Trainers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import kotlin.random.Random

class RaidTest {

    private fun mon(id: String, level: Int): Makromon = Trainers.toBattle(TrainerMon(id, level))

    @Test fun `boss se strida po tydnech`() {
        val bosses = (0L until 4L).map { Raid.bossFor(LocalDate.of(2026, 12, 7).plusWeeks(it)) }.toSet()
        assertEquals(RaidBoss.entries.toSet(), bosses)
        assertEquals(Raid.bossFor(LocalDate.of(2026, 12, 7)), Raid.bossFor(LocalDate.of(2026, 12, 13)))   // celý týden stejný
    }

    @Test fun `hp party roste s cleny, aspon dva`() {
        assertEquals(6000, Raid.maxHp(1))
        assertEquals(6000, Raid.maxHp(2))
        assertEquals(15000, Raid.maxHp(5))
    }

    @Test fun `faze podle zbyvajiciho hp`() {
        assertEquals(0, Raid.phase(10000, 10000))
        assertEquals(1, Raid.phase(7500, 10000))
        assertEquals(2, Raid.phase(5000, 10000))
        assertEquals(3, Raid.phase(2500, 10000))
        assertEquals(3, Raid.phase(0, 10000))
    }

    @Test fun `pokusy 2 denne plus 1 za trenink`() {
        assertEquals(2, Raid.attemptsToday(false))
        assertEquals(3, Raid.attemptsToday(true))
    }

    @Test fun `jednotky z tela a strop 1000`() {
        assertEquals(500, Raid.units(50, 100))
        assertEquals(1000, Raid.units(500, 100))
        assertEquals(0, Raid.units(10, 0))
    }

    @Test fun `telo bosse se zvetsuje s poctem bojovniku a levelem`() {
        val solo = Raid.body(RaidBoss.IGNILEO, 20, 1)
        val party = Raid.body(RaidBoss.IGNILEO, 20, 4)
        assertEquals(23, solo.level)
        assertTrue(party.maxHp > solo.maxHp * 2)
        assertTrue(Raid.body(RaidBoss.IGNILEO, 50, 1).maxHp > solo.maxHp)
    }

    @Test fun `pokus vzdy skonci a jednotky sedi se zranenim`() {
        repeat(40) { seed ->
            val f = RaidFight(RaidBoss.entries[seed % 3], listOf(mon("001", 25), mon("004", 22), mon("012", 20)), "Ty",
                listOf("Kuba" to mon("007", 30), "Terka" to mon("021", 28)), phase = seed % 4, rng = Random(seed))
            var steps = 0
            while (f.ended == null && steps < 200) {
                if (f.mustSwitch) f.switchTo(f.team.indexOfFirst { it.currentHp > 0 }) else f.attack(0)
                steps++
            }
            assertTrue(f.ended != null)
            assertTrue(f.round <= Raid.ROUNDS + 1)
            assertTrue(f.units in 0..Raid.UNITS_PER_BODY)
            assertEquals(Raid.units(f.damage, f.body.maxHp), f.units)
            assertEquals(f.body.maxHp - f.damage, f.body.currentHp)
        }
    }

    @Test fun `prumerny pokus ukousne rozumny kus tela`() {
        var total = 0
        repeat(60) { seed ->
            val f = RaidFight(RaidBoss.VESSAN, listOf(mon("002", 30), mon("005", 28), mon("008", 28)), "Ty",
                listOf("Kuba" to mon("010", 30), "Terka" to mon("013", 30)), phase = 1, rng = Random(seed))
            while (f.ended == null) { if (f.mustSwitch) f.switchTo(f.team.indexOfFirst { it.currentHp > 0 }) else f.attack(0) }
            total += f.units
        }
        val avg = total / 60
        assertTrue("průměr $avg", avg in 150..900)
    }

    @Test fun `boss odola spanku a pada po padu aktivniho je nutna vymena`() {
        val sleeper = mon("001", 20).copy(moves = listOf(BattleFactory.attackSleepPowder().copy(accuracy = 100)))
        val f = RaidFight(RaidBoss.IGNILEO, listOf(sleeper, mon("004", 20)), "Ty", emptyList(), phase = 0, rng = Random(3))
        val ev = f.attack(0)
        assertTrue(ev.any { it is RaidFight.Ev.Status && it.target == RaidFight.BOSS && !it.applied })
        assertEquals(null, f.bossCond.major)
        // shodit aktivního → musí se vyměnit, výměna po pádu je zdarma (kolo neběží)
        f.me.mon.currentHp = 0
        assertTrue(f.mustSwitch)
        val r = f.round
        f.switchTo(1)
        assertEquals(r, f.round)
        assertFalse(f.mustSwitch)
    }

    @Test fun `popaleni bosse ubira kazde kolo`() {
        val f = RaidFight(RaidBoss.VESSAN, listOf(mon("001", 20)), "Ty", emptyList(), phase = 0, rng = Random(1))
        f.bossCond.major = cz.uhk.macroflow.pokemon.status.StatusKind.BURN
        val before = f.damage
        val ev = f.attack(0)
        assertTrue(ev.any { it is RaidFight.Ev.Tick && it.target == RaidFight.BOSS } || f.ended != null)
        assertTrue(f.damage > before)
    }

    @Test fun `lek stoji tah`() {
        val f = RaidFight(RaidBoss.VESSAN, listOf(mon("001", 20)), "Ty", emptyList(), phase = 0, rng = Random(2))
        f.me.cond.major = cz.uhk.macroflow.pokemon.status.StatusKind.POISON
        f.useMed(cz.uhk.macroflow.pokemon.status.MedItem.CHARCOAL)
        assertEquals(null, f.me.cond.major)
        assertTrue(f.round == 2 || f.ended != null)
    }


    @Test fun `vyvolani specialiste jsou tri ruzne typy silne proti bossovi`() {
        RaidBoss.entries.forEach { b ->
            val sp = Specialists.forBoss(b, 30)
            assertEquals(3, sp.size)
            assertEquals(3, sp.map { it.second.speciesType }.toSet().size)
            assertTrue(sp.all { cz.uhk.macroflow.pokemon.BattleEngine.getTypeEffectiveness(it.second.speciesType, b.type) >= 1f })
            assertTrue(sp.all { it.second.level == 30 })
        }
    }

    @Test fun `do vzpominky na Trpitele jen se zvolenym koncem`() {
        assertFalse(Raid.canEnter(RaidBoss.TRPITEL, endingChosen = false, locked = true))
        assertTrue(Raid.canEnter(RaidBoss.TRPITEL, endingChosen = true, locked = true))
        assertTrue(Raid.canEnter(RaidBoss.TRPITEL, endingChosen = false, locked = false))
        assertTrue(RaidBoss.entries.filter { !it.secret }.all { Raid.canEnter(it, false, locked = true) })
        assertEquals(RaidBoss.TRPITEL, Raid.bossFor(LocalDate.of(2026, 12, 14)))      // týden 51 = 51 % 4 = 3
        val f = RaidFight(RaidBoss.TRPITEL, listOf(mon("001", 30)), "Ty", emptyList(), phase = 0, rng = Random(5))
        assertEquals(cz.uhk.macroflow.pokemon.MakromonType.GHOST, f.body.speciesType)
    }
}
