package cz.uhk.macroflow.pokemon

import android.content.Context
import android.graphics.*
import android.os.Handler
import android.os.Looper
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import cz.uhk.macroflow.common.MainActivity
import cz.uhk.macroflow.data.AppDatabase
import cz.uhk.macroflow.data.FirebaseRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.*
import kotlin.random.Random
import cz.uhk.macroflow.pokemon.PokemonBattleView.*

// Část souboje PokemonBattleView (docs/adr/0080) – rozšiřující funkce nad stavem pohledu.

internal fun PokemonBattleView.setText(l1: String, l2: String) {
    gs.textLine1 = l1; gs.textLine2 = l2
    if (gs.phase != BattlePhase.CAUGHT && gs.phase != BattlePhase.ESCAPED &&
        gs.phase != BattlePhase.ENEMY_FAINTED && gs.phase != BattlePhase.PLAYER_FAINTED) {
        gs.phase = BattlePhase.TEXT_WAIT
    }
    invalidate()
}

internal fun PokemonBattleView.startIntro() {
    busy = true
    if (trainer != null) {
        setText(trainer.battleName, "CHCE SE UTKAT!")
        pendingAction = { say("${trainer.battleName} POSÍLÁ", "DO BOJE ${gs.enemy.name}!") { showMain() } }
    }
    else if (special != null) special.appearLines(gs.enemy.name).let { (a, b) -> setText(a, b) }
    else if (gs.isEnemyShiny) setText("*SHINY* ${gs.enemy.name}", "SE OBJEVIL!")
    else setText("DIVOKÝ ${gs.enemy.name}", "SE OBJEVIL!")
    val startTime = System.currentTimeMillis()
    val duration  = 1000L

    val introLoop = object : Runnable {
        override fun run() {
            val elapsed  = System.currentTimeMillis() - startTime
            val progress = (elapsed.toFloat() / duration).coerceIn(0f, 1f)
            gs.introOffset = 1.0f - progress
            invalidate()
            if (progress < 1f) handler.postDelayed(this, 16)
            else { if (gs.isEnemyShiny) startShinyAnim() else busy = false }
        }
    }
    handler.post(introLoop)
}

internal fun PokemonBattleView.showMain()    { busy = false; pendingEnemyMove = null; pendingPlayerAct = null; gs.phase = BattlePhase.MAIN_MENU; zones.clear(); invalidate() }

internal fun PokemonBattleView.startFight()  { if (gs.player.moves.all { it.pp <= 0 }) { setText("VŠECHNY ÚTOKY", "JSOU VYČERPANÉ!"); return }; gs.phase = BattlePhase.FIGHT_MENU; invalidate() }

internal fun PokemonBattleView.showPkmn() {
    if (party.size <= 1) { setText("V TÝMU JE JEN", "${gs.player.name}!"); return }
    partyForced = false; partyMenu = true; gs.phase = BattlePhase.MAIN_MENU; invalidate()
}

/** Výměna Makromona: dobrovolná stojí tah, po omdlení je zdarma. */
internal fun PokemonBattleView.switchTo(i: Int) {
    val m = party.getOrNull(i) ?: return
    if (i == partyIdx) { if (!partyForced) { partyMenu = false; showMain() }; return }
    if (m.mon.currentHp <= 0) { return }
    val forced = partyForced
    val old = gs.player.name
    partyMenu = false; partyForced = false
    partyIdx = i
    gs.player = m.mon
    gs.isPlayerShiny = m.shiny
    playerCond = m.cond
    loadMakromonSprite(m.mon, isPlayer = true)
    busy = true
    if (forced) say("DO TOHO, ${m.mon.name}!", "") { showMain() }
    else say("$old, ZPÁTKY!", "DO TOHO, ${m.mon.name}!") { enemyTurn() }
}

internal fun PokemonBattleView.startItem()   { itemPage = 0; gs.phase = BattlePhase.ITEM_MENU; zones.clear(); invalidate() }

