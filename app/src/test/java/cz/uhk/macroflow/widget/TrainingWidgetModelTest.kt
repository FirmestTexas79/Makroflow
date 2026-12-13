package cz.uhk.macroflow.widget

import cz.uhk.macroflow.training.rest.RestCore
import cz.uhk.macroflow.training.rest.RestState
import org.junit.Assert.assertEquals
import org.junit.Test

class TrainingWidgetModelTest {
    private val t0 = 1_000_000_000L
    private val rest = RestState(t0, "bench", 120_000, setLabel = "80 kg × 9")

    @Test fun pauzaBezi() {
        val ui = TrainingWidgetModel.build(rest, t0 + 30_000, 0, "Bench", "Push A", 2)
        assertEquals(TrainingWidgetModel.Mode.RESTING, ui.mode)
        assertEquals(t0 + 120_000, ui.endAt)
        assertEquals(t0 + 120_000, ui.nextRefreshAt)
        assertEquals("minule 80 kg × 9", ui.sub)
    }

    @Test fun dalsiSerieAzDoKonceOkna() {
        val ui = TrainingWidgetModel.build(rest, t0 + 600_000, 0, "Bench", "Push A", 2)
        assertEquals(TrainingWidgetModel.Mode.NEXT_SET, ui.mode)
        assertEquals(t0 + RestCore.ACTIVE_WINDOW_MS, ui.nextRefreshAt)
        assertEquals(TrainingWidgetModel.Mode.IDLE,
            TrainingWidgetModel.build(rest, t0 + RestCore.ACTIVE_WINDOW_MS + 1, 0, "Bench", "Push A", 2).mode)
    }

    @Test fun konecTreninkuAPreskoceni() {
        assertEquals(TrainingWidgetModel.Mode.IDLE, TrainingWidgetModel.build(rest, t0 + 30_000, t0 + 1, "Bench", "Push A", 2).mode)
        assertEquals(TrainingWidgetModel.Mode.IDLE, TrainingWidgetModel.build(rest.copy(skipped = true), t0 + 30_000, 0, "Bench", null, 0).mode)
    }

    @Test fun dnesniTrenink() {
        assertEquals("Push A", TrainingWidgetModel.build(null, t0, 0, null, "Push A", 0).title)
        assertEquals("klepni a začni", TrainingWidgetModel.build(null, t0, 0, null, "Push A", 0).sub)
        assertEquals("Dnes volno", TrainingWidgetModel.build(null, t0, 0, null, null, 0).title)
        assertEquals("dnes 5 sérií · klepni a pokračuj", TrainingWidgetModel.build(null, t0, 0, null, "Pull B", 5).sub)
    }
}
