package cz.uhk.macroflow.nutrition

import java.util.Locale
import kotlin.math.abs

/**
 * Množství suroviny (docs/adr/0165, čistý Kotlin, pokryto testy): výchozí množství podle balení
 * a rychlé volby podle druhu potraviny.
 *
 *  - Výchozí: tekutiny (mléko, nápoje) 100 ml; jinak celé balení, když je malé (jogurt 140 g, tyčinka 45 g,
 *    do [PACKAGE_DEFAULT_MAX]); jinak porce; jinak 100 g.
 *  - Volby: tekutiny 50 / 100 / 250 / 500 ml, tuky 5 / 10 / 20 / 30 g, ořechy a sladkosti 20 / 30 / 50 / 100 g,
 *    proteiny 15 / 30 / 45 / 60 g, ostatní 50 / 100 / 250 / 500 g. Před nimi „balení 140 g“, když se liší.
 */
object Amounts {

    const val PACKAGE_DEFAULT_MAX = 300f

    data class Preset(val label: String, val amount: Float)

    private val MULTI = Regex("""(\d+)\s*[x×*]\s*(\d+(?:[.,]\d+)?)\s*(kg|g|ml|cl|dl|l)\b""", RegexOption.IGNORE_CASE)
    private val ONE = Regex("""(\d+(?:[.,]\d+)?)\s*(kg|g|ml|cl|dl|l)\b""", RegexOption.IGNORE_CASE)

    /** „140 g“ → 140 g, „4 x 125 g“ → 125 g (jeden kus), „0,5 l“ → 500 ml. Vrací (množství, je tekutina). */
    fun parseQuantity(text: String?): Pair<Float, Boolean>? {
        if (text.isNullOrBlank()) return null
        val q = text.replace(' ', ' ')
        val multi = MULTI.find(q)
        val (num, unit) = multi?.let { it.groupValues[2] to it.groupValues[3] }
            ?: ONE.find(q)?.let { it.groupValues[1] to it.groupValues[2] } ?: return null
        val k = when (unit.lowercase()) { "kg", "l" -> 1000f; "dl" -> 100f; "cl" -> 10f; else -> 1f }
        val v = (num.replace(',', '.').toFloatOrNull() ?: return null) * k
        if (v !in 5f..2000f) return null
        return v to (unit.lowercase() in setOf("l", "dl", "cl", "ml"))
    }

    /** Výchozí množství – viz popis objektu. */
    fun default(packageG: Float?, liquid: Boolean, portionG: Float?): Float = when {
        liquid -> 100f
        packageG != null && packageG in 5f..PACKAGE_DEFAULT_MAX -> packageG
        else -> portionG?.takeIf { it in 1f..1000f } ?: 100f
    }

    private fun standard(category: FoodCategory, liquid: Boolean): List<Float> = when {
        category == FoodCategory.FATS -> listOf(5f, 10f, 20f, 30f)
        liquid -> listOf(50f, 100f, 250f, 500f)
        category == FoodCategory.NUTS || category == FoodCategory.SWEETS -> listOf(20f, 30f, 50f, 100f)
        category == FoodCategory.SUPPLEMENTS -> listOf(15f, 30f, 45f, 60f)
        else -> listOf(50f, 100f, 250f, 500f)
    }

    /**
     * Rychlé volby. [unit] „g“ / „ml“; [base] = balení nebo uložená porce (nabídne se první s popiskem [baseLabel],
     * pokud není mezi standardními); nápoje i v gramech dostanou „tekuté“ volby.
     */
    fun presets(category: FoodCategory, unit: String, base: Float?, baseLabel: String = "balení"): List<Preset> {
        val liquid = unit == "ml" || category == FoodCategory.DRINKS
        val std = standard(category, liquid).map { Preset("${fmt(it)} $unit", it) }
        val b = base?.takeIf { it in 5f..1000f && std.none { s -> abs(s.amount - it) < 0.5f } }
        return listOfNotNull(b?.let { Preset("$baseLabel ${fmt(it)} $unit", it) }) + std
    }

    private val LIQUID = Regex("\\b(mleko|mlecny napoj|napoj\\w*|dzus\\w*|stava|voda|vody|pivo|vino|kefir\\w*|podmasli|limonada|cola|" +
        "smoothie|syrovatka|acidofil\\w*|mosto?|ledovy caj|iced tea|ayran|kombucha|drink|milk|juice)\\b")
    private val NOT_LIQUID = Regex("\\b(susen\\w*|prasek|instant\\w*|kondenzovan\\w*|cokolad\\w*|tycink\\w*|susenk\\w*|zmrzlin\\w*|pudink\\w*)\\b")

    /** Tekutina podle názvu (mléko, kefír, nápoj, džus …; ne sušené mléko ani mléčná čokoláda) – stejně jako katalog. */
    fun isLiquidName(name: String): Boolean {
        val n = FoodCatalog.normalize(name)
        return LIQUID.containsMatchIn(n) && !NOT_LIQUID.containsMatchIn(n)
    }

    /** Jednotka podle uložené porce a názvu: „250ml“ nebo mléko → ml, jinak g. */
    fun unitFor(name: String, weight: String = ""): String =
        if (SnackCatalog.unit(weight) == "ml" || isLiquidName(name)) "ml" else "g"

    /**
     * Naposledy snědené množství jako volba (ADR 0170): jen rozumné hodnoty a jen když se liší od porce [base]
     * (jinak by byly dvě stejné volby). Null = nenabízet.
     */
    fun lastPreset(last: Float?, base: Float): Float? =
        last?.takeIf { it in 1f..2000f && abs(it - base) >= 0.5f }

    fun fmt(v: Float): String = if (abs(v - Math.round(v)) < 0.05f) Math.round(v).toString()
        else String.format(Locale("cs"), "%.1f", v)
}
