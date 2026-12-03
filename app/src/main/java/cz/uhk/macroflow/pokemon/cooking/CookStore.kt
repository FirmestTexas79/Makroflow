package cz.uhk.macroflow.pokemon.cooking

import android.content.Context
import cz.uhk.macroflow.pokemon.skills.Gathering
import cz.uhk.macroflow.pokemon.skills.Skill
import cz.uhk.macroflow.pokemon.skills.SkillStore
import cz.uhk.macroflow.pokemon.skills.SkillStore.XpResult
import kotlin.random.Random

/**
 * Stav hostince (docs/adr/0145) v user_items – všechno s předponou „cook_“ (interní, synchronizuje se s Firebase
 * stejně jako ostatní předměty): počet stanic, stav každé stanice a rank každého jídla (0 = ještě neobjevené).
 * Volat mimo hlavní vlákno.
 */
object CookStore {
    const val STATIONS = "cook_stations"

    private fun key(i: Int, f: String) = "cook_st${i}_$f"
    fun rankId(d: Dish) = "cook_rank_${d.code}"

    /** Kolik stanic hráč má (první je zdarma). */
    fun stations(ctx: Context): Int = SkillStore.count(ctx, STATIONS).coerceIn(1, Cooking.MAX_STATIONS)

    fun station(ctx: Context, i: Int): Cooking.Station {
        val mode = Cooking.Mode.entries.getOrElse(SkillStore.count(ctx, key(i, "mode"))) { Cooking.Mode.IDLE }
        if (mode == Cooking.Mode.IDLE) return Cooking.Station(i, mode)
        return Cooking.Station(i, mode,
            spices = SkillStore.count(ctx, key(i, "mask")),
            dish = SkillStore.count(ctx, key(i, "dish")),
            since = Gathering.EPOCH + SkillStore.count(ctx, key(i, "since")),
            seconds = SkillStore.count(ctx, key(i, "sec")).toLong())
    }

    fun allStations(ctx: Context): List<Cooking.Station> = (0 until stations(ctx)).map { station(ctx, it) }

    fun rank(ctx: Context, d: Dish): Int = SkillStore.count(ctx, rankId(d))
    fun ranks(ctx: Context): Map<Dish, Int> = Dish.entries.associateWith { rank(ctx, it) }
    fun known(ctx: Context): Set<Dish> = ranks(ctx).filterValues { it > 0 }.keys

    fun spiceCounts(ctx: Context): Map<Spice, Int> = Spice.entries.associateWith { SkillStore.count(ctx, it.itemId) }

    // ── Vylepšení stanic (za koření) ──

    fun upgradeId(i: Int, u: Cooking.Upgrade) = key(i, u.name.lowercase())
    fun upgrade(ctx: Context, i: Int, u: Cooking.Upgrade): Int = SkillStore.count(ctx, upgradeId(i, u)).coerceIn(0, Cooking.MAX_UPGRADE)
    fun upgrades(ctx: Context, i: Int): Map<Cooking.Upgrade, Int> = Cooking.Upgrade.entries.associateWith { upgrade(ctx, i, it) }

    /** Štěstí a rychlost objevování na stanici [i] = strom + vylepšení stanice. */
    fun luck(ctx: Context, i: Int, st: cz.uhk.macroflow.pokemon.skills.SkillState = SkillStore.state(ctx)) =
        st.recipeLuck + Cooking.Upgrade.LUCK.bonus(upgrade(ctx, i, Cooking.Upgrade.LUCK))
    fun speed(ctx: Context, i: Int, st: cz.uhk.macroflow.pokemon.skills.SkillState = SkillStore.state(ctx)) =
        st.discoverSpeed + Cooking.Upgrade.FIRE.bonus(upgrade(ctx, i, Cooking.Upgrade.FIRE))

