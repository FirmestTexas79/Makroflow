package cz.uhk.macroflow.energy

import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * „Jak jsem to spočítal“ (docs/adr/0202): rozpad denního cíle kalorií na řádky, které si uživatel může
 * přečíst a přepočítat. Čistá funkce bez Androidu.
 *
 *   bazál + běžný pohyb + chůze + trénink + trávení = výdej podle rovnic
 *   + korekce podle vážení a jídelníčku              = výdej
 *   + cíl (hubnutí / nabírání)  + úprava podle formy  = denní cíl
 *
 * Čísla se zaokrouhlují na celé kcal tak, aby součty v tabulce vždy seděly (rozdíl ze zaokrouhlení
 * jde do řádku cíle).
 */
object CalorieExplain {

    enum class Kind { PART, SUBTOTAL, ADJUST, TOTAL, TARGET }

    data class Row(val label: String, val kcal: Int, val note: String, val kind: Kind)

    /** Stav adaptivního odhadu ([AdaptiveExpenditure]) platný k danému dni. */
    data class Adaptive(
        val ok: Boolean,
        val factor: Double,
        val weighIns: Int,
        val loggedDays: Int,
        val weightChangeKgPerWeek: Double?
    )

    data class Input(
        val person: Person,
        val goal: Goal,
        val lifestyle: Lifestyle,
        val exercises: List<Exercise>,
        val breakdown: EnergyBreakdown,
        /** Nachozené kroky ze senzoru (null = žádný záznam). */
        val stepsRecorded: Int?,
        val isToday: Boolean,
        /** Výsledný cíl, který aplikace ukazuje (i s úpravou podle formy). */
        val finalTargetKcal: Double,
        val adaptive: Adaptive?,
        /** Váha je vyhlazená z trendu (ne poslední vážení). */
        val trendWeight: Boolean = false
    )

    fun explain(i: Input): List<Row> {
        val b = i.breakdown
        val p = i.person
        val out = mutableListOf<Row>()

        // ── výdej podle rovnic ──
        // složky zaokrouhlené tak, aby jejich součet byl zaokrouhlený celek (jinak by rozdíl 1 kcal vyskočil u cíle)
        val (bmr, neat, walk, ex, tef) = roundToSum(listOf(b.bmr, b.lifestyleNeat, b.walking, b.exercise, b.tef))
        out += Row("Bazální metabolismus", bmr, bmrNote(p, i.trendWeight), Kind.PART)
        out += Row("Běžný pohyb", neat,
            "${i.lifestyle.label}: domácnost a drobný pohyb mimo chůzi a trénink (${dec(i.lifestyle.factor - 1.0, 2)} × bazál)", Kind.PART)
        out += Row("Chůze", walk, stepsNote(b.steps, i.stepsRecorded, i.isToday), Kind.PART)
        out += Row("Trénink", ex, exerciseNote(i.exercises), Kind.PART)
        out += Row("Trávení jídla", tef, "Zhruba 10 % výdeje padne na trávení a zpracování jídla", Kind.PART)
        val model = bmr + neat + walk + ex + tef
        out += Row("Výdej podle rovnic", model, "Součet výše", Kind.SUBTOTAL)

        // ── korekce podle skutečnosti ──
        val adapt = if (i.adaptive?.ok == true) b.total.roundToInt() - model else 0
        out += Row("Korekce podle tvých dat", adapt, adaptiveNote(i.adaptive), Kind.ADJUST)
        val total = model + adapt
        out += Row("Tvůj výdej", total, "Kolik dnes podle všeho spálíš", Kind.TOTAL)

        // ── cíl ──
        val planner = MacroPlanner.targetKcal(p, i.goal, b.total, b.bmr)
        val target = i.finalTargetKcal.roundToInt()
        val loop = target - planner.roundToInt()
        val goalKcal = planner.roundToInt() - total
        out += Row(goalLabel(i.goal), goalKcal, goalNote(i, b, planner), Kind.ADJUST)
        if (abs(loop) >= 1) out += Row("Úprava podle formy", loop, "Návrh z přehledu dne, který jsi přijal", Kind.ADJUST)
        out += Row("Denní cíl", target, "Tolik ti aplikace dnes počítá", Kind.TARGET)
        return out
    }

    /** Zaokrouhlí čísla na celá tak, aby součet byl zaokrouhlený součet (metoda největších zbytků). */
    fun roundToSum(xs: List<Double>): List<Int> {
        val floors = xs.map { kotlin.math.floor(it).toInt() }.toMutableList()
        var missing = xs.sum().roundToInt() - floors.sum()
        xs.indices.sortedByDescending { xs[it] - kotlin.math.floor(xs[it]) }.forEach { k ->
            if (missing > 0) { floors[k]++; missing-- }
        }
        return floors
    }

    // ── poznámky ──

    private fun bmrNote(p: Person, trendWeight: Boolean): String {
        val w = "${dec(p.weightKg, 1)} kg${if (trendWeight) " (vyhlazená váha)" else ""}"
        return if (p.measuredBodyFatPct != null && p.measuredBodyFatPct > 0.0)
            "Katch-McArdle z netukové hmoty ${dec(EnergyModel.fatFreeMassKg(p), 1)} kg ($w, tuk ${dec(p.measuredBodyFatPct, 0)} %)"
        else "Mifflin-St Jeor: $w, ${dec(p.heightCm, 0)} cm, ${p.ageYears} let – výdej těla v úplném klidu"
    }

