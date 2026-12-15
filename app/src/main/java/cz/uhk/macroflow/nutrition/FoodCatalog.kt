package cz.uhk.macroflow.nutrition

import cz.uhk.macroflow.data.SnackEntity
import cz.uhk.macroflow.energy.FoodEnergy
import java.text.Normalizer
import java.util.Locale

/**
 * Katalog potravin (docs/adr/0155, fáze 2) – logika bez Androidu (pokryto testy).
 *
 * Data jsou v read-only `assets/foods.db` (sestavuje tools/foods/build_catalog.py):
 * obecné potraviny z USDA FoodData Central s ručními českými názvy a balené výrobky
 * z Open Food Facts prodávané v ČR. Hodnoty jsou na 100 g; [toSnack] z nich udělá položku
 * ve tvaru špajzky (na výchozí porci), takže dialog porce, rychlé „+“ i zápis do deníku
 * fungují beze změny. Čtení z databáze je v [FoodCatalogDb].
 */
object FoodCatalog {

    /** Kratší dotaz katalog neprohledává – jedno písmeno by vrátilo náhodnou směs. */
    const val MIN_QUERY = 2
    const val LIMIT = 40

    /** Atribuce zdrojů – Open Food Facts je pod licencí ODbL a vyžaduje uvedení. */
    const val ATTRIBUTION = "Zdroj: USDA FoodData Central · Open Food Facts (ODbL)"

    data class Food(
        val id: Long,
        val name: String,
        val brand: String?,
        val barcode: String?,
        /** true = balený výrobek z Open Food Facts, false = obecná potravina (USDA). */
        val packaged: Boolean,
        val kcal: Float, val p: Float, val c: Float, val f: Float,
        val fiber: Float?, val sugar: Float?, val satFat: Float?, val salt: Float?,
        /** Mikroživiny na 100 g jako JSON {"ca_mg":120,…}. */
        val micros: String?,
        val portionG: Float?,
        val portionName: String?,
        /** Velikost balení (jeden kus u multipacku) v g nebo ml; null = neznámá (docs/adr/0165). */
        val packageG: Float? = null,
        /** Nápoj / tekutina – výchozí 100 ml a volby v ml. */
        val liquid: Boolean = false
    )

