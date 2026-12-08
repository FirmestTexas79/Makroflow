package cz.uhk.macroflow.nutrition

import cz.uhk.macroflow.data.ConsumedSnackEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Detail z etikety: sůl, cukry, nasycené tuky (docs/adr/0155). */
class LabelDetailTest {
    private fun e(salt: Float?, sugar: Float?, sat: Float?) = ConsumedSnackEntity(
        date = "2026-12-08", time = "12:00", name = "x", p = 0f, s = 0f, t = 0f, calories = 0,
        energyKj = 0f, fiber = 0f, sugar = sugar, satFat = sat, salt = salt)

    @Test fun limity() {
        assertEquals(5f, LabelDetail.limit(LabelDetail.Kind.SALT, 2500f), 0f)
        assertEquals(50f, LabelDetail.limit(LabelDetail.Kind.SUGAR, 2000f), 0.01f)      // 10 % z 2000 kcal / 4
        assertEquals(22.2f, LabelDetail.limit(LabelDetail.Kind.SAT_FAT, 2000f), 0.1f)   // 10 % / 9
    }

    @Test fun soucetJenZnamychANeznamePolozky() {
        val t = LabelDetail.totals(listOf(e(2f, 10f, null), e(3.5f, null, null), e(null, null, null)), 2000f)
        val salt = t.first { it.kind == LabelDetail.Kind.SALT }
        assertEquals(5.5f, salt.grams, 0.001f); assertEquals(1, salt.unknownItems); assertTrue(salt.over)
        assertEquals(2, t.first { it.kind == LabelDetail.Kind.SUGAR }.unknownItems)
        assertEquals(0f, t.first { it.kind == LabelDetail.Kind.SAT_FAT }.grams, 0f)
        assertTrue(t.first { it.kind == LabelDetail.Kind.SAT_FAT }.unknown)
    }

    @Test fun solZeSodiku() {
        assertEquals(1.2f, LabelDetail.saltOf(1.2, 0.3)!!, 0.001f)         // etiketa má přednost
        assertEquals(1.0f, LabelDetail.saltOf(null, 0.4)!!, 0.001f)         // sodík × 2,5
        assertNull(LabelDetail.saltOf(null, null))
    }

    @Test fun skenCteDetail() {
        val json = """{"status":1,"product":{"product_name":"Chips","nutriments":{"energy-kj_100g":2200,"proteins_100g":6,
            "carbohydrates_100g":50,"fat_100g":33,"sugars_100g":0.6,"saturated-fat_100g":3.1,"sodium_100g":0.6}}}"""
        val p = BarcodeProductLookup.parse(json, "1")!!
        assertEquals(0.6f, p.sugars100g!!, 0.001f); assertEquals(3.1f, p.satFat100g!!, 0.001f); assertEquals(1.5f, p.salt100g!!, 0.001f)
        val bare = BarcodeProductLookup.parse("""{"status":1,"product":{"product_name":"X","nutriments":{"proteins_100g":1}}}""", "2")!!
        assertNull(bare.salt100g); assertNull(bare.sugars100g)
    }

    @Test fun sablonaDrziDetailAStareSablonyFunguji() {
        val i = MealRepeat.Item("Polévka", 5f, 10f, 2f, 80, 335f, 1f, "12:00", sugar = 3f, satFat = null, salt = 1.4f)
        val back = MealRepeat.decode(MealRepeat.encode(listOf(i))).single()
        assertEquals(3f, back.sugar!!, 0f); assertNull(back.satFat); assertEquals(1.4f, back.salt!!, 0f)
        val old = "Rohlík\u001F3.0\u001F25.0\u001F1.0\u001F120\u001F500.0\u001F1.0\u001F08:00"
        assertNull(MealRepeat.decode(old).single().salt)
    }
}
