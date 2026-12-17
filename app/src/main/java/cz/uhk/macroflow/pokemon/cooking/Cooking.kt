package cz.uhk.macroflow.pokemon.cooking

import cz.uhk.macroflow.pokemon.skills.Resource
import cz.uhk.macroflow.pokemon.skills.Skill
import kotlin.math.pow
import kotlin.random.Random

/**
 * Koření pro Vaření (docs/adr/0145). Každé povolání má vlastní skupinu dvou koření a jinde nepadají:
 * běžné (první řádek) a vzácné ([rare], padá až od levelu [Cooking.RARE_LEVEL] Vaření).
 * Kolik koření padá: u Pěstování za bobuli a u Archeologie za nález šance [chance]; u ostatních povolání podle
 * odpracovaného času [perHour] (kusů za hodinu sběru) – pomalá místa tak nedávají méně koření než rychlá.
 * Padá až od první návštěvy hostince v Ozvěně (Tavern.VISITED_KEY), ať hráče nezahltí od začátku.
 * Pořadí je uložené v maskách stanic – nové koření jen na konec.
 */
enum class Spice(val resource: Resource, val source: Skill, val chance: Double,
                 /** Surovina ze stejného povolání, kterou chce zvýšení ranku jídla s tímhle kořením. */
                 val ingredient: Resource, val rare: Boolean = false, val perHour: Double = 0.0) {
    SALT(Resource.SPICE_SALT, Skill.MINING, 0.0, Resource.ORE_COPPER, perHour = 2.0),
    CUMIN(Resource.SPICE_CUMIN, Skill.HARVESTING, 0.15, Resource.BERRY_GREEN),     // záhonů je málo a rostou dlouho – za bobuli víc
    HONEY(Resource.SPICE_HONEY, Skill.BUG_CATCHING, 0.0, Resource.BUG_SPARK, perHour = 2.0),
    CINNAMON(Resource.SPICE_CINNAMON, Skill.ORCHARD, 0.0, Resource.FRUIT_APPLE, perHour = 1.5),
    PEPPER(Resource.SPICE_PEPPER, Skill.LOGGING, 0.0, Resource.LOG_OAK, perHour = 2.0),
    DILL(Resource.SPICE_DILL, Skill.FISHING, 0.0, Resource.FISH_PERCH, perHour = 1.5),
    THYME(Resource.SPICE_THYME, Skill.HERBALISM, 0.0, Resource.HERB_PEATMOSS, perHour = 1.5),
    SAFFRON(Resource.SPICE_SAFFRON, Skill.ARCHAEOLOGY, 0.12, Resource.DIG_SHARD),
    EMBER_SALT(Resource.SPICE_EMBER_SALT, Skill.MINING, 0.0, Resource.ORE_SILVER, true, perHour = 0.25),
    MOON_CUMIN(Resource.SPICE_MOON_CUMIN, Skill.HARVESTING, 0.025, Resource.BERRY_BLUE, true),
    GLOW_HONEY(Resource.SPICE_GLOW_HONEY, Skill.BUG_CATCHING, 0.0, Resource.BUG_CRYSTAL, true, perHour = 0.25),
    GOLD_CINNAMON(Resource.SPICE_GOLD_CINNAMON, Skill.ORCHARD, 0.0, Resource.FRUIT_PEAR, true, perHour = 0.2),
    DRAGON_PEPPER(Resource.SPICE_DRAGON_PEPPER, Skill.LOGGING, 0.0, Resource.LOG_BIRCH, true, perHour = 0.25),
    MIST_KELP(Resource.SPICE_MIST_KELP, Skill.FISHING, 0.0, Resource.FISH_TROUT, true, perHour = 0.2),
    WISP_LEAF(Resource.SPICE_WISP_LEAF, Skill.HERBALISM, 0.0, Resource.HERB_MARIGOLD, true, perHour = 0.2),
    INCENSE(Resource.SPICE_INCENSE, Skill.ARCHAEOLOGY, 0.02, Resource.DIG_BONE, true),
    // Kořenářství v Hlubině (docs/adr/0147)
    HORSERADISH(Resource.SPICE_HORSERADISH, Skill.ROOTCRAFT, 0.0, Resource.ROOT_HAIR, perHour = 1.5),
    GLOW_GINGER(Resource.SPICE_GLOW_GINGER, Skill.ROOTCRAFT, 0.0, Resource.ROOT_GLOWTUBER, true, perHour = 0.2);

    /** Padá podle času sběru (ne za kus). */
    val timed: Boolean get() = perHour > 0.0

    val bit: Int get() = 1 shl ordinal
    val label: String get() = resource.label
    val itemId: String get() = resource.itemId

    companion object {
        /** Skupina koření jednoho povolání (běžné, vzácné). */
        fun forSkill(s: Skill): List<Spice> = entries.filter { it.source == s }
        fun mask(set: Collection<Spice>): Int = set.fold(0) { m, s -> m or s.bit }
        fun fromMask(m: Int): Set<Spice> = entries.filter { m and it.bit != 0 }.toSet()
        fun from(r: Resource): Spice? = entries.firstOrNull { it.resource == r }
    }
}

