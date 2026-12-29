package cz.uhk.macroflow.training.log

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SessionFocusTest {
    private val ids = listOf("a", "b", "c")

    @Test fun `otevreny je rozdelany cvik, jinak prvni`() {
        assertEquals("a", SessionFocus.pick(ids, null))
        assertEquals("b", SessionFocus.pick(ids, "b"))
        assertEquals("a", SessionFocus.pick(ids, "cvik z jineho treninku"))
        assertNull(SessionFocus.pick(emptyList(), null))
    }

    @Test fun `dalsi je prvni nezacaty, preskoceny se vrati`() {
        assertEquals("b", SessionFocus.next(ids, setOf("a"), "a"))
        assertEquals("a", SessionFocus.next(ids, setOf("c"), "c"))
        assertEquals("a", SessionFocus.next(ids, setOf("b", "c"), "c"))
        assertNull(SessionFocus.next(ids, ids.toSet(), "c"))
    }
}
