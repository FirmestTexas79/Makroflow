package cz.uhk.macroflow.training

import cz.uhk.macroflow.energy.EnergyModel
import cz.uhk.macroflow.energy.Exercise
import cz.uhk.macroflow.energy.StrengthKind
import kotlin.math.roundToInt

/**
 * Tip „Makra se přizpůsobí každému dni“ v Plánu (docs/adr/0159). Dřív tam byla napevno čísla
 * (+300 / +350 / +600 kcal, „vyšší bílkoviny“), která s výpočtem nesouhlasila – bílkoviny se podle
 * typu dne nemění a nohy nepřidají 600 kcal. Teď se čísla berou ze stejného modelu jako cíle.
 */
object PlanTip {

    /** Kolik kcal přidá hodina tréninku daného typu k dennímu cíli (čistý výdej + trávení). */
    fun extraKcal(kind: StrengthKind, weightKg: Double, minutes: Double = EnergyModel.DEFAULT_STRENGTH_MINUTES): Int =
        (EnergyModel.exerciseNetKcal(Exercise.Strength(kind, minutes), weightKg) / (1.0 - EnergyModel.TEF_FRACTION)).roundToInt()

    fun lines(weightKg: Double): List<String> {
        val upper = extraKcal(StrengthKind.PUSH, weightKg)
        val lower = extraKcal(StrengthKind.LEGS, weightKg)
        return listOf(
            "🏋️ PUSH / PULL  +$upper kcal za hodinu tréninku",
            "🦵 NOHY / CELÉ TĚLO  +$lower kcal za hodinu",
            "💧 Tréninkový den +0,5 l vody · bílkoviny stejné každý den",
            "😴 VOLNO  bez bonusu – počítají se jen kroky"
        )
    }
}
