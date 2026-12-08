package cz.uhk.macroflow.history

import cz.uhk.macroflow.history.HistoryDay.Mark
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

/** Souhrn dne v Historii (docs/adr/0157). */
class HistoryDayTest {

    @Test fun znackaDne() {
        assertEquals(Mark.NONE, HistoryDay.mark(0, 0.0, 2500.0, 0.0, 150.0))
        assertEquals(Mark.ON_TARGET, HistoryDay.mark(5, 2450.0, 2500.0, 140.0, 150.0))
        assertEquals(Mark.LOGGED, HistoryDay.mark(5, 2450.0, 2500.0, 90.0, 150.0))     // málo bílkovin
        assertEquals(Mark.LOGGED, HistoryDay.mark(2, 1200.0, 2500.0, 60.0, 150.0))      // málo energie
        assertEquals(Mark.OVER, HistoryDay.mark(6, 3000.0, 2500.0, 160.0, 150.0))
    }

    @Test fun popisekData() {
        val today = LocalDate.of(2026, 12, 8)
        assertEquals("Dnes", HistoryDay.label(today, today))
        assertEquals("Včera", HistoryDay.label(today.minusDays(1), today))
        assertEquals("Pondělí 30. listopadu", HistoryDay.label(LocalDate.of(2026, 11, 30), today))
        assertEquals("Středa 31. prosince 2025", HistoryDay.label(LocalDate.of(2025, 12, 31), today))
    }

    @Test fun hodnoceniEnergie() {
        assertEquals("v cíli ✓", HistoryDay.kcalVerdict(2450.0, 2500.0, false))
        assertEquals("zbývá 1 289", HistoryDay.kcalVerdict(1211.0, 2500.0, true))
        assertEquals("1 289 pod cílem", HistoryDay.kcalVerdict(1211.0, 2500.0, false))
        assertEquals("+500 nad cíl", HistoryDay.kcalVerdict(3000.0, 2500.0, false))
        assertEquals("nezapsáno", HistoryDay.kcalVerdict(0.0, 2500.0, false))
    }

    @Test fun souhrnTreninku() {
        assertEquals("18 sérií · 6 cviků · 4 320 kg", HistoryDay.workoutSummary(18, 6, 4320.4))
        assertEquals("3 série · 1 cvik", HistoryDay.workoutSummary(3, 1, 0.0))
    }
}
