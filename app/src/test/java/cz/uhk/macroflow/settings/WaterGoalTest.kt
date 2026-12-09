package cz.uhk.macroflow.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class WaterGoalTest {

    @Test
    fun waterGoalFromModel() {
        assertEquals(3100, WaterGoal.ml(3.1))
        assertEquals(WaterGoal.FALLBACK_ML, WaterGoal.ml(null))
        assertEquals(WaterGoal.FALLBACK_ML, WaterGoal.ml(0.0))
    }
}
