package cz.uhk.macroflow.pokemon.alchemy

import cz.uhk.macroflow.pokemon.MakromonType
import cz.uhk.macroflow.pokemon.skills.Resource
import cz.uhk.macroflow.pokemon.status.EffectKind
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.pow
import kotlin.random.Random

/**
 * Alchymie – minihra regionu 2 (docs/adr/0125). Bez Androidu, pokryto testy.
 *
 *  - Měna: esence. Kotel sám vaří lahvičky a staví je na polici (klepnutí na kotel = zamíchat, var o kus popojde).
 *  - Lahvičky stojí na polici; dvě stejné se přetažením slijí do jedné o tier vyšší (20 tierů). Každá lahvička na polici
 *    dává esenci za sekundu: tier t = 2^(t−1) × násobiče. Slití tedy hlavně uvolní místo – místo na polici je to, co se
 *    hlídá a kupuje.
 *  - Devět nekonečných vylepšení jen za esenci (odemykají se postupně podle vydělané esence v kole, jako u Výhně).
 *  - Transmutace (reborn): vynuluje esenci, vylepšení i polici, nechá pasivní bonusy a dá relikvii.
 *  - Pasivní bonusy pro celou hru za esenci + suroviny tří povolání regionu 2 (ovoce, ryby, nálezy z hrobky).
 *    Ve čtyřech kruzích jako Výheň (kruh N = N-tá transmutace), ale dvakrát víc bonusů a dvakrát silnějších.
 *  - Dvě lahvičky Elixíru mudrců (tier 20) slité dohromady dají jednou za hru Elixír života (vzkříšení Prastarého).
 */
object Alchemy {
    const val TIERS = 20
    const val COLS = 5
    const val MAX_SLOTS = 25
    const val BASE_SLOTS = 8
    const val RATE = 2.0
    /** Kolik varu přidá jedno zamíchání (klepnutí na kotel). */
    const val STIR = 0.03
    const val BASE_BREW_S = 10.0
    const val BASE_APPRENTICE_S = 20.0
    const val OFFLINE_CAP_H = 24
    const val STEPS_CAP = 20_000
    const val SLEEP_CAP_H = 9.0

    val NAMES = listOf("Zkumavka", "Modrá kapka", "Růžová baňka", "Oranžový var", "Rtuťová lahvička", "Fialová pečeť", "Mrazivý slzák",
        "Medové srdce", "Bylinná esence", "Rubínová klec", "Vílí slza", "Královská modř", "Smaragdová hvězda", "Obsidiánové oko",
        "Sluneční relikvie", "Růžový krystal", "Kosmický prach", "Fénixův oheň", "Opálový trůn", "Elixír mudrců")

    fun name(tier: Int) = NAMES[(tier - 1).coerceIn(0, TIERS - 1)]

    enum class Up(val icon: Int, val label: String, val base: Double, val growth: Double, val max: Int = Int.MAX_VALUE) {
        SPEED(0, "Rychlý var", 20.0, 1.22, 40),
        SHELF(1, "Další police", 60.0, 1.7, MAX_SLOTS - BASE_SLOTS),
        CATALYST(2, "Katalyzátor", 250.0, 1.20),
        TIER(3, "Silnější var", 100_000.0, 30.0, 4),
        DOUBLE(4, "Dvojitá destilace", 5_000.0, 1.22),
        APPRENTICE(5, "Učeň", 20_000.0, 1.24),
        FLAME(6, "Věčný plamen", 50_000.0, 1.25),
        STEPS(7, "Bonus za kroky", 200_000.0, 1.27),
        SLEEP(8, "Bonus za spánek", 600_000.0, 1.29);
    }

    /** Esence vydělaná v kole, která odemkne další vylepšení (index 0 = Další police; Rychlý var je odemčený hned). */
    val UNLOCK = listOf(100.0, 1_000.0, 5_000.0, 25_000.0, 60_000.0, 150_000.0, 500_000.0, 2_000_000.0)

    data class State(
        val esence: Double = 0.0,
        val levels: List<Int> = List(Up.entries.size) { 0 },
        /** Police: tier lahvičky na každém místě (0 = prázdno), vždy [MAX_SLOTS] míst, použitelných je [slots]. */
        val shelf: List<Int> = List(MAX_SLOTS) { 0 },
        /** Var v kotli 0..1 (při 1 se lahvička postaví na polici; když je plno, kotel čeká). */
        val brew: Double = 0.0,
        /** Odpočet učně do dalšího slití (s). */
        val apprentice: Double = BASE_APPRENTICE_S,
        val reborns: Int = 0,
        val passives: Map<String, Int> = emptyMap(),
        val earned: Double = 0.0,
        /** Elixír života už vznikl (jednou za hru, trvalé). */
        val elixir: Boolean = false
    ) {
        fun lvl(u: Up) = levels[u.ordinal]
    }

