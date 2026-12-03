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
        data class Missing(val spice: Spice, val need: Int, val have: Int) : Start()
    }

    /** Vloží koření do stanice a spustí objevování (jídlo se vylosuje hned, ukáže se po dokončení). */
    fun startDiscovery(ctx: Context, i: Int, chosen: Set<Spice>, nowSec: Long, rng: Random = Random.Default): Start {
        if (chosen.isEmpty()) return Start.NoSpices
        if (station(ctx, i).mode != Cooking.Mode.IDLE) return Start.Busy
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

    /** Debug: hotové objevování hned (posune začátek). */
    fun debugFinish(ctx: Context, i: Int) {
        val s = station(ctx, i)
        if (s.mode == Cooking.Mode.DISCOVER) SkillStore.set(ctx, key(i, "since"), Gathering.encodeSince(s.since - s.seconds))
    }
}
