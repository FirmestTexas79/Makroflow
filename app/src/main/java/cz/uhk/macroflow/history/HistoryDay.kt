package cz.uhk.macroflow.history

import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Souhrn dne v Historii (docs/adr/0157) – logika bez Androidu (pokryto testy):
 * značka dne v kalendáři, popisek data, hodnocení energie a souhrn tréninku.
 */
object HistoryDay {

    /** Tečka pod dnem v kalendáři. */
    enum class Mark { NONE, LOGGED, ON_TARGET, OVER }

    /**
     * NONE = nic nezapsáno; ON_TARGET = energie ±10 % cíle a bílkoviny aspoň 90 %;
     * OVER = víc než 15 % nad cílem; jinak LOGGED (zapsáno, ale mimo pásmo).
     */
    fun mark(items: Int, eatenKcal: Double, targetKcal: Double, eatenProtein: Double, targetProtein: Double): Mark {
        if (items <= 0 || targetKcal <= 0) return Mark.NONE
        val r = eatenKcal / targetKcal
        return when {
            r > 1.15 -> Mark.OVER
            r in 0.9..1.1 && eatenProtein >= 0.9 * targetProtein -> Mark.ON_TARGET
            else -> Mark.LOGGED
        }
    }

    private val CS = Locale("cs")

    /** „Dnes“, „Včera“, jinak „Pondělí 7. prosince“ (u jiného roku i s rokem). */
    fun label(date: LocalDate, today: LocalDate = LocalDate.now()): String = when (date) {
        today -> "Dnes"
        today.minusDays(1) -> "Včera"
        else -> {
            val dow = date.dayOfWeek.getDisplayName(TextStyle.FULL, CS).replaceFirstChar { it.uppercase() }
            val month = date.month.getDisplayName(TextStyle.FULL, CS)   // genitiv: „prosince“
            "$dow ${date.dayOfMonth}. $month" + if (date.year != today.year) " ${date.year}" else ""
        }
    }

    /** Krátké hodnocení energie vpravo od čísla. */
    fun kcalVerdict(eaten: Double, target: Double, isToday: Boolean): String {
        if (target <= 0) return ""
        val diff = (eaten - target).roundToInt()
        val r = eaten / target
        return when {
            eaten <= 0 -> if (isToday) "zatím nic" else "nezapsáno"
            r in 0.9..1.1 -> "v cíli ✓"
            diff > 0 -> "+${fmt(diff)} nad cíl"
            isToday -> "zbývá ${fmt(-diff)}"
            else -> "${fmt(abs(diff))} pod cílem"
        }
    }

    /** „18 sérií · 6 cviků · 4 320 kg“ (objem jen z pracovních sérií s váhou). */
    fun workoutSummary(sets: Int, exercises: Int, volumeKg: Double): String {
        val s = when { sets == 1 -> "série"; sets in 2..4 -> "série"; else -> "sérií" }
        val e = when { exercises == 1 -> "cvik"; exercises in 2..4 -> "cviky"; else -> "cviků" }
        val parts = mutableListOf("$sets $s", "$exercises $e")
        if (volumeKg > 0) parts += "${fmt(volumeKg.roundToInt())} kg"
        return parts.joinToString(" · ")
    }

    fun fmt(v: Int): String = String.format(CS, "%,d", v).replace(' ', ' ').replace(' ', ' ')
}
