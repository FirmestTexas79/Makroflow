package cz.uhk.macroflow.pokemon.cosmetic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Klobouky (docs/adr/0174, 0177, 0178). */
class HatsTest {

    @Test fun `kody a id jsou jedinecne a pohledy maji barvy a platnou kotvu`() {
        assertEquals(Hat.entries.size, Hat.entries.map { it.code }.toSet().size)
        assertEquals(Hat.entries.size, Hat.entries.map { it.id }.toSet().size)
        Hat.entries.forEach { h ->
            assertTrue(h.id, "front" in h.views)
            h.views.forEach { (name, v) ->
                assertTrue("${h.id} $name: stejná šířka řádků", v.rows.all { it.length == v.rows[0].length })
                assertTrue("${h.id} $name: kotva", v.ax in v.rows[0].indices && v.ay in v.rows.indices)
                val used = v.rows.joinToString("").toSet() - '.'
                assertTrue("${h.id} $name: chybí barva ${used - h.palette.keys}", h.palette.keys.containsAll(used))
                assertTrue("${h.id} $name: nevejde se nad hlavu", v.rows.size <= 17)
            }
        }
    }

    @Test fun `koruna je jedina s efektem a nepada z truhel`() {
        assertEquals(listOf(Hat.CROWN), Hat.entries.filter { it.royal })
        assertFalse(Hat.CROWN.inChests)
        assertFalse(Hat.CHEF.inChests)
        assertTrue(listOf(Hat.BERET, Hat.STRAW, Hat.PIRATE, Hat.SOMBRERO, Hat.OFFICER).all { it.inChests })
    }
}
