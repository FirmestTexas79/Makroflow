package cz.uhk.macroflow.nutrition

import java.text.Normalizer
import java.util.Locale
import kotlin.math.abs

/**
 * Čtení nutriční tabulky z fotky (docs/adr/0156) – část bez Androidu (pokryto testy).
 *
 * Rozpoznávání textu dělá ML Kit (řádky textu s polohou), tady se z nich vyberou hodnoty
 * na 100 g: energie, tuky, z toho nasycené, sacharidy, z toho cukry, vláknina, bílkoviny, sůl.
 * Tabulka bývá rozpadlá na sloupce (názvy zvlášť, čísla zvlášť), proto se k názvu hledají čísla
 * ve stejném řádku podle polohy; bere se první sloupec (na 100 g), procenta RI se přeskočí.
 * Umí česky, slovensky, anglicky a německy.
 */
object LabelOcr {

    /** Řádek textu z OCR s obdélníkem v pixelech fotky. */
    /** [angle] = sklon řádku ve stupních (kladný = pravý konec níž, jako v ML Kit). */
    data class Line(val text: String, val left: Int, val top: Int, val right: Int, val bottom: Int, val angle: Float = 0f) {
        val cy: Float get() = (top + bottom) / 2f
        val cx: Float get() = (left + right) / 2f
        val h: Int get() = (bottom - top).coerceAtLeast(1)
    }

    data class Result(
        val kcal: Float? = null,
        val protein: Float? = null, val carbs: Float? = null, val fat: Float? = null,
        val fiber: Float? = null, val sugar: Float? = null, val satFat: Float? = null, val salt: Float? = null
    ) {
        /** Kolik hodnot se podařilo přečíst (0 = fotka nic nedala). */
        val found: Int get() = listOf(kcal, protein, carbs, fat, fiber, sugar, satFat, salt).count { it != null }
        /** Aspoň základ: energie nebo všechna tři makra. */
        val usable: Boolean get() = kcal != null || (protein != null && carbs != null && fat != null)
    }

    private enum class Key { ENERGY, FAT, SAT, CARBS, SUGAR, FIBER, PROTEIN, SALT }

