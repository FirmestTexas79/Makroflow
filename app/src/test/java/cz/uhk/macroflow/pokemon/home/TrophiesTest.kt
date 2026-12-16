package cz.uhk.macroflow.pokemon.home

import cz.uhk.macroflow.training.body.Muscle
import cz.uhk.macroflow.training.exercises.ExerciseLibrary
import cz.uhk.macroflow.training.log.LoggedSet
import cz.uhk.macroflow.training.log.SetKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Trofeje za osobní rekordy v Domově (docs/adr/0195). */
class TrophiesTest {
    private var nextId = 1L
    private fun set(day: Int, w: Double, r: Int, ex: String = "bench_press", kind: SetKind = SetKind.WORK) =
        LoggedSet(id = nextId++, day = day, exerciseId = ex, weightKg = w, reps = r, kind = kind)

    @Test fun prvniZapisRekordNeni() {
        assertTrue(Trophies.events(listOf(set(1, 60.0, 8))).isEmpty())
        assertTrue(Trophies.trophies(Trophies.events(listOf(set(1, 60.0, 8), set(1, 62.5, 8)))).isEmpty())   // stejný den
    }

    @Test fun rekordJeProtiVsemPredchozimDnum() {
        val sets = listOf(set(1, 60.0, 8), set(2, 57.5, 8), set(3, 60.0, 8), set(4, 65.0, 8), set(5, 62.5, 8), set(6, 67.5, 8))
        val ev = Trophies.events(sets)
        assertEquals(listOf(4, 6), ev.map { it.day })                 // den 3 jen dorovnal, den 5 byl pod maximem
        assertEquals(65.0, ev[0].set.weightKg, 0.0)
        assertTrue(ev[1].previous > ev[0].previous)
    }

    @Test fun jedenRekordZaDenANejlepsiSerieDne() {
        val sets = listOf(set(1, 60.0, 8), set(2, 62.5, 8), set(2, 65.0, 8), set(2, 50.0, 12))
        val ev = Trophies.events(sets)
        assertEquals(1, ev.size)
        assertEquals(65.0, ev.single().set.weightKg, 0.0)
    }

    @Test fun rozehrivaciAVlastniVahaSeNepocitaji() {
        val sets = listOf(set(1, 60.0, 8), set(2, 100.0, 5, kind = SetKind.WARMUP), set(3, 0.0, 20, ex = "pull_up"), set(4, 0.0, 25, ex = "pull_up"))
        assertTrue(Trophies.events(sets).isEmpty())
    }

    @Test fun kovPodlePoctuRekordu() {
        assertEquals(Trophies.Tier.BRONZE, Trophies.tierOf(1))
        assertEquals(Trophies.Tier.BRONZE, Trophies.tierOf(2))
        assertEquals(Trophies.Tier.SILVER, Trophies.tierOf(3))
        assertEquals(Trophies.Tier.SILVER, Trophies.tierOf(5))
        assertEquals(Trophies.Tier.GOLD, Trophies.tierOf(6))
        val sets = (1..7).map { set(it, 60.0 + it * 2.5, 8) }      // 6× překonaný rekord
        val t = Trophies.trophies(Trophies.events(sets)).single()
        assertEquals(6, t.breaks)
        assertEquals(Trophies.Tier.GOLD, t.tier)
        assertEquals(7, t.latest.day)
    }

    @Test fun policeMaSestNejcerstvejsichTrofeji() {
        val sets = (0 until 8).flatMap { i -> listOf(set(1, 50.0, 8, ex = "cvik$i"), set(2 + i, 55.0, 8, ex = "cvik$i")) }
        val trophies = Trophies.trophies(Trophies.events(sets))
        assertEquals(8, trophies.size)
        val shelf = Trophies.shelf(trophies)
        assertEquals(Trophies.SHELF_SLOTS, shelf.size)
        assertEquals("cvik7", shelf.first().exerciseId)              // nejnovější první
        assertEquals(listOf("cvik0", "cvik1"), trophies.takeLast(2).map { it.exerciseId }.reversed())
    }

