package cz.uhk.macroflow.energy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WatchReferenceTest {

    private fun days(n: Int, model: Double, watch: Double) = List(n) { WatchReference.Day(model, watch) }

    @Test fun tooFewDaysIsNotReady() {
        val r = WatchReference.summarize(days(6, 3000.0, 2850.0), "Garmin")
        assertFalse(r.ready)
        assertEquals(6, r.wornDays)
        assertTrue(r.note.contains("máš 6"))
    }

    @Test fun daysWithoutDataDoNotCount() {
        val r = WatchReference.summarize(days(6, 3000.0, 2850.0) + WatchReference.Day(3000.0, 0.0))
        assertFalse(r.ready)
        assertEquals(6, r.wornDays)
    }

    @Test fun samuelsDataIsGoodMatch() {
        val r = WatchReference.summarize(days(23, 3000.0, 2850.0), "Garmin")
        assertTrue(r.ready)
        assertEquals(2850, r.watchMean)
        assertEquals(3000, r.modelMean)
        assertEquals(5, r.diffPct)
        assertEquals("Výdej podle hodinek (Garmin)", r.label)
        assertTrue(r.note.contains("o 5 % víc"))
        assertTrue(r.note.contains("Dobrá shoda"))
        assertTrue(r.note.contains("(23)"))
    }

    @Test fun bigDifferenceSaysSo() {
        val r = WatchReference.summarize(days(10, 2400.0, 3000.0))
        assertEquals(-20, r.diffPct)
        assertTrue(r.note.contains("o 20 % míň"))
        assertTrue(r.note.contains("Hodně se liší"))
        assertEquals("Výdej podle hodinek", r.label)
    }

    @Test fun meansAreOverSameDays() {
        val r = WatchReference.summarize(listOf(
            WatchReference.Day(2000.0, 2000.0), WatchReference.Day(4000.0, 4000.0)) + days(5, 3000.0, 3000.0))
        assertEquals(3000, r.watchMean)
        assertEquals(0, r.diffPct)
        assertTrue(r.note.contains("stejně"))
    }
}