    data class Life(val steps: Int = 0, val sleepHours: Double = 0.0)

    fun earn(st: State, v: Double) = if (v <= 0.0) st else st.copy(esence = st.esence + v, earned = st.earned + v)

    fun unlocked(st: State, u: Up) = u.ordinal == 0 || st.lvl(u) > 0 || st.earned >= UNLOCK[u.ordinal - 1]
    fun nextUnlock(st: State): Pair<Up, Double>? = Up.entries.firstOrNull { !unlocked(st, it) }?.let { it to UNLOCK[it.ordinal - 1] }

    // ── police a kotel ──
    fun slots(st: State) = (BASE_SLOTS + st.lvl(Up.SHELF)).coerceAtMost(MAX_SLOTS)
    fun freeSlot(st: State): Int? = (0 until slots(st)).firstOrNull { st.shelf[it] == 0 }

    /** Doba jednoho varu (s). */
    fun brewSeconds(st: State) = BASE_BREW_S / (1.0 + 0.10 * st.lvl(Up.SPEED))

    /** Tier, který kotel vaří: Silnější var +1 za úroveň, Ouroboros +2; vždy aspoň o jeden pod nejvyšším. */
    fun brewTier(st: State) = (1 + st.lvl(Up.TIER) + (if (st.reborns >= 3) 2 else 0)).coerceAtMost(TIERS - 1)

    /** Učeň slévá sám (od 1. úrovně): co 20 s, s každou další úrovní rychleji. null = učeň zatím není. */
    fun apprenticeSeconds(st: State): Double? = st.lvl(Up.APPRENTICE).takeIf { it > 0 }?.let { BASE_APPRENTICE_S / (1.0 + 0.15 * (it - 1)) }

    /** Šance, že slití přeskočí tier (Dvojitá destilace) – blíží se 15 %, nikdy víc. */
    fun doubleChance(level: Int) = 0.15 * (1.0 - 1.0 / (1.0 + 0.05 * level))

    // ── výdělek ──
    fun rate(tier: Int) = if (tier <= 0) 0.0 else RATE.pow(tier - 1)
    fun share(level: Int) = 1.0 - 1.0 / (1.0 + 0.1 * level)
    fun catalystMult(level: Int) = 1.0 + 0.10 * level
    fun stepsMult(level: Int, steps: Int) = 1.0 + min(steps, STEPS_CAP).coerceAtLeast(0) / 10_000.0 * share(level)
    fun sleepMult(level: Int, hours: Double) = 1.0 + hours.coerceIn(0.0, SLEEP_CAP_H) / 8.0 * share(level)

    fun multiplier(st: State, life: Life) = catalystMult(st.lvl(Up.CATALYST)) * stepsMult(st.lvl(Up.STEPS), life.steps) *
        sleepMult(st.lvl(Up.SLEEP), life.sleepHours) * (if (st.reborns >= 1) Relic.STONE.factor else 1.0)

    /** Esence za sekundu z jedné lahvičky daného tieru. */
    fun flaskRate(st: State, life: Life, tier: Int) = rate(tier) * multiplier(st, life)
    fun perSecond(st: State, life: Life) = (0 until slots(st)).sumOf { rate(st.shelf[it]) } * multiplier(st, life)

    fun offlineFraction(level: Int) = 0.1 + 0.9 * share(level)

    /** Postaví novou lahvičku z kotle na první volné místo; null, když je plno. */
    fun place(st: State): State? {
        val i = freeSlot(st) ?: return null
        return st.copy(shelf = st.shelf.toMutableList().also { it[i] = brewTier(st) })
    }

    /** Zamíchání (klepnutí na kotel). */
    fun stir(st: State) = st.copy(brew = min(1.0, st.brew + STIR))

    /**
     * Čas běží: esence z police, var v kotli (hotová lahvička jde na polici, při plné polici kotel čeká) a učeň.
     * Vrací nový stav a počet nových lahviček a slití učně (pro efekty).
     */
    data class Tick(val st: State, val brewed: Int, val merged: List<Int>)

