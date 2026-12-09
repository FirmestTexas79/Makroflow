package cz.uhk.macroflow.nutrition

import cz.uhk.macroflow.data.SnackEntity
import cz.uhk.macroflow.nutrition.QuickFood.Kind
import cz.uhk.macroflow.nutrition.QuickFood.Row
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Rychlé přidání jídla odkudkoli (docs/adr/0155, fáze 3). */
class QuickFoodTest {

    private fun s(name: String, id: Int) = SnackEntity(id = id, name = name, weight = "100g", p = 10f, s = 10f, t = 5f, isPre = false, energyKj = 0f, fiber = 0f)
    private fun f(name: String, id: Long) = FoodCatalog.Food(id, name, null, null, false, 100f, 5f, 10f, 2f, null, null, null, null, null, null, null)

    private val pantry = listOf(s("Rohlík", 1), s("Tvaroh", 2), s("Banán", 3), s("Rohlík", 4))

    @Test fun bezDotazuNejcastejsi() {
        val rows = QuickFood.rows(pantry, mapOf("Banán" to 5, "Tvaroh" to 2), "", emptyList())
        assertEquals(Row.Header(Kind.FREQUENT, 3), rows[0])          // duplicitní rohlík jednou
        assertEquals(listOf("Banán", "Tvaroh", "Rohlík"), rows.drop(1).map { (it as Row.Item).snack.name })
    }

    @Test fun oblibenePrvniANeopakujiSe() {
        val withFav = listOf(s("Rohlík", 1), s("Tvaroh", 2).copy(isFavorite = true), s("Banán", 3))
        val rows = QuickFood.rows(withFav, mapOf("Banán" to 5, "Tvaroh" to 9), "", emptyList())
        assertEquals(Row.Header(Kind.FAVORITES, 1), rows[0])
        assertEquals("Tvaroh", (rows[1] as Row.Item).snack.name)
        assertEquals(Row.Header(Kind.FREQUENT, 1), rows[2])              // jen použité, bez oblíbených
        assertEquals(listOf("Banán"), rows.drop(3).map { (it as Row.Item).snack.name })
        // při hledání oblíbená shoda první
        val q = QuickFood.rows(listOf(s("Tvaroh měkký", 1), s("Tvaroh tučný", 2).copy(isFavorite = true)), emptyMap(), "tvaroh", emptyList())
        assertEquals("Tvaroh tučný", (q[1] as Row.Item).snack.name)
    }

    @Test fun mojeJidlaVRychlemPridani() {
        val part = MealRepeat.Part("Skyr", 140f, 16f, 5f, 0f, 0f, 350f, 84f)
        val meal = MealRepeat.MyMeal("Shake bulk", listOf(MealRepeat.Item("Shake bulk", 40f, 90f, 10f, 620, 2600f, 4f, "16:00",
            grams = 500f, parts = MealRepeat.encodeParts(listOf(part)))), "2026-12-09", 3)
        val rows = QuickFood.rows(listOf(s("Rohlík", 1).copy(isFavorite = true)), emptyMap(), "", emptyList(), listOf(meal))
        assertEquals(Row.Header(Kind.FAVORITES, 1), rows[0])
        assertEquals(Row.Header(Kind.MEALS, 1), rows[2])                  // hned za oblíbenými
        assertEquals(Row.Meal(meal), rows[3])
        // hledání najde i jídlo
        val q = QuickFood.rows(emptyList(), emptyMap(), "shake", emptyList(), listOf(meal))
        assertEquals(listOf(Row.Header(Kind.MEALS, 1), Row.Meal(meal)), q)
        assertEquals("500g", QuickFood.mealSnack(meal).weight)
    }

    @Test fun bezHistorieSpajzka() {
        val rows = QuickFood.rows(pantry, emptyMap(), "", emptyList())
        assertEquals(Row.Header(Kind.PANTRY, 3), rows[0])
    }

    @Test fun sDotazemSpajzkaPakKatalog() {
        val rows = QuickFood.rows(pantry, emptyMap(), "rohl", listOf(f("Rohlík", 10), f("Rohlík celozrnný", 11)))
        assertEquals(Row.Header(Kind.PANTRY, 1), rows[0])
        assertEquals(Row.Header(Kind.CATALOG, 1), rows[2])               // „Rohlík“ už ve špajzce je
        val item = rows[3] as Row.Item
        assertEquals("Rohlík celozrnný", item.snack.name)
        assertEquals(11L, item.food!!.id)
        assertEquals(Row.Footer, rows.last())
    }

    @Test fun nicNenalezeno() {
        assertTrue(QuickFood.rows(pantry, emptyMap(), "xyz", emptyList()).isEmpty())
    }

    @Test fun skenNa100g() {
        val p = ScannedProduct("8590000000000", "Jogurt", 4f, 6f, 3f, 0f, 280f, sugars100g = 5f, satFat100g = null, salt100g = 0.1f)
        val snack = QuickFood.fromScan(p)
        assertEquals("100g", snack.weight)
        assertEquals(280f, snack.energyKj, 0f)
        assertEquals(5f, snack.sugar!!, 0f); assertNull(snack.satFat)
        // bez energie z etikety → z maker
        assertTrue(QuickFood.fromScan(p.copy(energyKj100g = 0f)).energyKj > 0f)
    }
}
