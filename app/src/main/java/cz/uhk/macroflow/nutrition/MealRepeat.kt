package cz.uhk.macroflow.nutrition

import kotlin.math.roundToInt

/**
 * Opakovaná jídla (docs/adr/0027), bez Androidu:
 *  - rozdělení dne na jídla podle času zápisu (položky do [MEAL_GAP_MIN] minut od sebe = jedno jídlo),
 *  - pojmenování podle denní doby (snídaně, oběd …),
 *  - šablony – uložení jídla nebo celého dne a jeho převod zpět na položky,
 *  - textový formát položek šablony pro Room (bez org.json, aby šel testovat na JVM).
 */
object MealRepeat {

    const val MEAL_GAP_MIN = 60

    /** Jedna snědená položka (hodnoty za snědenou porci, jako v consumed_snacks). */
    data class Item(
        val name: String,
        val p: Float, val s: Float, val t: Float,
        val calories: Int, val energyKj: Float, val fiber: Float,
        val time: String,         // HH:mm
        // detail z etikety (docs/adr/0155), null = neznámé
        val sugar: Float? = null, val satFat: Float? = null, val salt: Float? = null,
        // docs/adr/0156: snědené gramy (null = neznámé) a suroviny složeného jídla ([encodeParts])
        val grams: Float? = null, val parts: String? = null
    )

    // ── Suroviny a úprava před zopakováním (docs/adr/0156) ──────────────────

    /** Surovina (nebo celá položka) s hodnotami za snědené množství [grams]. */
    data class Part(
        val name: String, val grams: Float,
        val p: Float, val s: Float, val t: Float, val fiber: Float, val kj: Float, val kcal: Float,
        val sugar: Float? = null, val satFat: Float? = null, val salt: Float? = null
    ) {
        /** Stejná surovina v jiném množství – hodnoty se přepočtou poměrem. */
        fun scaledTo(g: Float): Part {
            if (grams <= 0f) return this
            val k = g / grams
            return copy(grams = g, p = p * k, s = s * k, t = t * k, fiber = fiber * k, kj = kj * k, kcal = kcal * k,
                sugar = sugar?.times(k), satFat = satFat?.times(k), salt = salt?.times(k))
        }
    }

    /**
     * Skupina v editoru = jedna zapsaná položka. Složené jídlo ([composite]) má víc surovin,
     * jednoduchá položka jednu. Bez známých gramů ([gramsKnown] = false) je množství v porcích:
     * `grams` pak znamená procenta porce (100 = 1 porce).
     */
    data class Group(val name: String, val time: String, val composite: Boolean, val gramsKnown: Boolean, val parts: List<Part>) {
        val kcal: Int get() = parts.sumOf { it.kcal.toDouble() }.roundToInt()
    }

    private fun partOf(i: Item): Part = Part(
        i.name, i.grams?.takeIf { it > 0f } ?: 100f,
        i.p, i.s, i.t, i.fiber, i.energyKj, i.calories.toFloat(), i.sugar, i.satFat, i.salt
    )

    /** Položky → skupiny pro editor (složená jídla se rozloží na suroviny). */
    fun groups(items: List<Item>): List<Group> = items.map { i ->
        val parts = decodeParts(i.parts)
        if (parts.isNotEmpty()) Group(i.name, i.time, composite = true, gramsKnown = true, parts = parts)
        else Group(i.name, i.time, composite = false, gramsKnown = i.grams != null && i.grams > 0f, parts = listOf(partOf(i)))
    }

    /** Skupiny z editoru → položky k zápisu (složené jídlo zase jako jeden záznam se surovinami). */
    fun items(groups: List<Group>): List<Item> = groups.filter { it.parts.isNotEmpty() }.map { g ->
        fun sum(f: (Part) -> Float) = g.parts.sumOf { f(it).toDouble() }.toFloat()
        fun known(f: (Part) -> Float?) = g.parts.mapNotNull(f).takeIf { it.isNotEmpty() }?.sum()
        val name = if (g.composite) g.name else g.parts.first().name
        Item(
            name = name, p = sum { it.p }, s = sum { it.s }, t = sum { it.t },
            calories = g.kcal, energyKj = sum { it.kj }, fiber = sum { it.fiber }, time = g.time,
            sugar = known { it.sugar }, satFat = known { it.satFat }, salt = known { it.salt },
            grams = if (g.gramsKnown) sum { it.grams } else null,
            parts = if (g.composite) encodeParts(g.parts) else null
        )
    }

    private const val P_FIELD = ''   // oddělovače surovin – jiné než u položek šablony,
    private const val P_RECORD = ''  // aby šly suroviny uložit uvnitř položky

