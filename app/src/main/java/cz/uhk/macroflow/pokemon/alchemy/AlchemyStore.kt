package cz.uhk.macroflow.pokemon.alchemy

import android.content.Context
import cz.uhk.macroflow.pokemon.forge.ForgeStore
import cz.uhk.macroflow.pokemon.skills.SkillStore

/**
 * Uložení Alchymie (docs/adr/0125). Esence, vylepšení a police (mění se pořád, transmutace je stejně maže) leží
 * v SharedPreferences „Alchemy“; transmutace, pasivní bonusy a Elixír života jsou trvalé v user_items (záloha do Firebase):
 * `alch_reborn`, `alch_p_<id>`, `alch_elixir`. Volat mimo hlavní vlákno.
 */
object AlchemyStore {
    private const val REBORN_ITEM = "alch_reborn"
    /** Elixír života – vznikne slitím dvou Elixírů mudrců; spotřebuje se při vzkříšení Prastarého. */
    const val ELIXIR_ITEM = "alch_elixir"
    /** Elixír už jednou vznikl (i když se pak spotřeboval) – druhý se uvařit nedá. */
    const val ELIXIR_MADE_ITEM = "alch_elixir_made"
    /** Debug „Přeskočit 24 h“: poslední uložení o [sec] dřív – při dalším otevření se připíše výdělek offline. */
    fun debugSkip(ctx: Context, sec: Long) {
        val seen = prefs(ctx).getLong("seen", 0L)
        if (seen > 0) prefs(ctx).edit().putLong("seen", seen - sec * 1000).apply()
    }

    private fun prefs(ctx: Context) = ctx.applicationContext.getSharedPreferences("Alchemy", Context.MODE_PRIVATE)

    fun load(ctx: Context): Alchemy.State {
        val p = prefs(ctx)
        fun d(k: String, def: Double = 0.0) = Double.fromBits(p.getLong(k, def.toRawBits()))
        return Alchemy.State(
            esence = d("esence"),
            earned = d("earned"),
            levels = Alchemy.Up.entries.map { p.getInt("l${it.ordinal}", 0) },
            shelf = Alchemy.decodeShelf(p.getString("shelf", null)),
            brew = d("brew"),
            apprentice = d("apprentice", Alchemy.BASE_APPRENTICE_S),
            reborns = SkillStore.count(ctx, REBORN_ITEM),
            passives = Alchemy.Passive.entries.mapNotNull { pa -> SkillStore.count(ctx, pa.itemId).takeIf { it > 0 }?.let { pa.id to it } }.toMap(),
            elixir = SkillStore.count(ctx, ELIXIR_MADE_ITEM) > 0
        )
    }

    fun save(ctx: Context, st: Alchemy.State, before: Alchemy.State? = null) {
        prefs(ctx).edit().apply {
            putLong("esence", st.esence.toRawBits())
            putLong("earned", st.earned.toRawBits())
            putLong("brew", st.brew.toRawBits())
            putLong("apprentice", st.apprentice.toRawBits())
            putString("shelf", Alchemy.encodeShelf(st.shelf))
            st.levels.forEachIndexed { i, l -> putInt("l$i", l) }
            putLong("seen", System.currentTimeMillis())
        }.apply()
        if (before == null || before.reborns != st.reborns) SkillStore.set(ctx, REBORN_ITEM, st.reborns)
        if (st.elixir && (before == null || !before.elixir) && SkillStore.count(ctx, ELIXIR_MADE_ITEM) == 0) {
            SkillStore.set(ctx, ELIXIR_MADE_ITEM, 1)
            SkillStore.add(ctx, ELIXIR_ITEM, 1)
        }
        Alchemy.Passive.entries.forEach { pa ->
            val l = st.passives[pa.id] ?: 0
            if (before == null && l > 0 || before != null && (before.passives[pa.id] ?: 0) != l) SkillStore.set(ctx, pa.itemId, l)
        }
    }

    /** Kroky a spánek – stejné jako u Výhně. */
    fun life(ctx: Context): Alchemy.Life = ForgeStore.life(ctx).let { Alchemy.Life(it.steps, it.sleepHours) }

    /** Co se dělo, když hra neběžela (od posledního uložení): esence, kotel a učeň. */
    fun offline(ctx: Context, st: Alchemy.State, life: Alchemy.Life, now: Long = System.currentTimeMillis()): Pair<Alchemy.State, Double> {
        val seen = prefs(ctx).getLong("seen", 0L)
        return if (seen <= 0) st to 0.0 else Alchemy.offline(st, life, now - seen)
    }

    fun bonuses(ctx: Context): Alchemy.Bonuses = runCatching { Alchemy.bonuses(load(ctx)) }.getOrDefault(Alchemy.Bonuses.NONE)

    fun hasElixir(ctx: Context) = SkillStore.count(ctx, ELIXIR_ITEM) > 0
    fun reborns(ctx: Context) = SkillStore.count(ctx, REBORN_ITEM)

    fun hasMaterials(ctx: Context, p: Alchemy.Passive): Boolean = p.materials.all { (r, n) -> SkillStore.count(ctx, r.itemId) >= n }

    fun buyPassive(ctx: Context, st: Alchemy.State, p: Alchemy.Passive): Alchemy.State? {
        val lvl = Alchemy.passiveLevel(st, p)
        val cost = Alchemy.passiveCost(st, p)
        if (!Alchemy.ringOpen(st, p) || lvl >= p.maxLevel || st.esence < cost || !hasMaterials(ctx, p)) return null
        p.materials.forEach { (r, n) -> if (!SkillStore.consume(ctx, r.itemId, n)) return null }
        val next = st.copy(esence = st.esence - cost, passives = st.passives + (p.id to lvl + 1))
        save(ctx, next, st)
        return next
    }
}