internal fun PokemonBattleView.doRun() {
    special?.let { sp -> val (a, b) = sp.noRunLines; say(a, b) { showMain() }; return }
    if (trainer != null) { say("Z TRENÉRSKÉHO SOUBOJE", "SE NEUTÍKÁ!") { showMain() }; return }
    busy = true
    // Paralýza půlí rychlost i při útěku
    val speed = (gs.player.speed * cz.uhk.macroflow.pokemon.status.StatusRules.speedMultiplier(playerCond)).toInt()
    if (BattleEngine.tryEscape(speed, gs.enemy.speed, escapeTries)) {
        gs.phase = BattlePhase.ESCAPED
        setText("ÚTĚK SE", "POVEDL!")
    } else {
        escapeTries++
        setText("NEPODAŘILO SE UTÉCT!", "")
        scheduleAfterText { enemyTurn() }
    }
    invalidate()
}

// ── Tahy se stavy ────────────────────────────────────────────────────────
//
// Kolo: hráč → soupeř → zranění na konci kola (otrava, popálení). Každá hláška čeká na ťuknutí.

internal fun PokemonBattleView.typeOf(m: Makromon) = m.speciesType

internal fun PokemonBattleView.say(l1: String, l2: String, then: () -> Unit) { setText(l1, l2); scheduleAfterText(then) }

internal fun PokemonBattleView.condOf(isPlayer: Boolean) = if (isPlayer) playerCond else enemyCond

internal fun PokemonBattleView.monOf(isPlayer: Boolean) = if (isPlayer) gs.player else gs.enemy

/** Zmatený Makromon zasáhne sám sebe útokem bez typu o síle 40. */
internal fun PokemonBattleView.selfHitDamage(isPlayer: Boolean): Int {
    val m = monOf(isPlayer)
    val atk = (m.attack * cz.uhk.macroflow.pokemon.status.StatusRules.attackMultiplier(condOf(isPlayer))).toInt().coerceAtLeast(1)
    return BattleEngine.calcDamage(m.level, cz.uhk.macroflow.pokemon.status.StatusRules.CONFUSION_SELF_POWER, atk, m.defense,
        MakromonType.NORMAL, MakromonType.NORMAL)
}

internal fun PokemonBattleView.playerMove(idx: Int) {
    val mv = gs.player.moves[idx]
    if (mv.pp <= 0) { setText("TENHLE ÚTOK", "JE VYČERPANÝ!"); return }
    busy = true; gs.phase = BattlePhase.ANIMATING
    // Pořadí (docs/adr/0176): priorita útoku, pak rychlost – rychlejší soupeř táhne dřív
    val enemyMv = chooseEnemyMove()
    val act = {
        val pre = cz.uhk.macroflow.pokemon.status.StatusRules.beforeMove(playerCond, rng) { selfHitDamage(true) }
        handleBeforeMove(true, pre, act = { useMove(true, mv) }, skip = { afterAction(true) })
    }
    if (BattleEngine.firstMover(mv, BattleEngine.speedOf(gs.player, playerCond), enemyMv, BattleEngine.speedOf(gs.enemy, enemyCond), rng)) {
        pendingEnemyMove = enemyMv; pendingPlayerAct = null; act()
    } else {
        pendingPlayerAct = act; pendingEnemyMove = null; enemyAct(enemyMv)
    }
}

internal fun PokemonBattleView.chooseEnemyMove(): Move =
    if (trainer != null) cz.uhk.macroflow.pokemon.trainer.TrainerAi.chooseMove(gs.enemy, gs.player, playerCond, enemyCond)
    else BattleEngine.enemyChooseMove(gs.enemy, playerCond, enemyCond)

/** Tah soupeře po hráčově jiné akci (výměna, lék, útěk) – kolo pak končí. */
internal fun PokemonBattleView.enemyTurn() {
    pendingEnemyMove = null; pendingPlayerAct = null
    if (gs.enemy.currentHp <= 0 || gs.player.currentHp <= 0) { busy = false; showMain(); return }
    enemyAct(chooseEnemyMove())
}

internal fun PokemonBattleView.enemyAct(mv: Move) {
    if (gs.enemy.currentHp <= 0 || gs.player.currentHp <= 0) { busy = false; showMain(); return }
    busy = true
    val pre = cz.uhk.macroflow.pokemon.status.StatusRules.beforeMove(enemyCond, rng) { selfHitDamage(false) }
    handleBeforeMove(false, pre, act = { useMove(false, mv) }, skip = { afterAction(false) })
}