    /** Koupí další level vylepšení; vrací nový level, nebo null (strop / chybí koření). */
    fun buyUpgrade(ctx: Context, i: Int, u: Cooking.Upgrade): Int? {
        val lv = upgrade(ctx, i, u)
        val cost = u.cost(lv)
        if (cost.isEmpty() || cost.any { (s, n) -> SkillStore.count(ctx, s.itemId) < n }) return null
        cost.forEach { (s, n) -> SkillStore.consume(ctx, s.itemId, n) }
        SkillStore.set(ctx, upgradeId(i, u), lv + 1)
        return lv + 1
    }

    sealed class Start {
        data class Ok(val station: Cooking.Station) : Start()
        object Busy : Start()
        object NoSpices : Start()
        /** Z téhle kombinace nejde nic uvařit – koření zůstává. */
        object Nothing : Start()
        /** Všechno, co z téhle kombinace jde, už je objevené – koření zůstává. */
        object AllKnown : Start()
        data class Missing(val spice: Spice, val need: Int, val have: Int) : Start()
    }

    /** Vloží koření do stanice a spustí objevování (jídlo se vylosuje hned, ukáže se po dokončení). */
    fun startDiscovery(ctx: Context, i: Int, chosen: Set<Spice>, nowSec: Long, rng: Random = Random.Default): Start {
        if (chosen.isEmpty()) return Start.NoSpices
        if (station(ctx, i).mode != Cooking.Mode.IDLE) return Start.Busy
        if (Cooking.candidates(chosen).isEmpty()) return Start.Nothing
        if (Cooking.candidates(chosen).all { rank(ctx, it) > 0 }) return Start.AllKnown
        val st = SkillStore.state(ctx)
        val dish = Cooking.roll(chosen, luck(ctx, i, st), rng) ?: return Start.Nothing
        val each = Cooking.costEach(chosen.size)
        for (s in chosen) {
            val have = SkillStore.count(ctx, s.itemId)
            if (have < each) return Start.Missing(s, each, have)
        }
        chosen.forEach { SkillStore.consume(ctx, it.itemId, each) }
        val sec = Cooking.discoverSeconds(chosen.size, speed(ctx, i, st))
        SkillStore.set(ctx, key(i, "mask"), Spice.mask(chosen))
        SkillStore.set(ctx, key(i, "dish"), dish.code)
        SkillStore.set(ctx, key(i, "since"), Gathering.encodeSince(nowSec))
        SkillStore.set(ctx, key(i, "sec"), sec.toInt())
        SkillStore.set(ctx, key(i, "mode"), Cooking.Mode.DISCOVER.ordinal)
        return Start.Ok(station(ctx, i))
    }

    /** Zruší objevování a vrátí koření celé (jídlo se stejně ještě neukázalo). */
    fun cancel(ctx: Context, i: Int): Boolean {
        val s = station(ctx, i)
        if (s.mode != Cooking.Mode.DISCOVER) return false
        val each = Cooking.costEach(s.chosen.size)
        s.chosen.forEach { SkillStore.add(ctx, it.itemId, each) }
        SkillStore.set(ctx, key(i, "mode"), Cooking.Mode.IDLE.ordinal)
        return true
    }

    data class Found(val dish: Dish, val isNew: Boolean, val xp: XpResult)

    /** Hotové objevování: jídlo se zapíše (nové dostane rank 1), přičte se XP a stanice je zase volná. */
    fun claim(ctx: Context, i: Int, nowSec: Long): Found? {
        val s = station(ctx, i)
        if (!s.done(nowSec)) return null
        val dish = Dish.fromCode(s.dish) ?: return null
        SkillStore.set(ctx, key(i, "mode"), Cooking.Mode.IDLE.ordinal)
        val isNew = rank(ctx, dish) == 0
        if (isNew) SkillStore.set(ctx, rankId(dish), 1)
        val st = SkillStore.state(ctx)
        val xp = SkillStore.addXp(ctx, Skill.COOKING, st.gain(Skill.COOKING, Cooking.discoverXp(dish, isNew).toDouble()))
        return Found(dish, isNew, xp)
    }

    // ── Vaření porcí (fáze 2) ──

