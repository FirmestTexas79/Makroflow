package cz.uhk.macroflow.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WaterWidgetModelTest {
    @Test fun litry() {
        assertEquals("0 l", WaterWidgetModel.liters(0))
        assertEquals("0,25 l", WaterWidgetModel.liters(250))
        assertEquals("1,5 l", WaterWidgetModel.liters(1500))
        assertEquals("2 l", WaterWidgetModel.liters(2000))
        assertEquals("1,33 l", WaterWidgetModel.liters(1330))
    }

    @Test fun naplneni() {
        val half = WaterWidgetModel.build(1250, 2500, 250)
        assertEquals(0.5f, half.fraction, 0.001f)
        assertFalse(half.reached)
        assertEquals("z 2,5 l", half.goalText)
        val over = WaterWidgetModel.build(3000, 2500, 250)
        assertEquals(1f, over.fraction, 0.001f)
        assertTrue(over.reached)
        assertEquals(0f, WaterWidgetModel.build(0, 0, 250).fraction, 0.001f)   // bez cíle nedělit nulou
    }
}
