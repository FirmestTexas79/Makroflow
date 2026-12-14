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

/**
 * Načte sprite Makromona z lokálního drawable zdroje.
 * Konvence: makromon_spirra, makromon_ignar, atd.
 *
 * Shiny logika zakomentována – odkomentuj až budou hotové sprity:
 * val drawableName = if (isShiny) "makromon_${name}_shiny" else "makromon_$name"
 */
internal fun PokemonBattleView.loadMakromonSprite(makromon: Makromon, isPlayer: Boolean) {
    // TADY VOLÁME TVOJI FUNKCI Z BATTLE FACTORY
    val resourceName = BattleFactory.drawableName(makromon)

    val resId = context.resources.getIdentifier(resourceName, "drawable", context.packageName)
    val finalResId = if (resId != 0) resId else cz.uhk.macroflow.R.drawable.ic_home

    // Zbytek zůstává stejný...
    val drawable = context.resources.getDrawable(finalResId, null)
    val plain = (drawable as? android.graphics.drawable.BitmapDrawable)?.bitmap
        ?: Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888)
    // Shiny = stejný sprite přebarvený filtrem (rotace odstínu podle druhu)
    val shiny = if (isPlayer) gs.isPlayerShiny else gs.isEnemyShiny
    val bmp = if (shiny && resId != 0) cz.uhk.macroflow.pokemon.shiny.ShinySprites.recolor(plain, BattleFactory.makrodexId(makromon))
        else plain

    if (isPlayer) playerBitmap = bmp else enemyBitmap = bmp
    maybeStartIntro()
}

/** Vykreslí 3D arénu lokace na pozadí (trvá desítky až stovky ms – běží během intra). */
internal fun PokemonBattleView.startArena(biome: BiomeType) = startArena(cz.uhk.macroflow.pokemon.arena.ArenaTheme.fromBiome(biome.name))

internal fun PokemonBattleView.startArena(theme: cz.uhk.macroflow.pokemon.arena.ArenaTheme) {
    arenaTheme = theme
    arenaSeed = Random.nextInt(1_000_000)
    maybeRenderArena()
}

/** Aréna se kreslí, až je známá lokace i velikost pohledu (kolik se má prodloužit nahoru). */
internal fun PokemonBattleView.maybeRenderArena() {
    if (dstR.width() <= 0f) return
    val A = cz.uhk.macroflow.pokemon.arena.Arenas
    // kolik řádků arény (3 na herní pixel) zabere místo nad herním plátnem
    val extra = kotlin.math.ceil(dstR.top * 3f / scale).toInt().coerceIn(0, 2000)
    if (extra == arenaExtra) return
    arenaExtra = extra
    val theme = arenaTheme; val seed = arenaSeed
    Thread {
        // 1) hrubý náhled (desetina času) → intro může hned skončit, 2) plná aréna se prolne přes něj
        val t0 = android.os.SystemClock.uptimeMillis()
        val (pw, ph) = A.previewSize(extra)
        val pre = runCatching { A.renderPreview(theme, seed, extra) }.getOrNull()
        if (pre != null) {
            val pbmp = Bitmap.createBitmap(pre, pw, ph, Bitmap.Config.ARGB_8888)
            handler.post { if (extra == arenaExtra && arenaBmp == null) showArena(pbmp) }
        }
        val t1 = android.os.SystemClock.uptimeMillis()
        val px = runCatching { A.render(theme, seed, extra) }.getOrNull() ?: return@Thread
        android.util.Log.d("Arena", "$theme extra=$extra threads=${cz.uhk.macroflow.pokemon.arena.VoxelRenderer.threads} náhled ${t1 - t0} ms, plná ${android.os.SystemClock.uptimeMillis() - t1} ms")
        val bmp = Bitmap.createBitmap(px, A.W, A.H + extra, Bitmap.Config.ARGB_8888)
        handler.post { if (extra == arenaExtra) showArena(bmp) }
    }.start()
}

internal fun PokemonBattleView.showArena(bmp: Bitmap) {
    arenaPrevBmp = arenaBmp
    arenaBmp = bmp; arenaShownAt = now(); invalidate()
    if (!arenaReady) {
        arenaReady = true
        onArenaReady?.invoke(); onArenaReady = null
    }
}

/** Barva pozadí, než se aréna dopočítá. */
internal fun PokemonBattleView.arenaFallback(): Pair<Int, Int> = cz.uhk.macroflow.pokemon.arena.MX.fallback(arenaTheme)

internal fun PokemonBattleView.maybeStartIntro() {
    handler.post {
        if (!introStarted) {
            introStarted = true
            startIntro()
        }
        invalidate()
    }
}

internal fun PokemonBattleView.gbX(x: Float) = dstR.left + x * scale

internal fun PokemonBattleView.gbY(y: Float) = dstR.top  + y * scale