/** Reakce na stav před tahem: spánek, paralýza, zmatení, omráčení. */
internal fun PokemonBattleView.handleBeforeMove(isPlayer: Boolean, pre: cz.uhk.macroflow.pokemon.status.BeforeMove, act: () -> Unit, skip: () -> Unit) {
    val name = monOf(isPlayer).name
    when (pre) {
        is cz.uhk.macroflow.pokemon.status.BeforeMove.CanAct -> act()
        is cz.uhk.macroflow.pokemon.status.BeforeMove.Flinched -> say(name, "ZAVÁHAL!", skip)
        is cz.uhk.macroflow.pokemon.status.BeforeMove.StillAsleep -> { statusFx(isPlayer, cz.uhk.macroflow.pokemon.status.EffectKind.SLEEP); say(name, "TVRDĚ SPÍ.", skip) }
        is cz.uhk.macroflow.pokemon.status.BeforeMove.WokeUp -> say(name, "SE PROBUDIL!", act)
        is cz.uhk.macroflow.pokemon.status.BeforeMove.FullyParalyzed -> { statusFx(isPlayer, cz.uhk.macroflow.pokemon.status.EffectKind.PARALYZE); say(name, "JE OCHROMENÝ!", skip) }
        is cz.uhk.macroflow.pokemon.status.BeforeMove.SnappedOut -> say(name, "SE VZPAMATOVAL!", act)
        is cz.uhk.macroflow.pokemon.status.BeforeMove.ConfusedButActs -> { statusFx(isPlayer, cz.uhk.macroflow.pokemon.status.EffectKind.CONFUSE); say(name, "JE ZMATENÝ!", act) }
        is cz.uhk.macroflow.pokemon.status.BeforeMove.HurtItself -> {
            statusFx(isPlayer, cz.uhk.macroflow.pokemon.status.EffectKind.CONFUSE)
            say(name, "JE ZMATENÝ!") {
                doFlash {
                    val m = monOf(isPlayer)
                    hurt(isPlayer, pre.damage); invalidate()
                    say("VE ZMATKU ZRANIL", "SÁM SEBE!") { perkThen {
                        if (m.currentHp <= 0) { if (isPlayer) playerFainted() else enemyFainted() } else skip()
                    } }
                }
            }
        }
    }
}

/** Provedení útoku: přesnost → zranění → vedlejší efekt (stav, snížení statistiky). */
internal fun PokemonBattleView.useMove(isPlayer: Boolean, mv: Move) {
    mv.pp = maxOf(0, mv.pp - 1)
    val atk = monOf(isPlayer); val def = monOf(!isPlayer)
    val defCond = condOf(!isPlayer)
    busy = true; gs.phase = BattlePhase.ANIMATING
    setText(atk.name, "POUŽIL ${mv.label}!"); invalidate()
    handler.postDelayed({
        if (Random.nextInt(100) >= mv.accuracy) {
            say(atk.name, "MINUL!") { afterAction(isPlayer) }; return@postDelayed
        }
        when {
            mv.power > 0 -> {
                // HEX má dvojnásobnou sílu proti cíli se stavem
                val power = if (mv.name == "HEX" && defCond.major != null) mv.power * 2 else mv.power
                // Stupně útoku a obrany (−6 … +6) + popálení půlí útok
                val atkStat = (atk.attack * cz.uhk.macroflow.pokemon.status.StatStages.multiplier(condOf(isPlayer).atkStage) *
                    cz.uhk.macroflow.pokemon.status.StatusRules.attackMultiplier(condOf(isPlayer))).toInt().coerceAtLeast(1)
                val defStat = (def.defense * cz.uhk.macroflow.pokemon.status.StatStages.multiplier(defCond.defStage)).toInt().coerceAtLeast(1)
                // odolnost z Výhně (docs/adr/0118) a z Alchymie (docs/adr/0125): snižuje poškození, které dostává hráčův Makromon
                val resist = if (isPlayer) 1.0 else (forge?.damageMult(mv.type) ?: 1.0) * (alchemy?.damageMult(mv.type) ?: 1.0)
                val raw = BattleEngine.damage(atk, def, mv, power, atkStat, defStat, rng)
                // jídla z hostince (docs/adr/0145): Dračí čili posílí ohnivé útoky, Žhavá pečeně dává kritický zásah
                val fire = if (isPlayer && mv.type == MakromonType.FIRE) 1.0 + cook.of(cz.uhk.macroflow.pokemon.cooking.Boost.FIRE) else 1.0
                val crit = isPlayer && raw > 0 && rng.nextDouble() < cook.of(cz.uhk.macroflow.pokemon.cooking.Boost.CRIT) + (alchemy?.crit ?: 0.0)
                val dmg = if (raw > 0) (raw * resist * fire * (if (crit) 1.5 else 1.0) * perkMult(isPlayer, mv)).toInt().coerceAtLeast(1) else raw
                playMoveAnim(isPlayer, mv) {
                    hurt(!isPlayer, dmg); invalidate()
                    if (raw > 0) perkAfterHit(isPlayer, dmg)
                    // vysátí HP (GIGA DRAIN, DRAIN PUNCH…)
                    if (raw > 0 && mv.drain > 0 && atk.currentHp > 0) atk.currentHp = minOf(atk.maxHp, atk.currentHp + maxOf(1, dmg * mv.drain / 100))
                    handler.postDelayed({ perkThen {
                        if (def.currentHp <= 0) { if (isPlayer) enemyFainted() else playerFainted() }
                        else {
                            // účinnost typu (docs/adr/0080): super / málo účinný / bez účinku
                            val eff = BattleEngine.effectiveness(mv.type, def)
                            val next = { onHitPerk(isPlayer) { contactAbility(isPlayer) { applyMoveEffect(isPlayer, mv, statusOnly = false) } } }
                            when {
                                eff == 0f -> say("NA ${def.name}", "TO NEPŮSOBÍ!") { afterAction(isPlayer) }
                                eff > 1f -> say("SUPER ÚČINNÉ!", "POŠKOZENÍ $dmg!") { next() }
                                eff < 1f -> say("MÁLO ÚČINNÉ.", "POŠKOZENÍ JEN $dmg.") { next() }
                                crit -> say("KRITICKÝ ZÁSAH!", "POŠKOZENÍ $dmg!") { next() }
                                else -> say("ZÁSAH!", "POŠKOZENÍ $dmg.") { next() }
                            }
                        }
                    } }, 400)
                }
            }
            else -> playMoveAnim(isPlayer, mv) { handler.postDelayed({ applyMoveEffect(isPlayer, mv, statusOnly = true) }, 350) }
        }
    }, 800)
}

