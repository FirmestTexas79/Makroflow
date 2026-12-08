package cz.uhk.macroflow.profile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Texty profilu (docs/adr/0158). */
class ProfileTextTest {

    @Test fun cislo() {
        assertEquals("77", ProfileText.num(77.0))
        assertEquals("77,7", ProfileText.num(77.7))
    }

    @Test fun vysvetleniCile() {
        val bulk = ProfileText.goalExplain("BULK", 77.7)
        assertTrue(bulk, bulk.startsWith("Nabírání · +0,25 % váhy týdně (asi 0,19 kg) · denně asi 214 kcal nad výdejem"))
        val cut = ProfileText.goalExplain("CUT", 80.0)
        assertTrue(cut, cut.startsWith("Hubnutí · −0,5 % váhy týdně (asi 0,4 kg) · denně asi 440 kcal pod výdejem"))
        assertTrue(ProfileText.goalExplain("MAINTAIN", 80.0).startsWith("Udržení"))
    }

    @Test fun kontrolaUdaju() {
        assertNull(ProfileText.validateBody(77.7, 175.0, 23))
        assertEquals("Doplň váhu, výšku i věk", ProfileText.validateBody(null, 175.0, 23))
        assertEquals("Váha mimo rozsah 30–300 kg", ProfileText.validateBody(7.0, 175.0, 23))
        assertEquals("Výška mimo rozsah 100–250 cm", ProfileText.validateBody(77.0, 17.5, 23))
    }
}