    fun encodeParts(parts: List<Part>): String = parts.joinToString(P_RECORD.toString()) { p ->
        listOf(
            p.name.filterNot { it == P_FIELD || it == P_RECORD || it == FIELD || it == RECORD },
            p.grams, p.p, p.s, p.t, p.fiber, p.kj, p.kcal
        ).joinToString(P_FIELD.toString()) + P_FIELD + listOf(p.sugar, p.satFat, p.salt).joinToString(P_FIELD.toString()) { it?.toString() ?: "" }
    }

    fun decodeParts(text: String?): List<Part> {
        if (text.isNullOrEmpty()) return emptyList()
        return text.split(P_RECORD).mapNotNull { rec ->
            val f = rec.split(P_FIELD)
            if (f.size < 8) return@mapNotNull null
            val n = f.subList(1, 8).map { it.toFloatOrNull() ?: return@mapNotNull null }
            Part(f[0], n[0], n[1], n[2], n[3], n[4], n[5], n[6],
                f.getOrNull(8)?.toFloatOrNull(), f.getOrNull(9)?.toFloatOrNull(), f.getOrNull(10)?.toFloatOrNull())
        }
    }

    data class Meal(val label: String, val time: String, val items: List<Item>) {
        val kcal: Int get() = items.sumOf { it.calories }
        val protein: Float get() = items.sumOf { it.p.toDouble() }.toFloat()
        val summary: String get() = items.joinToString(", ") { it.name }
    }

    enum class Slot(val label: String, val fromMin: Int) {
        LATE("Pozdní jídlo", 0),
        BREAKFAST("Snídaně", 4 * 60),
        SNACK_AM("Dopolední svačina", 10 * 60 + 30),
        LUNCH("Oběd", 11 * 60 + 30),
        SNACK_PM("Odpolední svačina", 14 * 60 + 30),
        DINNER("Večeře", 17 * 60 + 30),
        LATE_EVENING("Pozdní jídlo", 21 * 60 + 30);
    }

    fun minutes(time: String): Int? {
        val parts = time.split(':')
        val h = parts.getOrNull(0)?.trim()?.toIntOrNull() ?: return null
        val m = parts.getOrNull(1)?.trim()?.toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return h * 60 + m
    }

    fun slotOf(minutes: Int): Slot = Slot.entries.last { minutes >= it.fromMin }

    /**
     * Jídla dne v časovém pořadí. Položky bez platného času tvoří samostatné jídlo „Bez času“.
     * Dvě jídla ve stejné denní době se rozliší číslem („Oběd 2“).
     */
    fun meals(items: List<Item>): List<Meal> {
        val timed = items.mapNotNull { i -> minutes(i.time)?.let { it to i } }.sortedBy { it.first }
        val groups = mutableListOf<MutableList<Pair<Int, Item>>>()
        for (entry in timed) {
            val last = groups.lastOrNull()
            if (last != null && entry.first - last.last().first <= MEAL_GAP_MIN) last += entry else groups += mutableListOf(entry)
        }
        val used = mutableMapOf<String, Int>()
        val out = groups.map { g ->
            val base = slotOf(g.first().first).label
            val n = (used[base] ?: 0) + 1
            used[base] = n
            Meal(if (n == 1) base else "$base $n", g.first().second.time, g.map { it.second })
        }.toMutableList()
        val untimed = items.filter { minutes(it.time) == null }
        if (untimed.isNotEmpty()) out += Meal("Bez času", "", untimed)
        return out
    }

    /**
     * Položky k novému zápisu. Jedno jídlo se zapíše na aktuální čas [nowTime]; celý den si
     * ponechá původní časy (aby se dal zase rozdělit na snídani, oběd …).
     */
    fun relog(items: List<Item>, nowTime: String, keepTimes: Boolean): List<Item> =
        items.map { if (keepTimes && minutes(it.time) != null) it else it.copy(time = nowTime) }

    fun totalKcal(items: List<Item>) = items.sumOf { it.calories }

    // ── Moje jídla (docs/adr/0164) ──────────────────────────────────────────

    /**
     * Moje jídlo: složené jídlo v poslední podobě (jedna položka se surovinami) nebo uložené jídlo
     * (šablona, může mít víc položek – [saved]); kdy naposledy ([lastDate], yyyy-MM-dd), kolikrát ze zápisů.
     */
    data class MyMeal(val name: String, val items: List<Item>, val lastDate: String, val times: Int, val saved: Boolean = false) {
        val kcal: Int get() = totalKcal(items)
    }

