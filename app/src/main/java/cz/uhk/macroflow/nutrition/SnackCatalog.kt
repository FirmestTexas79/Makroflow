package cz.uhk.macroflow.nutrition

import cz.uhk.macroflow.data.SnackEntity
import cz.uhk.macroflow.energy.FoodEnergy
import java.text.Normalizer
import kotlin.math.roundToInt

/**
 * Logika obrazovky Snacky bez Androidu (pokryto testy). Podklady v docs/adr/0021.
 *
 *  - rozřazení potravin podle toho, odkud pochází většina energie (ne „bílkovin víc než sacharidů“,
 *    kvůli čemuž ořechy nebo avokádo padaly mezi sacharidy),
 *  - hledání bez diakritiky („kure“ najde „Kuřecí“),
 *  - oddíl Oblíbené z historie používání,
 *  - přepočet porce včetně energie z etikety (dřív seznam ukazoval kcal z etikety, ale dialog
 *    a uložený záznam kcal z maker – u stejné potraviny se čísla lišila).
 */
object SnackCatalog {

    enum class Timing { ALL, PRE, POST }

    enum class Group(val title: String) {
        FAVOURITES("OBLÍBENÉ"),
        PROTEIN("BÍLKOVINY"),
        CARBS("SACHARIDY"),
        FAT("TUKY"),
        LIGHT("ZELENINA A LEHKÉ")
    }

    /** Řádky seznamu; [Header.category] null = oddíl Oblíbené (docs/adr/0073). */
    sealed interface Row {
        data class Header(val category: FoodCategory?, val count: Int) : Row
        data class Item(val snack: SnackEntity, val category: FoodCategory?) : Row
        /** Oddíl „Z katalogu“ pod špajzkou při hledání (docs/adr/0155). */
        data class CatalogHeader(val count: Int) : Row
        data class CatalogItem(val food: FoodCatalog.Food, val snack: SnackEntity) : Row
        /** Řádek s uvedením zdrojů katalogu (ODbL). */
        object CatalogFooter : Row
        /** Velká karta v mřížce Snacků (docs/adr/0162). */
        data class TileRow(val tile: Tile) : Row
        /** Hlavička otevřeného oddílu se šipkou zpět na mřížku. */
        data class Back(val section: Section, val count: Int) : Row
    }

    // ── Mřížka oddílů (docs/adr/0162) ───────────────────────────────────────

    /** Oddíl, do kterého se z mřížky vstoupí. */
    sealed interface Section {
        object Favorites : Section
        object Frequent : Section
        /** Moje jídla – složená jídla se surovinami; otevře panel, ne seznam (docs/adr/0164). */
        object MyMeals : Section
        data class Cat(val category: FoodCategory) : Section
    }

    data class Tile(val section: Section, val count: Int, val preview: List<String>)

    const val FREQUENT_MAX = 12

    private fun visible(snacks: List<SnackEntity>, timing: Timing) =
        snacks.filter { matchesTiming(it, timing) }.distinctBy { normalize(it.name) to it.weight }

    private fun frequent(visible: List<SnackEntity>, usage: Map<String, Int>) =
        visible.filter { (usage[it.name] ?: 0) > 0 }.sortedByDescending { usage[it.name] ?: 0 }.take(FREQUENT_MAX)

    /**
     * Karty hlavní obrazovky Snacků: Oblíbené (vždy – i prázdné, ať je vidět, že hvězdička existuje),
     * Nejčastěji (když je historie), pak kategorie, ve kterých něco je. Náhled = první tři názvy.
     */
    fun tiles(snacks: List<SnackEntity>, timing: Timing, usage: Map<String, Int>, myMeals: List<String> = emptyList()): List<Tile> {
        val v = visible(snacks, timing)
        val favs = v.filter { it.isFavorite }
        val freq = frequent(v, usage)
        val out = mutableListOf(Tile(Section.Favorites, favs.size, favs.take(3).map { it.name }))
        // Moje jídla hned vedle Oblíbených – na Před/Po se nefiltrují
        if (myMeals.isNotEmpty()) out += Tile(Section.MyMeals, myMeals.size, myMeals.take(3))
        if (freq.isNotEmpty()) out += Tile(Section.Frequent, freq.size, freq.take(3).map { it.name })
        val byCat = v.groupBy { categoryOf(it) }
        FoodCategory.entries.forEach { c ->
            val items = byCat[c].orEmpty()
            if (items.isNotEmpty()) out += Tile(Section.Cat(c), items.size, items.take(3).map { it.name })
        }
        return out
    }

