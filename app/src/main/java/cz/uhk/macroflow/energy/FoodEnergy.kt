package cz.uhk.macroflow.energy

/**
 * Energetická hodnota potravin podle nařízení (EU) č. 1169/2011, příloha XIV.
 * Jediné místo v aplikaci, kde se z maker počítají kcal / kJ.
 *
 * Sacharidy jsou v EU uváděny BEZ vlákniny (vláknina má vlastní faktor),
 * což odpovídá datům z OpenFoodFacts i českým etiketám.
 */
object FoodEnergy {
    const val KJ_PER_G_PROTEIN = 17.0
    const val KJ_PER_G_CARBS = 17.0
    const val KJ_PER_G_FAT = 37.0
    const val KJ_PER_G_FIBER = 8.0

    const val KCAL_PER_G_PROTEIN = 4.0
    const val KCAL_PER_G_CARBS = 4.0
    const val KCAL_PER_G_FAT = 9.0
    const val KCAL_PER_G_FIBER = 2.0

    const val KJ_PER_KCAL = 4.184

    fun kcal(protein: Double, carbs: Double, fat: Double, fiber: Double = 0.0): Double =
        protein * KCAL_PER_G_PROTEIN + carbs * KCAL_PER_G_CARBS + fat * KCAL_PER_G_FAT + fiber * KCAL_PER_G_FIBER

    fun kj(protein: Double, carbs: Double, fat: Double, fiber: Double = 0.0): Double =
        protein * KJ_PER_G_PROTEIN + carbs * KJ_PER_G_CARBS + fat * KJ_PER_G_FAT + fiber * KJ_PER_G_FIBER

    // Float přetížení – entity v aplikaci ukládají makra jako Float
    fun kcal(protein: Float, carbs: Float, fat: Float, fiber: Float = 0f): Double =
        kcal(protein.toDouble(), carbs.toDouble(), fat.toDouble(), fiber.toDouble())

    fun kj(protein: Float, carbs: Float, fat: Float, fiber: Float = 0f): Float =
        kj(protein.toDouble(), carbs.toDouble(), fat.toDouble(), fiber.toDouble()).toFloat()

    fun kjToKcal(kj: Double): Double = kj / KJ_PER_KCAL

    /**
     * Energie potraviny: přednost má hodnota z etikety (kJ), pokud je známá,
     * jinak výpočet z maker. Etiketa zahrnuje i alkohol, polyoly apod.
     */
    fun kcalPreferLabel(labelKj: Float, protein: Float, carbs: Float, fat: Float, fiber: Float = 0f): Double =
        if (labelPlausible(labelKj, protein, carbs, fat, fiber)) kjToKcal(labelKj.toDouble()) else kcal(protein, carbs, fat, fiber)

    /**
     * Je energie z etikety uvěřitelná? Pod polovinou energie z maker je to chyba zápisu (kcal zapsané jako kJ,
     * prohozená čísla v Open Food Facts – „Racio Cornies“ 30 kcal/100 g při 74 g sacharidů). Výš nad makry být může
     * (alkohol), níž mírně taky (polyoly, vláknina) – proto až pod 50 %. U potravin skoro bez maker se nehodnotí.
     */
    fun labelPlausible(labelKj: Float, protein: Float, carbs: Float, fat: Float, fiber: Float = 0f): Boolean {
        if (labelKj <= 0.1f) return false
        val macroKj = kj(protein, carbs, fat, fiber)
        return macroKj < 160f || labelKj >= macroKj * 0.5f
    }

    /** Z několika hodnot energie (kJ z pole kJ, kcal × 4,184 …) ta, která sedí k makrům; null = žádná. */
    fun bestLabelKj(candidates: List<Double?>, protein: Float, carbs: Float, fat: Float, fiber: Float = 0f): Double? {
        val ok = candidates.filterNotNull().filter { it > 0.1 && labelPlausible(it.toFloat(), protein, carbs, fat, fiber) }
        val macro = kj(protein, carbs, fat, fiber).toDouble()
        return ok.minByOrNull { kotlin.math.abs(it - macro) }
    }
}
