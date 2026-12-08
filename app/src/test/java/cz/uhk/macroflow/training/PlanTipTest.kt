package cz.uhk.macroflow.training

import cz.uhk.macroflow.energy.StrengthKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tip v Plánu počítá ze stejného modelu jako cíle (docs/adr/0159). */
class PlanTipTest {
    @Test fun cislaZModelu() {
        // 77,7 kg: push 3,5 MET → (3,5 − 1) × 77,7 × 1 h = 194 kcal, + trávení 10 % = 216
        assertEquals(216, PlanTip.extraKcal(StrengthKind.PUSH, 77.7))
        assertEquals(345, PlanTip.extraKcal(StrengthKind.LEGS, 77.7))
        val l = PlanTip.lines(77.7)
        assertTrue(l[0], l[0].contains("+216 kcal"))
        assertTrue(l[1], l[1].contains("+345 kcal"))
    }
}
