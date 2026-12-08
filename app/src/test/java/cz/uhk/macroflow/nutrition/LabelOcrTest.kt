package cz.uhk.macroflow.nutrition

import cz.uhk.macroflow.nutrition.LabelOcr.Line
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Čtení nutriční tabulky z fotky (docs/adr/0156). */
class LabelOcrTest {

    @Test fun ceskaTabulkaNaRadcich() {
        val r = LabelOcr.parseText("""
            Výživové údaje        100 g     porce 30 g
            Energetická hodnota 1520 kJ / 362 kcal  456 kJ / 109 kcal
            Tuky 7,0 g 2,1 g
            - z toho nasycené mastné kyseliny 1,2 g 0,4 g
            Sacharidy 58 g 17 g
            - z toho cukry 1,1 g 0,3 g
            Vláknina 10 g 3,0 g
            Bílkoviny 13 g 3,9 g
            Sůl 0,02 g <0,01 g
        """.trimIndent())
        assertEquals(362f, r.kcal!!, 0.01f)
        assertEquals(7f, r.fat!!, 0f); assertEquals(1.2f, r.satFat!!, 0f)
        assertEquals(58f, r.carbs!!, 0f); assertEquals(1.1f, r.sugar!!, 0f)
        assertEquals(10f, r.fiber!!, 0f); assertEquals(13f, r.protein!!, 0f)
        assertEquals(0.02f, r.salt!!, 0.0001f)
        assertEquals(8, r.found); assertTrue(r.usable)
    }

    @Test fun sloupceRozpadleNaBloky() {
        // OCR vrátí názvy v jednom sloupci a čísla ve druhém – páruje se podle výšky řádku
        val labels = listOf("Energie", "Tuky", "z toho nasycené mastné kyseliny", "Sacharidy", "z toho cukry", "Bílkoviny", "Sůl")
        val values = listOf("1046 kJ / 250 kcal", "12 g", "7,5 g", "4,0 g", "4,0 g", "31 g", "1,6 g")
        val ri = listOf("13 %", "17 %", "38 %", "2 %", "4 %", "62 %", "27 %")
        val lines = labels.mapIndexed { i, t -> Line(t, 40, 100 + i * 50, 400, 140 + i * 50) } +
            values.mapIndexed { i, t -> Line(t, 600, 102 + i * 50, 800, 138 + i * 50) } +
            ri.mapIndexed { i, t -> Line(t, 900, 101 + i * 50, 980, 139 + i * 50) }
        val r = LabelOcr.parse(lines.shuffled(java.util.Random(4)))
        assertEquals(250f, r.kcal!!, 0f)
        assertEquals(12f, r.fat!!, 0f); assertEquals(7.5f, r.satFat!!, 0f)
        assertEquals(4f, r.carbs!!, 0f); assertEquals(4f, r.sugar!!, 0f)
        assertEquals(31f, r.protein!!, 0f); assertEquals(1.6f, r.salt!!, 0f)
        assertNull(r.fiber)
    }

    @Test fun fotkaNakrivo() {
        // pravý konec řádků o 3° výš: hodnoty 600 px vpravo jsou o ~31 px výš než název (řádky po 45 px)
        val tilt = -3f
        val k = kotlin.math.tan(Math.toRadians(tilt.toDouble())).toFloat()
        val labels = listOf("Tuky", "z toho nasycené mastné kyseliny", "Sacharidy", "z toho cukry", "Bílkoviny")
        val values = listOf("8,1 g", "1,4 g", "60 g", "21 g", "10 g")
        val lines = labels.mapIndexed { i, t -> val y = 100 + i * 45; LabelOcr.Line(t, 40, y, 400, y + 32, tilt) } +
            values.mapIndexed { i, t -> val y = (100 + i * 45 + 640 * k).toInt(); LabelOcr.Line(t, 620, y, 720, y + 32, tilt) }
        val r = LabelOcr.parse(lines)
        assertEquals(8.1f, r.fat!!, 0f); assertEquals(1.4f, r.satFat!!, 0f)
        assertEquals(60f, r.carbs!!, 0f); assertEquals(21f, r.sugar!!, 0f); assertEquals(10f, r.protein!!, 0f)
    }

    @Test fun jenKilojouly() {
        val r = LabelOcr.parseText("Energy 1674 kJ\nFat 20 g\nCarbohydrate 50 g\nof which sugars 30 g\nProtein 6 g\nSalt 0.5 g")
        assertEquals(400f, r.kcal!!, 0.2f)
        assertEquals(30f, r.sugar!!, 0f); assertEquals(0.5f, r.salt!!, 0f)
    }

    @Test fun lomenoKjKcal() {
        val r = LabelOcr.parseText("Energie (kJ/kcal) 1520/362\nBílkoviny 13 g")
        assertEquals(362f, r.kcal!!, 0f)
    }

    @Test fun nemeckaAMg() {
        val r = LabelOcr.parseText("Brennwert 2252 kJ / 539 kcal\nFett 31 g\ndavon gesättigte Fettsäuren 11 g\nKohlenhydrate 57 g\ndavon Zucker 56 g\nEiweiß 6,3 g\nSalz 107 mg")
        assertEquals(539f, r.kcal!!, 0f); assertEquals(11f, r.satFat!!, 0f)
        assertEquals(56f, r.sugar!!, 0f); assertEquals(0.107f, r.salt!!, 0.0001f)
    }

    @Test fun slozeniSeIgnoruje() {
        val r = LabelOcr.parseText("Složení: pšeničná mouka 45 %, cukr, sůl, kypřicí látka E 450\nTuky 5 g\nnenasycené mastné kyseliny 3 g")
        assertNull(r.sugar); assertNull(r.salt); assertNull(r.satFat)
        assertEquals(5f, r.fat!!, 0f)
    }

    @Test fun nicNeprectenoNeniPouzitelne() {
        val r = LabelOcr.parseText("Uchovávejte v suchu\nMinimální trvanlivost do 12. 3. 2027")
        assertEquals(0, r.found); assertFalse(r.usable)
    }

    @Test fun nesmyslySePrestaneVzit() {
        // cukry víc než sacharidy = OCR spletl čárku
        val r = LabelOcr.parseText("Sacharidy 4,5 g\nz toho cukry 45 g")
        assertEquals(4.5f, r.carbs!!, 0f); assertNull(r.sugar)
    }
}