    fun stepsNote(steps: Int, recorded: Int?, isToday: Boolean): String {
        val r = recorded ?: 0
        return when {
            isToday && r > 0 -> "Odhad na celý den ${thousands(steps)} kroků (zatím nachozeno ${thousands(r)})"
            isToday -> "Odhad na celý den ${thousands(steps)} kroků podle tvých obvyklých dní"
            r > 0 -> "${thousands(steps)} kroků"
            else -> "${thousands(steps)} kroků – den bez záznamu, použit odhad"
        }
    }

    fun exerciseNote(list: List<Exercise>): String =
        if (list.isEmpty()) "Dnes bez tréninku" else list.joinToString(", ") { label(it) } + " – jen výdej nad klid"

    fun label(e: Exercise): String {
        val min = "${e.minutes.roundToInt()} min"
        return when (e) {
            is Exercise.Strength -> "posilování (" + when (e.kind) {
                StrengthKind.PUSH -> "tlaky"; StrengthKind.PULL -> "tahy"
                StrengthKind.LEGS -> "nohy"; StrengthKind.FULL_BODY -> "celé tělo"
            } + ") $min"
            is Exercise.Run -> "běh ${dec(e.speedKmh, 1)} km/h $min"
            is Exercise.JumpRope -> if (e.jumps > 0) "švihadlo ${e.jumps}× $min" else "švihadlo $min"
            is Exercise.Stairs -> "schody $min"
            is Exercise.Measured -> "aktivita z hodinek $min"
            is Exercise.Met -> "aktivita $min"
        }.replaceFirstChar { it.uppercase() }
    }

    fun adaptiveNote(a: Adaptive?): String {
        if (a == null || !a.ok) {
            val w = a?.weighIns ?: 0; val l = a?.loggedDays ?: 0
            return "Zatím málo dat. Potřebuju aspoň ${AdaptiveExpenditure.MIN_WEIGH_INS} vážení (máš $w) a " +
                "${AdaptiveExpenditure.MIN_LOGGED_DAYS} dní se zapsaným jídlem (máš $l) za poslední 4 týdny."
        }
        val pct = ((a.factor - 1.0) * 100).roundToInt()
        val base = "Z ${a.weighIns} vážení a ${a.loggedDays} dní se zapsaným jídlem"
        val trend = a.weightChangeKgPerWeek?.let { " Váha se mění o ${signed(it, 2)} kg týdně." } ?: ""
        return when {
            pct == 0 -> "$base: tvoje data sedí na rovnice.$trend"
            pct > 0 -> "$base: pálíš asi o $pct % víc, než říkají rovnice.$trend"
            else -> "$base: pálíš asi o ${-pct} % míň, než říkají rovnice.$trend"
        }
    }

    private fun goalLabel(g: Goal) = when (g) {
        Goal.CUT -> "Hubnutí"
        Goal.BULK -> "Nabírání"
        Goal.MAINTAIN -> "Udržování"
    }

    private fun goalNote(i: Input, b: EnergyBreakdown, planner: Double): String {
        val p = i.person
        return when (i.goal) {
            Goal.MAINTAIN -> "Cíl je jíst tolik, kolik spálíš"
            Goal.CUT -> {
                val raw = p.weightKg * MacroPlanner.CUT_RATE_PCT_PER_WEEK / 100.0 * MacroPlanner.KCAL_PER_KG_TISSUE / 7.0
                val delta = planner - b.total
                val kg = -delta * 7 / MacroPlanner.KCAL_PER_KG_TISSUE
                val base = "Tempo ${dec(-MacroPlanner.CUT_RATE_PCT_PER_WEEK, 1)} % váhy týdně ≈ ${dec(kg, 2)} kg"
                when {
                    delta > raw + 1 && planner > b.total * (1 - MacroPlanner.MAX_DEFICIT_FRACTION) + 1 ->
                        "$base – cíl nejde pod bazální metabolismus (a pod ${if (p.sex == Sex.MALE) "1\u00A0500" else "1\u00A0200"} kcal)"
                    delta > raw + 1 -> "$base – deficit omezený na čtvrtinu výdeje"
                    else -> base
                }
            }
            Goal.BULK -> {
                val kg = (planner - b.total) * 7 / MacroPlanner.KCAL_PER_KG_TISSUE
                "Tempo ${dec(MacroPlanner.BULK_RATE_PCT_PER_WEEK, 2)} % váhy týdně ≈ ${dec(kg, 2)} kg"
            }
        }
    }

    // ── formát ──

    private fun dec(v: Double, places: Int): String {
        val s = "%.${places}f".format(java.util.Locale.ROOT, v).replace('.', ',')
        return if (places > 0) s.trimEnd('0').trimEnd(',') else s
    }

    private fun signed(v: Double, places: Int) = (if (v > 0) "+" else if (v < 0) "−" else "") + dec(abs(v), places)

    fun thousands(n: Int): String = "%,d".format(java.util.Locale.ROOT, n).replace(',', '\u00A0')
}