internal fun PokemonBattleView.applyMoveEffect(isPlayer: Boolean, mv: Move, statusOnly: Boolean) {
    val eff = mv.fullEffect
    if (eff == null) {
        if (statusOnly) say("ALE NIC SE", "NESTALO!") { afterAction(isPlayer) } else afterAction(isPlayer)
        return
    }
    if (eff.kind == cz.uhk.macroflow.pokemon.status.EffectKind.HEAL) {
        val me = monOf(isPlayer)
        val h = (me.maxHp / 2).coerceAtMost(me.maxHp - me.currentHp)
        if (h <= 0) { say(me.name, "MÁ PLNÉ HP!") { afterAction(isPlayer) }; return }
        me.currentHp += h; statusFx(isPlayer, null); invalidate()
        say(me.name, "SI DOPLNIL $h HP!".take(24)) { afterAction(isPlayer) }
        return
    }
    if (eff.kind.isStatChange) { applyStatChange(isPlayer, eff, statusOnly); return }
    val def = monOf(!isPlayer)
    val res = cz.uhk.macroflow.pokemon.status.StatusRules.tryInflict(condOf(!isPlayer), typeOf(def), eff, rng, def.ability)
    // makro štít (docs/adr/0082): první stav na tvůj tým se v souboji zruší
    if (res == cz.uhk.macroflow.pokemon.status.InflictResult.APPLIED && !isPlayer && bonus.shield
        && eff.kind != cz.uhk.macroflow.pokemon.status.EffectKind.FLINCH) {
        bonus.shield = false
        condOf(true).apply { if (eff.kind == cz.uhk.macroflow.pokemon.status.EffectKind.CONFUSE) confusedTurns = 0 else { major = null; sleepTurns = 0 } }
        say("MAKRO ŠTÍT", "ÚTOK ZASTAVIL!") { afterAction(isPlayer) }
        return
    }
    // Ochranný lektvar z Alchymie (docs/adr/0125): šance, že tým stav odrazí
    if (res == cz.uhk.macroflow.pokemon.status.InflictResult.APPLIED && !isPlayer
        && eff.kind != cz.uhk.macroflow.pokemon.status.EffectKind.FLINCH && rng.nextDouble() < (alchemy?.wardFor(eff.kind) ?: 0.0) + (forge?.ward(eff.kind) ?: 0.0) +
            (if (eff.kind == cz.uhk.macroflow.pokemon.status.EffectKind.POISON) cook.of(cz.uhk.macroflow.pokemon.cooking.Boost.POISON) else 0.0)) {
        condOf(true).apply { if (eff.kind == cz.uhk.macroflow.pokemon.status.EffectKind.CONFUSE) confusedTurns = 0 else { major = null; sleepTurns = 0 } }
        say("ALCHYMICKÁ OCHRANA", "TO ODRAZILA!") { afterAction(isPlayer) }
        return
    }
    when (res) {
        cz.uhk.macroflow.pokemon.status.InflictResult.APPLIED -> {
            if (eff.kind == cz.uhk.macroflow.pokemon.status.EffectKind.FLINCH) { afterAction(isPlayer); return }
            statusFx(!isPlayer, eff.kind)
            invalidate()
            say(def.name, statusText(eff.kind)) { afterAction(isPlayer) }
        }
        cz.uhk.macroflow.pokemon.status.InflictResult.IMMUNE ->
            if (statusOnly) say("NA ${def.name}", "TO NEPŮSOBÍ!") { afterAction(isPlayer) } else afterAction(isPlayer)
        cz.uhk.macroflow.pokemon.status.InflictResult.ALREADY ->
            if (statusOnly) say("ALE NEPOVEDLO", "SE TO!") { afterAction(isPlayer) } else afterAction(isPlayer)
        cz.uhk.macroflow.pokemon.status.InflictResult.FAILED_CHANCE -> afterAction(isPlayer)
    }
}

