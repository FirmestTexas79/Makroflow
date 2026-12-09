package cz.uhk.macroflow.nutrition

import cz.uhk.macroflow.data.SnackEntity
import cz.uhk.macroflow.nutrition.SnackCatalog.Group
import cz.uhk.macroflow.nutrition.SnackCatalog.Row
import cz.uhk.macroflow.nutrition.SnackCatalog.Timing
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SnackCatalogTest {

    private var nextId = 1
    private fun snack(name: String, weight: String, p: Float, s: Float, t: Float, pre: Boolean = false, kj: Float = 0f, fiber: Float = 0f) =
        SnackEntity(id = nextId++, name = name, weight = weight, p = p, s = s, t = t, isPre = pre, energyKj = kj, fiber = fiber)

    @Test
    fun portionParsing() {
        assertEquals(150f, SnackCatalog.portionGrams("150g"), 1e-4f)
        assertEquals(250f, SnackCatalog.portionGrams("250ml"), 1e-4f)
        assertEquals(1500f, SnackCatalog.portionGrams("1,5 kg"), 1e-4f)
        assertEquals(12.5f, SnackCatalog.portionGrams("12.5 g"), 1e-4f)
        assertEquals(100f, SnackCatalog.portionGrams("porce"), 1e-4f)
        assertEquals("ml", SnackCatalog.unit("250ml"))
        assertEquals("g", SnackCatalog.unit("60g"))
    }

    @Test
    fun groupsFollowEnergyNotGrams() {
        // Ořechy: víc sacharidů než bílkovin v gramech, ale energie hlavně z tuku
        assertEquals(Group.FAT, SnackCatalog.groupOf(snack("Vlašské ořechy", "100g", 18.4f, 14.6f, 60f)))
        assertEquals(Group.FAT, SnackCatalog.groupOf(snack("Avokádo", "100g", 1.9f, 0.4f, 23.5f)))
        assertEquals(Group.PROTEIN, SnackCatalog.groupOf(snack("Kuřecí prsa", "100g", 23.3f, 0.4f, 0.9f)))
        assertEquals(Group.CARBS, SnackCatalog.groupOf(snack("Banán", "100g", 0.3f, 23f, 0.3f)))
        // Lehké: brokolice má víc energie z bílkovin, ale jen ~33 kcal/100 g
        assertEquals(Group.LIGHT, SnackCatalog.groupOf(snack("Brokolice", "100g", 4.4f, 2.9f, 0.9f, kj = 140f)))
        // Tvaroh s ořechy: bílkoviny a tuk téměř vyrovnané → bílkoviny
        assertEquals(Group.PROTEIN, SnackCatalog.groupOf(snack("Tvaroh s ořechy", "200g", 24f, 8f, 10f)))
    }

    @Test
    fun energySplitSumsToOne() {
        val (p, s, t) = SnackCatalog.energySplit(10f, 40f, 8f)
        assertEquals(1f, p + s + t, 1e-5f)
        assertTrue(s > p && s > t)
    }

    @Test
    fun searchIgnoresDiacriticsAndWordOrder() {
        val chicken = snack("Kuřecí prsa (raw)", "100g", 23f, 0f, 1f)
        assertTrue(SnackCatalog.matches(chicken, "kure"))
        assertTrue(SnackCatalog.matches(chicken, "PRSA kuř"))
        assertFalse(SnackCatalog.matches(chicken, "krůtí"))
        assertTrue(SnackCatalog.matches(chicken, "  "))
    }

    @Test
    fun rowsHaveFavouritesThenGroups() {
        val a = snack("Skyr", "140g", 16f, 5f, 0f, pre = true)
        val b = snack("Banán", "100g", 0.3f, 23f, 0.3f, pre = true).copy(isFavorite = true)
        val c = snack("Mandle", "30g", 5f, 6f, 16f)
        val d = snack("Tuňák", "130g", 28f, 0f, 1f).copy(isFavorite = true)
        val rows = SnackCatalog.rows(listOf(d, b, a, c), "", Timing.ALL, mapOf("Skyr" to 30))
        val headers = rows.filterIsInstance<Row.Header>().map { it.category }
        // Oblíbené (hvězdička) první, pak kategorie v pořadí enumu – počet použití o oblíbenosti nerozhoduje
        assertEquals(listOf(null, FoodCategory.DAIRY, FoodCategory.NUTS), headers)
        val items = rows.filterIsInstance<Row.Item>()
        assertEquals(listOf("Tuňák", "Banán"), items.take(2).map { it.snack.name })
        assertEquals(4, items.size)
    }

    @Test
    fun tilesAndSections() {
        val skyr = snack("Skyr", "140g", 16f, 5f, 0f)
        val banan = snack("Banán", "100g", 0.3f, 23f, 0.3f).copy(isFavorite = true)
        val jablko = snack("Jablko", "150g", 0.4f, 17f, 0.2f)
        val list = listOf(banan, skyr, jablko)
        val tiles = SnackCatalog.tiles(list, Timing.ALL, mapOf("Skyr" to 4))
        assertEquals(SnackCatalog.Section.Favorites, tiles[0].section); assertEquals(1, tiles[0].count)
        assertEquals(SnackCatalog.Section.Frequent, tiles[1].section); assertEquals(listOf("Skyr"), tiles[1].preview)
        assertEquals(listOf(SnackCatalog.Section.Cat(FoodCategory.DAIRY), SnackCatalog.Section.Cat(FoodCategory.FRUIT)), tiles.drop(2).map { it.section })
        // Moje jídla hned za Oblíbenými, jen když nějaká jsou
        val withMine = SnackCatalog.tiles(list, Timing.ALL, emptyMap(), listOf("Shake", "Kaše"))
        assertEquals(SnackCatalog.Section.MyMeals, withMine[1].section); assertEquals(2, withMine[1].count)
        // Oblíbené jsou vidět i prázdné, Nejčastěji jen s historií
        val empty = SnackCatalog.tiles(listOf(skyr), Timing.ALL, emptyMap())
        assertEquals(listOf(SnackCatalog.Section.Favorites, SnackCatalog.Section.Cat(FoodCategory.DAIRY)), empty.map { it.section })
        // oddíl: hlavička zpět + položky, oblíbené první
        val fruit = SnackCatalog.sectionRows(listOf(jablko, banan), Timing.ALL, emptyMap(), SnackCatalog.Section.Cat(FoodCategory.FRUIT))
        assertEquals(Row.Back(SnackCatalog.Section.Cat(FoodCategory.FRUIT), 2), fruit[0])
        assertEquals("Banán", (fruit[1] as Row.Item).snack.name)
        val favs = SnackCatalog.sectionRows(list, Timing.ALL, emptyMap(), SnackCatalog.Section.Favorites)
        assertEquals(listOf("Banán"), favs.filterIsInstance<Row.Item>().map { it.snack.name })
    }

    @Test
    fun searchHidesFavouritesAndTimingFilters() {
        val a = snack("Skyr", "140g", 16f, 5f, 0f, pre = true)
        val d = snack("Tuňák", "130g", 28f, 0f, 1f)
        val rows = SnackCatalog.rows(listOf(a, d), "tun", Timing.ALL, mapOf("Tuňák" to 7))
        assertEquals(FoodCategory.FISH, (rows.first() as Row.Header).category)
        val pre = SnackCatalog.rows(listOf(a, d), "", Timing.PRE, emptyMap())
        assertEquals(listOf("Skyr"), pre.filterIsInstance<Row.Item>().map { it.snack.name })
    }

    @Test
    fun duplicatesShownOnce() {
        val rows = SnackCatalog.rows(listOf(snack("Avokádo", "100g", 1.9f, 0.4f, 23.5f), snack("Avokádo", "100g", 1.9f, 0.4f, 23.5f)), "", Timing.ALL, emptyMap())
        assertEquals(1, rows.filterIsInstance<Row.Item>().size)
    }

    @Test
    fun portionPresetsAreDistinctAndSorted() {
        val p = SnackCatalog.portionPresets(snack("Rýže", "100g", 3f, 40f, 0.5f)).map { it.grams }
        assertEquals(listOf(50f, 100f, 200f), p)
        val q = SnackCatalog.portionPresets(snack("Mléko", "250ml", 8f, 12f, 4f))
        assertEquals("100 ml", q.first().label)
    }

    @Test
    fun scalingUsesLabelEnergy() {
        // Palačinky: etiketa 1150 kJ ≈ 275 kcal / 180 g; z maker by vyšlo 272
        val pancakes = snack("Palačinky", "180g", 10f, 40f, 8f, kj = 1150f, fiber = 3f)
        val full = SnackCatalog.scale(pancakes, 180f)
        assertEquals(275, full.kcal)
        val half = SnackCatalog.scale(pancakes, 90f)
        assertEquals(5f, half.p, 1e-4f)
        assertTrue(half.kcal in 137..138)
        // Bez etikety: z maker
        val rice = SnackCatalog.scale(snack("Rýže", "100g", 7f, 77f, 1f), 100f)
        assertEquals(345, rice.kcal)
    }

    @Test
    fun categoryFilterAndCounts() {
        val list = listOf(snack("Skyr", "140g", 16f, 5f, 0f), snack("Banán", "100g", 0.3f, 23f, 0.3f), snack("Jablko", "150g", 0.4f, 17f, 0.2f))
        val fruit = SnackCatalog.rows(list, "", Timing.ALL, mapOf("Banán" to 9), FoodCategory.FRUIT)
        assertEquals(listOf(FoodCategory.FRUIT), fruit.filterIsInstance<Row.Header>().map { it.category })   // bez hvězdičky žádné Oblíbené
        assertEquals(2, fruit.filterIsInstance<Row.Item>().size)
        assertEquals(mapOf(FoodCategory.DAIRY to 1, FoodCategory.FRUIT to 2), SnackCatalog.counts(list, Timing.ALL))
    }
}
