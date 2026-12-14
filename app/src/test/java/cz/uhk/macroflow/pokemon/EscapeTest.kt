package cz.uhk.macroflow.pokemon

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Útěk z divokého setkání (docs/adr/0190): většinou se povede, opakovaný pokus je jistější. */
class EscapeTest {

    @Test
    fun fasterOrEqualAlwaysEscapes() {
        assertEquals(1.0, BattleEngine.escapeChance(50, 50), 0.0)
        assertEquals(1.0, BattleEngine.escapeChance(80, 20), 0.0)
        assertTrue(BattleEngine.tryEscape(50, 50, roll = 0.999))
    }

    @Test
    fun slowerStillUsuallyEscapes() {
        val half = BattleEngine.escapeChance(30, 60)
        assertEquals(0.75, half, 1e-9)
        assertTrue(BattleEngine.escapeChance(1, 500) >= 0.6)
        assertTrue(BattleEngine.escapeChance(59, 60) < 1.0)
    }

    @Test
    fun everyFailedTryHelps() {
        assertEquals(0.9, BattleEngine.escapeChance(30, 60, failedTries = 1), 1e-9)
        assertEquals(1.0, BattleEngine.escapeChance(1, 500, failedTries = 3), 1e-9)
        assertFalse(BattleEngine.tryEscape(30, 60, roll = 0.8))
        assertTrue(BattleEngine.tryEscape(30, 60, failedTries = 1, roll = 0.8))
    }
}
