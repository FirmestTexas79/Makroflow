package cz.uhk.macroflow.common

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MakrosvetGateTest {
    private val day = 86_400_000L

    @Test fun `novacek vykoukne, kdo hru vypnul nikdy`() {
        assertTrue(MakrosvetGate.shouldPeek(true, 0L, -1L, 100 * day))
        assertFalse(MakrosvetGate.shouldPeek(false, 0L, -1L, 100 * day))
    }

    @Test fun `po vstupu jen pripominka po tydnu a jednou za den`() {
        val entered = 100 * day
        assertFalse(MakrosvetGate.shouldPeek(true, entered, -1L, entered + 3 * day))
        assertTrue(MakrosvetGate.shouldPeek(true, entered, -1L, entered + MakrosvetGate.REMIND_DAYS * day))
        assertFalse(MakrosvetGate.shouldPeek(true, entered, 107L, 107 * day + 5_000))   // dnes už vykoukl
    }
}