    /** Obsah otevřeného oddílu: hlavička zpět + potraviny (oblíbené první – pořadí z DAO). */
    fun sectionRows(snacks: List<SnackEntity>, timing: Timing, usage: Map<String, Int>, section: Section): List<Row> {
        val v = visible(snacks, timing)
        val items = when (section) {
            Section.Favorites -> v.filter { it.isFavorite }
            Section.Frequent -> frequent(v, usage)
            Section.MyMeals -> emptyList()   // otevírá se panel Moje jídla
            is Section.Cat -> v.filter { categoryOf(it) == section.category }.sortedByDescending { it.isFavorite }
        }
        val cat = (section as? Section.Cat)?.category
        return listOf(Row.Back(section, items.size)) + items.map { Row.Item(it, cat) }
    }

    /**
     * Přidá pod řádky špajzky výsledky z katalogu – bez těch, které už ve špajzce jsou,
     * a jen z vybrané kategorie. Bez výsledků se řádky nemění.
     */
    fun withCatalog(rows: List<Row>, foods: List<FoodCatalog.Food>, pantry: List<SnackEntity>, filter: FoodCategory? = null): List<Row> {
        val fresh = FoodCatalog.withoutPantry(foods, pantry.map { it.name })
            .map { it to FoodCatalog.toSnack(it) }
            .filter { (_, s) -> filter == null || categoryOf(s) == filter }
        if (fresh.isEmpty()) return rows
        return rows + Row.CatalogHeader(fresh.size) + fresh.map { (f, s) -> Row.CatalogItem(f, s) } + Row.CatalogFooter
    }

    private val categoryCache = java.util.concurrent.ConcurrentHashMap<String, FoodCategory>()

    /** Kategorie potraviny – sama z názvu (a jednotky), uživatel nic nezadává. */
    fun categoryOf(snack: SnackEntity): FoodCategory =
        categoryCache.getOrPut(snack.name + "\u0000" + snack.weight) { FoodCategory.of(snack.name, snack.weight) }

    /** Počty potravin v kategoriích (pro dlaždice nahoře), bez hledání. */
    fun counts(snacks: List<SnackEntity>, timing: Timing): Map<FoodCategory, Int> =
        snacks.filter { matchesTiming(it, timing) }.distinctBy { normalize(it.name) to it.weight }
            .groupingBy { categoryOf(it) }.eachCount()

    const val MAX_FAVOURITES = 5

    /** Výchozí porce v gramech (nebo ml) z textu „150g“, „250ml“, „1,5 kg“; neznámé → 100. */
    fun portionGrams(weight: String): Float {
        val m = Regex("""(\d+(?:[.,]\d+)?)\s*(kg|g|ml|l)?""", RegexOption.IGNORE_CASE).find(weight) ?: return 100f
        val value = m.groupValues[1].replace(',', '.').toFloatOrNull() ?: return 100f
        val grams = when (m.groupValues[2].lowercase()) { "kg", "l" -> value * 1000f; else -> value }
        return grams.takeIf { it > 0f } ?: 100f
    }

    /** Jednotka porce pro zobrazení („g“ nebo „ml“). */
    fun unit(weight: String): String = if (weight.contains("ml", true) || Regex("""\d\s*l\b""", RegexOption.IGNORE_CASE).containsMatchIn(weight)) "ml" else "g"

    /** Podíl energie z bílkovin, sacharidů a tuků (součet 1; bez energie rovnoměrně). */
    fun energySplit(p: Float, s: Float, t: Float): Triple<Float, Float, Float> {
        val ep = p * FoodEnergy.KCAL_PER_G_PROTEIN.toFloat()
        val es = s * FoodEnergy.KCAL_PER_G_CARBS.toFloat()
        val et = t * FoodEnergy.KCAL_PER_G_FAT.toFloat()
        val sum = ep + es + et
        if (sum <= 0f) return Triple(1f / 3, 1f / 3, 1f / 3)
        return Triple(ep / sum, es / sum, et / sum)
    }

    /** Pod touto energetickou hustotou (kcal/100 g) je potravina „lehká“ – zelenina, saláty, houby. */
    const val LIGHT_KCAL_PER_100G = 60.0

    fun kcalPer100g(snack: SnackEntity): Double =
        FoodEnergy.kcalPreferLabel(snack.energyKj, snack.p, snack.s, snack.t, snack.fiber) / portionGrams(snack.weight) * 100