    val FLOUR: String = cz.uhk.macroflow.pokemon.skills.Resource.FLOUR.itemId
    fun progId(d: Dish) = "cook_prog_${d.code}"
    fun progress(ctx: Context, d: Dish): Int = SkillStore.count(ctx, progId(d))
    fun progresses(ctx: Context): Map<Dish, Int> = Dish.entries.associateWith { progress(ctx, it) }

    /** Rychlost vaření porcí na stanici [i] = strom + Rychlost stanice. */
    fun cookSpeed(ctx: Context, i: Int, st: cz.uhk.macroflow.pokemon.skills.SkillState = SkillStore.state(ctx)) =
        st.cookSpeed + Cooking.Upgrade.SPEED.bonus(upgrade(ctx, i, Cooking.Upgrade.SPEED))

    fun capHours(st: cz.uhk.macroflow.pokemon.skills.SkillState) = st.afkCapHours(Skill.COOKING)

    fun portionSeconds(ctx: Context, i: Int, d: Dish, st: cz.uhk.macroflow.pokemon.skills.SkillState = SkillStore.state(ctx)) =
        Cooking.portionSeconds(d, rank(ctx, d).coerceAtLeast(1), cookSpeed(ctx, i, st))

    /** Začne vařit [d] na stanici [i] (nejdřív vydá, co už se uvařilo). Objevování nepřeruší. */
    fun startCooking(ctx: Context, i: Int, d: Dish, nowSec: Long): Boolean {
        if (rank(ctx, d) <= 0) return false
        val s = station(ctx, i)
        if (s.mode == Cooking.Mode.DISCOVER) return false
        if (s.mode == Cooking.Mode.COOK) settle(ctx, i, nowSec)
        SkillStore.set(ctx, key(i, "dish"), d.code)
        SkillStore.set(ctx, key(i, "since"), Gathering.encodeSince(nowSec))
        SkillStore.set(ctx, key(i, "sec"), portionSeconds(ctx, i, d).toInt())
        SkillStore.set(ctx, key(i, "mode"), Cooking.Mode.COOK.ordinal)
        return true
    }

    /** „Vařit na všech“: všechny stanice, které zrovna neobjevují, vaří [d]. Vrací počet stanic. */
    fun startCookingAll(ctx: Context, d: Dish, nowSec: Long): Int =
        (0 until stations(ctx)).count { startCooking(ctx, it, d, nowSec) }

    data class Served(val dish: Dish, val portions: Int, val xp: XpResult?, val noFlour: Boolean)

    /**
     * Vydá hotové porce ze stanice: za každou 1 mouka, porce se přičtou k ranku jídla, XP Vaření. Čas se počítá
     * nejvýš do AFK stropu; když dojde mouka nebo se přešvihne strop, další porce se počítají až od teď.
     */
    fun settle(ctx: Context, i: Int, nowSec: Long): Served? {
        val s = station(ctx, i)
        if (s.mode != Cooking.Mode.COOK) return null
        val d = Dish.fromCode(s.dish) ?: return null
        val st = SkillStore.state(ctx)
        val sec = portionSeconds(ctx, i, d, st)
        val elapsed = nowSec - s.since
        val cap = capHours(st) * 3600L
        val done = Cooking.portionsDone(elapsed, sec, cap)
        val n = minOf(done, SkillStore.count(ctx, FLOUR))
        var xp: XpResult? = null
        if (n > 0) {
            SkillStore.consume(ctx, FLOUR, n)
            SkillStore.add(ctx, progId(d), n)
            xp = SkillStore.addXp(ctx, Skill.COOKING, st.gain(Skill.COOKING, (Cooking.portionXp(d) * n).toDouble()))
        }
        val since = if (n == done && elapsed <= cap) s.since + n * sec else nowSec
        SkillStore.set(ctx, key(i, "since"), Gathering.encodeSince(since))
        SkillStore.set(ctx, key(i, "sec"), sec.toInt())
        return Served(d, n, xp, n < done)
    }

