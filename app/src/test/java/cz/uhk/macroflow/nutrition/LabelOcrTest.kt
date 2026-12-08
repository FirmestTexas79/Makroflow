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

    /** Skutečný výstup ML Kit z fotky tabulky na emulátoru (nakřivo, „g“ čtené jako „9“, „Sůl“ jako „Sůi“). */
    @Test fun skutecnyVystupMlKit() {
        fun l(t: String, a: Int, b: Int, c: Int, d: Int, ang: Float) = Line(t, a, b, c, d, ang)
        val lines = listOf(
            l("výživové údaje", 49, 54, 303, 99, -1.62f), l("Energetická hodnota", 51, 121, 359, 167, -2.06f),
            l("Tuky", 52, 214, 124, 245, 0f), l("z toho nasycené mastné kyseliny", 74, 275, 571, 326, -1.72f),
            l("Sacharidy", 59, 370, 208, 402, 0f), l("z toho cukry", 81, 447, 259, 483, -0.86f),
            l("Vláknina", 64, 532, 193, 559, 0f), l("Bilkoviny", 68, 611, 202, 643, 0f), l("Sůi", 69, 689, 115, 720, -4.09f),
            l("na 100g", 627, 40, 767, 77, -2.2f), l("1590 kJ/378 kcb36 kJ l 151 kcal", 630, 95, 1141, 140, -1.99f),
            l("8,19", 632, 192, 706, 224, 1.84f), l("1,4 g", 636, 273, 709, 303, 0.94f), l("60g", 637, 353, 702, 384, 5.17f),
            l("219", 640, 433, 704, 464, 3.26f), l("7,8 g", 643, 513, 716, 543, 1.08f), l("10 g", 646, 592, 710, 624, 2.55f),
            l("na porci 40 g", 887, 27, 1079, 66, -1.64f), l("0,35 g", 648, 671, 742, 705, 3.03f),
            l("3,2 g", 893, 186, 966, 215, 0f), l("0,6g", 894, 264, 968, 294, 1.23f), l("24 g", 898, 346, 961, 376, 0f),
            l("8,4 g", 900, 423, 974, 455, 2.72f), l("3,1 9", 903, 503, 977, 534, 1.61f), l("4,0 g", 906, 586, 980, 615, 0f),
            l("0,14 g", 908, 662, 1001, 695, 1.26f)
        )
        val r = LabelOcr.parse(lines)
        assertEquals(378f, r.kcal!!, 0f)
        assertEquals(8.1f, r.fat!!, 0.001f); assertEquals(1.4f, r.satFat!!, 0f)
        assertEquals(60f, r.carbs!!, 0f); assertEquals(21f, r.sugar!!, 0f)
        assertEquals(7.8f, r.fiber!!, 0f); assertEquals(10f, r.protein!!, 0f); assertEquals(0.35f, r.salt!!, 0f)
        assertEquals(8, r.found)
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