    fun tick(st0: State, dt: Double, life: Life, rng: Random = Random.Default): Tick {
        var st = earn(st0, perSecond(st0, life) * dt)
        var brewed = 0
        var b = st.brew + dt / brewSeconds(st)
        while (b >= 1.0) {
            val p = place(st) ?: break
            st = p; brewed++; b -= 1.0
        }
        st = st.copy(brew = b.coerceAtMost(1.0))
        val merged = mutableListOf<Int>()
        apprenticeSeconds(st)?.let { every ->
            var a = st.apprentice - dt
            while (a <= 0) {
                val m = autoMerge(st, rng)
                if (m != null) { st = m.first; merged += m.second }
                a += every
                if (m == null) { a = maxOf(a, 0.5); break }
            }
            st = st.copy(apprentice = a)
        }
        return Tick(st, brewed, merged)
    }

    // ── slévání ──
    sealed interface Pour {
        /** Slito: na cílovém místě je teď [tier] (při Dvojité destilaci o dva výš). */
        data class Merged(val st: State, val tier: Int, val skipped: Boolean) : Pour
        data class Moved(val st: State) : Pour
        /** Dva Elixíry mudrců → Elixír života (jednou za hru); obě místa se uvolní. */
        data class Elixir(val st: State) : Pour
        data object Nothing : Pour
    }

    fun pour(st: State, from: Int, to: Int, rng: Random = Random.Default): Pour {
        val n = slots(st)
        if (from == to || from !in 0 until n || to !in 0 until n) return Pour.Nothing
        val a = st.shelf[from]; val b = st.shelf[to]
        if (a == 0) return Pour.Nothing
        val sh = st.shelf.toMutableList()
        if (b == 0) { sh[to] = a; sh[from] = 0; return Pour.Moved(st.copy(shelf = sh)) }
        if (a != b) {                                       // různé lahvičky: prohodí se
            sh[to] = a; sh[from] = b; return Pour.Moved(st.copy(shelf = sh))
        }
        if (a >= TIERS) {
            if (st.elixir) return Pour.Nothing
            sh[to] = 0; sh[from] = 0
            return Pour.Elixir(st.copy(shelf = sh, elixir = true))
        }
        val skip = rng.nextDouble() < doubleChance(st.lvl(Up.DOUBLE))
        val t = (a + if (skip) 2 else 1).coerceAtMost(TIERS)
        sh[to] = t; sh[from] = 0
        return Pour.Merged(st.copy(shelf = sh), t, skip && t == a + 2)
    }

    /** Učeň slije nejnižší dvojici (Elixíry mudrců nechá na hráči). Vrací stav a místo, kam slil. */
    fun autoMerge(st: State, rng: Random = Random.Default): Pair<State, Int>? {
        val n = slots(st)
        val byTier = (0 until n).filter { st.shelf[it] in 1 until TIERS }.groupBy { st.shelf[it] }
        val (_, pair) = byTier.entries.filter { it.value.size >= 2 }.minByOrNull { it.key } ?: return null
        val r = pour(st, pair[1], pair[0], rng) as? Pour.Merged ?: return null
        return r.st to pair[0]
    }

    /**
     * Když hra neběží: police dává esenci (Věčný plamen 10 % → skoro 100 %, nejvýš 24 h), kotel dál vaří do volných
     * míst a učeň slévá. Vrací nový stav a kolik esence přibylo.
     */
    fun offline(st0: State, life: Life, elapsedMs: Long, rng: Random = Random.Default): Pair<State, Double> {
        val sec = min(elapsedMs.coerceAtLeast(0), OFFLINE_CAP_H * 3_600_000L) / 1000.0
        if (sec <= 0) return st0 to 0.0
        val gain = perSecond(st0, life) * sec * offlineFraction(st0.lvl(Up.FLAME))
        var st = earn(st0, gain)
        var brews = floor(sec / brewSeconds(st) + st.brew).toInt()
        var merges = apprenticeSeconds(st)?.let { floor(sec / it).toInt() } ?: 0
        var guard = 0
        while ((brews > 0 || merges > 0) && guard++ < 5_000) {
            val p = if (brews > 0) place(st) else null
            if (p != null) { st = p; brews--; continue }
            val m = if (merges > 0) autoMerge(st, rng) else null
            if (m != null) { st = m.first; merges--; continue }
            break
        }
        return st.copy(brew = if (freeSlot(st) == null) 1.0 else st.brew) to gain
    }

    // ── ceny ──
    fun cost(st: State, u: Up): Double = u.base * u.growth.pow(st.lvl(u))
    fun maxed(st: State, u: Up) = st.lvl(u) >= u.max

