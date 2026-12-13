package cz.uhk.macroflow.training.log

import cz.uhk.macroflow.training.exercises.ExerciseLibrary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SubstitutesTest {
    @Test fun `kazdy cvik ma nahradu na stejnou hlavni partii`() {
        ExerciseLibrary.ALL.forEach { e ->
            val subs = Substitutes.forExercise(e)
            assertTrue("${e.id} nemá náhradu", subs.isNotEmpty())
            subs.forEach { s ->
                assertTrue("${s.id} za ${e.id}", s.primary.any { it in e.primary })
                assertTrue(s.id != e.id)
            }
        }
    }

    @Test fun `vyrazene a v treninku uz pouzite cviky se nenabizi`() {
        val e = ExerciseLibrary.byId("leg_press") ?: ExerciseLibrary.ALL.first()
        val first = Substitutes.forExercise(e).first()
        assertTrue(first.id !in Substitutes.forExercise(e, exclude = setOf(first.id)).map { it.id })
    }

    @Test fun `ulozeni vymen a jejich pouziti`() {
        val m = mapOf("leg_press" to "hack_squat", "bench_press" to "db_bench")
        assertEquals(m, Substitutes.decode(Substitutes.encode(m)))
        assertEquals(listOf("squat", "hack_squat"), Substitutes.apply(listOf("squat", "leg_press"), m))
        assertEquals(emptyMap<String, String>(), Substitutes.decode(null))
    }
}