internal fun PokemonBattleView.drawSpritesOverlay(canvas: Canvas) {
    val sc = scale
    if (sc <= 0f || !gsReady) return
    val animOffset = (gs.introOffset * 100f) * sc

    val mf = moveFrame; val ma = moveAnim
    // výpad / zmizení útočníka a otřes cíle (docs/adr/0048)
    val enemyAtk = ma != null && !ma.attackerIsPlayer
    val eDx = if (mf == null) 0f else if (enemyAtk) mf.attackerDx else mf.targetDx
    val eDy = if (mf == null || !enemyAtk) 0f else mf.attackerDy
    val eAlpha = if (mf != null && enemyAtk) mf.attackerAlpha else 1f
    if (gs.enemyVisible && !hiddenByBlink(false) && eAlpha > 0.02f) {
        enemyBitmap?.let { bmp ->
            val targetH = enemySpriteHeight() * sc
            val targetW = targetH * bmp.width.toFloat() / bmp.height.toFloat()
            val sx = gbX(112f) - targetW / 2f + animOffset + eDx * sc
            val sy = gbY(54f) - targetH + eDy * sc
            spSmooth.alpha = (eAlpha * 255).toInt()
            if (enemyAbsorb <= 0f) {
                val sw = targetW * 0.42f
                canvas.drawOval(sx + targetW / 2f - sw, gbY(52.6f), sx + targetW / 2f + sw, gbY(55.4f), shadowPaint)
            }
            if (gs.isEnemyShiny && enemyAbsorb == 0f) drawShinyGlow(canvas, sx + targetW / 2f, sy + targetH / 2f, targetH)
            if (enemyAbsorb <= 0f) {
                canvas.drawBitmap(bmp, null, RectF(sx, sy, sx + targetW, sy + targetH), spSmooth)
            } else {
                // Makromon se promění ve světlo, zmenší se a vletí do ballu
                val a = enemyAbsorb
                val ecx = sx + targetW / 2f; val ecy = sy + targetH / 2f
                val cx = ecx + (gbX(ballCx) - ecx) * a
                val cy = ecy + (gbY(ballCy) - ecy) * a
                val w = targetW * (1f - a); val h = targetH * (1f - a)
                val r = RectF(cx - w / 2f, cy - h / 2f, cx + w / 2f, cy + h / 2f)
                absorbPaint.colorFilter = null
                absorbPaint.alpha = ((1f - (a * 2f).coerceAtMost(1f)) * 255).toInt()
                canvas.drawBitmap(bmp, null, r, absorbPaint)
                absorbPaint.colorFilter = PorterDuffColorFilter(0xFFFFF6D8.toInt(), PorterDuff.Mode.SRC_ATOP)
                absorbPaint.alpha = ((a * 2f).coerceAtMost(1f) * 255).toInt()
                canvas.drawBitmap(bmp, null, r, absorbPaint)
            }
        }
    }
    drawSparkles(canvas)
    drawBallOverlay(canvas)
    drawStatusFx(canvas)

    spSmooth.alpha = 255
    val playerAtk = ma != null && ma.attackerIsPlayer
    val pDx = if (mf == null) 0f else if (playerAtk) mf.attackerDx else mf.targetDx
    val pDy = if (mf == null || !playerAtk) 0f else mf.attackerDy
    val pAlpha = if (mf != null && playerAtk) mf.attackerAlpha else 1f
    if (!hiddenByBlink(true) && pAlpha > 0.02f) playerBitmap?.let { bmp ->
        spSmooth.alpha = (pAlpha * 255).toInt()
        val targetH = PLAYER_H * sc
        val targetW = targetH * bmp.width.toFloat() / bmp.height.toFloat()
        val cx = gbX(48f) - animOffset + pDx * sc
        val sy = gbY(PLAYER_FOOT_Y) - targetH + pDy * sc
        canvas.save()
        canvas.scale(-1f, 1f, cx, 0f)
        canvas.drawBitmap(bmp, null, RectF(cx - targetW / 2f, sy, cx + targetW / 2f, sy + targetH), spSmooth)
        canvas.restore()
        spSmooth.alpha = 255
    }
}

internal fun PokemonBattleView.enemySpriteHeight(): Float =
    cz.uhk.macroflow.pokemon.species.SpeciesRegistry.byName(gs.enemy.name)?.battleHeight ?: 28f

internal fun PokemonBattleView.renderFrame() {
    val c = gbCvs
    c.drawColor(0, PorterDuff.Mode.CLEAR)
    drawEnemyHUD(c)
    drawPlayerHUD(c)
    drawBottomUI(c)
}

// ── Vzhled Makrosvěta (docs/adr/0190) ───────────────────────────────────────────
// Dřevěný rám s pergamenem (stejný jako dřevěná menu hry, WoodPanelDrawable), tlačítka jako barevné
// „kostky“ s ikonou. Plátno má dvojnásobné rozlišení, takže rám a hrany kostek mají půl herního pixelu
// – stejně jemné jako dřevěná menu v kapse. Písmo zůstává 1 herní pixel.

