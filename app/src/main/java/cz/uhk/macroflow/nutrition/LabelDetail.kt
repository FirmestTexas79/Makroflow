package cz.uhk.macroflow.nutrition

import cz.uhk.macroflow.data.ConsumedSnackEntity

/**
 * Detail z etikety (docs/adr/0155): sůl, cukry a nasycené tuky – denní součty a limity. Čistá logika, pokryto testy.
 *
 * Limity: sůl 5 g (WHO), cukry ≤ 10 % energie (WHO, volné cukry – etiketa uvádí všechny cukry, takže je to vodítko),
 * nasycené tuky ≤ 10 % energie (WHO / EFSA). Hodnota null = neznámá (staré záznamy, potraviny bez etikety).
 */
object LabelDetail {
    const val SALT_LIMIT_G = 5f
    const val SODIUM_TO_SALT = 2.5f

    enum class Kind(val label: String) { SALT("Sůl"), SUGAR("Cukry"), SAT_FAT("Nasycené tuky") }

    /** Denní limit v gramech; u cukrů a nasycených tuků z energetického cíle (kcal). */
    fun limit(kind: Kind, targetKcal: Float): Float = when (kind) {
        Kind.SALT -> SALT_LIMIT_G
        Kind.SUGAR -> targetKcal * 0.10f / 4f
        Kind.SAT_FAT -> targetKcal * 0.10f / 9f
    }

    data class Total(val kind: Kind, val grams: Float, val limit: Float, val unknownItems: Int, val knownItems: Int = 1) {
        /** Žádný záznam dne hodnotu nezná – „0 g“ by lhalo. */
        val unknown: Boolean get() = knownItems == 0
        val ratio: Float get() = if (limit > 0f) grams / limit else 0f
        val over: Boolean get() = grams > limit
    }

    private fun value(e: ConsumedSnackEntity, kind: Kind): Float? = when (kind) {
        Kind.SALT -> e.salt
        Kind.SUGAR -> e.sugar
        Kind.SAT_FAT -> e.satFat
    }

    /** Součty dne; [unknownItems] = kolik záznamů hodnotu nezná (aby součet „0 g“ netvrdil víc, než víme). */
    fun totals(items: List<ConsumedSnackEntity>, targetKcal: Float): List<Total> = Kind.entries.map { k ->
        val known = items.mapNotNull { value(it, k) }
        Total(k, known.sum(), limit(k, targetKcal), items.size - known.size, known.size)
    }

    /** Sůl z etikety, jinak ze sodíku (sůl = sodík × 2,5). */
    fun saltOf(salt: Double?, sodium: Double?): Float? =
        salt?.takeIf { it >= 0 }?.toFloat() ?: sodium?.takeIf { it >= 0 }?.let { (it * SODIUM_TO_SALT).toFloat() }

    /** „1,2 g“, „0,04 g“ – sůl a malé hodnoty s desetinami. */
    fun grams(v: Float): String = when {
        v >= 10f -> String.format(java.util.Locale("cs"), "%.0f g", v)
        v >= 1f -> String.format(java.util.Locale("cs"), "%.1f g", v)
        else -> String.format(java.util.Locale("cs"), "%.2f g", v)
    }
}
