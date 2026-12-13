package cz.uhk.macroflow.pokemon

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TransitionLockTest {
    @Test fun `bezny prechod drzi, zaseknuty se uvolni`() {
        assertFalse(TransitionLock.stale(0L, 99_999L))                       // žádný přechod
        assertFalse(TransitionLock.stale(1_000L, 1_000L + 6_000L))           // obřad Elderana (~5 s) drží
        assertFalse(TransitionLock.stale(1_000L, 1_000L + TransitionLock.MAX_MS))
        assertTrue(TransitionLock.stale(1_000L, 1_000L + TransitionLock.MAX_MS + 1))
    }
}
