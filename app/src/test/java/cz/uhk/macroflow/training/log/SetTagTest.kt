package cz.uhk.macroflow.training.log

import cz.uhk.macroflow.training.exercises.ExerciseLibrary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SetTagTest {
    @Test fun `kodovani stitku`() {
        val t = setOf(SetTag.FAILURE, SetTag.PAIN)
        assertEquals("PAIN,FAILURE", SetTag.encode(t))
        assertEquals(t, SetTag.decode("PAIN,FAILURE"))
        assertEquals(emptySet<SetTag>(), SetTag.decode(""))
        assertEquals(setOf(SetTag.EASY), SetTag.decode("EASY,NESMYSL"))
    }

    @Test fun `bolest a technika zabrzdi pridani vahy`() {
        val add = ProgressiveOverload.Decision(62.5, 6, ProgressiveOverload.Kind.ADD_WEIGHT, "přidej", 10.0)
        val pain = ProgressiveOverload.withTags(add, 60.0, setOf(SetTag.PAIN))
        assertEquals(60.0, pain.weightKg, 0.0)
        assertEquals(ProgressiveOverload.Kind.HOLD, pain.kind)
        assertTrue(pain.reason.contains("Náhradu"))
        assertEquals(60.0, ProgressiveOverload.withTags(add, 60.0, setOf(SetTag.FORM)).weightKg, 0.0)
        assertEquals(add, ProgressiveOverload.withTags(add, 60.0, setOf(SetTag.EASY)))      // lehké nic nebrzdí
        val hold = add.copy(weightKg = 60.0, kind = ProgressiveOverload.Kind.PUSH_REPS, reason = "o opakování víc")
        assertTrue(ProgressiveOverload.withTags(hold, 60.0, setOf(SetTag.PAIN)).reason.startsWith("Minule jsi označil bolest"))
    }

    @Test fun `decide cte stitky posledniho treninku`() {
        val e = ExerciseLibrary.byId("bench_press")!!
        val last = (0 until 3).map { LoggedSet(day = 10, exerciseId = e.id, weightKg = 60.0, reps = 10, order = it,
            tags = if (it == 2) setOf(SetTag.PAIN) else emptySet()) }
        val d = ProgressiveOverload.decide(e, last, today = 12)!!
        assertEquals(60.0, d.weightKg, 0.0)
        assertEquals(ProgressiveOverload.Kind.HOLD, d.kind)
        val clean = ProgressiveOverload.decide(e, last.map { it.copy(tags = emptySet()) }, today = 12)!!
        assertTrue(clean.weightKg > 60.0)
    }

    @Test fun `mapa pocita bolest po partiich v okne`() {
        val bench = LoggedSet(day = 100, exerciseId = "bench_press", weightKg = 60.0, reps = 8, tags = setOf(SetTag.PAIN))
        val map = TrainingMap.of(listOf(bench, bench.copy(day = 90), bench.copy(day = 50)), today = 101)
        val chest = cz.uhk.macroflow.training.body.Muscle.CHEST
        assertEquals(2, map[chest]?.get(SetTag.PAIN))                     // den 50 je mimo 28denní okno
        assertEquals(listOf(chest to 2), TrainingMap.painful(map).filter { it.first == chest })
    }
}
