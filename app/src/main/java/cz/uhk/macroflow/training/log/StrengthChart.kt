package cz.uhk.macroflow.training.log

import java.time.LocalDate
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * Data pro graf síly u cviku v tréninku (docs/adr/0204): posledních [WEEKS] týdnů, bod za každý trénink
 * (nejlepší série dne, jako u [StrengthModel.observations]), čára odhadu 1RM ze [StrengthModel] den po dni
 * a pásmo 95% nejistoty. Odhad v každém dni počítá jen z tréninků do toho dne, takže čára ukazuje,
 * co model věděl tehdy (nevyhlazuje zpětně). Čistý Kotlin, pokryto testy.
 */
object StrengthChart {
    const val WEEKS = 12
    /** Graf má smysl až od dvou tréninků v okně. */
    const val MIN_SESSIONS = 2

    data class Day(val day: Int, val e1rm: Double, val lower: Double, val upper: Double)

    data class Data(
        val fromDay: Int,
        val toDay: Int,
        val sessions: List<StrengthModel.Observation>,
        val line: List<Day>,
        val yMin: Double,
        val yMax: Double,
        /** Vodorovné čáry s popiskem v kg (zaokrouhlené na „hezký“ krok). */
        val yTicks: List<Double>,
        val summary: String
    )

    fun build(sets: List<LoggedSet>, today: Int): Data? {
        val all = StrengthModel.observations(sets.filter { it.day <= today })
        val windowStart = today - WEEKS * 7 + 1
        val inWindow = all.filter { it.day >= windowStart }
        if (inWindow.size < MIN_SESSIONS) return null
        val from = maxOf(windowStart, inWindow.first().day)
        val line = (from..today).mapNotNull { d ->
            StrengthModel.estimate(sets, d)?.let { Day(d, it.e1rm, it.lower, it.upper) }
        }
        if (line.isEmpty()) return null

        val lo = minOf(line.minOf { it.lower }, inWindow.minOf { it.e1rm })
        val hi = maxOf(line.maxOf { it.upper }, inWindow.maxOf { it.e1rm })
        val step = niceStep((hi - lo) / 3.0)
        val yMin = floor(lo / step) * step
        val yMax = ceil(hi / step) * step
        val ticks = generateSequence(yMin) { it + step }.takeWhile { it <= yMax + 1e-9 }.toList()

        val start = line.first().e1rm; val end = line.last().e1rm
        val pct = ((end - start) / start * 100).roundToInt()
        val change = when { pct > 0 -> "+$pct %"; pct < 0 -> "−${-pct} %"; else -> "beze změny" }
        val since = if (from == windowStart) "Za $WEEKS týdnů" else "Od ${date(from)}"
        val summary = "$since: 1RM ${LogSetSheet.rm(start)} → ${LogSetSheet.rm(end)} kg ($change), " +
            "${inWindow.size} ${trenink(inWindow.size)}"
        return Data(from, today, inWindow, line, yMin, yMax, ticks, summary)
    }

    /** Krok mřížky 1 / 2,5 / 5 / 10 / 20 / 25 / 50 kg – nejmenší, který není menší než [raw]. */
    fun niceStep(raw: Double): Double =
        listOf(1.0, 2.5, 5.0, 10.0, 20.0, 25.0, 50.0, 100.0).firstOrNull { it >= raw } ?: 100.0

    fun date(day: Int): String = LocalDate.ofEpochDay(day.toLong()).let { "${it.dayOfMonth}. ${it.monthValue}." }

    private fun trenink(n: Int) = when { n == 1 -> "trénink"; n in 2..4 -> "tréninky"; else -> "tréninků" }
}
