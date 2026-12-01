package cz.uhk.macroflow.pokemon.story

import cz.uhk.macroflow.pokemon.cave.OzvenaCity
import cz.uhk.macroflow.pokemon.story.Finale.End
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Epilog po konci hry (docs/adr/0132). */
class EpilogueTest {
    @Test fun kazdaPostavaReagujeNaVsechnyKonce() {
        for (who in Epilogue.SPEAKERS) for (e in End.entries) {
            val l = Epilogue.lines(e, who)
            assertNotNull("$who $e", l)
            assertTrue("$who $e", l!!.first.isNotBlank() && l.later.isNotBlank())
        }
    }

    @Test fun obyvateleOzvenyMajiEpilog() {
        (OzvenaCity.RESIDENT_NODES + OzvenaCity.BAKERY_NODE + "venka").forEach { assertTrue(it, it in Epilogue.SPEAKERS) }
    }

    @Test fun poprveVzdyReakcePakSeStrida() {
        val l = Epilogue.lines(End.WISH, "kesh")!!
        assertEquals(l.first, Epilogue.line(End.WISH, "kesh", firstTime = true, dayOfYear = 3))
        assertEquals(l.later, Epilogue.line(End.WISH, "kesh", firstTime = false, dayOfYear = 3))
        assertNull(Epilogue.line(End.WISH, "nikdo", true, 1))
    }

    @Test fun tajemstviLumencuJenVKonciPrani() {
        // „Makromoni byli lidé“ smí zaznít jen po konci III (bible, docs/adr/0110)
        for (who in Epilogue.SPEAKERS) for (e in End.entries - End.WISH) {
            val l = Epilogue.lines(e, who)!!
            assertTrue("$who $e", !(l.first + l.later).contains("Lumenk") && !(l.first + l.later).contains("byli lidé"))
        }
    }

    @Test fun mistaSeMeniPodleKonce() {
        End.entries.forEach { assertNotNull(Epilogue.place(it, "TOWER_LOBBY", "cekarna")) }
        assertTrue(Epilogue.place(End.SPEAR, "TOWER_LOBBY", "cekarna")!!.contains("214"))
        assertNull(Epilogue.place(End.SPEAR, "TOWN", "nic"))
    }
}