    fun buy(st: State, u: Up): State? {
        if (!unlocked(st, u) || maxed(st, u)) return null
        val c = cost(st, u)
        if (st.esence < c) return null
        return st.copy(esence = st.esence - c, levels = st.levels.toMutableList().also { it[u.ordinal]++ })
    }

    fun buyMax(st: State, u: Up, limit: Int = 10_000): Pair<State, Int> {
        var s = st; var n = 0
        while (n < limit) { s = buy(s, u) ?: break; n++ }
        return s to n
    }

    // ── transmutace a relikvie ──
    enum class Relic(val label: String, val text: String, val factor: Double) {
        STONE("Kámen mudrců", "Lahvičky dávají 10× víc esence.", 10.0),
        ALEMBIC("Věčný alembik", "Všechny pasivní bonusy z Alchymie jsou dvojnásobné.", 2.0),
        OUROBOROS("Ouroboros", "Kotel vaří lahvičky o dva tiery výš.", 2.0)
    }

    /** Hrubá simulace (~10 min hraní denně, 3 zamíchání/s, slévání hned): ~10 dní, ~20 dní, ~45 dní. */
    val REBORN_COSTS = listOf(1e10, 1e12, 1e14)

    fun rebornCost(st: State): Double? = REBORN_COSTS.getOrNull(st.reborns)
    fun canReborn(st: State) = rebornCost(st)?.let { st.esence >= it } == true
    fun reborn(st: State): State? =
        if (!canReborn(st)) null else State(reborns = st.reborns + 1, passives = st.passives, elixir = st.elixir)

    fun relics(st: State) = Relic.entries.take(st.reborns.coerceAtMost(Relic.entries.size))

    // ── pasivní bonusy ──
    sealed interface Effect {
        data class Xp(val add: Double) : Effect
        data class Attack(val add: Double) : Effect
        /** Šance odrazit jakýkoli stav. */
        data class Ward(val add: Double) : Effect
        data class Drop(val add: Double) : Effect
        data class Resist(val type: MakromonType, val add: Double) : Effect
        data class Hp(val add: Double) : Effect
        data class Speed(val add: Double) : Effect
        data class Escape(val add: Double) : Effect
        data class Coins(val add: Double) : Effect
        /** Šance odrazit jen stav [kind]. */
        data class WardOf(val kind: EffectKind, val add: Double) : Effect
        /** Šance, že zásah týmu způsobí soupeři stav [kind]. */
        data class OnHit(val kind: EffectKind, val add: Double) : Effect
        data class Lifesteal(val add: Double) : Effect
        /** První útok týmu v souboji × (1 + add). */
        data class FirstStrike(val add: Double) : Effect
        /** Šance na kritický zásah (×1,5). */
        data class Crit(val add: Double) : Effect
        data class Thorns(val add: Double) : Effect
        data class SuperEff(val add: Double) : Effect
        /** Na konci kola doplní podíl max. HP. */
        data class Regen(val add: Double) : Effect
        /** Jednou za souboj vstane s podílem HP. */
        data class Revive(val hp: Double) : Effect
        data class ResistBoost(val add: Double, val cap: Double) : Effect
    }

