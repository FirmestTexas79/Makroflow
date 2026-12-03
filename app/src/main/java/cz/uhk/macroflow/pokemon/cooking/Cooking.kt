package cz.uhk.macroflow.pokemon.cooking

import cz.uhk.macroflow.pokemon.skills.Resource
import cz.uhk.macroflow.pokemon.skills.Skill
import kotlin.math.pow
import kotlin.random.Random

/**
 * Koření pro Vaření (docs/adr/0145): padá při sběru v jiných povoláních, utrácí se při objevování receptů.
 * [chance] je šance za jeden kus suroviny (Archeologie: za každý vykopaný nález, Pěstování: za bobuli).
 */
enum class Spice(val resource: Resource, val source: Skill, val chance: Double) {
    SALT(Resource.SPICE_SALT, Skill.MINING, 0.04),
    CUMIN(Resource.SPICE_CUMIN, Skill.HARVESTING, 0.15),     // záhonů je málo a rostou dlouho – za bobuli víc
    HONEY(Resource.SPICE_HONEY, Skill.BUG_CATCHING, 0.04),
    CINNAMON(Resource.SPICE_CINNAMON, Skill.LOGGING, 0.04),
    PEPPER(Resource.SPICE_PEPPER, Skill.ORCHARD, 0.03),
    DILL(Resource.SPICE_DILL, Skill.FISHING, 0.03),
    THYME(Resource.SPICE_THYME, Skill.HERBALISM, 0.03),
    SAFFRON(Resource.SPICE_SAFFRON, Skill.ARCHAEOLOGY, 0.12);

    val bit: Int get() = 1 shl ordinal
    val label: String get() = resource.label
    val itemId: String get() = resource.itemId

    companion object {
        fun forSkill(s: Skill): Spice? = entries.firstOrNull { it.source == s }
        fun mask(set: Collection<Spice>): Int = set.fold(0) { m, s -> m or s.bit }
        fun fromMask(m: Int): Set<Spice> = entries.filter { m and it.bit != 0 }.toSet()
        fun from(r: Resource): Spice? = entries.firstOrNull { it.resource == r }
    }
}

/** 24 jídel (docs/adr/0145) – koření, ze kterých se dají objevit, a bonus, který dávají za každý rank. */
enum class Dish(val label: String, val spices: Set<Spice>, val bonus: String) {
    BREAD("Chléb", setOf(Spice.SALT), "XP Makromonů"),
    HONEY_PORRIDGE("Medová kaše", setOf(Spice.HONEY), "rychlost vaření"),
    CUMIN_SOUP("Kmínová polévka", setOf(Spice.CUMIN), "XP Pěstování"),
    BAKED_APPLE("Pečené jablko", setOf(Spice.CINNAMON), "XP Sadařství"),
    DILL_SAUCE("Koprová omáčka", setOf(Spice.DILL), "XP Rybaření"),
    THYME_TEA("Tymiánový čaj", setOf(Spice.THYME), "XP Bylinkářství"),
    PRETZEL("Slaný preclík", setOf(Spice.SALT, Spice.CUMIN), "XP Těžby"),
    HONEY_CAKE("Medovník", setOf(Spice.HONEY, Spice.CINNAMON), "XP Chytání hmyzu"),
    BAKED_TROUT("Pečený pstruh", setOf(Spice.SALT, Spice.DILL), "dvojitý úlovek (Rybaření)"),
    PEPPER_GOULASH("Pepřený guláš", setOf(Spice.SALT, Spice.PEPPER), "útok Makromonů"),
    HERB_OMELETTE("Bylinková omeleta", setOf(Spice.THYME, Spice.CUMIN), "XP Kácení"),
    FISH_SOUP("Rybí polévka", setOf(Spice.DILL, Spice.THYME), "HP Makromonů"),
    PEPPER_PERCH("Okoun na pepři", setOf(Spice.DILL, Spice.PEPPER), "obrana Makromonů"),
    SAFFRON_RICE("Šafránová rýže", setOf(Spice.SAFFRON, Spice.SALT), "XP Archeologie"),
    MINERS_GOULASH("Hornický guláš", setOf(Spice.SALT, Spice.CUMIN, Spice.PEPPER), "efektivita všech nástrojů"),
    HONEY_PASTRY("Medové pečivo", setOf(Spice.HONEY, Spice.CINNAMON, Spice.CUMIN), "mince z bojů"),
    FISHERS_POT("Rybářský kotlík", setOf(Spice.DILL, Spice.THYME, Spice.PEPPER), "AFK hodiny sběru"),
    HERB_BREAD("Bylinkový chléb", setOf(Spice.SALT, Spice.CUMIN, Spice.THYME), "rychlost objevování"),
    SAFFRON_CAKE("Šafránový koláč", setOf(Spice.SAFFRON, Spice.HONEY, Spice.CINNAMON), "štěstí při objevování"),
    SWAMP_SOUP("Bažinná polévka", setOf(Spice.THYME, Spice.DILL, Spice.CUMIN), "odolnost proti jedu"),
    HERO_FEAST("Hostina hrdiny", setOf(Spice.SALT, Spice.CUMIN, Spice.PEPPER, Spice.THYME), "XP všech dovedností"),
    SWEET_FEAST("Sladká hostina", setOf(Spice.HONEY, Spice.CINNAMON, Spice.SAFFRON, Spice.PEPPER), "šance na vzácný úlovek"),
    FISH_FEAST("Rybí hostina", setOf(Spice.DILL, Spice.THYME, Spice.PEPPER, Spice.SALT), "HP a obrana Makromonů"),
    ANCIENT_DISH("Prastarý pokrm", setOf(Spice.SAFFRON, Spice.THYME, Spice.HONEY, Spice.DILL), "všechny staty Makromonů");