    /**
     * Lehké potraviny (< 60 kcal/100 g) zvlášť – jinak by brokolice kvůli poměru padala mezi bílkoviny.
     * Ostatní podle největšího zdroje energie; při těsné shodě rozhodnou bílkoviny.
     */
    fun groupOf(snack: SnackEntity): Group {
        if (kcalPer100g(snack) < LIGHT_KCAL_PER_100G) return Group.LIGHT
        val (p, s, t) = energySplit(snack.p, snack.s, snack.t)
        return when {
            p >= s - 0.05f && p >= t - 0.05f -> Group.PROTEIN
            t > s -> Group.FAT
            else -> Group.CARBS
        }
    }

    /** Malá písmena bez diakritiky. */
    fun normalize(text: String): String =
        Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "")

    /** Shoda, když název obsahuje všechna slova dotazu (v libovolném pořadí). */
    fun matches(snack: SnackEntity, query: String): Boolean {
        val words = normalize(query).split(Regex("\\s+")).filter { it.isNotBlank() }
        if (words.isEmpty()) return true
        val name = normalize(snack.name)
        return words.all { name.contains(it) }
    }

    fun matchesTiming(snack: SnackEntity, timing: Timing) = when (timing) {
        Timing.ALL -> true
        Timing.PRE -> snack.isPre
        Timing.POST -> !snack.isPre
    }

    /**
     * Řádky seznamu (hledání). [snacks] už jsou seřazené podle oblíbenosti (DAO „smart“ dotaz) – pořadí se zachová.
     * Oblíbené (hvězdička, docs/adr/0162) jsou první ve vlastním oddílu; v ostatních skupinách se neopakují.
     * Duplicitní názvy (stejná potravina uložená dvakrát) se ukážou jednou.
     */
    fun rows(snacks: List<SnackEntity>, query: String, timing: Timing, usage: Map<String, Int>, filter: FoodCategory? = null): List<Row> {
        val visible = snacks.filter { matchesTiming(it, timing) && matches(it, query) && (filter == null || categoryOf(it) == filter) }
            .distinctBy { normalize(it.name) to it.weight }
        val favourites = visible.filter { it.isFavorite }
        val favIds = favourites.map { it.id }.toSet()

        val out = mutableListOf<Row>()
        if (favourites.isNotEmpty()) {
            out += Row.Header(null, favourites.size)
            favourites.forEach { out += Row.Item(it, null) }
        }
        val rest = visible.filter { it.id !in favIds }.groupBy { categoryOf(it) }
        FoodCategory.entries.forEach { c ->
            val items = rest[c].orEmpty()
            if (items.isNotEmpty()) {
                out += Row.Header(c, items.size)
                items.forEach { out += Row.Item(it, c) }
            }
        }
        return out
    }

    // ── Porce ───────────────────────────────────────────────────────────────

    data class Portion(val label: String, val grams: Float)

    /** Rychlé volby: ½ porce, porce, 2 porce a 100 g (bez duplicit, vzestupně). */
    fun portionPresets(snack: SnackEntity): List<Portion> {
        val base = portionGrams(snack.weight)
        val u = unit(snack.weight)
        val list = listOf(
            Portion("½ porce", base / 2),
            Portion("porce", base),
            Portion("2 porce", base * 2),
            Portion("100 $u", 100f)
        )
        return list.distinctBy { it.grams.roundToInt() }.sortedBy { it.grams }
    }

    data class Scaled(val grams: Float, val p: Float, val s: Float, val t: Float, val fiber: Float, val kcal: Int, val kj: Float,
                      val sugar: Float? = null, val satFat: Float? = null, val salt: Float? = null)

    /**
     * Hodnoty pro [grams]. Energie: když má potravina energii z etikety, škáluje se ta (je přesnější než
     * výpočet z maker – obsahuje alkoholy, polyoly apod.); jinak z maker (EU 1169/2011).
     */
    fun scale(snack: SnackEntity, grams: Float): Scaled {
        val base = portionGrams(snack.weight)
        val f = if (base > 0f) grams / base else 0f
        val p = snack.p * f; val s = snack.s * f; val t = snack.t * f; val fiber = snack.fiber * f
        val kcal = FoodEnergy.kcalPreferLabel(snack.energyKj, snack.p, snack.s, snack.t, snack.fiber) * f
        val kj = kcal * FoodEnergy.KJ_PER_KCAL
        return Scaled(grams, p, s, t, fiber, kcal.roundToInt(), kj.toFloat(),
            snack.sugar?.times(f), snack.satFat?.times(f), snack.salt?.times(f))
    }
}
