package cz.uhk.macroflow.training.log

import cz.uhk.macroflow.data.GameEventEntity
import cz.uhk.macroflow.data.GameEvents
import cz.uhk.macroflow.training.body.Muscle
import cz.uhk.macroflow.training.exercises.ExerciseLibrary
import cz.uhk.macroflow.training.exercises.RestTimes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** FULL šablona, Atlas → šablony, vlastní pauza cviku a slučování game_events (docs/adr/0134). */
class FitnessPlanTest {

    @Test fun fullTemplateExistsAndIsReachableFromPlan() {
        assertEquals(WorkoutTemplates.Kind.FULL, WorkoutTemplates.Kind.fromPlanType("full"))
        assertEquals(8, WorkoutTemplates.KEYS.size)
        listOf("FULL_A", "FULL_B").forEach { k ->
            val ids = WorkoutTemplates.DEFAULTS.getValue(k)
            assertTrue(k, ids.size in 6..8)
            ids.forEach { assertTrue(it, ExerciseLibrary.byId(it) != null) }
        }
        // celé tělo: v každé variantě nohy, tlak i tah
        val legs = setOf(Muscle.QUADS, Muscle.GLUTES, Muscle.HAMSTRINGS)
        listOf("FULL_A", "FULL_B").forEach { k ->
            val prim = WorkoutTemplates.DEFAULTS.getValue(k).flatMap { ExerciseLibrary.byId(it)!!.primary }.toSet()
            assertTrue(k, prim.any { it in legs })
            assertTrue(k, Muscle.CHEST in prim || Muscle.FRONT_DELTS in prim)
            assertTrue(k, Muscle.LATS in prim)
        }
        assertEquals(WorkoutTemplates.Kind.FULL to 'B', WorkoutTemplates.parse("FULL_B"))
    }

    @Test fun vlastniTreninkMaCeskyNazev() {
        assertEquals("Vlastní trénink", WorkoutTemplates.label("OTHER"))
        assertEquals("Vlastní trénink", WorkoutTemplates.label("OTHER:BACK,CHEST"))
        assertEquals("${WorkoutTemplates.Kind.PUSH.label} A", WorkoutTemplates.label("PUSH_A"))
    }

    @Test fun bestKindPrefersSplitDays() {
        assertEquals(WorkoutTemplates.Kind.PUSH, WorkoutTemplates.bestKind(listOf(Muscle.CHEST)))
        assertEquals(WorkoutTemplates.Kind.PULL, WorkoutTemplates.bestKind(listOf(Muscle.LATS, Muscle.BICEPS)))
        assertEquals(WorkoutTemplates.Kind.LEGS, WorkoutTemplates.bestKind(listOf(Muscle.QUADS, Muscle.GLUTES)))
        assertNull(WorkoutTemplates.bestKind(emptyList()))
        // každý cvik z knihovny s hlavní partií má kam jít (nebo aspoň do celého těla)
        ExerciseLibrary.ALL.filter { it.primary.isNotEmpty() }.forEach { ex ->
            val k = WorkoutTemplates.bestKind(ex.primary)
            if (k == null) assertTrue(ex.id, ex.primary.all { it == Muscle.OBLIQUES || it == Muscle.FOREARMS || it == Muscle.ABS || it == Muscle.LOWER_BACK || it == Muscle.TRAPS })
        }
    }

    @Test fun toggleAddsAtEndAndRemoves() {
        val ids = listOf("a", "b")
        assertEquals(listOf("a", "b", "c"), WorkoutTemplates.toggle(ids, "c"))
        assertEquals(listOf("b"), WorkoutTemplates.toggle(ids, "a"))
    }

    @Test fun customRestWinsOverGlobalAndRecommended() {
        val id = "back_squat"
        assertEquals(RestTimes.HEAVY, RestTimes.resolve(null, 0, id))
        assertEquals(90, RestTimes.resolve(null, 90, id))
        assertEquals(135, RestTimes.resolve(135, 90, id))
        assertEquals(RestTimes.MAX, RestTimes.resolve(9999, 0, id))
        assertEquals(RestTimes.MIN, RestTimes.step(40, -RestTimes.STEP))
        assertEquals(195, RestTimes.step(180, RestTimes.STEP))
        assertEquals(RestTimes.MAX, RestTimes.step(RestTimes.MAX, RestTimes.STEP))
    }

    @Test fun gameEventsMergeWithoutDuplicates() {
        fun ev(t: Long, type: String = "WORKOUT_DONE", id: Long = 0) = GameEventEntity(id = id, type = type, timestamp = t, date = "2026-11-30")
        val local = listOf(ev(1, id = 7), ev(2, "CARDIO_DONE", id = 8))
        val cloud = listOf(ev(1), ev(2, "CARDIO_DONE"), ev(2), ev(3), ev(3))
        val missing = GameEvents.missing(local, cloud)
        assertEquals(listOf("2_WORKOUT_DONE", "3_WORKOUT_DONE"), missing.map { GameEvents.cloudId(it) })
        assertTrue(missing.all { it.id == 0L })
        assertEquals("5_BARCODE_SCANNED", GameEvents.cloudId(ev(5, "BARCODE_SCANNED")))
    }
}