/**
 * Jídla (docs/adr/0145) – koření, ze kterých se dají objevit, a bonus, který dávají za každý rank.
 * Kód = pořadí + 1 je uložený v user_items – nová jídla jen na konec.
 */
enum class Dish(val label: String, val spices: Set<Spice>, val bonus: String) {
    BREAD("Chléb", setOf(Spice.SALT), "XP Makromonů"),
    HONEY_PORRIDGE("Medová kaše", setOf(Spice.HONEY), "XP Chytání hmyzu"),
    CUMIN_SOUP("Kmínová polévka", setOf(Spice.CUMIN), "XP Pěstování"),
    BAKED_APPLE("Pečené jablko", setOf(Spice.CINNAMON), "XP Sadařství"),
    DILL_SAUCE("Koprová omáčka", setOf(Spice.DILL), "XP Rybaření"),
    THYME_TEA("Tymiánový čaj", setOf(Spice.THYME), "XP Bylinkářství"),
    PRETZEL("Slaný preclík", setOf(Spice.SALT, Spice.CUMIN), "XP Těžby"),
    HONEY_CAKE("Medovník", setOf(Spice.HONEY, Spice.CINNAMON), "rychlost vaření"),
    BAKED_TROUT("Pečený pstruh", setOf(Spice.SALT, Spice.DILL), "dvojitý úlovek (Rybaření)"),
    PEPPER_GOULASH("Pepřený guláš", setOf(Spice.SALT, Spice.PEPPER), "útok Makromonů"),
    HERB_OMELETTE("Bylinková omeleta", setOf(Spice.THYME, Spice.CUMIN), "XP Vaření"),
    FISH_SOUP("Rybí polévka", setOf(Spice.DILL, Spice.THYME), "HP Makromonů"),
    PEPPER_PERCH("Okoun na pepři", setOf(Spice.DILL, Spice.PEPPER), "obrana Makromonů"),
    SAFFRON_RICE("Šafránová rýže", setOf(Spice.SAFFRON), "XP Archeologie"),
    MINERS_GOULASH("Hornický guláš", setOf(Spice.SALT, Spice.CUMIN, Spice.PEPPER), "efektivita všech nástrojů"),
    HONEY_PASTRY("Medové pečivo", setOf(Spice.HONEY, Spice.CINNAMON, Spice.CUMIN), "mince z bojů"),
    FISHERS_POT("Rybářský kotlík", setOf(Spice.DILL, Spice.THYME, Spice.PEPPER), "AFK hodiny sběru"),
    HERB_BREAD("Bylinkový chléb", setOf(Spice.SALT, Spice.CUMIN, Spice.THYME), "rychlost objevování"),
    SAFFRON_CAKE("Šafránový koláč", setOf(Spice.SAFFRON, Spice.HONEY, Spice.CINNAMON), "štěstí při objevování"),
    SWAMP_SOUP("Bažinná polévka", setOf(Spice.THYME, Spice.DILL, Spice.CUMIN), "odolnost proti jedu"),
    HERO_FEAST("Hostina hrdiny", setOf(Spice.SALT, Spice.CUMIN, Spice.PEPPER, Spice.THYME), "XP všech dovedností"),
    SWEET_FEAST("Sladká hostina", setOf(Spice.HONEY, Spice.CINNAMON, Spice.SAFFRON, Spice.PEPPER), "kořist z Makromonů"),
    FISH_FEAST("Rybí hostina", setOf(Spice.DILL, Spice.THYME, Spice.PEPPER, Spice.SALT), "HP a obrana Makromonů"),
    ANCIENT_DISH("Prastarý pokrm", setOf(Spice.SAFFRON, Spice.THYME, Spice.HONEY, Spice.DILL), "všechny staty Makromonů"),
    PEPPER_TOAST("Pepřová topinka", setOf(Spice.PEPPER), "XP Kácení"),
    FARM_SAUSAGE("Selská klobása", setOf(Spice.CUMIN, Spice.PEPPER), "rychlost Makromonů"),
    // ── ze vzácného koření ──
    EMBER_ROAST("Žhavá pečeně", setOf(Spice.EMBER_SALT, Spice.PEPPER), "kritický zásah Makromonů"),
    MOON_LOAF("Měsíční bochník", setOf(Spice.MOON_CUMIN, Spice.SALT), "delší vaření bez hráče"),
    GLOW_PUDDING("Světluščí pudink", setOf(Spice.GLOW_HONEY, Spice.CINNAMON), "šance na koření"),
    GOLD_STRUDEL("Zlatý závin", setOf(Spice.GOLD_CINNAMON, Spice.HONEY), "mince z prodeje"),
    DRAGON_CHILI("Dračí čili", setOf(Spice.DRAGON_PEPPER, Spice.CUMIN, Spice.SALT), "síla ohnivých útoků"),
    MIST_ROLLS("Mlžné závitky", setOf(Spice.MIST_KELP, Spice.DILL, Spice.SALT), "efektivita prutu"),
    WISP_BROTH("Bludičkový vývar", setOf(Spice.WISP_LEAF, Spice.THYME), "dvojitá sklizeň bylin"),
    KINGS_FEAST("Královská hostina", setOf(Spice.INCENSE, Spice.SAFFRON, Spice.HONEY, Spice.CINNAMON), "všechny bonusy jídel"),
    // ── z Hlubiny (docs/adr/0147) ──
    HORSERADISH_SAUCE("Křenová omáčka", setOf(Spice.HORSERADISH), "XP Kořenářství"),
    SMOKED_HORSERADISH("Uzené s křenem", setOf(Spice.HORSERADISH, Spice.SALT), "efektivita rýče"),
    GINGER_TEA("Zázvorový čaj z Hlubiny", setOf(Spice.GLOW_GINGER, Spice.THYME), "dvojitý kořen");