/**
 * Snížení / zvýšení útoku či obrany o stupně. RAISE_* míří na útočníka (HARDEN, DRAGON DANCE),
 * ostatní na soupeře. Na −6 / +6 už to nejde – u čistě stavového útoku to hráč uvidí.
 */
internal fun PokemonBattleView.applyStatChange(isPlayer: Boolean, eff: cz.uhk.macroflow.pokemon.status.MoveEffect, statusOnly: Boolean) {
    val onSelf = eff.kind.targetsSelf
    val targetIsPlayer = if (onSelf) isPlayer else !isPlayer
    val target = monOf(targetIsPlayer)
    // statistika a koncovka slovesa (útok stoupl / obrana stoupla)
    val (stat, a) = when (eff.kind) {
        cz.uhk.macroflow.pokemon.status.EffectKind.LOWER_ATK, cz.uhk.macroflow.pokemon.status.EffectKind.RAISE_ATK -> "ÚTOK" to ""
        cz.uhk.macroflow.pokemon.status.EffectKind.LOWER_SPD, cz.uhk.macroflow.pokemon.status.EffectKind.RAISE_SPD -> "RYCHLOST" to "A"
        else -> "OBRANA" to "A"
    }
    val up = onSelf
    when (cz.uhk.macroflow.pokemon.status.StatusRules.tryInflict(condOf(targetIsPlayer), typeOf(target), eff, rng, if (onSelf) null else target.ability)) {
        cz.uhk.macroflow.pokemon.status.InflictResult.APPLIED -> {
            statFx(targetIsPlayer, up)
            val text = when {
                up && eff.stages >= 2 -> "$stat PRUDCE STOUPL$a!"
                up -> "$stat STOUPL$a!"
                eff.stages >= 2 -> "$stat PRUDCE KLESL$a!"
                else -> "$stat KLESL$a!"
            }
            invalidate()
            say(target.name, text.take(24)) { afterAction(isPlayer) }
        }
        else ->
            if (statusOnly) say(target.name, if (up) "$stat UŽ NESTOUPNE!" else "$stat UŽ NEKLESNE!") { afterAction(isPlayer) }
            else afterAction(isPlayer)
    }
}

/** Po akci jednoho: druhý v kole, nebo konec kola (docs/adr/0176). */
internal fun PokemonBattleView.afterAction(isPlayer: Boolean) {
    if (isPlayer) {
        val em = pendingEnemyMove; pendingEnemyMove = null
        if (em != null) enemyAct(em) else endOfRound()
    } else {
        val p = pendingPlayerAct; pendingPlayerAct = null
        if (p != null && gs.player.currentHp > 0) p() else endOfRound()
    }
}

