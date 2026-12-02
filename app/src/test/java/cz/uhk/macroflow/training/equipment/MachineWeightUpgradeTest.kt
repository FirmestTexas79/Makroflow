package cz.uhk.macroflow.training.equipment

import cz.uhk.macroflow.data.WorkoutSetEntity
import cz.uhk.macroflow.training.exercises.ExerciseLibrary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Převod starých zápisů strojů na celkovou váhu (docs/adr/0141). */
class MachineWeightUpgradeTest {

    private fun set(ex: String, kg: Double, total: Boolean = false, at: Long = 1L) =
        WorkoutSetEntity(id = at, date = "2026-11-30", createdAt = at, exerciseId = ex, weightKg = kg, reps = 8, totalWeight = total)

    private val saved = mutableMapOf<String, String>()
    private val rigOf: (String) -> Rig? = { id -> ExerciseLibrary.byId(id)?.let { Rig.resolve(it, saved[id]) } }

    @Test fun machineBothDoublesOthersOnlyMarked() {
        val out = MachineWeightUpgrade.convert(listOf(
            set("machine_chest_press", 40.0, at = 1),   // stroj na kotouče, výchozí obě strany
            set("lat_pulldown", 60.0, at = 2),          // blok závaží – už byl celkem
            set("bench_press", 80.0, at = 3),           // osa – celkem
            set("lateral_raise", 10.0, at = 4)          // jednoručky – jedna jednoručka
        ), rigOf).associateBy { it.exerciseId }
        assertEquals(80.0, out.getValue("machine_chest_press").weightKg, 1e-9)
        assertEquals(60.0, out.getValue("lat_pulldown").weightKg, 1e-9)
        assertEquals(80.0, out.getValue("bench_press").weightKg, 1e-9)
        assertEquals(10.0, out.getValue("lateral_raise").weightKg, 1e-9)
        assertTrue(out.values.all { it.totalWeight })
    }

    @Test fun respectsChosenRig() {
        saved["single_leg_press"] = Rig.MACHINE_ONE.name
        saved["leg_press"] = Rig.STACK.name
        val out = MachineWeightUpgrade.convert(listOf(set("single_leg_press", 30.0, at = 1), set("leg_press", 100.0, at = 2)), rigOf)
        assertEquals(listOf(30.0, 100.0), out.map { it.weightKg })
    }

    @Test fun idempotent() {
        val once = MachineWeightUpgrade.convert(listOf(set("hack_squat", 50.0), set("hack_squat", 100.0, total = true, at = 2)), rigOf)
        assertEquals(1, once.size)                       // nové zápisy se nepřevádí
        assertEquals(100.0, once.single().weightKg, 1e-9)
        assertTrue(MachineWeightUpgrade.convert(once, rigOf).isEmpty())
    }

    @Test fun unknownExerciseKept() {
        val out = MachineWeightUpgrade.convert(listOf(set("smazany_cvik", 42.0)), rigOf)
        assertEquals(42.0, out.single().weightKg, 1e-9)
        assertTrue(out.single().totalWeight)
    }
}