    enum class Passive(
        val id: String, val icon: Int, val label: String, val text: String, val maxLevel: Int,
        val cost: Double, val growth: Double, val materials: Map<Resource, Int>, val effect: Effect,
        /** Kruh: odemkne se N-tou transmutací (0 = hned). */
        val ring: Int = 0
    ) {
        BREW("odvar", 12, "Bylinkový odvar", "+5 % XP Makromonů za souboj", 1, 1e5, 1.0,
            mapOf(Resource.FRUIT_APPLE to 30, Resource.FRUIT_PEAR to 20, Resource.HERB_PEATMOSS to 20), Effect.Xp(0.05)),
        SCALE_OIL("olej", 13, "Šupinový olej", "−10 % poškození od vody", 1, 3e5, 1.0,
            mapOf(Resource.FISH_PERCH to 30), Effect.Resist(MakromonType.WATER, 0.10)),
        ANTIDOTE("protijed", 14, "Protijed", "−10 % poškození od jedu", 1, 1e6, 1.0,
            mapOf(Resource.FRUIT_PEAR to 30, Resource.DIG_BONE to 20, Resource.HERB_MARIGOLD to 20), Effect.Resist(MakromonType.POISON, 0.10)),
        STRENGTH("sila", 15, "Elixír síly", "+5 % útok týmu", 1, 5e6, 1.0,
            mapOf(Resource.FRUIT_ORANGE to 30, Resource.FISH_TROUT to 20), Effect.Attack(0.05)),
        WARD("ochrana", 16, "Ochranný lektvar", "5 % šance odrazit stav (spánek, jed…) za stupeň", 5, 2e7, 4.0,
            emptyMap(), Effect.Ward(0.05)),
        TALISMAN("talisman", 17, "Kostěný talisman", "−10 % poškození od duchů", 1, 1e8, 1.0,
            mapOf(Resource.DIG_VERTEBRA to 15, Resource.DIG_BONE to 40), Effect.Resist(MakromonType.GHOST, 0.10)),
        AMBER("jantar", 18, "Jantarová mysl", "−10 % poškození od psychiky", 1, 5e8, 1.0,
            mapOf(Resource.DIG_AMBER to 20, Resource.FISH_GRAYLING to 15, Resource.HERB_WISPBLOOM to 10), Effect.Resist(MakromonType.PSYCHIC, 0.10)),
        LUCK("stesti", 19, "Lektvar štěstí", "+10 % kořisti ze soubojů", 1, 1e9, 1.0,
            mapOf(Resource.FRUIT_BANANA to 30, Resource.DIG_COIN to 20), Effect.Drop(0.10)),
        MASTER("velmistr", 20, "Velmistrovská destilace", "+3 % XP Makromonů za stupeň", 5, 3e9, 3.0,
            emptyMap(), Effect.Xp(0.03)),

        // ── kruh I: po 1. transmutaci ──
        FURY("zurivost", 21, "Elixír zuřivosti", "+6 % útok týmu za stupeň", 5, 2e9, 3.0,
            mapOf(Resource.FRUIT_ORANGE to 80, Resource.FISH_TROUT to 60), Effect.Attack(0.06), 1),
        WISDOM("moudrost", 22, "Elixír moudrosti", "+6 % XP Makromonů za stupeň", 5, 2e9, 3.0,
            mapOf(Resource.HERB_PEATMOSS to 80, Resource.DIG_SHARD to 60), Effect.Xp(0.06), 1),
        VITAL("vitalita", 23, "Životabudič", "+6 % HP týmu za stupeň", 5, 3e9, 3.0,
            mapOf(Resource.FRUIT_APPLE to 100, Resource.HERB_MARIGOLD to 60), Effect.Hp(0.06), 1),
        STICKY("sliz", 24, "Lepkavý sliz", "−6 % šance na únik z ballu za stupeň", 5, 2e9, 3.0,
            mapOf(Resource.FISH_GRAYLING to 60), Effect.Escape(0.06), 1),
        MERCURY("rtut", 25, "Rtuťový lektvar", "+20 % rychlost týmu", 1, 5e9, 1.0,
            mapOf(Resource.FISH_GRAYLING to 80, Resource.DIG_COIN to 40), Effect.Speed(0.20), 1),
        VIGIL("bdelost", 26, "Lektvar bdělosti", "50 % šance odrazit uspání", 1, 8e9, 1.0,
            mapOf(Resource.HERB_GLOWCAP to 60, Resource.FRUIT_PEAR to 80), Effect.WardOf(EffectKind.SLEEP, 0.50), 1),
        SNAKE_OIL("hadi", 27, "Hadí olej", "50 % šance odrazit paralýzu", 1, 1e10, 1.0,
            mapOf(Resource.FISH_PERCH to 120, Resource.HERB_MARIGOLD to 60), Effect.WardOf(EffectKind.PARALYZE, 0.50), 1),
        CLARITY("jasnost", 28, "Lektvar jasnosti", "50 % šance odrazit zmatení", 1, 1.5e10, 1.0,
            mapOf(Resource.HERB_WISPBLOOM to 40, Resource.DIG_AMBER to 30), Effect.WardOf(EffectKind.CONFUSE, 0.50), 1),
        VENOM("cepel", 29, "Jedová čepel", "20 % šance otrávit soupeře při zásahu", 1, 2e10, 1.0,
            mapOf(Resource.HERB_GLOWCAP to 80, Resource.DIG_BONE to 80), Effect.OnHit(EffectKind.POISON, 0.20), 1),
        MIST("mlha", 30, "Mlžný lektvar", "−20 % poškození od vody", 1, 2e10, 1.0,
            mapOf(Resource.FISH_PERCH to 150, Resource.FISH_TROUT to 80), Effect.Resist(MakromonType.WATER, 0.20), 1),
        BARK("kura", 31, "Korový lektvar", "−20 % poškození od trávy", 1, 3e10, 1.0,
            mapOf(Resource.HERB_PEATMOSS to 120, Resource.FRUIT_APPLE to 80), Effect.Resist(MakromonType.GRASS, 0.20), 1),
        ABUNDANCE("hojnost", 32, "Lektvar hojnosti", "+20 % kořisti ze soubojů", 1, 5e10, 1.0,
            mapOf(Resource.FRUIT_BANANA to 100, Resource.DIG_COIN to 60), Effect.Drop(0.20), 1),

        // ── kruh II: po 2. transmutaci ──
        BLOOD("krev", 33, "Krvavý lektvar", "20 % způsobeného poškození se vrátí jako HP", 1, 1e11, 1.0,
            mapOf(Resource.FRUIT_PEAR to 200, Resource.DIG_VERTEBRA to 60), Effect.Lifesteal(0.20), 2),
        FIRST_SIP("dousek", 34, "První doušek", "První útok týmu v souboji +100 %", 1, 2e11, 1.0,
            mapOf(Resource.FRUIT_ORANGE to 200, Resource.HERB_GLOWCAP to 100, Resource.ROOT_GLOWTUBER to 60), Effect.FirstStrike(1.0), 2),
        PRECISION("presnost", 35, "Lektvar přesnosti", "10 % šance na kritický zásah (×1,5)", 1, 3e11, 1.0,
            mapOf(Resource.FISH_TROUT to 200, Resource.DIG_SHARD to 150), Effect.Crit(0.10), 2),
        ETHER("eter", 36, "Éterický plášť", "−20 % poškození od duchů", 1, 4e11, 1.0,
            mapOf(Resource.HERB_WISPBLOOM to 100, Resource.DIG_BONE to 150), Effect.Resist(MakromonType.GHOST, 0.20), 2),
        MIND("mysl", 37, "Jasná mysl", "−20 % poškození od psychiky", 1, 5e11, 1.0,
            mapOf(Resource.DIG_AMBER to 80, Resource.FISH_GRAYLING to 150), Effect.Resist(MakromonType.PSYCHIC, 0.20), 2),
        DRAGON_BLOOD("dracikrev", 38, "Dračí krev", "−20 % poškození od draků", 1, 7e11, 1.0,
            mapOf(Resource.DIG_VERTEBRA to 100, Resource.FRUIT_ORANGE to 200), Effect.Resist(MakromonType.DRAGON, 0.20), 2),
        FAIRY_DUST("vilprach", 39, "Vílí prach", "−20 % poškození od víl", 1, 8e11, 1.0,
            mapOf(Resource.HERB_WISPBLOOM to 120, Resource.FRUIT_BANANA to 150), Effect.Resist(MakromonType.FAIRY, 0.20), 2),
        EMBER("zhava", 40, "Žhavá krev", "20 % šance popálit soupeře při zásahu", 1, 1e12, 1.0,
            mapOf(Resource.FRUIT_ORANGE to 250, Resource.DIG_SHARD to 150), Effect.OnHit(EffectKind.BURN, 0.20), 2),
        MIRROR("zrcadlo", 41, "Zrcadlový lektvar", "20 % poškození se vrátí útočníkovi", 1, 1.5e12, 1.0,
            mapOf(Resource.FISH_PERCH to 250, Resource.DIG_AMBER to 100), Effect.Thorns(0.20), 2),
        RESILIENCE("odolnost", 42, "Lektvar odolnosti", "Super účinné zásahy na tvůj tým −30 %", 1, 2e12, 1.0,
            mapOf(Resource.HERB_MARIGOLD to 200, Resource.DIG_VERTEBRA to 100), Effect.SuperEff(0.30), 2),
        REGEN("regen", 43, "Lektvar regenerace", "Na konci kola +4 % HP", 1, 3e12, 1.0,
            mapOf(Resource.HERB_PEATMOSS to 250, Resource.FRUIT_APPLE to 250, Resource.ROOT_HAIR to 150), Effect.Regen(0.04), 2),
        MIDAS("midas", 44, "Midasův dotek", "+20 % mincí ze soubojů", 1, 1e12, 1.0,
            mapOf(Resource.DIG_COIN to 200), Effect.Coins(0.20), 2),

        // ── kruh III: po 3. transmutaci ──
        PHOENIX("fenix", 45, "Fénixův elixír", "Jednou za souboj vstane z mdlob s 50 % HP", 1, 5e13, 1.0,
            mapOf(Resource.FRUIT_ORANGE to 400, Resource.HERB_GLOWCAP to 300, Resource.DIG_AMBER to 200, Resource.ROOT_HEARTSHOOT to 40), Effect.Revive(0.50), 3),
        TITANS("titani", 46, "Esence titánů", "+20 % útok týmu", 1, 1e14, 1.0,
            mapOf(Resource.FISH_TROUT to 400, Resource.DIG_VERTEBRA to 200), Effect.Attack(0.20), 3),
        GOLD_DROP("kapka", 47, "Zlatá kapka", "+20 % XP Makromonů", 1, 1e14, 1.0,
            mapOf(Resource.FRUIT_BANANA to 400, Resource.DIG_COIN to 300), Effect.Xp(0.20), 3),
        PANACEA("vselek", 48, "Všelék", "+20 % šance odrazit jakýkoli stav", 1, 2e14, 1.0,
            mapOf(Resource.HERB_MARIGOLD to 400, Resource.HERB_WISPBLOOM to 200), Effect.Ward(0.20), 3),
        IMMORTAL("nesmrtelnost", 49, "Elixír nesmrtelnosti", "+20 % HP týmu", 1, 3e14, 1.0,
            mapOf(Resource.FRUIT_APPLE to 500, Resource.FISH_GRAYLING to 300, Resource.ROOT_SLEEPER to 120), Effect.Hp(0.20), 3),
        GRANDMASTER("dilo", 50, "Velmistrovské dílo", "Odolnosti z alchymie +100 %, strop 40 → 60 %", 1, 5e14, 1.0,
            mapOf(Resource.DIG_AMBER to 400, Resource.FISH_PERCH to 400, Resource.HERB_PEATMOSS to 400), Effect.ResistBoost(1.0, 0.60), 3);

        val itemId: String get() = "alch_p_$id"
    }