/** Statika, žhavé tělo, jedovatý trn…: zásah na Makromona s takovou schopností může útočníka postihnout. */
internal fun PokemonBattleView.contactAbility(attackerIsPlayer: Boolean, next: () -> Unit) {
    val def = monOf(!attackerIsPlayer); val att = monOf(attackerIsPlayer)
    val e = Abilities.contact(def.ability)
    if (e == null || att.currentHp <= 0) return next()
    val r = cz.uhk.macroflow.pokemon.status.StatusRules.tryInflict(condOf(attackerIsPlayer), typeOf(att), e, rng, att.ability)
    if (r != cz.uhk.macroflow.pokemon.status.InflictResult.APPLIED) return next()
    if (e.kind.isStatChange) statFx(attackerIsPlayer, false) else statusFx(attackerIsPlayer, e.kind)
    invalidate()
    val line = if (e.kind.isStatChange) (if (e.kind == cz.uhk.macroflow.pokemon.status.EffectKind.LOWER_SPD) "RYCHLOST KLESLA!" else "ÚTOK KLESL!") else statusText(e.kind)
    say(def.ability!!.label.uppercase().take(24), "${att.name} ${line}".take(24), next)
}

/** Regenerace na konci kola (schopnost druhu). */
internal fun PokemonBattleView.abilityRegen(isPlayer: Boolean, next: () -> Unit) {
    val m = monOf(isPlayer)
    val h = Abilities.regen(m)
    if (h <= 0) return next()
    m.currentHp += h; invalidate()
    say(m.name, "SI DOPLNIL $h HP!".take(24), next)
}

/** Konec kola: omráčení vyprší, otrava a popálení zraní (nejdřív hráče, pak soupeře). */
internal fun PokemonBattleView.endOfRound() {
    playerCond.flinched = false; enemyCond.flinched = false
    residual(true) { residual(false) { regenPerk { abilityRegen(true) { abilityRegen(false) { showMain() } } } } }
}

internal fun statusText(kind: cz.uhk.macroflow.pokemon.status.EffectKind) = when (kind) {
    cz.uhk.macroflow.pokemon.status.EffectKind.SLEEP -> "USNUL!"
    cz.uhk.macroflow.pokemon.status.EffectKind.PARALYZE -> "JE OCHROMENÝ!"
    cz.uhk.macroflow.pokemon.status.EffectKind.POISON -> "JE OTRÁVENÝ!"
    cz.uhk.macroflow.pokemon.status.EffectKind.BURN -> "MÁ POPÁLENINY!"
    else -> "JE ZMATENÝ!"
}

// ── bonusy z kruhů Výhně a Alchymie (docs/adr/0118, 0125) ──

/** Násobič poškození: první útok týmu (První doušek), první zásah na tým (Štít první rány), super účinné zásahy (Ztužený plát). */
internal fun PokemonBattleView.perkMult(isPlayer: Boolean, mv: Move): Double {
    if (isPlayer) {
        if (firstStrikeUsed) return 1.0
        firstStrikeUsed = true
        return 1.0 + (alchemy?.firstStrike ?: 0.0)
    }
    var k = 1.0
    if (!firstHitTaken) { firstHitTaken = true; k *= 1.0 - (forge?.firstHit ?: 0.0) }
    if (BattleEngine.effectiveness(mv.type, gs.player) > 1f) k *= (1.0 - (forge?.superEff ?: 0.0)) * (1.0 - (alchemy?.superEff ?: 0.0))
    return k
}

/** Po zásahu: tým si vezme část poškození jako HP (Krvavý lektvar), útočník na tým dostane část zpět (trny, zrcadlo; nikdy ho nezabije). */
internal fun PokemonBattleView.perkAfterHit(isPlayer: Boolean, dmg: Int) {
    if (isPlayer) {
        val p = gs.player
        val h = (dmg * (alchemy?.lifesteal ?: 0.0)).toInt()
        if (h > 0 && p.currentHp > 0) p.currentHp = minOf(p.maxHp, p.currentHp + h)
    } else {
        val e = gs.enemy
        val t = (dmg * ((forge?.thorns ?: 0.0) + (alchemy?.thorns ?: 0.0))).toInt()
        if (t > 0 && e.currentHp > 1) e.currentHp = maxOf(1, e.currentHp - t)
    }
}

/** Ukáže hlášku Nezlomného / Fénixe (nastaví ji [hurt]) a pokračuje. */
internal fun PokemonBattleView.perkThen(next: () -> Unit) {
    val p = perkLine ?: return next()
    perkLine = null; invalidate()
    say(p.first, p.second, next)
}

