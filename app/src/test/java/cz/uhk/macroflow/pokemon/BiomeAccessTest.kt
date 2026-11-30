package cz.uhk.macroflow.pokemon

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BiomeAccessTest {

    @Test
    fun `hory jsou zamčené pod denním cílem`() {
        assertFalse(BiomeAccess.canEnter(BiomeType.MOUNTAINS, 0, locked = true))
        assertFalse(BiomeAccess.canEnter(BiomeType.MOUNTAINS, BiomeAccess.MOUNTAINS_DAILY_STEPS - 1, locked = true))
    }

    @Test
    fun `hory se otevřou přesně na denním cíli`() {
        assertTrue(BiomeAccess.canEnter(BiomeType.MOUNTAINS, BiomeAccess.MOUNTAINS_DAILY_STEPS, locked = true))
    }

    @Test
    fun `chybějící kroky nejsou nikdy záporné`() {
        assertEquals(1500, BiomeAccess.missingSteps(BiomeType.MOUNTAINS, 3500, locked = true))
        assertEquals(0, BiomeAccess.missingSteps(BiomeType.MOUNTAINS, 12_000, locked = true))
    }

    @Test
    fun `biomy bez zámku jsou volně přístupné`() {
        assertTrue(BiomeAccess.canEnter(BiomeType.TOWN, 0))
        assertTrue(BiomeAccess.canEnter(BiomeType.MEADOW, 0))
    }

    @Test
    fun `pro testery je krokovy zamek vypnuty`() {
        assertEquals(BiomeAccess.STEP_LOCK_ENABLED, BiomeAccess.requiredSteps(BiomeType.MOUNTAINS) > 0)
        if (!BiomeAccess.STEP_LOCK_ENABLED) assertTrue(BiomeAccess.canEnter(BiomeType.MOUNTAINS, 0))
    }
}