    private fun norm(s: String) = Normalizer.normalize(s.lowercase(Locale.ROOT), Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")

    /** Který údaj řádek pojmenovává (null = žádný). Pořadí testů je důležité: „z toho cukry“ ≠ sacharidy. */
    private val KEYS = listOf(
        Key.ENERGY to Regex("energ|vyhrevn|brennwert"),
        Key.SAT to Regex("nasycen|saturat|gesattigt|mastne kyseliny|mastnych kyselin"),
        Key.SUGAR to Regex("cukr|sugar|zucker"),
        Key.FIBER to Regex("vlaknin|fibre|fiber|ballaststoff"),
        Key.CARBS to Regex("sacharid|carbohydrat|kohlenhydrat|uhlohydr|glycid"),
        Key.PROTEIN to Regex("bilkovin|bielkovin|protein|eiweiss|eiweis"),
        Key.SALT to Regex("\\b(sul|sol|salt|salz|sel)\\b"),
        Key.FAT to Regex("\\b(tuky?|fat|fett|tuku|lipidy)\\b"),
    )

    /**
     * Který údaj řádek pojmenovává (null = žádný). Název musí být na začátku řádku (nejvýš za
     * „z toho“) – jinak by se chytilo složení („…cukr, sůl, E 330“). Pořadí: „z toho cukry“ ≠ sacharidy.
     */
    private fun keyOf(label: String): Key? {
        val n = norm(label).trim().trimStart('-', '–', '•', ' ')
        if (n.length > 70 || Regex("slozeni|ingredien|zutaten|obsahuje|muze obsahovat").containsMatchIn(n)) return null
        if (Regex("nenasycen|ungesattigt|unsaturat|polyol|skrob|starch").containsMatchIn(n)) return null
        return KEYS.firstOrNull { (_, re) -> re.find(n)?.let { it.range.first <= 16 } == true }?.first
    }

    private val NUM = Regex("(<\\s*)?(\\d{1,4}(?:[.,]\\d{1,3})?)\\s*(kcal|kj|mg|g|%)?", RegexOption.IGNORE_CASE)

    private data class Num(val value: Float, val unit: String)

    private fun numbers(text: String): List<Num> = NUM.findAll(text).mapNotNull { m ->
        val v = m.groupValues[2].replace(',', '.').toFloatOrNull() ?: return@mapNotNull null
        Num(v, m.groupValues[3].lowercase(Locale.ROOT))
    }.toList()

    /** Text za názvem údaje (aby se nepočítala čísla v názvu, např. „omega 3“). */
    private fun afterLabel(text: String): String {
        val m = Regex("[\\p{L} ,:()/]+").find(text) ?: return text
        return if (m.range.first == 0) text.substring(m.range.last + 1) else text
    }

    /**
     * Řádky ve stejné výšce napravo od [l] (sloupce tabulky), zleva doprava. Fotka bývá nakřivo,
     * proto se výška porovnává po vyrovnání sklonu ([slope] = tan průměrného sklonu řádků).
     * Z každého sloupce se bere jen nejbližší řádek, aby se nechytil sousední údaj.
     */
    private fun rowOf(l: Line, all: List<Line>, slope: Float): List<Line> {
        fun y(o: Line) = o.cy - o.cx * slope
        val ly = y(l)
        return all.filter { o -> o !== l && o.left >= l.left + l.h / 2 && abs(y(o) - ly) < l.h * 0.7f }
            .groupBy { (it.left / (l.h * 3)) }                        // hrubě podle sloupce
            .values.map { col -> col.minBy { abs(y(it) - ly) } }
            .sortedBy { it.left }
    }

    fun parse(lines: List<Line>): Result {
        val found = mutableMapOf<Key, Float>()
        val angles = lines.map { it.angle }.sorted()
        val slope = if (angles.isEmpty()) 0f else kotlin.math.tan(Math.toRadians(angles[angles.size / 2].toDouble())).toFloat()
        for (l in lines) {
            val key = keyOf(l.text) ?: continue
            if (key in found && key != Key.ENERGY) continue
            val rowTexts = listOf(afterLabel(l.text)) + rowOf(l, lines, slope).map { it.text }
            val nums = rowTexts.flatMap { numbers(it) }
            if (key == Key.ENERGY) {
                val joined = (listOf(l.text) + rowTexts.drop(1)).joinToString(" ")
                val kcal = nums.firstOrNull { it.unit == "kcal" }?.value
                    ?: nums.firstOrNull { it.unit == "kj" }?.value?.div(4.184f)
                    // „Energie (kJ/kcal) 1520/364“
                    ?: Regex("(\\d{2,4})\\s*/\\s*(\\d{2,3})").find(joined)
                        ?.takeIf { norm(joined).contains("kcal") }?.groupValues?.get(2)?.toFloatOrNull()
                    // „Energie 1520 kJ“ + „364 kcal“ na dalším řádku pod sebou
                    ?: lines.firstOrNull { it !== l && abs(it.left - l.left) < l.h * 4 && it.top in l.bottom..(l.bottom + l.h * 2) }
                        ?.let { n -> numbers(n.text).firstOrNull { it.unit == "kcal" }?.value }
                if (kcal != null && Key.ENERGY !in found) found[Key.ENERGY] = kcal
                continue
            }
            val v = nums.firstOrNull { it.unit != "%" && it.unit != "kcal" && it.unit != "kj" } ?: continue
            found[key] = if (v.unit == "mg") v.value / 1000f else v.value
        }
        // nesmysly pryč (OCR spletl čárku: „52“ místo „5,2“ u soli apod.)
        fun ok(k: Key, max: Float) = found[k]?.takeIf { it in 0f..max }
        val fat = ok(Key.FAT, 100f); val carbs = ok(Key.CARBS, 100f)
        return Result(
            kcal = ok(Key.ENERGY, 950f),
            protein = ok(Key.PROTEIN, 100f), carbs = carbs, fat = fat,
            fiber = ok(Key.FIBER, 100f),
            sugar = ok(Key.SUGAR, 100f)?.takeIf { carbs == null || it <= carbs + 0.5f },
            satFat = ok(Key.SAT, 100f)?.takeIf { fat == null || it <= fat + 0.5f },
            salt = ok(Key.SALT, 100f)
        )
    }

    /** Prostý text (každý řádek zvlášť, bez polohy) – pro testy a záložní cestu. */
    fun parseText(text: String): Result = parse(text.lines().filter { it.isNotBlank() }.mapIndexed { i, t ->
        Line(t, 0, i * 40, 1000, i * 40 + 30)
    })
}