    /** Kód v user_items (0 = nic). */
    val code: Int get() = ordinal + 1

    /** Co jídlo zlepšuje: hodnota za každý rank (rank 30 = 30×). */
    val boosts: List<DishBoost> get() = when (this) {
        BREAD -> listOf(DishBoost(Boost.MON_XP, 0.01))
        HONEY_PORRIDGE -> xp(Skill.BUG_CATCHING)
        CUMIN_SOUP -> xp(Skill.HARVESTING)
        BAKED_APPLE -> xp(Skill.ORCHARD)
        DILL_SAUCE -> xp(Skill.FISHING)
        THYME_TEA -> xp(Skill.HERBALISM)
        PRETZEL -> xp(Skill.MINING)
        HONEY_CAKE -> listOf(DishBoost(Boost.COOK_SPEED, 0.01))
        BAKED_TROUT -> listOf(DishBoost(Boost.MULTI, 0.003, Skill.FISHING))
        PEPPER_GOULASH -> listOf(DishBoost(Boost.ATTACK, 0.005))
        HERB_OMELETTE -> xp(Skill.COOKING)
        FISH_SOUP -> listOf(DishBoost(Boost.HP, 0.005))
        PEPPER_PERCH -> listOf(DishBoost(Boost.DEFENSE, 0.005))
        SAFFRON_RICE -> xp(Skill.ARCHAEOLOGY)
        MINERS_GOULASH -> listOf(DishBoost(Boost.EFF_ALL, 0.005))
        HONEY_PASTRY -> listOf(DishBoost(Boost.BATTLE_COINS, 0.01))
        FISHERS_POT -> listOf(DishBoost(Boost.AFK_ALL, 0.2))
        HERB_BREAD -> listOf(DishBoost(Boost.DISCOVER_SPEED, 0.01))
        SAFFRON_CAKE -> listOf(DishBoost(Boost.RECIPE_LUCK, 0.01))
        SWAMP_SOUP -> listOf(DishBoost(Boost.POISON, 0.01))
        HERO_FEAST -> listOf(DishBoost(Boost.XP_ALL, 0.005))
        SWEET_FEAST -> listOf(DishBoost(Boost.DROPS, 0.005))
        FISH_FEAST -> listOf(DishBoost(Boost.HP, 0.004), DishBoost(Boost.DEFENSE, 0.004))
        ANCIENT_DISH -> listOf(Boost.ATTACK, Boost.DEFENSE, Boost.HP, Boost.SPEED).map { DishBoost(it, 0.003) }
        PEPPER_TOAST -> xp(Skill.LOGGING)
        FARM_SAUSAGE -> listOf(DishBoost(Boost.SPEED, 0.005))
        EMBER_ROAST -> listOf(DishBoost(Boost.CRIT, 0.003))
        MOON_LOAF -> listOf(DishBoost(Boost.AFK, 0.2, Skill.COOKING))
        GLOW_PUDDING -> listOf(DishBoost(Boost.SPICE_FIND, 0.01))
        GOLD_STRUDEL -> listOf(DishBoost(Boost.SALE_COINS, 0.01))
        DRAGON_CHILI -> listOf(DishBoost(Boost.FIRE, 0.01))
        MIST_ROLLS -> listOf(DishBoost(Boost.EFF, 0.01, Skill.FISHING))
        WISP_BROTH -> listOf(DishBoost(Boost.MULTI, 0.003, Skill.HERBALISM))
        KINGS_FEAST -> listOf(DishBoost(Boost.ALL_DISHES, 0.005))
        HORSERADISH_SAUCE -> xp(Skill.ROOTCRAFT)
        SMOKED_HORSERADISH -> listOf(DishBoost(Boost.EFF, 0.01, Skill.ROOTCRAFT))
        GINGER_TEA -> listOf(DishBoost(Boost.MULTI, 0.003, Skill.ROOTCRAFT))
    }

