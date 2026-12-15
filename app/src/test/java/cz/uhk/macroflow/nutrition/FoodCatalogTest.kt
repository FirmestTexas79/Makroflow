package cz.uhk.macroflow.nutrition

import cz.uhk.macroflow.data.SnackEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.sql.DriverManager

/** Katalog potravin (docs/adr/0155, fáze 2): převod na špajzku, hledání a obsah assets/foods.db. */
class FoodCatalogTest {

    private fun food(name: String, brand: String? = null, kcal: Float = 200f, portion: Float? = null, id: Long = 1) =
        FoodCatalog.Food(id, name, brand, null, brand != null, kcal, 10f, 20f, 8f, 2f, 5f, 3f, 1.2f,
            "{\"ca_mg\":120,\"vitd_ug\":0.5}", portion, null)

    @Test fun normalizaceJakoVDatabazi() {
        assertEquals("kureci prsa 100 g", FoodCatalog.normalize("Kuřecí  prsa, 100 g!"))
        assertEquals(listOf("kure", "prsa"), FoodCatalog.tokens("  Kuře prsa "))
        assertTrue(FoodCatalog.tokens("k").isEmpty())
        assertEquals(listOf("chleb", "jablk", "banan"), FoodCatalog.tokens("chleba jablka banány"))
    }

    @Test fun prevodNaSpajzkuNaVychoziPorci() {
        val s = FoodCatalog.toSnack(food("Jogurt bílý", portion = 150f))
        assertEquals("150g", s.weight)
        assertEquals(15f, s.p, 0.01f); assertEquals(30f, s.s, 0.01f); assertEquals(12f, s.t, 0.01f)
        assertEquals(1.8f, s.salt!!, 0.01f)
        assertEquals(300.0, s.energyKj / 4.184, 0.5)   // 200 kcal/100 g × 1,5
        assertEquals("{\"ca_mg\":180,\"vitd_ug\":0.75}", s.micros)
        assertEquals(0, s.id)
        // bez porce → 100 g
        assertEquals("100g", FoodCatalog.toSnack(food("Rýže")).weight)
        // přepočet porce zpátky sedí se SnackCatalog
        assertEquals(300, SnackCatalog.scale(s, 150f).kcal)
    }

    @Test fun znackaVNazvu() {
        assertEquals("Jogurt bílý (Madeta)", FoodCatalog.displayName(food("Jogurt bílý", "Madeta")))
        assertEquals("Madeta Jogurt", FoodCatalog.displayName(food("Madeta Jogurt", "Madeta")))
    }

    @Test fun katalogBezPolozekZeSpajzky() {
        val pantry = listOf(SnackEntity(name = "Jogurt bílý (Madeta)", weight = "150g", p = 1f, s = 1f, t = 1f, isPre = false, energyKj = 0f, fiber = 0f))
        val foods = listOf(food("Jogurt bílý", "Madeta", id = 1), food("Jogurt řecký", "Olma", id = 2))
        val rows = SnackCatalog.withCatalog(emptyList(), foods, pantry)
        assertEquals(SnackCatalog.Row.CatalogHeader(1), rows.first())
        assertEquals(2L, (rows[1] as SnackCatalog.Row.CatalogItem).food.id)
        assertEquals(SnackCatalog.Row.CatalogFooter, rows.last())
        assertTrue(SnackCatalog.withCatalog(emptyList(), emptyList(), pantry).isEmpty())
    }

    @Test fun sqlDotaz() {
        val (sql, args) = FoodCatalog.searchSql(listOf("kure", "prsa"))
        assertEquals(2 + 2, args.size)  // 2× slovo + 2× řazení
        assertEquals("%kure%", args[0]); assertEquals("kure%", args[2]); assertEquals("% kure%", args[3])
        assertTrue(sql.contains("LIMIT ${FoodCatalog.LIMIT}"))
        // zástupné znaky LIKE z dotazu nepropadnou
        assertEquals("%50%", FoodCatalog.searchSql(listOf("5_0%")).second[0])
    }

    // ── Skutečná databáze ───────────────────────────────────────────────────

    private val dbFile = File("src/main/assets/foods.db")

    private fun search(q: String): List<String> {
        val (sql, args) = FoodCatalog.searchSql(FoodCatalog.tokens(q))
        DriverManager.getConnection("jdbc:sqlite:${dbFile.absolutePath}").use { c ->
            c.prepareStatement(sql).use { st ->
                args.forEachIndexed { i, a -> st.setString(i + 1, a) }
                st.executeQuery().use { rs -> return buildList { while (rs.next()) add(rs.getString("name")) } }
            }
        }
    }

    private fun scalar(sql: String): Long =
        DriverManager.getConnection("jdbc:sqlite:${dbFile.absolutePath}").use { c ->
            c.createStatement().use { it.executeQuery(sql).use { rs -> rs.next(); rs.getLong(1) } }
        }

    @Test fun databazeMaDeseTisicePolozek() {
        assertTrue(dbFile.exists())
        val n = scalar("SELECT count(*) FROM foods")
        assertTrue("položek $n", n >= 10_000)
        assertTrue(scalar("SELECT count(*) FROM foods WHERE src = 0") >= 2_000)
        // nic nesmyslného: energie a makra v mezích
        assertEquals(0L, scalar("SELECT count(*) FROM foods WHERE kcal > 950 OR protein + carbs + fat > 105 OR protein < 0"))
        // atribuce je uložená
        assertEquals(1L, scalar("SELECT count(*) FROM meta WHERE k = 'attribution' AND v LIKE '%Open Food Facts%'"))
    }

    /** docs/adr/0192: základní suroviny před párky, koláči a polévkami. */
    @Test fun zakladniSurovinyPrvni() {
        assertTrue(search("kure").first().startsWith("Kuřecí prsa"))
        assertTrue(search("kure").take(4).none { "párky" in it || "bratwurst" in it })
        assertTrue(search("tvaroh").first().startsWith("Tvaroh"))
        assertEquals("Banán", search("banan").first())
        assertTrue(search("ryze").first().startsWith("Rýže dlouhozrnná"))
        assertTrue(search("mleko").first().startsWith("Mléko polotučné"))
        assertTrue(search("losos").first().startsWith("Losos chovaný"))
    }

    @Test fun hledaniBezDiakritiky() {
        val kure = search("kure prsa")
        assertTrue(kure.toString(), kure.isNotEmpty() && kure.all { FoodCatalog.normalize(it).let { n -> "kure" in n && "prs" in n } })
        val ryze = search("ryze")
        assertTrue(ryze.toString(), ryze.first().startsWith("Rýže"))
        assertTrue(search("tvaroh").isNotEmpty())
        assertTrue(search("jablko").isNotEmpty())
        assertTrue(search("chleba").any { it.startsWith("Chléb") })
        assertTrue(search("hermelin").isNotEmpty())
        assertTrue(search("xqzv").isEmpty())
        // polština bez diakritiky je pryč (build_catalog.py POLISH), česká jména bez háčků zůstávají
        assertTrue(search("skyr").none { "islandzk" in FoodCatalog.normalize(it) || "smaku" in FoodCatalog.normalize(it) })
        assertEquals(0L, scalar("SELECT count(*) FROM foods WHERE norm LIKE '% o smaku %' OR norm LIKE '%waniliow%'"))
    }

    @Test fun kodyBezDuplicit() {
        assertEquals(0L, scalar("SELECT count(*) FROM (SELECT barcode FROM foods WHERE barcode IS NOT NULL GROUP BY barcode HAVING count(*) > 1)"))
    }
}