    fun ringOpen(st: State, p: Passive) = st.reborns >= p.ring

    fun passiveLevel(st: State, p: Passive) = st.passives[p.id] ?: 0
    fun passiveCost(st: State, p: Passive) = p.cost * p.growth.pow(passiveLevel(st, p))

    const val RESIST_CAP = 0.40
    const val XP_CAP = 1.00
    const val ATTACK_CAP = 0.60
    const val WARD_CAP = 0.70
    const val DROP_CAP = 0.60
    const val HP_CAP = 0.60
    const val SPEED_CAP = 0.40
    const val COINS_CAP = 0.40
    const val ON_HIT_CAP = 0.40
    const val LIFESTEAL_CAP = 0.40
    const val FIRST_STRIKE_CAP = 2.0
    const val CRIT_CAP = 0.20
    const val THORNS_CAP = 0.40
    const val SUPER_CAP = 0.50
    const val REGEN_CAP = 0.08

    data class Bonuses(
        val xp: Double, val attack: Double, val ward: Double, val drop: Double, val resist: Map<MakromonType, Double>,
        val hp: Double = 0.0, val speed: Double = 0.0, val escape: Double = 0.0, val coins: Double = 0.0,
        val wards: Map<EffectKind, Double> = emptyMap(), val onHit: Map<EffectKind, Double> = emptyMap(),
        val lifesteal: Double = 0.0, val firstStrike: Double = 0.0, val crit: Double = 0.0, val thorns: Double = 0.0,
        val superEff: Double = 0.0, val regen: Double = 0.0, val revive: Double = 0.0
    ) {
        fun damageMult(type: MakromonType) = 1.0 - (resist[type] ?: 0.0)
        val xpMult get() = 1.0 + xp
        val attackMult get() = 1.0 + attack
        val hpMult get() = 1.0 + hp
        /** Šance odrazit stav [kind]: obecná + jen pro tento stav. */
        fun wardFor(kind: EffectKind) = ward + (wards[kind] ?: 0.0)
        companion object { val NONE = Bonuses(0.0, 0.0, 0.0, 0.0, emptyMap()) }
    }

