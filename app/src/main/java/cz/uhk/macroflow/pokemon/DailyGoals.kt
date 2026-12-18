package cz.uhk.macroflow.pokemon

/**
 * Kdy je splněný denní cíl za XP (docs/adr/0206). Klíče odpovídají [PokemonXpEngine.XpGoal.key].
 * Čistý Kotlin, pokryto testy.
 */
object DailyGoals {
    /** Kolik zapsaných jídel je „zalogovaná jídla“. */
    const val MIN_FOODS = 3
    /** Makra: bílkoviny, sacharidy i tuky aspoň na 90 % cíle a kalorie 90–110 % (přejídání se neodměňuje). */
    const val MACRO_MIN = 0.9
    const val KCAL_MAX = 1.1

    data class Facts(
        val eatenKcal: Double, val eatenP: Double, val eatenS: Double, val eatenT: Double,
        val targetKcal: Double, val targetP: Double, val targetS: Double, val targetT: Double,
        val waterMl: Int, val waterTargetMl: Int,
        val foods: Int,
        val trained: Boolean,
        val steps: Int, val stepGoal: Int,
        val checkIn: Boolean
    )

    fun macrosHit(f: Facts): Boolean =
        f.targetKcal > 0 && f.targetP > 0 && f.targetS > 0 && f.targetT > 0 &&
            f.eatenP >= MACRO_MIN * f.targetP && f.eatenS >= MACRO_MIN * f.targetS && f.eatenT >= MACRO_MIN * f.targetT &&
            f.eatenKcal >= MACRO_MIN * f.targetKcal && f.eatenKcal <= KCAL_MAX * f.targetKcal

    fun met(f: Facts): Set<String> = buildSet {
        if (macrosHit(f)) add("macros")
        if (f.checkIn) add("checkin")
        if (f.waterTargetMl > 0 && f.waterMl >= f.waterTargetMl) add("water")
        if (f.trained) add("training")
        if (f.foods >= MIN_FOODS) add("food")
        if (f.stepGoal > 0 && f.steps >= f.stepGoal) add("steps")
    }
}