    private fun xp(s: Skill) = listOf(DishBoost(Boost.XP, 0.01, s))
    /** Kolik koření jídlo potřebuje = jak vzácné je (1–4). */
    val tier: Int get() = spices.size

    companion object {
        fun fromCode(c: Int): Dish? = entries.getOrNull(c - 1)
    }
}

/** Druh bonusu z jídla (docs/adr/0145, fáze 3). AFK je v hodinách, ostatní jako podíl (0,1 = +10 %). */
enum class Boost(val hours: Boolean = false) {
    XP, XP_ALL, MON_XP, ATTACK, DEFENSE, HP, SPEED, CRIT, FIRE, POISON, BATTLE_COINS, SALE_COINS, DROPS,
    EFF, EFF_ALL, AFK(true), AFK_ALL(true), MULTI, COOK_SPEED, DISCOVER_SPEED, RECIPE_LUCK, SPICE_FIND, ALL_DISHES
}

/** Bonus jídla za jeden rank; [skill] jen u XP, EFF, AFK a MULTI. */
data class DishBoost(val boost: Boost, val per: Double, val skill: Skill? = null)

/** Čistá pravidla Vaření (docs/adr/0145) – bez Androidu, kvůli testům. */
object Cooking {
    const val MAX_STATIONS = 8
    const val MAX_SPICES = 4
    const val MAX_RANK = 30

    /** Od jakého levelu Vaření začne padat vzácné koření (druhé ve skupině každého povolání). */
    const val RARE_LEVEL = 10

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