    fun bonuses(st: State): Bonuses {
        val k = if (st.reborns >= 2) Relic.ALEMBIC.factor else 1.0
        val sum = mutableMapOf<String, Double>()
        fun add(key: String, v: Double) { sum[key] = (sum[key] ?: 0.0) + v }
        val res = mutableMapOf<MakromonType, Double>()
        val wards = mutableMapOf<EffectKind, Double>()
        val onHit = mutableMapOf<EffectKind, Double>()
        var revive = 0.0; var boost = 0.0; var cap = RESIST_CAP
        for (p in Passive.entries) {
            val l = passiveLevel(st, p).takeIf { it > 0 } ?: continue
            when (val e = p.effect) {
                is Effect.Xp -> add("xp", e.add * l)
                is Effect.Attack -> add("atk", e.add * l)
                is Effect.Ward -> add("ward", e.add * l)
                is Effect.Drop -> add("drop", e.add * l)
                is Effect.Resist -> res[e.type] = (res[e.type] ?: 0.0) + e.add * l
                is Effect.Hp -> add("hp", e.add * l)
                is Effect.Speed -> add("speed", e.add * l)
                is Effect.Escape -> add("esc", e.add * l)
                is Effect.Coins -> add("coins", e.add * l)
                is Effect.WardOf -> wards[e.kind] = (wards[e.kind] ?: 0.0) + e.add * l
                is Effect.OnHit -> onHit[e.kind] = (onHit[e.kind] ?: 0.0) + e.add * l
                is Effect.Lifesteal -> add("ls", e.add * l)
                is Effect.FirstStrike -> add("first", e.add * l)
                is Effect.Crit -> add("crit", e.add * l)
                is Effect.Thorns -> add("thorns", e.add * l)
                is Effect.SuperEff -> add("super", e.add * l)
                is Effect.Regen -> add("regen", e.add * l)
                is Effect.Revive -> revive = maxOf(revive, e.hp)
                is Effect.ResistBoost -> { boost += e.add; cap = maxOf(cap, e.cap) }
            }
        }
        fun v(key: String, c: Double) = ((sum[key] ?: 0.0) * k).coerceAtMost(c)
        return Bonuses(v("xp", XP_CAP), v("atk", ATTACK_CAP), v("ward", WARD_CAP), v("drop", DROP_CAP),
            res.mapValues { (it.value * k * (1 + boost)).coerceAtMost(cap) },
            hp = v("hp", HP_CAP), speed = v("speed", SPEED_CAP), escape = v("esc", 1.0), coins = v("coins", COINS_CAP),
            wards = wards.mapValues { (it.value * k).coerceAtMost(0.9) }, onHit = onHit.mapValues { (it.value * k).coerceAtMost(ON_HIT_CAP) },
            lifesteal = v("ls", LIFESTEAL_CAP), firstStrike = v("first", FIRST_STRIKE_CAP), crit = v("crit", CRIT_CAP),
            thorns = v("thorns", THORNS_CAP), superEff = v("super", SUPER_CAP), regen = v("regen", REGEN_CAP), revive = revive)
    }

