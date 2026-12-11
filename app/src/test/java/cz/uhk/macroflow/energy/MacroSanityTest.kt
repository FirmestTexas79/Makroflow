package cz.uhk.macroflow.energy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class MacroSanityTest {
    private val n = Float.NaN
    @Test fun okValuesPass() = assertNull(MacroSanity.problem(50f, 10f, 20f, 3f, 1f))
    @Test fun missingValuesAreIgnored() = assertNull(MacroSanity.problem(50f, 10f, n, n, n))
    @Test fun emptyCarbsSkipSugarCheck() = assertNull(MacroSanity.problem(n, n, 5f, 2f, n))
    @Test fun sugarOverCarbsFails() = assertNotNull(MacroSanity.problem(10f, 5f, 30f, n, n))
    @Test fun satFatOverFatFails() = assertNotNull(MacroSanity.problem(10f, 5f, n, 9f, n))
    @Test fun saltOver100Fails() = assertEquals("Sůl nemůže být přes 100 g na 100 g", MacroSanity.problem(0f, 0f, n, n, 150f))
}