    // ── Vylepšení stanice (za přebytečné koření) ──

    const val MAX_UPGRADE = 10

    /** Vylepšení jedné stanice. */
    enum class Upgrade(val label: String, val per: Double, val what: String, private val offset: Int) {
        FIRE("Oheň", 0.15, "rychlejší objevování", 0),
        LUCK("Štěstí", 0.10, "vzácnější recepty", 4),
        SPEED("Rychlost", 0.15, "rychlejší vaření porcí", 2);

        /** Cena dalšího levelu (z [level] na [level] + 1): dvě běžná koření dokola přes všechna, od levelu 5 i jedno vzácné. */
        fun cost(level: Int): Map<Spice, Int> {
            if (level >= MAX_UPGRADE) return emptyMap()
            val basic = Spice.entries.filter { !it.rare }
            val rare = Spice.entries.filter { it.rare }
            val n = kotlin.math.ceil(5 * 1.45.pow(level)).toInt()
            val out = linkedMapOf(basic[(2 * level + offset) % basic.size] to n, basic[(2 * level + 1 + offset) % basic.size] to n)
            if (level >= 5) out[rare[(level + offset) % rare.size]] = level - 4
            return out
        }

        fun bonus(level: Int): Double = per * level.coerceIn(0, MAX_UPGRADE)
    }

    // ── Bonusy jídel (fáze 3) ──

    /** Součet bonusů ze všech jídel podle ranku; Královská hostina násobí všechny ostatní. */
    data class Bonuses(private val v: Map<Pair<Boost, Skill?>, Double> = emptyMap()) {
        fun of(b: Boost, s: Skill? = null): Double = v[b to s] ?: 0.0
        /** Hodiny AFK celé (zaokrouhleno dolů). */
        fun hours(b: Boost, s: Skill? = null): Int = of(b, s).toInt()
    }

    fun bonuses(ranks: Map<Dish, Int>): Bonuses {
        val raw = mutableMapOf<Pair<Boost, Skill?>, Double>()
        for ((d, r) in ranks) {
            val rank = r.coerceIn(0, MAX_RANK)
            if (rank == 0) continue
            d.boosts.forEach { b -> raw[b.boost to b.skill] = (raw[b.boost to b.skill] ?: 0.0) + b.per * rank }
        }
        val all = raw.remove(Boost.ALL_DISHES to null) ?: 0.0
        return Bonuses(raw.mapValues { it.value * (1.0 + all) })
    }

    /** „+15 % útok Makromonů“, „+6 h AFK hodiny sběru“ – hodnota jídla na daném ranku. */
    fun boostText(d: Dish, rank: Int): String = "${boostValue(d, rank)} ${d.bonus}"

    /** Jen hodnota: „+15 %“, „+6 h“. */
    fun boostValue(d: Dish, rank: Int): String {
        val b = d.boosts.first()
        val v = b.per * rank.coerceIn(1, MAX_RANK)
        return "+" + if (b.boost.hours) String.format(java.util.Locale("cs"), "%.1f h", v).replace(",0 h", " h")
        else "${String.format(java.util.Locale("cs"), "%.1f", v * 100).removeSuffix(",0")} %"
    }

    // ── Vaření porcí, ranky, mouka a stanice (fáze 2) ──

    /**
     * Mouka u hostinského Mazánka (🪙 za kus). Každá porce stojí 1 ks.
     * Audit ekonomiky 17. 12. 2026 (docs/adr/0200): dřív 4 – stanice na 12 h snědla 1 440 mincí, víc než 4 dny příjmu.
     */
    const val FLOUR_PRICE = 1

    /** Cena stanice s indexem k (0 je zdarma) v mincích. Stanice 5–8 zlevněné v ADR 0200 (dřív 2 500 / 6 000 / 15 000 / 40 000). */
    val STATION_COINS = intArrayOf(0, 150, 400, 1000, 2000, 3500, 5500, 8000)

