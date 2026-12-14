package cz.uhk.macroflow.pokemon

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** České názvy útoků (docs/adr/0190): každý útok má vlastní, krátký a jedinečný název. */
class MoveNamesTest {

    @Test
    fun everyMoveHasCzechName() {
        Moves.names.forEach { assertTrue("chybí překlad $it", it in MoveNames.keys) }
    }

    @Test
    fun namesFitTheFightMenu() {
        MoveNames.keys.forEach { k ->
            val cz = MoveNames.cz(k)
            assertTrue("$cz je moc dlouhý", cz.length <= MoveNames.MAX)
            assertTrue("$k nemá překlad", cz != k)
        }
    }

    @Test
    fun namesAreUnique() {
        val all = MoveNames.keys.map { MoveNames.cz(it).lowercase() }
        assertEquals(all.size, all.toSet().size)
    }

    @Test
    fun moveLabelIsCzechAndKeyStays() {
        val m = Moves.get("TACKLE")
        assertEquals("TACKLE", m.name)
        assertEquals("Výpad", m.label)
        assertEquals("NEZNAMY", MoveNames.cz("NEZNAMY"))
    }
}