private val woodFrame = cz.uhk.macroflow.pokemon.skills.ui.WoodPanelDrawable(0.5f)
private const val INK = 0xFF3B2A1A.toInt()
private const val INK_SOFT = 0xFF7A5C3E.toInt()
private const val CREAM = 0xFFFEFAE0.toInt()
private const val OUTLINE = 0xFF2E1B0E.toInt()
private const val T_FIGHT = 0xFFBC6C25.toInt()
private const val T_TEAM = 0xFF606C38.toInt()
private const val T_BAG = 0xFF93602C.toInt()
private const val T_RUN = 0xFF4E6A7A.toInt()

/** Ikony 7 × 7 na kostky (1 = pixel). */
private val ICON_SWORD = arrayOf("0000011", "0000111", "0001110", "1011100", "0111000", "0110000", "1001000")
private val ICON_BAG = arrayOf("0011100", "0100010", "1111111", "1000001", "1011101", "1000001", "1111111")
private val ICON_RUN = arrayOf("0001000", "0001100", "1111110", "1111111", "1111110", "0001100", "0001000")
private val ICON_BACK = arrayOf("0001000", "0011000", "0111111", "1111111", "0111111", "0011000", "0001000")

private fun mix(c: Int, to: Int, t: Float): Int {
    fun ch(s: Int) = (((c shr s) and 0xFF) * (1 - t) + ((to shr s) and 0xFF) * t).toInt().coerceIn(0, 255)
    return (0xFF shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
}

/** Barva typu útoku (stejná jako štítky v Kapse → Útoky). */
internal fun battleTypeColor(t: MakromonType): Int = when (t) {
    MakromonType.NORMAL -> 0xFF8C8270; MakromonType.FIRE -> 0xFFC8552E; MakromonType.WATER -> 0xFF2E6FB0
    MakromonType.GRASS -> 0xFF4E8A2A; MakromonType.ELECTRIC -> 0xFFC9A21A; MakromonType.BUG -> 0xFF7A8A1E
    MakromonType.FLYING -> 0xFF6A7FC0; MakromonType.GHOST -> 0xFF5A3F8A; MakromonType.GROUND -> 0xFF8A6A3A
    MakromonType.PSYCHIC -> 0xFFB0477A; MakromonType.DRAGON -> 0xFF4A3FA8; MakromonType.POISON -> 0xFF7A3B8A
    MakromonType.FAIRY -> 0xFFC06A9A; MakromonType.ICE -> 0xFF3FA6B8; MakromonType.FIGHTING -> 0xFFA8402E
}.toInt()

internal fun PokemonBattleView.rectF(c: Canvas, x0: Float, y0: Float, x1: Float, y1: Float, color: Int) {
    fp.color = color; c.drawRect(x0, y0, x1, y1, fp)
}

/** Dřevěný rám s pergamenem; obsah začíná 2 px od okraje. */
internal fun PokemonBattleView.woodPanel(c: Canvas, x: Int, y: Int, w: Int, h: Int) {
    woodFrame.setBounds(x, y, x + w, y + h); woodFrame.draw(c)
}

/** Text se stínem o půl pixelu (na barevných kostkách). */
internal fun PokemonBattleView.shadowText(c: Canvas, s: String, x: Int, y: Int, color: Int, shadow: Int) {
    c.save(); c.translate(0.5f, 0.5f); PokemonSprites.drawText(c, s, x, y, shadow, fp); c.restore()
    PokemonSprites.drawText(c, s, x, y, color, fp)
}

internal fun PokemonBattleView.drawIcon(c: Canvas, icon: Array<String>, x: Int, y: Int, color: Int, shadow: Int) {
    for (pass in 0..1) {
        val off = if (pass == 0) 0.5f else 0f
        fp.color = if (pass == 0) shadow else color
        for (r in icon.indices) for (col in icon[r].indices) if (icon[r][col] == '1')
            c.drawRect(x + col + off, y + r + off, x + col + 1 + off, y + r + 1 + off, fp)
    }
}

/** Vystouplá barevná kostka: obrys, světlá horní hrana, tmavší spodní lem. */
internal fun PokemonBattleView.drawTile(c: Canvas, x: Int, y: Int, w: Int, h: Int, base: Int) {
    val l = x.toFloat(); val t = y.toFloat(); val r = (x + w).toFloat(); val b = (y + h).toFloat()
    val out = mix(base, OUTLINE, 0.7f)
    rectF(c, l + 0.5f, t, r - 0.5f, b, out); rectF(c, l, t + 0.5f, r, b - 0.5f, out)
    rectF(c, l + 0.5f, t + 0.5f, r - 0.5f, b - 0.5f, mix(base, OUTLINE, 0.35f))      // spodní lem
    rectF(c, l + 0.5f, t + 0.5f, r - 0.5f, b - 2f, base)
    rectF(c, l + 1f, t + 1f, r - 1f, t + 1.5f, mix(base, CREAM, 0.4f))                // světlo shora
    rectF(c, l + 1f, t + 1.5f, l + 1.5f, b - 2.5f, mix(base, CREAM, 0.2f))            // a zleva
}

/** Kostka s ikonou nahoře a popiskem dole (hlavní nabídka souboje). */
internal fun PokemonBattleView.drawCommandTile(c: Canvas, x: Int, y: Int, w: Int, h: Int, base: Int, label: String, icon: Array<String>?, ball: Boolean = false) {
    drawTile(c, x, y, w, h, base)
    val shadow = mix(base, OUTLINE, 0.6f)
    val ix = x + (w - 7) / 2
    if (ball) {
        c.save(); c.translate(ix.toFloat(), y + 0.75f); c.scale(7f / 12f, 7f / 12f)
        cz.uhk.macroflow.pokemon.balls.BallSprites.draw(c, cz.uhk.macroflow.pokemon.balls.Makroball.MAKRO, 6f, 6f)
        c.restore()
    } else if (icon != null) drawIcon(c, icon, ix, y + 1, CREAM, shadow)
    val tw = label.length * 6 - 1
    shadowText(c, label, x + (w - tw + 1) / 2, y + h - 9, CREAM, shadow)
}

/** Malá kostka „ZPĚT“ vpravo dole (seznamy v nabídkách). */
internal fun PokemonBattleView.drawBackTile(c: Canvas, onBack: () -> Unit) {
    val x = 124; val y = 129; val w = 33; val h = 13
    drawTile(c, x, y, w, h, T_RUN)
    shadowText(c, "ZPĚT", x + 5, y + 4, CREAM, mix(T_RUN, OUTLINE, 0.6f))
    zones.add(Zone(Rect(x - 2, y - 4, x + w, y + h)) { if (!busy) onBack() })
}

internal fun PokemonBattleView.drawHPBar(c: Canvas, x: Int, y: Int, w: Int, h: Int, cur: Int, max: Int) {
    val l = x.toFloat(); val t = y.toFloat(); val r = (x + w).toFloat(); val b = (y + h).toFloat()
    rectF(c, l - 0.5f, t - 0.5f, r + 0.5f, b + 0.5f, OUTLINE)
    rectF(c, l, t, r, b, C_HP_BG)
    val frac = (cur.toFloat() / max).coerceIn(0f, 1f)
    if (frac > 0f) {
        val col = if (frac > 0.5f) C_HP_G else if (frac > 0.25f) C_HP_Y else C_HP_R
        val fr = l + ((w * frac * 2f).toInt().coerceAtLeast(1)) / 2f
        rectF(c, l, t, fr, b, col)
        rectF(c, l, t, fr, t + 1f, mix(col, CREAM, 0.45f))
    }
}

/** Štítek stavu (SPÍ, OCHR, JED, HOŘÍ, ZMAT) v barevném rámečku. */
internal fun PokemonBattleView.drawStatusTag(c: Canvas, tag: String, x: Int, y: Int) {
    val base = when (tag) {
        "SPÍ" -> 0xFF7D7A74.toInt(); "OCHR" -> 0xFFC8960E.toInt(); "JED" -> 0xFF8E44AD.toInt()
        "HOŘÍ" -> 0xFFE0592A.toInt(); else -> 0xFFD8508E.toInt()
    }
    val w = tag.length * 6 + 3
    rectF(c, x.toFloat(), y + 0.5f, (x + w).toFloat(), y + 9.5f, mix(base, OUTLINE, 0.6f))
    rectF(c, x + 0.5f, y + 1f, x + w - 0.5f, y + 9f, base)
    PokemonSprites.drawText(c, tag, x + 2, y + 2, CREAM, fp)
}

internal fun PokemonBattleView.levelText(level: Int) = "Lv$level"

/** Jméno a level v jednom řádku: jméno se zkrátí, aby se level vešel. */
internal fun PokemonBattleView.nameRow(c: Canvas, name: String, level: Int, x: Int, right: Int, y: Int) {
    val lv = levelText(level)
    val lvX = right - lv.length * 6 + 1
    val room = ((lvX - 3 - x) / 6).coerceAtLeast(3)
    PokemonSprites.drawText(c, name.take(room), x, y, INK, fp)
    PokemonSprites.drawText(c, lv, lvX, y, INK_SOFT, fp)
}

internal fun PokemonBattleView.drawEnemyHUD(c: Canvas) {
    val x = 1; val y = 1; val w = 86; val h = 30
    woodPanel(c, x, y, w, h)
    nameRow(c, gs.enemy.name, gs.enemy.level, x + 4, x + w - 4, y + 4)
    PokemonSprites.drawText(c, "HP", x + 4, y + 13, INK_SOFT, fp)
    drawHPBar(c, x + 17, y + 14, w - 22, 4, gs.enemy.currentHp, gs.enemy.maxHp)
    // Třetí řádek: stupně statistik (Ú = útok, O = obrana, R = rychlost), jinak štítek shiny
    val stages = enemyCond.stagesLabel
    if (stages != null) PokemonSprites.drawText(c, stages, x + 4, y + 21, 0xFF3F5E8C.toInt(), fp)
    else if (gs.isEnemyShiny) PokemonSprites.drawText(c, "*SHINY", x + 4, y + 21, 0xFFB07A10.toInt(), fp)
    enemyCond.tag?.let { drawStatusTag(c, it, x + w - 4 - (it.length * 6 + 3), y + 19) }
}

internal fun PokemonBattleView.drawPlayerHUD(c: Canvas) {
    val x = 73; val y = 57; val w = 86; val h = 38
    woodPanel(c, x, y, w, h)
    nameRow(c, gs.player.name, gs.player.level, x + 4, x + w - 4, y + 4)
    PokemonSprites.drawText(c, "HP", x + 4, y + 13, INK_SOFT, fp)
    drawHPBar(c, x + 17, y + 14, w - 22, 4, gs.player.currentHp, gs.player.maxHp)
    val hp = "${gs.player.currentHp}/${gs.player.maxHp}"
    PokemonSprites.drawText(c, hp, x + w - 3 - hp.length * 6, y + 22, INK, fp)
    playerCond.tag?.let { drawStatusTag(c, it, x + 3, y + 20) }
    playerCond.stagesLabel?.let { PokemonSprites.drawText(c, it, x + 4, y + 30, 0xFF3F5E8C.toInt(), fp) }
}

/** Spodní panel: dřevěný rám s pergamenem přes celou šířku. */
internal fun PokemonBattleView.drawBottomUI(c: Canvas) {
    rectF(c, 0f, 96f, 160f, 144f, OUTLINE)
    woodPanel(c, 0, 96, 160, 48)
    zones.clear()
    if (partyMenu) { drawPartyMenu(c); return }
    when (gs.phase) {
        BattlePhase.MAIN_MENU, BattlePhase.INTRO -> drawMainMenu(c)
        BattlePhase.FIGHT_MENU                   -> drawFightMenu(c)
        BattlePhase.ITEM_MENU                    -> drawItemMenu(c)
        else                                     -> drawTextPanel(c)
    }
}

/** Řádky seznamů v nabídkách (11 px od sebe, aby se diakritika nedotýkala řádku nad ní). */
private val LIST_Y = intArrayOf(99, 110, 121, 133)

/** Tým: 2 sloupce × 3 řádky, bojující má šipku, omdlelí šedě. */
internal fun PokemonBattleView.drawPartyMenu(c: Canvas) {
    party.forEachIndexed { i, m ->
        val col = i / 3; val row = i % 3
        val x = 5 + col * 76; val y = LIST_Y[row]
        val alive = m.mon.currentHp > 0
        val color = if (alive) INK else 0xFFA8957A.toInt()
        if (i == partyIdx) PokemonSprites.drawText(c, ">", x, y, T_FIGHT, fp)
        PokemonSprites.drawText(c, "${m.mon.name.take(7)} Lv${m.mon.level}", x + 7, y, color, fp)
        // mini ukazatel HP
        val frac = m.mon.currentHp.toFloat() / m.mon.maxHp.coerceAtLeast(1)
        rectF(c, (x + 7).toFloat(), y + 7.5f, (x + 67).toFloat(), y + 8.5f, C_HP_BG)
        rectF(c, (x + 7).toFloat(), y + 7.5f, x + 7 + 60 * frac, y + 8.5f, if (frac > 0.5f) C_HP_G else if (frac > 0.2f) C_HP_Y else C_HP_R)
        zones.add(Zone(Rect(x - 1, y - 2, x + 74, y + 9)) { if (!busy) switchTo(i) })
    }
    if (!partyForced) drawBackTile(c) { partyMenu = false; showMain() }
    else PokemonSprites.drawText(c, "VYBER DALŠÍHO!", 5, LIST_Y[3], T_FIGHT, fp)
}

internal fun PokemonBattleView.drawMainMenu(c: Canvas) {
    PokemonSprites.drawText(c, "CO UDĚLÁ", 6, 105, INK_SOFT, fp)
    PokemonSprites.drawText(c, "${gs.player.name.take(11)}?", 6, 119, INK, fp)
    val w = 36; val h = 20
    val x0 = 84; val x1 = 121; val y0 = 99; val y1 = 121
    drawCommandTile(c, x0, y0, w, h, T_FIGHT, "ÚTOK", ICON_SWORD)
    drawCommandTile(c, x1, y0, w, h, T_TEAM, "TÝM", null, ball = true)
    drawCommandTile(c, x0, y1, w, h, T_BAG, "KAPSA", ICON_BAG)
    drawCommandTile(c, x1, y1, w, h, T_RUN, "ÚTĚK", ICON_RUN)
    zones.add(Zone(Rect(x0, y0, x0 + w, y0 + h)) { if (!busy) startFight() })
    zones.add(Zone(Rect(x1, y0, x1 + w, y0 + h)) { if (!busy) showPkmn()  })
    zones.add(Zone(Rect(x0, y1, x0 + w, y1 + h)) { if (!busy) startItem() })
    zones.add(Zone(Rect(x1, y1, x1 + w, y1 + h)) { if (!busy) doRun()    })
}

/** Útoky: 4 řádky (barva typu, český název, PP), vpravo kostka Zpět. */
internal fun PokemonBattleView.drawFightMenu(c: Canvas) {
    gs.player.moves.forEachIndexed { i, mv ->
        val top = 98 + i * 11
        if (i > 0) rectF(c, 4f, top - 0.5f, 121f, top.toFloat(), 0xFFDCC59C.toInt())
        val empty = mv.pp <= 0
        val tc = battleTypeColor(mv.type)
        rectF(c, 4f, top + 2.5f, 8f, top + 9.5f, mix(tc, OUTLINE, 0.55f))
        rectF(c, 4.5f, top + 3f, 7.5f, top + 9f, tc)
        rectF(c, 4.5f, top + 3f, 7.5f, top + 3.5f, mix(tc, CREAM, 0.45f))
        PokemonSprites.drawText(c, mv.label.take(MoveNames.MAX), 11, top + 3, if (empty) 0xFFA8957A.toInt() else INK, fp)
        val pp = "${mv.pp}/${mv.maxPp}"
        PokemonSprites.drawText(c, pp, 121 - pp.length * 6 + 1, top + 3, if (empty) C_HP_R else INK_SOFT, fp)
        zones.add(Zone(Rect(2, top, 122, top + 11)) { if (!busy) playerMove(i) })
    }
    val x = 124; val y = 99; val w = 33; val h = 42
    drawTile(c, x, y, w, h, T_RUN)
    val sh = mix(T_RUN, OUTLINE, 0.6f)
    drawIcon(c, ICON_BACK, x + 13, y + 11, CREAM, sh)
    shadowText(c, "ZPĚT", x + 5, y + 24, CREAM, sh)
    zones.add(Zone(Rect(x, y, x + w, y + h)) { if (!busy) showMain() })
}

internal fun PokemonBattleView.drawItemMenu(c: Canvas) {
    when (itemPage) {
        1 -> drawBallMenu(c)
        2 -> drawMedMenu(c)
        else -> drawItemCategories(c)
    }
}

internal fun PokemonBattleView.drawItemCategories(c: Canvas) {
    c.save(); c.translate(5f, (LIST_Y[0] - 1).toFloat()); c.scale(8f / 12f, 8f / 12f)
    cz.uhk.macroflow.pokemon.balls.BallSprites.draw(c, cz.uhk.macroflow.pokemon.balls.Makroball.MAKRO, 6f, 6f)
    c.restore()
    PokemonSprites.drawText(c, "MAKROBALLY", 16, LIST_Y[0], INK, fp)
    c.save(); c.translate(5f, (LIST_Y[1] - 1).toFloat()); c.scale(8f / 12f, 8f / 12f)
    cz.uhk.macroflow.pokemon.balls.BallSprites.drawPixels(c, cz.uhk.macroflow.pokemon.status.MedItem.MULTIVITAMIN.pixels, 12, 0f, 0f)
    c.restore()
    PokemonSprites.drawText(c, "LÉKÁRNIČKA", 16, LIST_Y[1], INK, fp)
    zones.add(Zone(Rect(2, LIST_Y[0] - 2, 158, LIST_Y[0] + 8)) { if (!busy) { itemPage = 1; invalidate() } })
    zones.add(Zone(Rect(2, LIST_Y[1] - 2, 158, LIST_Y[1] + 8)) { if (!busy) { itemPage = 2; invalidate() } })
    drawBackTile(c) { showMain() }
}

internal fun PokemonBattleView.drawBallMenu(c: Canvas) {
    // Počty se čtou z mezipaměti – dřív se sahalo do DB při každém překreslení
    cz.uhk.macroflow.pokemon.balls.Makroball.entries.forEachIndexed { i, b ->
        val y = LIST_Y[i.coerceAtMost(3)]
        val n = ballCounts[b] ?: 0
        c.save(); c.translate(5f, (y - 1).toFloat()); c.scale(8f / 12f, 8f / 12f)
        cz.uhk.macroflow.pokemon.balls.BallSprites.draw(c, b, 6f, 6f)
        c.restore()
        PokemonSprites.drawText(c, "${b.label.uppercase()} ×$n", 16, y, if (n > 0) INK else 0xFFA8957A.toInt(), fp)
        zones.add(Zone(Rect(2, y - 2, 120, y + 8)) { if (!busy && n > 0) throwBall(b) })
    }
    drawBackTile(c) { itemPage = 0; invalidate() }
}

/** Lékárnička: 2 sloupce × 3 řádky, šedě co nemáš. */
internal fun PokemonBattleView.drawMedMenu(c: Canvas) {
    cz.uhk.macroflow.pokemon.status.MedItem.entries.forEachIndexed { i, m ->
        val col = i / 3; val row = i % 3
        val x = 5 + col * 76; val y = LIST_Y[row]
        val n = medCounts[m] ?: 0
        c.save(); c.translate(x.toFloat(), (y - 1).toFloat()); c.scale(8f / 12f, 8f / 12f)
        cz.uhk.macroflow.pokemon.balls.BallSprites.drawPixels(c, m.pixels, 12, 0f, 0f)
        c.restore()
        PokemonSprites.drawText(c, "${m.short} ×$n", x + 10, y, if (n > 0) INK else 0xFFA8957A.toInt(), fp)
        zones.add(Zone(Rect(x - 1, y - 2, x + 74, y + 8)) { if (!busy && n > 0) useMed(m) })
    }
    drawBackTile(c) { itemPage = 0; invalidate() }
}

internal fun PokemonBattleView.drawTextPanel(c: Canvas) {
    PokemonSprites.drawText(c, gs.textLine1, 7, 105, INK, fp)
    if (gs.textLine2.isNotEmpty())
        PokemonSprites.drawText(c, gs.textLine2, 7, 119, INK, fp)
    if (gs.phase == BattlePhase.TEXT_WAIT && cursorOn) {
        rectF(c, 149f, 134f, 155f, 135f, T_FIGHT)
        rectF(c, 150f, 135f, 154f, 136f, T_FIGHT)
        rectF(c, 151f, 136f, 153f, 137f, T_FIGHT)
    }
}

internal fun PokemonBattleView.drawSprite(c: Canvas, px: IntArray, w: Int, h: Int, ox: Int, oy: Int) {
    if (px.isEmpty()) return
    for (i in 0 until minOf(px.size, w * h)) {
        val color = px[i]; if (color == Color.TRANSPARENT || color == 0) continue
        fp.color = color
        val col = i % w; val row = i / w
        c.drawRect((ox+col).toFloat(), (oy+row).toFloat(), (ox+col+1).toFloat(), (oy+row+1).toFloat(), fp)
    }
}

// ── Shiny: hvězdičkový efekt ─────────────────────────────────────────────
//
// Částice žijí v souřadnicích GB plátna relativně ke středu soupeře, kreslí se ale
// v rozlišení displeje (hladké hvězdy přes pixelové pozadí).

internal fun PokemonBattleView.now() = android.os.SystemClock.uptimeMillis()

/** Střed soupeře v GB souřadnicích (po doběhnutí intra). */
internal fun PokemonBattleView.enemyCenterGb(): PointF = PointF(112f + gs.introOffset * 100f, 54f - enemySpriteHeight() / 2f)

internal fun PokemonBattleView.ensureSparkleLoop() {
    if (!sparkleLoop) { sparkleLoop = true; handler.post(sparkleTick) }
}

/** Výbuch hvězd při odhalení shiny soupeře: dvě vlny + záblesk. Po doběhnutí se uvolní ovládání. */
internal fun PokemonBattleView.startShinyAnim() {
    val t = now()
    glowUntil = t + 700
    repeat(14) { i ->
        val a = Math.toRadians(i * (360.0 / 14) + Random.nextDouble(-8.0, 8.0))
        val v = 40f + Random.nextFloat() * 18f
        sparkles += Sparkle(0f, 0f, (cos(a) * v).toFloat(), (sin(a) * v).toFloat(), t, 900, 3.6f + Random.nextFloat() * 1.6f,
            if (i % 2 == 0) 220f else -220f, gold)
    }
    handler.postDelayed({
        val t2 = now()
        repeat(10) { i ->
            val a = Math.toRadians(i * 36.0 + 18.0)
            val v = 22f + Random.nextFloat() * 10f
            sparkles += Sparkle(0f, 0f, (cos(a) * v).toFloat(), (sin(a) * v).toFloat(), t2, 800, 2.6f, 160f, paleGold)
        }
    }, 260)
    nextTwinkleAt = t + 1500
    ensureSparkleLoop()
    performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
    handler.postDelayed({ busy = false; invalidate() }, 1100)
}

internal fun PokemonBattleView.spawnTwinkle(t: Long) {
    val half = enemySpriteHeight() / 2f
    repeat(2 + Random.nextInt(2)) { k ->
        sparkles += Sparkle(
            (Random.nextFloat() - 0.5f) * half * 1.6f, (Random.nextFloat() - 0.5f) * half * 1.8f,
            0f, 0f, t + k * 140L, 520, 2.4f + Random.nextFloat() * 1.2f, 90f, if (k == 0) gold else paleGold
        )
    }
}

/** Měkká zlatá záře za soupeřem – krátce při odhalení, pak jen jemně pulzuje. */
internal fun PokemonBattleView.drawShinyGlow(canvas: Canvas, cx: Float, cy: Float, h: Float) {
    val t = now()
    val burst = ((glowUntil - t).coerceAtLeast(0) / 700f)
    val pulse = 0.5f + 0.5f * sin(t / 420.0).toFloat()
    val alpha = (40 + 25 * pulse + 150 * burst).toInt().coerceIn(0, 255)
    val r = h * (0.75f + 0.35f * burst)
    glowPaint.shader = RadialGradient(cx, cy, r,
        intArrayOf(Color.argb(alpha, 255, 224, 130), Color.argb(0, 255, 224, 130)), null, Shader.TileMode.CLAMP)
    canvas.drawCircle(cx, cy, r, glowPaint)
}

internal fun PokemonBattleView.drawSparkles(canvas: Canvas) {
    if (sparkles.isEmpty() || !gsReady) return
    val sc = scale
    val t = now()
    val c = enemyCenterGb()
    for (sp in sparkles.toList()) {
        val age = t - sp.born
        if (age < 0) continue
        val p = (age / sp.life.toFloat()).coerceIn(0f, 1f)
        val sec = age / 1000f
        // Zpomalování letu (ease-out) a „nádech“ velikosti
        val travel = sec * (1f - 0.45f * p)
        val x = gbX(c.x + sp.x0 + sp.vx * travel)
        val y = gbY(c.y + sp.y0 + sp.vy * travel)
        val grow = sin(PI * p).toFloat()
        val r = sp.size * sc * (0.35f + 0.9f * grow)
        val a = (255 * (if (p < 0.15f) p / 0.15f else 1f - (p - 0.15f) / 0.85f)).toInt().coerceIn(0, 255)
        drawStar(canvas, x, y, r, sp.spin * sec, sp.color, a)
    }
}

/** Čtyřcípá hvězda s bílým středem. */
internal fun PokemonBattleView.drawStar(canvas: Canvas, x: Float, y: Float, r: Float, rotDeg: Float, color: Int, alpha: Int) {
    val k = 0.24f * r
    starPath.reset()
    starPath.moveTo(0f, -r); starPath.lineTo(k, -k); starPath.lineTo(r, 0f); starPath.lineTo(k, k)
    starPath.lineTo(0f, r); starPath.lineTo(-k, k); starPath.lineTo(-r, 0f); starPath.lineTo(-k, -k); starPath.close()
    canvas.save()
    canvas.translate(x, y); canvas.rotate(rotDeg)
    starPaint.color = color; starPaint.alpha = alpha
    canvas.drawPath(starPath, starPaint)
    starPaint.color = Color.WHITE; starPaint.alpha = alpha
    canvas.drawCircle(0f, 0f, k * 0.9f, starPaint)
    canvas.restore()
}

/** Ball + záře při otevření + hvězdičky po chycení; kreslí se nad soupeřem. */
internal fun PokemonBattleView.drawBallOverlay(canvas: Canvas) {
    if (!ballShown) return
    val sc = scale
    if (captureBeam > 0f) {
        val cx = gbX(ballCx); val cy = gbY(ballCy); val r = 22f * sc * (0.6f + 0.6f * captureBeam)
        beamPaint.shader = RadialGradient(cx, cy, r,
            intArrayOf(Color.argb((200 * captureBeam).toInt(), 255, 246, 216), Color.argb(0, 255, 246, 216)),
            null, Shader.TileMode.CLAMP)
        canvas.drawCircle(cx, cy, r, beamPaint)
    }
    canvas.save()
    canvas.translate(dstR.left, dstR.top)
    canvas.scale(sc, sc)
    cz.uhk.macroflow.pokemon.balls.BallSprites.draw(canvas, ball, ballCx, ballCy, ballRot, ballOpen, ballOpen / 15f)
    if (clickStars in 0f..1f) {
        // Tři hvězdičky vyletí z ballu = chyceno
        fp.color = 0xFFFFD54F.toInt()
        fp.alpha = ((1f - clickStars) * 255).toInt()
        for (i in -1..1) {
            val x = ballCx + i * 8f * (0.4f + clickStars)
            val y = ballCy - 8f - clickStars * 12f + kotlin.math.abs(i) * 3f
            canvas.drawRect(x - 2f, y - 0.5f, x + 2f, y + 0.5f, fp)
            canvas.drawRect(x - 0.5f, y - 2f, x + 0.5f, y + 2f, fp)
        }
        fp.alpha = 255
    }
    canvas.restore()
}

// ── Dovednosti a kořist (docs/adr/0034) ──