    /** Suroviny na stanici k (kamna z polen, rošt z rudy): 2.–4. dub a měď, dál bříza a stříbro. */
    fun stationCost(k: Int): Map<Resource, Int> =
        if (k < 4) linkedMapOf(Resource.LOG_OAK to 15 * k, Resource.ORE_COPPER to 10 * k)
        else linkedMapOf(Resource.LOG_BIRCH to 10 * k, Resource.ORE_SILVER to 8 * k)

    /**
     * Základní doba porce podle počtu koření jídla (s): 2 / 3 / 4 / 6 min. Ladění 4. 12. 2026 (dřív 2 / 4 / 8 / 15 min –
     * čtyřkořenová jídla trvala 7,5× déle než chléb, i když bonus nemají o tolik větší).
     */
    fun portionBaseSeconds(tier: Int): Long = when (tier.coerceIn(1, MAX_SPICES)) { 1 -> 120L; 2 -> 180L; 3 -> 240L; else -> 360L }

    /** Doba porce: každý rank +3 % (rank 30 ≈ 2,4×; dřív +4,2 %), zrychlení ze stromu a Rychlosti stanice dělí. */
    fun portionSeconds(d: Dish, rank: Int, speed: Double = 0.0): Long =
        (portionBaseSeconds(d.tier) * 1.03.pow((rank - 1).coerceAtLeast(0)) / (1.0 + speed.coerceAtLeast(0.0))).toLong().coerceAtLeast(10)

    /**
     * Kolik porcí je potřeba uvařit z ranku [rank] na další: ⌈8 · rank^1,25⌉ (rank 1 → 8, rank 10 → 143, rank 29 → ~540).
     * Ladění 4. 12. 2026 (dřív ⌈10 · rank^1,35⌉: poslední rank chlebu trval ~100 h jedné stanice, teď ~40 h).
     */
    fun portionsToRank(rank: Int): Int = kotlin.math.ceil(8 * rank.coerceAtLeast(1).toDouble().pow(1.25)).toInt()

    /** Suroviny na zvýšení ranku: mouka a od každého koření jídla surovina jeho povolání. */
    fun rankUpCost(d: Dish, rank: Int): Map<Resource, Int> {
        val r = rank.coerceAtLeast(1).toDouble()
        val out = linkedMapOf(Resource.FLOUR to kotlin.math.ceil(5 * r.pow(1.2)).toInt())
        d.spices.forEach { out[it.ingredient] = (out[it.ingredient] ?: 0) + kotlin.math.ceil(3 * r.pow(1.25)).toInt() }
        return out
    }

    /** XP Vaření za jednu porci. */
    fun portionXp(d: Dish): Int = 3 * d.tier

    /** Kolik porcí je hotových za [elapsed] s, když se počítá nejvýš [capSec] (AFK strop). */
    fun portionsDone(elapsed: Long, portionSec: Long, capSec: Long): Int =
        if (portionSec <= 0) 0 else (elapsed.coerceIn(0, capSec) / portionSec).toInt()

    /** Odpočet po sekundách: „1:05:09“, „9:41“, „0:07“. */
    fun timer(sec: Long): String {
        val s = sec.coerceAtLeast(0)
        return if (s >= 3600) "${s / 3600}:${String.format("%02d", (s % 3600) / 60)}:${String.format("%02d", s % 60)}"
        else "${s / 60}:${String.format("%02d", s % 60)}"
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

    /**
     * Kolik kusů koření padne z [pieces] kusů suroviny (binomicky, se zvýšením ze stromu). U koření podle času
     * je šance na kus `perHour · secPerPiece / 3600` – průměrně [Spice.perHour] kusů za hodinu sběru.
     */
    fun rollSpices(spice: Spice, pieces: Int, bonus: Double = 0.0, rng: Random = Random.Default, secPerPiece: Long = 0): Int {
        val base = if (spice.timed) spice.perHour * secPerPiece / 3600.0 else spice.chance
        val p = (base * (1.0 + bonus.coerceAtLeast(0.0))).coerceIn(0.0, 1.0)
        if (p <= 0.0) return 0
        var n = 0
        repeat(pieces.coerceAtMost(5000)) { if (rng.nextDouble() < p) n++ }
        return n
    }
}