    // ── měny: od 100 mil. stříbrná esence (1 = 1 000 000), od 100 mil. stříbrných zlatá ──
    enum class Coin(val icon: Int, val unit: Double, val label: String) {
        ESENCE(9, 1.0, "esence"), SILVER(10, 1e6, "stříbrné esence"), GOLD(11, 1e12, "zlaté esence")
    }

    const val SWITCH = 1e8

    fun coinFor(v: Double): Coin = when {
        v >= SWITCH * Coin.SILVER.unit -> Coin.GOLD
        v >= SWITCH -> Coin.SILVER
        else -> Coin.ESENCE
    }

    fun amount(v: Double): Pair<Coin, String> {
        val c = coinFor(v)
        val x = v / c.unit
        val s = when {
            c == Coin.ESENCE -> if (x < 10 && x != floor(x)) trim1(x) else group(floor(x).toLong())
            x < 1000 -> trim1(x)
            x < 1e15 -> group(floor(x).toLong())
            else -> String.format(java.util.Locale.US, "%.2e", x)
        }
        return c to s
    }

    fun format(v: Double): String = amount(v).let { (c, s) -> "$s ${c.label}" }

    private fun trim1(x: Double): String {
        val t = floor(x * 10) / 10
        return if (t == floor(t)) group(t.toLong()) else group(floor(t).toLong()) + "," + ((t * 10).toLong() % 10)
    }

    private fun group(n: Long): String = n.toString().reversed().chunked(3).joinToString(" ").reversed()

    // ── uložení police ──
    fun encodeShelf(shelf: List<Int>) = shelf.joinToString(",")
    fun decodeShelf(s: String?): List<Int> {
        val v = s?.split(",")?.mapNotNull { it.trim().toIntOrNull()?.coerceIn(0, TIERS) }.orEmpty()
        return List(MAX_SLOTS) { v.getOrElse(it) { 0 } }
    }
}