/** Jedová čepel, Žhavá krev: zásah týmu může soupeři způsobit stav. */
internal fun PokemonBattleView.onHitPerk(isPlayer: Boolean, next: () -> Unit) {
    val e = gs.enemy
    if (!isPlayer || e.currentHp <= 0) return next()
    for ((kind, chance) in alchemy?.onHit.orEmpty()) {
        if (rng.nextDouble() >= chance) continue
        val r = cz.uhk.macroflow.pokemon.status.StatusRules.tryInflict(enemyCond, typeOf(e), cz.uhk.macroflow.pokemon.status.MoveEffect(kind), rng)
        if (r == cz.uhk.macroflow.pokemon.status.InflictResult.APPLIED) {
            statusFx(false, kind); invalidate()
            say(e.name, statusText(kind), next)
            return
        }
    }
    next()
}

/** Lektvar regenerace: na konci kola doplní část HP. */
internal fun PokemonBattleView.regenPerk(next: () -> Unit) {
    val m = gs.player
    val r = alchemy?.regen ?: 0.0
    if (r <= 0.0 || m.currentHp <= 0 || m.currentHp >= m.maxHp) return next()
    val h = maxOf(1, (m.maxHp * r).toInt()).coerceAtMost(m.maxHp - m.currentHp)
    m.currentHp += h; invalidate()
    say(m.name, "SI DOPLNIL $h HP!".take(24), next)
}

internal fun PokemonBattleView.residual(isPlayer: Boolean, next: () -> Unit) {
    val m = monOf(isPlayer); val c = condOf(isPlayer)
    val d = cz.uhk.macroflow.pokemon.status.StatusRules.endOfTurnDamage(c, m.maxHp)
    if (d == 0 || m.currentHp <= 0) { next(); return }
    hurt(isPlayer, d)
    statusFx(isPlayer, if (c.major == cz.uhk.macroflow.pokemon.status.StatusKind.POISON) cz.uhk.macroflow.pokemon.status.EffectKind.POISON else cz.uhk.macroflow.pokemon.status.EffectKind.BURN)
    invalidate()
    say(m.name, if (c.major == cz.uhk.macroflow.pokemon.status.StatusKind.POISON) "TRPÍ OTRAVOU!" else "TRPÍ POPÁLENINAMI!") { perkThen {
        if (m.currentHp <= 0) { if (isPlayer) playerFainted() else enemyFainted() } else next()
    } }
}

/** Zranění; legenda z vrcholu neklesne pod 1 HP (nedá se porazit). */
internal fun PokemonBattleView.hurt(isPlayer: Boolean, dmg: Int) {
    val m = monOf(isPlayer)
    m.currentHp = maxOf(0, m.currentHp - dmg)
    if (!isPlayer && special != null) m.currentHp = special.clampEnemyHp(m.currentHp)
    if (isPlayer && m.currentHp <= 0) {
        // Nezlomný (Výheň) a Fénixův elixír (Alchymie): jednou za souboj
        if (forge?.lastStand == true && !lastStandUsed) {
            lastStandUsed = true; m.currentHp = 1; perkLine = "NEZLOMNÝ!" to "${m.name} VYDRŽEL!".take(24)
        } else if ((alchemy?.revive ?: 0.0) > 0.0 && !reviveUsed) {
            reviveUsed = true; m.currentHp = maxOf(1, (m.maxHp * alchemy!!.revive).toInt()); perkLine = "FÉNIXŮV ELIXÍR!" to "${m.name} POVSTAL!".take(24)
        }
    }
}

internal fun PokemonBattleView.gamePrefs() = context.getSharedPreferences("GamePrefs", Context.MODE_PRIVATE)