    /** Malá písmena bez diakritiky, jen písmena a čísla – stejně jako sloupec `norm` v databázi. */
    fun normalize(text: String): String =
        Normalizer.normalize(text.lowercase(Locale.ROOT), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .replace(Regex("[^a-z0-9]+"), " ")
            .trim().replace(Regex(" +"), " ")

    /**
     * Slova dotazu (nejvýš 5); prázdné, když je dotaz kratší než [MIN_QUERY].
     * U delších slov se utrhne koncová samohláska – „chleba“ najde „Chléb“, „jablka“ „Jablko“,
     * „banány“ „Banán“ (hrubé, ale na pády a množné číslo v názvech potravin stačí).
     */
    fun tokens(query: String): List<String> {
        val n = normalize(query)
        if (n.replace(" ", "").length < MIN_QUERY) return emptyList()
        return n.split(' ').filter { it.isNotEmpty() }.take(5)
            .map { if (it.length >= 5 && it.last() in "aeiouy") it.dropLast(1) else it }
    }

    /**
     * Základní suroviny, které hledá skoro každý (docs/adr/0192) – ve výsledcích jdou první.
     * USDA má u obecných potravin stejnou oblíbenost, takže dřív rozhodovala délka názvu
     * a na „kuře“ vyjely nahoře párky a bratwurst. Hodnota = celý `norm` obecné potraviny,
     * u balených výrobků (`src` 1) začátek `norm` (za ním je značka, např. „tvaroh polotucny pilos“).
     */
    val STAPLES = listOf(
        "kureci prsa bez kuze syrova", "kureci prsa grilovana", "kureci prsa varena bez kuze", "kruti prsa platky",
        "vejce slepici cele syrove", "vejce natvrdo", "mleko polotucne 1", "mleko polotucne 2", "mleko plnotucne 3 5",
        "ryze dlouhozrnna bila", "ryze parboiled varena", "ryze kulatozrnna varena", "cottage cheese",
        "recky jogurt bily 0", "jogurt bily nizkotucny", "tvaroh polotucny", "tvaroh tucny", "celozrnny chleb",
        "zitny chleb", "celozrnny rohlik", "banan", "jablko se slupkou", "ovesne vlocky", "hovezi orech syrovy",
        "hovezi orech peceny", "veprova panenka syrova", "losos chovany syrovy", "losos chovany peceny",
        "tunak ve vlastni stave scezeny", "brambory varene loupane", "brambory bile syrove", "testoviny varene",
        "testoviny suche", "mozzarella light polotucna", "avokado", "arasidove maslo jemne", "arasidy syrove", "mandle",
        "olivovy olej", "maslo nesolene", "cocka varena", "tofu pevne", "brokolice",
        "spenat", "mrkev", "okurka se slupkou", "rajcata"
    )

    /** Zpracované výrobky a pokrmy (párky, koláče, polévky…) jdou až za čisté suroviny. */
    val PROCESSED = listOf(
        "parky", "bratwurst", "klobas", "salam", "kolac", "snek", "chips", "susenk", "tycink", "dort", "polevk",
        "bujon", "vyvar", "aspik", "pastrami", "krem", "smazen", "testick", "omack", "luj", "sadlo"
    )

    /**
     * SQL hledání: všechna slova musí být v názvu (nebo značce). Řazení: název začíná prvním
     * slovem → slovo začíná prvním slovem → ostatní; uvnitř toho základní suroviny ([STAPLES]) první
     * a zpracované výrobky ([PROCESSED]) poslední; pak obecné potraviny před balenými,
     * oblíbenost a kratší (obecnější) název.
     */
    fun searchSql(tokens: List<String>, limit: Int = LIMIT): Pair<String, Array<String>> {
        require(tokens.isNotEmpty())
        val where = tokens.joinToString(" AND ") { "norm LIKE ?" }
        // konstanty z kódu (jen a–z, 0–9, mezery), do SQL je jde vložit přímo
        val staple = STAPLES.joinToString(" OR ") { "norm = '$it' OR (src = 1 AND norm LIKE '$it %')" }
        val processed = PROCESSED.joinToString(" OR ") { "norm LIKE '%$it%'" }
        val sql = "SELECT $COLUMNS FROM foods WHERE $where " +
            "ORDER BY CASE WHEN norm LIKE ? THEN 0 WHEN norm LIKE ? THEN 1 ELSE 2 END, " +
            "CASE WHEN $staple THEN 0 WHEN $processed THEN 2 ELSE 1 END, src, rank DESC, length(name) LIMIT $limit"
        val first = escapeLike(tokens.first())
        val args = tokens.map { "%${escapeLike(it)}%" } + listOf("$first%", "% $first%")
        return sql to args.toTypedArray()
    }

    const val COLUMNS = "id, name, brand, barcode, src, kcal, protein, carbs, fat, fiber, sugar, sat_fat, salt, micros, portion_g, portion_name, package_g, liquid"

    private fun escapeLike(s: String) = s.replace("%", "").replace("_", "")

    /** Název pro seznam a deník – se značkou, pokud ji název sám neobsahuje. */
    fun displayName(food: Food): String {
        val b = food.brand?.trim().orEmpty()
        if (b.isEmpty() || normalize(food.name).contains(normalize(b))) return food.name
        return "${food.name} ($b)"
    }

    /** Výchozí množství (docs/adr/0165): tekutiny 100 ml, malé balení celé, jinak porce / 100 g – [Amounts.default]. */
    fun portionGrams(food: Food): Float = Amounts.default(food.packageG, food.liquid, food.portionG)

    /** Jednotka katalogové potraviny. */
    fun unit(food: Food) = if (food.liquid) "ml" else "g"

    /** Položka ve tvaru špajzky (hodnoty na výchozí porci, id 0 = zatím neuložená). */
    fun toSnack(food: Food): SnackEntity {
        val g = portionGrams(food)
        val k = g / 100f
        return SnackEntity(
            id = 0,
            name = displayName(food),
            weight = "${plain(g)}${unit(food)}",
            p = food.p * k, s = food.c * k, t = food.f * k,
            isPre = false,
            energyKj = (food.kcal * k * FoodEnergy.KJ_PER_KCAL).toFloat(),
            fiber = (food.fiber ?: 0f) * k,
            sugar = food.sugar?.times(k), satFat = food.satFat?.times(k), salt = food.salt?.times(k),
            micros = scaleMicros(food.micros, k)
        )
    }

    /** 150 → „150“, 12.5 → „12.5“ (formát, který čte [SnackCatalog.portionGrams]). */
    private fun plain(g: Float): String =
        if (g >= 10f || g % 1f == 0f) Math.round(g).toString() else String.format(Locale.US, "%.1f", g)

    /** Vynásobí všechna čísla v JSON objektu mikroživin (ploché {"klíč":číslo}). */
    fun scaleMicros(json: String?, k: Float): String? {
        if (json.isNullOrBlank()) return null
        return Regex("(\"[a-z0-9_]+\"\\s*:\\s*)(-?\\d+(?:\\.\\d+)?(?:[eE][-+]?\\d+)?)").replace(json) { m ->
            val v = m.groupValues[2].toDouble() * k
            m.groupValues[1] + String.format(Locale.US, "%.3f", v).trimEnd('0').trimEnd('.')
        }
    }

    /** Katalogové položky, které ve špajzce ještě nejsou (podle názvu bez diakritiky). */
    fun withoutPantry(foods: List<Food>, pantryNames: Collection<String>): List<Food> {
        val have = pantryNames.map { normalize(it) }.toSet()
        return foods.filter { normalize(displayName(it)) !in have && normalize(it.name) !in have }
    }

    /** Produkt z katalogu pro čtečku čárových kódů (bez sítě). */
    fun toScanned(food: Food): ScannedProduct = ScannedProduct(
        barcode = food.barcode.orEmpty(),
        name = displayName(food),
        proteins100g = food.p, carbs100g = food.c, fat100g = food.f, fiber100g = food.fiber ?: 0f,
        energyKj100g = (food.kcal * FoodEnergy.KJ_PER_KCAL).toFloat(),
        sugars100g = food.sugar, satFat100g = food.satFat, salt100g = food.salt,
        packageG = food.packageG, liquid = food.liquid
    )
}
