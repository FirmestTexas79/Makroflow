package cz.uhk.macroflow.nutrition

import cz.uhk.macroflow.nutrition.MealRepeat.Item
import cz.uhk.macroflow.nutrition.MealRepeat.Part
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Zopakovat jídlo s úpravou surovin a vah (docs/adr/0156). */
class RepeatEditTest {

    private val oats = Part("Ovesné vločky", 60f, 8f, 36f, 4f, 6f, 950f, 227f, 0.6f, 0.7f, null)
    private val milk = Part("Mléko", 200f, 7f, 10f, 3f, 0f, 440f, 105f, 10f, 2f, 0.2f)

    @Test fun surovinySeUlozeniVrati() {
        val dec = MealRepeat.decodeParts(MealRepeat.encodeParts(listOf(oats, milk)))
        assertEquals(listOf(oats, milk), dec)
        assertTrue(MealRepeat.decodeParts(null).isEmpty())
        assertTrue(MealRepeat.decodeParts("rozbité").isEmpty())
    }

    @Test fun prepocetSuroviny() {
        val half = oats.scaledTo(30f)
        assertEquals(30f, half.grams, 0f)
        assertEquals(4f, half.p, 0.001f)
        assertEquals(113.5f, half.kcal, 0.01f)
        assertNull(half.salt)
    }

    @Test fun slozeneJidloSeRozloziASlozi() {
        val composite = Item("Kaše", 15f, 46f, 7f, 332, 1390f, 6f, "07:30", grams = 260f,
            parts = MealRepeat.encodeParts(listOf(oats, milk)))
        val simple = Item("Banán", 1f, 23f, 0.3f, 89, 372f, 2.6f, "07:35", grams = 100f)
        val old = Item("Káva", 0f, 0f, 0f, 2, 8f, 0f, "07:40")   // starý záznam bez gramů

        val groups = MealRepeat.groups(listOf(composite, simple, old))
        assertTrue(groups[0].composite); assertEquals(2, groups[0].parts.size)
        assertFalse(groups[1].composite); assertTrue(groups[1].gramsKnown)
        assertFalse(groups[2].gramsKnown); assertEquals(100f, groups[2].parts[0].grams, 0f)   // 1 porce

        // víc vloček, méně banánu, dvojitá káva
        val edited = listOf(
            groups[0].copy(parts = listOf(oats.scaledTo(90f), milk)),
            groups[1].copy(parts = listOf(groups[1].parts[0].scaledTo(50f))),
            groups[2].copy(parts = listOf(groups[2].parts[0].scaledTo(200f)))
        )
        val items = MealRepeat.items(edited)
        assertEquals("Kaše", items[0].name)
        assertEquals(290f, items[0].grams!!, 0.01f)
        assertEquals(19f, items[0].p, 0.01f)                 // 12 + 7
        assertEquals(2, MealRepeat.decodeParts(items[0].parts).size)
        assertEquals(10.9f, items[0].sugar!!, 0.01f)          // 0,9 + 10
        assertEquals(0.2f, items[0].salt!!, 0.001f)           // jen mléko sůl zná
        assertEquals(50f, items[1].grams!!, 0f)
        assertEquals(45, items[1].calories)
        assertNull(items[2].grams)
        assertEquals(4, items[2].calories)
    }

    @Test fun sablonaNeseGramyISuroviny() {
        val i = Item("Kaše", 15f, 46f, 7f, 332, 1390f, 6f, "07:30", grams = 260f, parts = MealRepeat.encodeParts(listOf(oats, milk)))
        assertEquals(i, MealRepeat.decode(MealRepeat.encode(listOf(i))).single())
        val legacy = MealRepeat.decode(MealRepeat.encode(listOf(i.copy(grams = null, parts = null)))).single()
        assertNull(legacy.grams); assertNull(legacy.parts)
    }

    @Test fun odebranaSkupinaSeNezapise() {
        val g = MealRepeat.groups(listOf(Item("Banán", 1f, 23f, 0.3f, 89, 372f, 2.6f, "07:35", grams = 100f)))
        assertTrue(MealRepeat.items(g.map { it.copy(parts = emptyList()) }).isEmpty())
    }
}