    @Test fun oslavujeSeJenNeoslavenyACerstvy() {
        val today = 100
        val sets = listOf(set(50, 60.0, 8), set(60, 65.0, 8), set(95, 70.0, 8), set(99, 72.5, 8))
        val ev = Trophies.events(sets)
        assertEquals(listOf(60, 95, 99), ev.map { it.day })
        assertEquals(listOf(95, 99), Trophies.fresh(ev, emptySet(), today).map { it.day })   // den 60 je starší než 14 dní
        assertEquals(listOf(99), Trophies.fresh(ev, setOf("bench_press@95"), today).map { it.day })
        assertTrue(Trophies.fresh(ev, ev.map { it.key }.toSet(), today).isEmpty())
    }

    @Test fun odmenaParťakaMaStrop() {
        assertEquals(0, Trophies.rewardXp(0))
        assertEquals(Trophies.XP_PER_RECORD, Trophies.rewardXp(1))
        assertEquals(Trophies.MAX_REWARDED * Trophies.XP_PER_RECORD, Trophies.rewardXp(10))
    }

    @Test fun partiePodleHlavnichSvalu() {
        assertEquals(Trophies.BodyPart.CHEST, Trophies.bodyPart(setOf(Muscle.CHEST, Muscle.FRONT_DELTS, Muscle.TRICEPS)))
        assertEquals(Trophies.BodyPart.LEGS, Trophies.bodyPart(setOf(Muscle.HAMSTRINGS, Muscle.GLUTES, Muscle.LOWER_BACK)))
        assertEquals(Trophies.BodyPart.BACK, Trophies.bodyPart(setOf(Muscle.LATS, Muscle.BICEPS)))
        assertEquals(Trophies.BodyPart.SHOULDERS, Trophies.bodyPart(setOf(Muscle.FRONT_DELTS)))
        assertEquals(Trophies.BodyPart.ARMS, Trophies.bodyPart(setOf(Muscle.TRICEPS)))
        assertEquals(Trophies.BodyPart.CORE, Trophies.bodyPart(setOf(Muscle.ABS)))
        assertEquals(Trophies.BodyPart.OTHER, Trophies.bodyPart(null))
        // každý cvik knihovny dostane partii a obrázek
        ExerciseLibrary.ALL.forEach { e -> assertTrue(e.id, Trophies.bodyPart(e.primary) != Trophies.BodyPart.OTHER) }
        assertEquals("home_trophy_gold", Trophies.BodyPart.CHEST.drawable(Trophies.Tier.GOLD))
        assertEquals("home_trophy_wings_silver", Trophies.BodyPart.BACK.drawable(Trophies.Tier.SILVER))
    }

    @Test fun vahyZLiberNaPulKila() {
        assertEquals(72.5, Trophies.displayKg(72.57), 0.0)       // 160 lb
        assertEquals(18.0, Trophies.displayKg(18.14), 0.0)       // 40 lb
        assertEquals(61.25, Trophies.displayKg(61.25), 0.0)      // kotouče po 1,25
        assertEquals(80.0, Trophies.displayKg(80.0), 0.0)
        assertEquals("72,5 kg × 8", Trophies.setLabel(set(1, 72.57, 8)))
    }

    @Test fun textyCesky() {
        assertEquals("80 kg × 5", Trophies.setLabel(set(1, 80.0, 5)))
        assertEquals("82,5 kg × 6", Trophies.setLabel(set(1, 82.5, 6)))
        val today = LocalDate.of(2026, 12, 16).toEpochDay().toInt()
        assertEquals("12. 12.", Trophies.dateLabel(LocalDate.of(2026, 12, 12).toEpochDay().toInt(), today))
        assertEquals("3. 11. 2025", Trophies.dateLabel(LocalDate.of(2025, 11, 3).toEpochDay().toInt(), today))
        assertEquals("93,5", Trophies.rmLabel(93.4))
        assertEquals("1 rekord", Trophies.recordsCount(1))
        assertEquals("3 rekordy", Trophies.recordsCount(3))
        assertEquals("7 rekordů", Trophies.recordsCount(7))
    }
}
