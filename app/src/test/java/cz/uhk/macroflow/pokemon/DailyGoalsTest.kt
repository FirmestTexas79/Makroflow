package cz.uhk.macroflow.pokemon

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyGoalsTest {
    private fun facts(kcal: Double = 2500.0, p: Double = 140.0, s: Double = 280.0, t: Double = 64.0, water: Int = 2500,
                      foods: Int = 4, trained: Boolean = true, steps: Int = 8000, checkIn: Boolean = true) =
        DailyGoals.Facts(kcal, p, s, t, 2500.0, 141.0, 279.0, 64.0, water, 2500, foods, trained, steps, 6000, checkIn)

    @Test fun vseSplneno() {
        assertEquals(setOf("macros", "checkin", "water", "training", "food", "steps"), DailyGoals.met(facts()))
    }

    @Test fun nicNesplneno() {
        assertEquals(emptySet<String>(), DailyGoals.met(facts(kcal = 0.0, p = 0.0, s = 0.0, t = 0.0, water = 0, foods = 2,
            trained = false, steps = 5999, checkIn = false)))
    }

    @Test fun makraHranice() {
        assertTrue(DailyGoals.macrosHit(facts(kcal = 2250.0, p = 127.0, s = 252.0, t = 58.0)))   // přesně kolem 90 %
        assertFalse(DailyGoals.macrosHit(facts(p = 120.0)))                                      // bílkoviny 85 %
        assertFalse(DailyGoals.macrosHit(facts(kcal = 2800.0)))                                  // přejedeno 112 %
        assertTrue(DailyGoals.macrosHit(facts(kcal = 2750.0)))                                   // 110 % ještě ano
        assertFalse(DailyGoals.macrosHit(facts().copy(targetKcal = 0.0)))                        // bez cíle nic
    }

    @Test fun vodaAKrokyBezCileSeNepocitaji() {
        val f = facts().copy(waterTargetMl = 0, stepGoal = 0)
        assertFalse("water" in DailyGoals.met(f))
        assertFalse("steps" in DailyGoals.met(f))
    }
}
