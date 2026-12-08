package cz.uhk.macroflow.profile

import cz.uhk.macroflow.energy.MacroPlanner
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/** Texty profilu bez Androidu (docs/adr/0158) – vysvětlení cíle, formát a kontrola údajů. */
object ProfileText {

    private val CS = Locale("cs")

    /** 77.0 → „77“, 77.7 → „77,7“. */
    fun num(v: Double): String =
        if (v % 1.0 == 0.0) v.toInt().toString() else String.format(CS, "%.1f", v)

    /**
     * Co cíl znamená v číslech – stejné konstanty jako [MacroPlanner]:
     * tempo v % váhy týdně, kg týdně a denní rozdíl proti výdeji.
     */
    fun goalExplain(goal: String, weightKg: Double): String {
        val rate = when (goal) {
            "CUT" -> MacroPlanner.CUT_RATE_PCT_PER_WEEK
            "BULK" -> MacroPlanner.BULK_RATE_PCT_PER_WEEK
            else -> 0.0
        }
        if (rate == 0.0) return "Udržení · jíš tolik, kolik spálíš. Váha zůstává, svaly se dál staví tréninkem."
        val kgWeek = weightKg * rate / 100
        val kcalDay = (abs(kgWeek) * MacroPlanner.KCAL_PER_KG_TISSUE / 7).roundToInt()
        val pct = String.format(CS, "%.2f", abs(rate)).trimEnd('0').trimEnd(',')
        val kg = String.format(CS, "%.2f", abs(kgWeek)).trimEnd('0').trimEnd(',')
        return if (rate < 0) "Hubnutí · −$pct % váhy týdně (asi $kg kg) · denně asi $kcalDay kcal pod výdejem."
        else "Nabírání · +$pct % váhy týdně (asi $kg kg) · denně asi $kcalDay kcal nad výdejem – pomalé tempo, ať přibírají hlavně svaly."
    }

    /** Chybová hláška, nebo null když jsou údaje v pořádku. */
    fun validateBody(weightKg: Double?, heightCm: Double?, age: Int?): String? = when {
        weightKg == null || heightCm == null || age == null -> "Doplň váhu, výšku i věk"
        weightKg !in 30.0..300.0 -> "Váha mimo rozsah 30–300 kg"
        heightCm !in 100.0..250.0 -> "Výška mimo rozsah 100–250 cm"
        age !in 10..100 -> "Věk mimo rozsah 10–100 let"
        else -> null
    }
}