    /** Kód v user_items (0 = nic). */
    val code: Int get() = ordinal + 1
    /** Kolik koření jídlo potřebuje = jak vzácné je (1–4). */
    val tier: Int get() = spices.size

    companion object {
        fun fromCode(c: Int): Dish? = entries.getOrNull(c - 1)
    }
}

/** Čistá pravidla Vaření (docs/adr/0145) – bez Androidu, kvůli testům. */
object Cooking {
    const val MAX_STATIONS = 8
    const val MAX_SPICES = 4
    const val MAX_RANK = 30

    /** Od jakého levelu Vaření jde koupit stanice 1–8 (první je zdarma). */
    val STATION_LEVEL = intArrayOf(1, 3, 6, 10, 15, 20, 25, 30)

    /** Kolik kusů od KAŽDÉHO vloženého druhu se spotřebuje (1 druh 1 ks, 2 → 2, 3 → 4, 4 → 8). */
    fun costEach(kinds: Int): Int = 1 shl (kinds.coerceIn(1, MAX_SPICES) - 1)

    /** Základní doba objevování podle počtu druhů koření (s). */
    fun discoverBaseSeconds(kinds: Int): Long = when (kinds.coerceIn(1, MAX_SPICES)) {
        1 -> 10 * 60L
        2 -> 30 * 60L
        3 -> 90 * 60L
        else -> 4 * 3600L
    }

    /** Doba objevování se zrychlením ze stromu (0,2 = o 20 % rychleji → ÷ 1,2). */
    fun discoverSeconds(kinds: Int, speed: Double = 0.0): Long =
        (discoverBaseSeconds(kinds) / (1.0 + speed.coerceAtLeast(0.0))).toLong().coerceAtLeast(30)

    /**
     * Kandidáti objevu: jídla, jejichž koření je podmnožinou vloženého a mají nejvýš o jedno koření méně.
     * 4 koření → trojice + čtveřice (nejvýš 5 jídel), 1 koření → to jediné jídlo (Sůl → Chléb).
     */
    fun candidates(chosen: Set<Spice>): List<Dish> =
        if (chosen.isEmpty()) emptyList()
        else Dish.entries.filter { chosen.containsAll(it.spices) && it.tier >= chosen.size - 1 }