    /**
     * Moje jídla ze zápisů [rows] (datum → položka, nejnovější první) – jen složená (se surovinami) – a z uložených
     * jídel [saved]. Stejný název = jedno jídlo (bez diakritiky a velikosti písmen), platí to novější. Nejnovější první.
     */
    fun myMeals(rows: List<Pair<String, Item>>, saved: List<MyMeal> = emptyList(), max: Int = 40): List<MyMeal> {
        val composed = rows.filter { decodeParts(it.second.parts).isNotEmpty() }
            .groupBy { FoodCatalog.normalize(it.second.name) }
            .values.map { same -> MyMeal(same.first().second.name, listOf(same.first().second), same.first().first, same.size) }
        return (composed + saved).groupBy { FoodCatalog.normalize(it.name) }
            .values.map { same -> same.maxByOrNull { it.lastDate }!! }
            .sortedByDescending { it.lastDate }
            .take(max)
    }

    /** Uložené jídlo (šablona MEAL) jako Moje jídlo; datum z posledního použití, jinak z vytvoření. */
    fun savedMeal(name: String, items: List<Item>, lastUsedAt: Long, createdAt: Long): MyMeal {
        val ms = if (lastUsedAt > 0) lastUsedAt else createdAt
        val date = java.time.Instant.ofEpochMilli(ms).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toString()
        return MyMeal(name, items, date, 0, saved = true)
    }

    /** „Greek Jogurt 140 g, Vločky 40 g“ – suroviny složeného jídla. */
    fun partsText(item: Item): String =
        decodeParts(item.parts).joinToString(", ") { "${it.name} ${it.grams.roundToInt()} ${Amounts.unitFor(it.name)}" }

    /** Co v jídle je: suroviny složeného jídla, jinak názvy položek. */
    fun mealText(m: MyMeal): String =
        m.items.singleOrNull()?.let { partsText(it) }?.takeIf { it.isNotEmpty() } ?: m.items.joinToString(", ") { it.name }

    /** Část celého jídla (z lednice: ½ hrnce …) – všechny suroviny poměrem [f]. */
    fun scaleGroups(groups: List<Group>, f: Float): List<Group> =
        groups.map { g -> g.copy(parts = g.parts.map { it.scaledTo(it.grams * f) }) }

    // ── Šablony ─────────────────────────────────────────────────────────────

    enum class Kind { MEAL, DAY }

    /** Výchozí název šablony („Snídaně“, „Den 24. 9.“). */
    fun defaultName(kind: Kind, mealLabel: String?, day: Int, month: Int): String =
        if (kind == Kind.MEAL && !mealLabel.isNullOrBlank()) mealLabel.replace(Regex(""" \d+$"""), "") else "Den $day. $month."

    private const val FIELD = '\u001F'   // oddělovač polí (unit separator)
    private const val RECORD = '\u001E'  // oddělovač položek (record separator)

    /** Položky → text pro sloupec šablony. Řídicí znaky se z názvu odstraní. */
    fun encode(items: List<Item>): String = items.joinToString(RECORD.toString()) { i ->
        listOf(
            i.name.filterNot { it == FIELD || it == RECORD },
            i.p.toString(), i.s.toString(), i.t.toString(), i.calories.toString(),
            i.energyKj.toString(), i.fiber.toString(), i.time,
            i.sugar?.toString() ?: "", i.satFat?.toString() ?: "", i.salt?.toString() ?: "",
            i.grams?.toString() ?: "", i.parts ?: ""
        ).joinToString(FIELD.toString())
    }

    /** Text → položky; poškozené položky se přeskočí. */
    fun decode(text: String): List<Item> {
        if (text.isEmpty()) return emptyList()
        return text.split(RECORD).mapNotNull { rec ->
            val f = rec.split(FIELD)
            if (f.size < 8) return@mapNotNull null
            Item(
                name = f[0],
                p = f[1].toFloatOrNull() ?: return@mapNotNull null,
                s = f[2].toFloatOrNull() ?: return@mapNotNull null,
                t = f[3].toFloatOrNull() ?: return@mapNotNull null,
                calories = f[4].toIntOrNull() ?: return@mapNotNull null,
                energyKj = f[5].toFloatOrNull() ?: 0f,
                fiber = f[6].toFloatOrNull() ?: 0f,
                time = f[7],
                // starší šablony mají jen 8 polí
                sugar = f.getOrNull(8)?.toFloatOrNull(), satFat = f.getOrNull(9)?.toFloatOrNull(), salt = f.getOrNull(10)?.toFloatOrNull(),
                grams = f.getOrNull(11)?.toFloatOrNull(), parts = f.getOrNull(12)?.takeIf { it.isNotEmpty() }
            )
        }
    }

    /** Krátký popis pro seznam: „3 položky · 520 kcal · 38 g B“. */
    fun describe(items: List<Item>): String {
        val n = items.size
        val word = when { n == 1 -> "položka"; n in 2..4 -> "položky"; else -> "položek" }
        val protein = items.sumOf { it.p.toDouble() }.roundToInt()
        return "$n $word · ${totalKcal(items)} kcal · $protein g B"
    }
}
