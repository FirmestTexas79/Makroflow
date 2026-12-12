package cz.uhk.macroflow.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream

class DataExportTest {

    @Test fun cellsAreQuotedOnlyWhenNeeded() {
        assertEquals("Kapr", DataExport.cell("Kapr"))
        assertEquals("\"Rýže, vařená\"", DataExport.cell("Rýže, vařená"))
        assertEquals("\"Skyr \"\"vanilka\"\"\"", DataExport.cell("Skyr \"vanilka\""))
    }

    @Test fun numbersUseDotAndNoTrailingZeros() {
        assertEquals("100", DataExport.num(100f))
        assertEquals("12.5", DataExport.num(12.5f))
        assertEquals("0.33", DataExport.num(1.0 / 3))
        assertEquals("", DataExport.num(null))
        assertEquals("", DataExport.num(Float.NaN))
    }

    @Test fun zipHasAllTablesSortedAndUtf8() {
        val food = listOf(
            ConsumedSnackEntity(timestamp = 2, date = "2026-12-11", time = "12:00", name = "Kuře, grilované", p = 31f, s = 0f, t = 3.6f,
                calories = 165, energyKj = 690f, fiber = 0f, grams = 150f),
            ConsumedSnackEntity(timestamp = 1, date = "2026-12-10", time = "08:00", name = "Ovesné vločky", p = 13f, s = 60f, t = 7f,
                calories = 370, energyKj = 1550f, fiber = 10f))
        val t = DataExport.tables(food, emptyList(), listOf(CheckInEntity("2026-12-11", 80.4, 4, 3, 2)), emptyList(),
            listOf(StepsEntity("2026-12-11", 8123)), emptyList())
        assertEquals(listOf("jidlo.csv", "trenink.csv", "checkin.csv", "voda.csv", "kroky.csv", "miry.csv"), t.map { it.file })
        val jidlo = DataExport.csv(t[0]).lines()
        assertTrue(jidlo[0].startsWith("﻿datum,cas,nazev"))
        assertTrue(jidlo[1].startsWith("2026-12-10,08:00,Ovesné vločky,,370"))      // seřazeno podle data, bez gramů = prázdné
        assertTrue(jidlo[2].startsWith("2026-12-11,12:00,\"Kuře, grilované\",150,165,31"))

        val out = ByteArrayOutputStream(); DataExport.writeZip(t, out)
        val names = mutableListOf<String>()
        ZipInputStream(ByteArrayInputStream(out.toByteArray())).use { z -> while (true) { names += (z.nextEntry ?: break).name } }
        assertEquals(t.map { it.file } + "README.txt", names)
    }
}