    /** Základní váha podle vzácnosti jídla: 1 koření 100, 2 → 60, 3 → 35, 4 → 15. */
    fun baseWeight(tier: Int): Double = when (tier) { 1 -> 100.0; 2 -> 60.0; 3 -> 35.0; else -> 15.0 }

    /** Váha kandidáta: přesná shoda s vloženým kořením ×2, Štěstí zvedá vzácnější jídla. */
    fun weight(d: Dish, chosen: Set<Spice>, luck: Double = 0.0): Double =
        baseWeight(d.tier) * (if (d.spices == chosen) 2.0 else 1.0) * (1.0 + luck.coerceAtLeast(0.0)).pow(d.tier - 1)

    /** Šance na každého kandidáta (součet 1). */
    fun odds(chosen: Set<Spice>, luck: Double = 0.0): List<Pair<Dish, Double>> {
        val c = candidates(chosen)
        val total = c.sumOf { weight(it, chosen, luck) }
        return c.map { it to weight(it, chosen, luck) / total }
    }

    /** Šance, že padne jídlo, které ještě neznáš. */
    fun newChance(chosen: Set<Spice>, known: Set<Dish>, luck: Double = 0.0): Double =
        odds(chosen, luck).filter { it.first !in known }.sumOf { it.second }

    /** Hod při startu objevování; null = z tohohle koření nic nejde. */
    fun roll(chosen: Set<Spice>, luck: Double = 0.0, rng: Random = Random.Default): Dish? {
        val o = odds(chosen, luck)
        if (o.isEmpty()) return null
        var r = rng.nextDouble()
        for ((d, p) in o) { if (r < p) return d; r -= p }
        return o.last().first
    }

    /** XP Vaření za objev: nové jídlo plně, už známé čtvrtinu. */
    fun discoverXp(d: Dish, isNew: Boolean): Int {
        val base = 25 * 3.0.pow(d.tier - 1).toInt()
        return if (isNew) base else (base / 4).coerceAtLeast(5)
    }

    // ── Stanice ──

    enum class Mode { IDLE, DISCOVER, COOK }

    /**
     * Jedna stanice u ohně. DISCOVER: [spices] je maska vloženého koření, [dish] už vylosované jídlo (ukáže se až
     * po dokončení), [seconds] délka. COOK (fáze 2): [dish] se vaří po porcích.
     */
    data class Station(val index: Int, val mode: Mode, val spices: Int = 0, val dish: Int = 0, val since: Long = 0, val seconds: Long = 0) {
        val chosen: Set<Spice> get() = Spice.fromMask(spices)
        fun remaining(now: Long): Long = if (mode == Mode.DISCOVER) (since + seconds - now).coerceAtLeast(0) else 0
        fun progress(now: Long): Float = if (mode != Mode.DISCOVER || seconds <= 0) 0f else ((now - since).toFloat() / seconds).coerceIn(0f, 1f)
        fun done(now: Long): Boolean = mode == Mode.DISCOVER && now >= since + seconds
    }

    /** „1 h 05 min“, „12 min“, „40 s“. */
    fun clock(sec: Long): String {
        val s = sec.coerceAtLeast(0)
        return when {
            s >= 3600 -> "${s / 3600} h ${String.format("%02d", (s % 3600) / 60)} min"
            s >= 60 -> "${(s + 59) / 60} min"
            else -> "$s s"
        }
    }

    /** Kolik kusů koření padne z [pieces] kusů suroviny (binomicky, se zvýšením ze stromu). */
    fun rollSpices(spice: Spice, pieces: Int, bonus: Double = 0.0, rng: Random = Random.Default): Int {
        val p = (spice.chance * (1.0 + bonus.coerceAtLeast(0.0))).coerceAtMost(1.0)
        var n = 0
        repeat(pieces.coerceAtMost(5000)) { if (rng.nextDouble() < p) n++ }
        return n
    }
}