internal fun PokemonBattleView.playerFainted() {
    if (special?.kind == cz.uhk.macroflow.pokemon.legend.SpecialBattle.Kind.LEGEND) {
        // Legenda hráče porazí a uletí → brána na vrcholu se otevře
        cz.uhk.macroflow.pokemon.story.StoryFlags.set(context, cz.uhk.macroflow.pokemon.legend.LegendProgress.LEGEND_KEY)
        // po návratu na mapu se přehraje cutscéna „Oči“ (docs/adr/0098)
        gamePrefs().edit().putBoolean(cz.uhk.macroflow.pokemon.cutscene.StoryCutscenes.DRAKIRRA_PENDING, true).apply()
        val (roar, flee) = special.fleeLines(gs.enemy.name)
        say(gs.player.name, "OMDLEL!") {
            say(roar.first, roar.second) {
                gs.enemyVisible = false; invalidate()
                gs.phase = BattlePhase.PLAYER_FAINTED
                setText(flee.first, flee.second)
                busy = false
                pendingAction = { onCaught?.invoke() }
            }
        }
        return
    }
    if (trainer != null && party.none { it.mon.currentHp > 0 }) { trainerWon(); return }
    if (party.any { it.mon.currentHp > 0 }) {
        // Další člen týmu nastoupí
        say("${gs.player.name}", "OMDLEL!") {
            partyForced = true; partyMenu = true; busy = false
            gs.phase = BattlePhase.MAIN_MENU; invalidate()
        }
        return
    }
    if (special?.friendly == true) {
        // přátelský sparing (docs/adr/0177): prohra nic nestojí
        say("${gs.player.name}", "OMDLEL!") {
            gs.phase = BattlePhase.PLAYER_FAINTED
            setText("GUDWIN: DOBRÝ ZÁPAS!", "VRAŤ SE SILNĚJŠÍ!")
            busy = false
            pendingAction = { onCaught?.invoke() }
        }
        return
    }
    gs.phase = BattlePhase.PLAYER_FAINTED
    setText("${gs.player.name}", "OMDLEL!")
    busy = false
    // Padl celý tým → po zavření souboje mapa přehraje smrt postavy (docs/adr/0052)
    context.getSharedPreferences("GamePrefs", android.content.Context.MODE_PRIVATE).edit()
        .putBoolean(cz.uhk.macroflow.pokemon.zone.Whiteout.PENDING_KEY, true).apply()
    pendingAction = { onCaught?.invoke() }
}

// ── Souboj s trenérem (docs/adr/0076) ──

/** Lék z lékárničky: bez účinku se nespotřebuje a tah nepropadne; jinak stojí tah. */
internal fun PokemonBattleView.useMed(m: cz.uhk.macroflow.pokemon.status.MedItem) {
    if (!m.helps(playerCond)) {
        say("TO BY NEMĚLO", "ŽÁDNÝ ÚČINEK.") { itemPage = 2; gs.phase = BattlePhase.ITEM_MENU; busy = false; invalidate() }
        return
    }
    busy = true
    medCounts[m] = ((medCounts[m] ?: 1) - 1).coerceAtLeast(0)
    Thread { db.userItemDao().consumeItem(m.id, 1) }.start()
    m.apply(playerCond)
    statusFx(true, null)
    val cure = when (m) {
        cz.uhk.macroflow.pokemon.status.MedItem.CAFFEINE -> "SE PROBUDIL!"
        cz.uhk.macroflow.pokemon.status.MedItem.ELECTROLYTE -> "SE ZASE HÝBE!"
        cz.uhk.macroflow.pokemon.status.MedItem.CHARCOAL -> "JE BEZ JEDU!"
        cz.uhk.macroflow.pokemon.status.MedItem.ALOE -> "JE ZAHOJENÝ!"
        cz.uhk.macroflow.pokemon.status.MedItem.COLD_SHOWER -> "SE VZPAMATOVAL!"
        cz.uhk.macroflow.pokemon.status.MedItem.MULTIVITAMIN -> "JE ÚPLNĚ ZDRÁVÝ!"
    }
    invalidate()
    say("POUŽIL JSI ${m.short}!", "${gs.player.name} ${cure}".take(24)) { enemyTurn() }
}

internal fun PokemonBattleView.scheduleAfterText(action: () -> Unit) {
    busy = false; gs.phase = BattlePhase.TEXT_WAIT; pendingAction = action; invalidate()
}

internal fun PokemonBattleView.advText() {
    val action = pendingAction
    pendingAction = null
    when (gs.phase) {
        BattlePhase.ESCAPED, BattlePhase.CAUGHT,
        BattlePhase.ENEMY_FAINTED, BattlePhase.PLAYER_FAINTED -> onCaught?.invoke()
        BattlePhase.TEXT_WAIT -> if (action != null) action() else showMain()
        else -> if (action != null) action() else showMain()
    }
}

// ── Hod Makroballem ──────────────────────────────────────────────────────