    fun stopCooking(ctx: Context, i: Int, nowSec: Long): Served? {
        val r = settle(ctx, i, nowSec)
        if (station(ctx, i).mode == Cooking.Mode.COOK) SkillStore.set(ctx, key(i, "mode"), Cooking.Mode.IDLE.ordinal)
        return r
    }

    /** Zvýší rank jídla, když je uvařeno dost porcí a jsou suroviny. Vrací nový rank, nebo null. */
    fun rankUp(ctx: Context, d: Dish): Int? {
        val r = rank(ctx, d)
        if (r <= 0 || r >= Cooking.MAX_RANK) return null
        val need = Cooking.portionsToRank(r)
        if (progress(ctx, d) < need) return null
        val cost = Cooking.rankUpCost(d, r)
        if (cost.any { (res, n) -> SkillStore.count(ctx, res.itemId) < n }) return null
        cost.forEach { (res, n) -> SkillStore.consume(ctx, res.itemId, n) }
        SkillStore.consume(ctx, progId(d), need)
        SkillStore.set(ctx, rankId(d), r + 1)
        return r + 1
    }

    // ── Hostinský: mouka a stanice ──

    fun coins(ctx: Context): Int = cz.uhk.macroflow.data.AppDatabase.getDatabase(ctx).coinDao().getBalance()?.balance ?: 0

    private fun spend(ctx: Context, coins: Int): Boolean {
        if (coins <= 0) return true
        if (!cz.uhk.macroflow.data.AppDatabase.getDatabase(ctx).coinDao().spendCoins(coins)) return false
        cz.uhk.macroflow.pokemon.skills.ArchStore.syncCoins(ctx)
        return true
    }

    fun buyFlour(ctx: Context, n: Int): Boolean {
        if (n <= 0 || !spend(ctx, n * Cooking.FLOUR_PRICE)) return false
        SkillStore.add(ctx, FLOUR, n)
        return true
    }

    sealed class Buy {
        data class Ok(val stations: Int) : Buy()
        object Max : Buy()
        data class Level(val need: Int) : Buy()
        object Missing : Buy()
    }

    fun buyStation(ctx: Context): Buy {
        val k = stations(ctx)
        if (k >= Cooking.MAX_STATIONS) return Buy.Max
        if (SkillStore.state(ctx).level(Skill.COOKING) < Cooking.STATION_LEVEL[k]) return Buy.Level(Cooking.STATION_LEVEL[k])
        val cost = Cooking.stationCost(k)
        if (cost.any { (r, n) -> SkillStore.count(ctx, r.itemId) < n } || coins(ctx) < Cooking.STATION_COINS[k]) return Buy.Missing
        if (!spend(ctx, Cooking.STATION_COINS[k])) return Buy.Missing
        cost.forEach { (r, n) -> SkillStore.consume(ctx, r.itemId, n) }
        SkillStore.set(ctx, STATIONS, k + 1)
        return Buy.Ok(k + 1)
    }

    /** Debug „Přeskočit 24 h“: všem běžícím stanicím (objevování i vaření) posune začátek o [sec] zpátky. */
    fun debugSkip(ctx: Context, sec: Long) {
        for (i in 0 until stations(ctx)) {
            val s = station(ctx, i)
            if (s.mode != Cooking.Mode.IDLE) SkillStore.set(ctx, key(i, "since"), Gathering.encodeSince(s.since - sec))
        }
    }

    /** Debug: hotové objevování hned, u vaření o hodinu dřív (posune začátek). */
    fun debugFinish(ctx: Context, i: Int) {
        val s = station(ctx, i)
        if (s.mode == Cooking.Mode.DISCOVER) SkillStore.set(ctx, key(i, "since"), Gathering.encodeSince(s.since - s.seconds))
        if (s.mode == Cooking.Mode.COOK) SkillStore.set(ctx, key(i, "since"), Gathering.encodeSince(s.since - 3600))   // hodina vaření
    }
}
