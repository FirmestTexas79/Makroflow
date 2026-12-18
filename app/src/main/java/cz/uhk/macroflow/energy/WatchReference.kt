package cz.uhk.macroflow.energy

import kotlin.math.roundToInt

/**
 * Výdej podle hodinek jako druhý údaj v panelu „Jak jsem to spočítal“ (docs/adr/0203).
 * Jen pro srovnání – do cíle se nepočítá. Porovnávají se stejné dny: jen ty, kdy byly hodinky
 * nasazené (bez nich hodinky hlásí jen klidový výdej a průměr by byl o stovky kcal níž).
 * Bez Androidu, aby šla otestovat.
 */
object WatchReference {
    const val WINDOW_DAYS = 28
    const val MIN_DAYS = 7
    /** Do kolika % rozdílu je to „dobrá shoda“ – oba odhady mají samy chybu kolem 10 %. */
    const val GOOD_MATCH_PCT = 10

    /** Jeden den s nasazenými hodinkami: výdej podle rovnic aplikace (bez korekce) a podle hodinek. */
    data class Day(val modelKcal: Double, val watchKcal: Double)

    data class Result(
        val ready: Boolean,
        val wornDays: Int,
        val watchMean: Int,
        val modelMean: Int,
        /** O kolik % jsou rovnice aplikace nad (+) nebo pod (−) hodinkami. */
        val diffPct: Int,
        val label: String,
        val note: String
    )

    /** [source] je název do popisku („Garmin“, „hodinky“). */
    fun summarize(days: List<Day>, source: String = "hodinky"): Result {
        val label = if (source == "hodinky") "Výdej podle hodinek" else "Výdej podle hodinek ($source)"
        val ok = days.filter { it.watchKcal > 0 && it.modelKcal > 0 }
        if (ok.size < MIN_DAYS) return Result(false, ok.size, 0, 0, 0, label,
            "Zatím málo dní s nasazenými hodinkami. Na srovnání potřebuju aspoň $MIN_DAYS za poslední 4 týdny (máš ${ok.size}).")
        val w = ok.map { it.watchKcal }.average()
        val m = ok.map { it.modelKcal }.average()
        val pct = ((m - w) / w * 100).roundToInt()
        val dir = when { pct > 0 -> "o $pct % víc"; pct < 0 -> "o ${-pct} % míň"; else -> "stejně" }
        val verdict = if (kotlin.math.abs(pct) <= GOOD_MATCH_PCT) "Dobrá shoda."
            else "Hodně se liší. Hodinky i rovnice jsou jen odhad, rozhodne vážení a zapsané jídlo."
        return Result(true, ok.size, w.roundToInt(), m.roundToInt(), pct, label,
            "Průměr za poslední 4 týdny, jen dny s nasazenými hodinkami (${ok.size}). Rovnice aplikace pro ty samé dny: " +
                "${CalorieExplain.thousands(m.roundToInt())} kcal, tedy $dir. $verdict Do cíle se nepočítá, je jen pro srovnání.")
    }
}
