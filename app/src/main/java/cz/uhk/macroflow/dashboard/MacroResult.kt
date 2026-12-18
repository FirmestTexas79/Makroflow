package cz.uhk.macroflow.dashboard

import cz.uhk.macroflow.energy.EnergyBreakdown

data class MacroResult(
    val calories: Double,
    val protein: Double,
    val carbs: Double,
    val fat: Double,
    val fiber: Double,
    val water: Double,
    val trainingType: String,
    val weight: Double,
    val isEliteMode: Boolean = false,
    /** Rozpad výdeje (BMR, NEAT, chůze, trénink, TEF) – pro přehled a report. */
    val expenditure: EnergyBreakdown? = null,
    /** Z čeho se cíl počítal – pro „Jak jsem to spočítal“ (docs/adr/0202). */
    val basis: Basis? = null
) {
    data class Basis(
        val person: cz.uhk.macroflow.energy.Person,
        val goal: cz.uhk.macroflow.energy.Goal,
        val lifestyle: cz.uhk.macroflow.energy.Lifestyle,
        val exercises: List<cz.uhk.macroflow.energy.Exercise>,
        val stepsRecorded: Int?,
        val isToday: Boolean,
        val trendWeight: Boolean
    )
}
