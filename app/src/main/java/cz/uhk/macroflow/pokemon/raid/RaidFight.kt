package cz.uhk.macroflow.pokemon.raid

import cz.uhk.macroflow.pokemon.BattleEngine
import cz.uhk.macroflow.pokemon.BattleFactory
import cz.uhk.macroflow.pokemon.Makromon
import cz.uhk.macroflow.pokemon.Move
import cz.uhk.macroflow.pokemon.status.Condition
import cz.uhk.macroflow.pokemon.status.EffectKind
import cz.uhk.macroflow.pokemon.status.MedItem
import cz.uhk.macroflow.pokemon.status.StatStages
import cz.uhk.macroflow.pokemon.status.StatusKind
import kotlin.random.Random

/**
 * Jeden pokus raidu (docs/adr/0175) – čistá logika bez Androidu. Kolo: hráč (útok / lék / výměna), duchové party (AI),
 * boss. Každý krok vrací seznam událostí [Ev], které pohled postupně přehraje (animace, čísla, texty).
 *
 * Bojovníci: index 0 je hráčův aktivní Makromon, 1.. duchové. Boss má index [BOSS].
 */
class RaidFight(
    val boss: RaidBoss,
    /** Hráčův tým v pořadí (první je aktivní). */
    myTeam: List<Makromon>,
    myName: String,
    /** Duchové party: jméno hráče → jeho vedoucí Makromon. */
    ghosts: List<Pair<String, Makromon>>,
    /** Fáze podle HP party na začátku pokusu (0–3). */
    val phase: Int,
    private val rng: Random = Random.Default
) {
    companion object { const val BOSS = -1 }

    class Fighter(val owner: String, var mon: Makromon, val ghost: Boolean) {
        val cond = Condition()
        val alive get() = mon.currentHp > 0
    }

    sealed class Ev {
        data class Text(val line: String) : Ev()
        /** Útok jednoho na jednoho (útočník/cíl = index bojovníka nebo [BOSS]). dmg 0 + miss = minul. */
        data class Hit(val from: Int, val to: Int, val move: Move, val dmg: Int, val eff: Float, val crit: Boolean, val miss: Boolean, val hpAfter: Int) : Ev()
        /** Plošný útok bosse: cíl → (zranění, HP po). */
        data class Aoe(val move: Move, val hits: List<Triple<Int, Int, Int>>) : Ev()
        data class Charge(val line: String) : Ev()
        data class Status(val target: Int, val kind: EffectKind, val applied: Boolean) : Ev()
        data class Tick(val target: Int, val kind: StatusKind, val dmg: Int, val hpAfter: Int) : Ev()
        data class Stat(val target: Int, val kind: EffectKind, val change: Int) : Ev()
        data class Faint(val target: Int) : Ev()
        data class Switch(val name: String) : Ev()
        data class Healed(val item: MedItem) : Ev()
        /** Bojovník si doplnil HP útokem (HEAL) nebo vysátím (docs/adr/0176). */
        data class HealHp(val target: Int, val amount: Int, val hpAfter: Int) : Ev()
        data class End(val reason: EndReason) : Ev()
    }

    enum class EndReason { BODY_DOWN, TEAM_DOWN, ROUNDS, LEFT }

    val team: MutableList<Makromon> = myTeam.toMutableList()
    var activeIdx = 0; private set
    val fighters: MutableList<Fighter> = (listOf(Fighter(myName, team[0], false)) + ghosts.map { Fighter(it.first, it.second, true) }).toMutableList()
    val body: Makromon = Raid.body(boss, team[0].level, fighters.size)
    val bossCond = Condition()
    private val dot = maxOf(1, Raid.dotUnit(body.maxHp, fighters.size))
    var round = 1; private set
    var damage = 0; private set
    var charging = false; private set
    var ended: EndReason? = null; private set

    val units get() = Raid.units(damage, body.maxHp)
    val me get() = fighters[0]
    /** Hráč musí vybrat dalšího Makromona (aktivní padl, v týmu jsou další). */
    val mustSwitch get() = !me.alive && ended == null && team.any { it.currentHp > 0 }

    // ── tahy hráče ──

    fun attack(moveIdx: Int): List<Ev> = turn { out -> act(0, me.mon.moves.getOrNull(moveIdx) ?: struggle(), out) }

    fun useMed(m: MedItem): List<Ev> = turn { out ->
        m.apply(me.cond); out += Ev.Healed(m)
    }

    fun switchTo(teamIdx: Int): List<Ev> {
        val forced = !me.alive
        require(team[teamIdx].currentHp > 0 && teamIdx != activeIdx)
        activeIdx = teamIdx
        me.mon = team[teamIdx]; me.cond.clearAll()
        val ev = mutableListOf<Ev>(Ev.Switch(me.mon.name))
        // výměna po pádu je zdarma, jinak stojí tah
        return if (forced) ev else ev + turn { }
    }

    fun leave(): List<Ev> { ended = EndReason.LEFT; return listOf(Ev.End(EndReason.LEFT)) }

    /** Zbytek kola po akci hráče: duchové, boss, stavy, konec. */
    private fun turn(mine: (MutableList<Ev>) -> Unit): List<Ev> {
        check(ended == null)
        val out = mutableListOf<Ev>()
        mine(out)
        if (checkEnd(out)) return out
        for (i in 1 until fighters.size) {
            if (!fighters[i].alive) continue
            act(i, ghostMove(fighters[i]), out)
            if (checkEnd(out)) return out
        }
        bossTurn(out)
        if (phase >= 3 && !checkEnd(out)) bossTurn(out, second = true)
        if (checkEnd(out)) return out
        residual(out)
        if (checkEnd(out)) return out
        round++
        if (round > Raid.ROUNDS) { ended = EndReason.ROUNDS; out += Ev.Text("${boss.label} tě odhodil z bojiště."); out += Ev.End(EndReason.ROUNDS) }
        return out
    }

    private fun checkEnd(out: MutableList<Ev>): Boolean {
        if (ended != null) return true
        if (body.currentHp <= 0) { ended = EndReason.BODY_DOWN; out += Ev.End(EndReason.BODY_DOWN); return true }
        if (team.none { it.currentHp > 0 }) { ended = EndReason.TEAM_DOWN; out += Ev.End(EndReason.TEAM_DOWN); return true }
        return false
    }

    // ── útok bojovníka na bosse ──

    private fun act(i: Int, mv: Move, out: MutableList<Ev>) {
        val f = fighters[i]
        if (f.cond.major == StatusKind.SLEEP && f.cond.sleepTurns > 0) { f.cond.sleepTurns--; if (f.cond.sleepTurns == 0) f.cond.major = null; out += Ev.Text("${f.mon.name} spí."); return }
        if (f.cond.major == StatusKind.PARALYSIS && rng.nextInt(4) == 0) { out += Ev.Text("${f.mon.name} se nemůže hnout!"); return }
        if (mv.pp > 0 && mv.maxPp < 99) mv.pp--
        if (rng.nextInt(100) >= mv.accuracy) { out += Ev.Hit(i, BOSS, mv, 0, 1f, false, true, body.currentHp); return }
        if (mv.power == 0) out += Ev.Hit(i, BOSS, mv, 0, 1f, false, false, body.currentHp)
        if (mv.power > 0) {
            val eff = BattleEngine.effectiveness(mv.type, body)
            val atk = (f.mon.attack * StatStages.multiplier(f.cond.atkStage) * if (f.cond.major == StatusKind.BURN) 0.5f else 1f).toInt().coerceAtLeast(1)
            val def = (body.defense * StatStages.multiplier(bossCond.defStage)).toInt().coerceAtLeast(1)
            val crit = rng.nextInt(16) == 0
            var dmg = BattleEngine.damage(f.mon, body, mv, mv.power, atk, def, rng)
            if (crit) dmg = dmg * 3 / 2
            dmg = dmg.coerceAtMost(body.currentHp)
            body.currentHp -= dmg; damage += dmg
            out += Ev.Hit(i, BOSS, mv, dmg, eff, crit, false, body.currentHp)
            if (mv.drain > 0 && dmg > 0) heal(i, maxOf(1, dmg * mv.drain / 100), out)
        }
        mv.fullEffect?.let { e -> if (rng.nextInt(100) < e.chance) effect(i, e.kind, e.stages, out) }
    }

    /** Efekt útoku bojovníka: zvýšení na sebe, snížení / popálení / otrava na bosse; ostatní boss odolá. */
    private fun heal(i: Int, amount: Int, out: MutableList<Ev>) {
        val m = fighters[i].mon
        val h = amount.coerceAtMost(m.maxHp - m.currentHp)
        if (h <= 0 || m.currentHp <= 0) return
        m.currentHp += h
        out += Ev.HealHp(i, h, m.currentHp)
    }

    private fun effect(i: Int, kind: EffectKind, stages: Int, out: MutableList<Ev>) {
        when {
            kind == EffectKind.HEAL -> heal(i, fighters[i].mon.maxHp / 2, out)
            kind.targetsSelf -> out += Ev.Stat(i, kind, StatStages.change(fighters[i].cond, kind, stages))
            kind.isStatChange -> out += Ev.Stat(BOSS, kind, StatStages.change(bossCond, kind, stages))
            kind == EffectKind.BURN || kind == EffectKind.POISON -> {
                val ok = bossCond.major == null
                if (ok) bossCond.major = if (kind == EffectKind.BURN) StatusKind.BURN else StatusKind.POISON
                out += Ev.Status(BOSS, kind, ok)
            }
            kind == EffectKind.FLINCH -> Unit
            else -> out += Ev.Status(BOSS, kind, false)       // spánek, paralýza, zmatení – boss odolá
        }
    }

    /** AI ducha: nejsilnější útok podle síly × účinnosti, občas jiný, ať to není předvídatelné. */
    private fun ghostMove(f: Fighter): Move {
        val ok = f.mon.moves.filter { it.pp > 0 }.ifEmpty { return struggle() }
        val dmg = ok.filter { it.power > 0 }
        if (dmg.isEmpty() || rng.nextInt(5) == 0) return ok.random(rng)
        return dmg.maxBy { it.power * BattleEngine.effectiveness(it.type, body) * cz.uhk.macroflow.pokemon.Abilities.stab(f.mon, it) * it.accuracy }
    }

    private fun struggle() = BattleFactory.attackTackle()

    // ── boss ──

    private fun bossTurn(out: MutableList<Ev>, second: Boolean = false) {
        val alive = fighters.indices.filter { fighters[it].alive }
        if (alive.isEmpty()) return
        val atkMult = 1f + 0.12f * phase
        if (charging) {
            charging = false
            val mv = boss.aoe()
            val hits = alive.map { t -> val d = bossDamage(t, mv, atkMult); Triple(t, d, fighters[t].mon.currentHp) }
            out += Ev.Aoe(mv, hits)
            alive.forEach { t -> mv.fullEffect?.let { e -> if (rng.nextInt(100) < e.chance) bossEffect(t, e.kind, out) } }
            faints(out)
            return
        }
        if (!second && rng.nextInt(100) < 22 + 8 * phase) {
            charging = true
            out += Ev.Charge("${boss.label} ${boss.chargeLine}")
            return
        }
        val mv = body.moves.random(rng)
        val t = if (fighters[0].alive && rng.nextInt(100) < 45) 0 else alive.random(rng)
        if (rng.nextInt(100) >= mv.accuracy) { out += Ev.Hit(BOSS, t, mv, 0, 1f, false, true, fighters[t].mon.currentHp); return }
        val crit = rng.nextInt(16) == 0
        var d = bossDamage(t, mv, atkMult)
        if (crit) { val extra = (d / 2).coerceAtMost(fighters[t].mon.currentHp); fighters[t].mon.currentHp -= extra; d += extra }
        out += Ev.Hit(BOSS, t, mv, d, BattleEngine.effectiveness(mv.type, fighters[t].mon), crit, false, fighters[t].mon.currentHp)
        mv.fullEffect?.let { e -> if (rng.nextInt(100) < e.chance) bossEffect(t, e.kind, out) }
        faints(out)
    }

    private fun bossDamage(t: Int, mv: Move, mult: Float): Int {
        val f = fighters[t]
        val atk = (body.attack * StatStages.multiplier(bossCond.atkStage) * mult * if (bossCond.major == StatusKind.BURN) 0.5f else 1f).toInt().coerceAtLeast(1)
        val def = (f.mon.defense * StatStages.multiplier(f.cond.defStage)).toInt().coerceAtLeast(1)
        val d = BattleEngine.damage(body, f.mon, mv, mv.power, atk, def, rng).coerceAtMost(f.mon.currentHp)
        f.mon.currentHp -= d
        return d
    }

    private fun bossEffect(t: Int, kind: EffectKind, out: MutableList<Ev>) {
        val c = fighters[t].cond
        if (!fighters[t].alive) return
        when {
            kind.isStatChange -> out += Ev.Stat(t, kind, StatStages.change(c, kind, 1))
            kind == EffectKind.BURN && c.major == null -> { c.major = StatusKind.BURN; out += Ev.Status(t, kind, true) }
            kind == EffectKind.POISON && c.major == null -> { c.major = StatusKind.POISON; out += Ev.Status(t, kind, true) }
            else -> Unit
        }
    }

    private fun faints(out: MutableList<Ev>) {
        fighters.forEachIndexed { i, f -> if (f.mon.currentHp <= 0 && f.mon.alive) { f.mon.alive = false; out += Ev.Faint(i) } }
    }

    // ── konec kola: popálení a otrava ──

    private fun residual(out: MutableList<Ev>) {
        bossCond.major?.takeIf { it == StatusKind.BURN || it == StatusKind.POISON }?.let { k ->
            val d = dot.coerceAtMost(body.currentHp)
            body.currentHp -= d; damage += d
            out += Ev.Tick(BOSS, k, d, body.currentHp)
        }
        fighters.forEachIndexed { i, f ->
            val k = f.cond.major
            if (f.alive && (k == StatusKind.BURN || k == StatusKind.POISON)) {
                val d = maxOf(1, f.mon.maxHp / 16).coerceAtMost(f.mon.currentHp)
                f.mon.currentHp -= d
                out += Ev.Tick(i, k, d, f.mon.currentHp)
            }
        }
        faints(out)
    }
}
