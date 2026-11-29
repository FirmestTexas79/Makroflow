package cz.uhk.macroflow.pokemon.skills

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** Aktivní vykopávka (docs/adr/0123): lopatka, štětec, vítr a vyzvednutí. */
class ExcavationTest {
    private fun dig(a: Artifact = Artifact.AMMONITE, seed: Int = 1): Excavation {
        val px = DigArt.find(a)
        val mask = BooleanArray(24 * 24) { (px[it] ushr 24) != 0 }
        return Excavation(a, mask, Archaeology.spec(a.rarity), 10, Random(seed))
    }

    @Test fun artifactLiesInsideThePitWithMargin() {
        for (a in Artifact.entries) {
            val e = dig(a)
            assertTrue(a.name, e.artCells.size in 4..30)
            for (i in e.artCells) {
                val c = i % Excavation.COLS; val r = i / Excavation.COLS
                assertTrue(c in 0 until Excavation.COLS && r in 0 until Excavation.ROWS)
            }
            assertTrue(e.artCells.all { e.layers[it] == a.rarity.let { r -> Archaeology.spec(r).layers } })
        }
    }

    @Test fun carefulDigIsPerfect() {
        val e = dig()
        // lopatkou jen do jemné vrstvy, pak štětec v pásmu
        for (i in e.layers.indices) while (e.layers[i] > 1 || (!e.art[i] && e.layers[i] > 0)) e.dig(i)
        assertEquals(Excavation.Phase.BRUSH, e.phase)
        val mid = (e.spec.bandLo + e.spec.bandHi) / 2
        while (e.phase == Excavation.Phase.BRUSH) for (i in e.artCells) e.brush(i, 4f, mid, 0.05f)
        assertEquals(Excavation.Phase.LIFT, e.phase)
        var t = 0f
        while (e.phase == Excavation.Phase.LIFT && t < 20f) { e.liftStep(0.05f, true, e.tilt * 22f); t += 0.05f }
        assertEquals(Excavation.Phase.DONE, e.phase)
        assertTrue("${e.integrity}", e.integrity >= 85f)
        assertEquals(Quality.PERFECT, e.quality)
    }

    @Test fun trowelOnTheFineLayerCracks() {
        val e = dig()
        val i = e.artCells.first()
        while (e.layers[i] > 1) e.dig(i)
        assertTrue(e.specks(i))
        assertEquals(Excavation.DigResult.CRACK, e.dig(i))
        assertTrue(e.cracked[i])
        assertEquals(100f - Excavation.CRACK_DAMAGE, e.integrity, 0.01f)
    }

    @Test fun brushTooFastScratchesTooSlowWears() {
        val e = dig(Artifact.DEATH_MASK)
        for (i in e.artCells) while (e.layers[i] > 1) e.dig(i)
        val i = e.artCells.first()
        val fast = e.brush(i, 1f, e.spec.bandHi * 2.5f, 0.1f)
        assertTrue(fast > 0f)
        val j = e.artCells.last()
        val slow = e.brush(j, 0.1f, e.spec.bandLo / 3, 0.1f)
        assertTrue(slow > 0f)
        val ok = e.brush(j, 1f, (e.spec.bandLo + e.spec.bandHi) / 2, 0.1f)
        assertEquals(0f, ok, 0f)
    }

    @Test fun windCoversCleanCellsAgain() {
        val e = dig()
        for (i in e.artCells) while (e.layers[i] > 1) e.dig(i)
        val i = e.artCells.first()
        while (e.layers[i] > 0) e.brush(i, 5f, (e.spec.bandLo + e.spec.bandHi) / 2, 0.05f)
        val covered = e.wind(5)
        assertTrue(i in covered)
        assertEquals(1, e.layers[i])
    }
}
