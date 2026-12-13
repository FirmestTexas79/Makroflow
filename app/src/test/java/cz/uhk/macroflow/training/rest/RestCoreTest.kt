package cz.uhk.macroflow.training.rest

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** Stavový automat pauzy (docs/adr/0186). */
class RestCoreTest {
    private val t0 = 1_000_000_000L
    private val base = 120_000L

    @Test fun startBeziKonci() {
        val s = RestCore.start(null, t0, "bench", base, t0)!!
        assertEquals(RestStatus.Running(base, base, t0 + base), RestCore.status(s, t0))
        assertEquals(RestStatus.Over(10_000, t0 + base), RestCore.status(s, t0 + base + 10_000))
        assertEquals(RestStatus.None, RestCore.status(s, t0 + base + RestCore.OVER_SHOWN_MS + 1))
    }

    @Test fun plus30BeziciIDobehla() {
        val s = RestCore.start(null, t0, "bench", base, t0)!!
        val p = RestCore.plus(s, t0 + 60_000)!!
        assertEquals(t0 + base + 30_000, p.endAt)
        // po konci: znovu 30 s od teď
        val late = RestCore.plus(s, t0 + base + 50_000)!!
        assertEquals(t0 + base + 50_000 + 30_000, late.endAt)
    }

    @Test fun preskocitAKonecTreninku() {
        val s = RestCore.start(null, t0, "bench", base, t0)!!
        assertEquals(RestStatus.None, RestCore.status(RestCore.skip(s), t0 + 1000))
        assertEquals(RestStatus.None, RestCore.status(s, t0 + 1000, endedAt = t0 + 500))
        // nová série po přeskočení pauzu zase rozběhne
        val next = RestCore.start(RestCore.skip(s), t0 + 200_000, "row", base, t0 + 200_000)!!
        assertTrue(RestCore.status(next, t0 + 201_000) is RestStatus.Running)
    }

    @Test fun vibrujeJednou() {
        val s = RestCore.start(null, t0, "bench", base, t0)!!
        val (first, s2) = RestCore.claimAlert(s, t0 + base + 100)
        assertTrue(first)
        assertFalse(RestCore.claimAlert(s2, t0 + base + 200).first)     // okno i mapa i budík – jen jednou
        assertFalse(RestCore.claimAlert(s, t0 + 1000).first)             // ještě běží
        // +30 s po konci = nový konec = smí vibrovat znovu
        val again = RestCore.plus(s2, t0 + base + 300)
        assertTrue(RestCore.claimAlert(again, again!!.endAt + 10).first)
    }

    @Test fun staraAUpravenaSerie() {
        val s = RestCore.start(null, t0, "bench", base, t0, "80 kg × 8")!!
        assertSame(s, RestCore.start(s, t0 - 5_000, "squat", base, t0 + 1000))                  // starší série
        assertEquals("row", RestCore.start(s, t0, "row", base, t0 + 1000)!!.exerciseId)           // úprava téže
        assertEquals(t0 + base, RestCore.start(s, t0, "row", base, t0 + 1000)!!.endAt)            // pauza běží dál
        assertNull(RestCore.start(null, t0 - RestCore.ACTIVE_WINDOW_MS - 1, "x", base, t0))      // historie, ne trénink
        // zapsaná až po skončení pauzy (obnova Zpět) – nevibruje
        val restored = RestCore.start(null, t0, "x", base, t0 + base + 5_000)!!
        assertFalse(RestCore.claimAlert(restored, t0 + base + 6_000).first)
    }

    @Test fun smazaniPosledniSerie() {
        val s = RestCore.start(null, t0 + 300_000, "bench", base, t0 + 300_000)!!
        val back = RestCore.afterDelete(s, t0 + 300_000, t0, "squat", base, t0 + 310_000)!!
        assertEquals(t0, back.setAt)
        assertFalse(RestCore.claimAlert(back, t0 + 320_000).first)       // starší pauza už doběhla – žádná vibrace
        assertNull(RestCore.afterDelete(s, t0 + 300_000, null, null, base, t0 + 310_000))
        assertSame(s, RestCore.afterDelete(s, t0, t0, "x", base, t0 + 310_000))   // smazaná jiná série
    }
}
