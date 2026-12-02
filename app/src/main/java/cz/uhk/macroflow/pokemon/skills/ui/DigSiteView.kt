package cz.uhk.macroflow.pokemon.skills.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.View
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Naleziště v Písečné hrobce (Archeologie, docs/adr/0123), kreslí se v art pixelech (k = velikost art pixelu):
 * - **odkryté**: čtyři kolíky s rudou špičkou, napnutý provázek a vykopaná sonda s hromádkou písku,
 *   když se tu kope, z jámy odlétá písek;
 * - **čeká nález**: nad sondou se vznáší kost se zelenou fajfkou a třpytí se;
 * - **cíl prospektorování**: přerušovaný kruh v písku s otazníkem – tady někde něco je.
 * Střed pohledu (20, 26) = střed sondy.
 */
class DigSiteView(ctx: Context, private val k: Float) : View(ctx) {
    enum class State { HIDDEN, PROSPECT, REVEALED }

    var state = State.HIDDEN
        set(v) { field = v; visibility = if (v == State.HIDDEN) GONE else VISIBLE; invalidate() }
    var digging = false
        set(v) { field = v; invalidate() }
    var hasFind = false
        set(v) { field = v; invalidate() }
    /** Barva naleziště (paleta lahviček, DigSites.colors): kolíky, provázek, praporek a otazník – každé naleziště jinak. */
    var siteColor: IntArray = intArrayOf(0xFF7A2E1E.toInt(), 0xFFC8443A.toInt(), 0xFFEEDCB0.toInt(), 0xFFFFFFFF.toInt())
        set(v) { field = v; invalidate() }

    private val start = System.currentTimeMillis()
    private val p = Paint().apply { isAntiAlias = false }

    val wantedWidth: Int get() = (40 * k).toInt()
    val wantedHeight: Int get() = (54 * k).toInt()
    /** Kam v pohledu připadá střed sondy (art px); nad ní je rezerva, aby se vznášející se nález neořízl. */
    val centerX = 20f
    val centerY = 36f


    private fun px(c: Canvas, x: Float, y: Float, col: Int, w: Float = 1f, h: Float = 1f) {
        p.color = col
        val gx = Math.round(x) * k; val gy = Math.round(y) * k
        c.drawRect(gx, gy, gx + w * k, gy + h * k, p)
    }

    override fun onDraw(c: Canvas) {
        val t = (System.currentTimeMillis() - start) / 1000f
        val cx = centerX; val cy = centerY
        when (state) {
            State.HIDDEN -> return
            State.PROSPECT -> {
                // přerušovaný kruh (tmavý stín + světlé čárky, ať je vidět na písku), pomalu se otáčí; uvnitř pulzuje záře
                val pulse = 0.5f + 0.5f * sin(t * 2.4f)
                for (y in -7..7) for (x in -14..14) if (x * x / 196f + y * y / 49f <= 1f && (x + y) % 2 == 0)
                    px(c, cx + x, cy + y, Color.argb((30 + 50 * pulse).toInt(), 255, 236, 160))
                for (s in 0 until 32) {
                    if (s % 4 >= 2) continue
                    val a = s / 32.0 * 2 * Math.PI + t * 0.3
                    val x = cx + (cos(a) * 16).toFloat(); val y = cy + (sin(a) * 9).toFloat()
                    px(c, x, y + 1, 0xAA4A2412.toInt(), 2f, 1f)
                    px(c, x, y, Color.argb((190 + 65 * pulse).toInt(), 255, 244, 210), 2f, 1f)
                }
                // kolík s cedulkou a velkým otazníkem, cedulka se lehce pohupuje
                val bob = Math.round(sin(t * 2f) * 0.8f).toFloat()
                px(c, cx, cy - 13, 0xFF3A2414.toInt(), 2f, 13f)
                px(c, cx + 2, cy - 13, 0x66000000, 1f, 13f)
                val bx = cx - 5; val by = cy - 25 + bob
                px(c, bx - 1, by - 1, 0xFF2A1A0E.toInt(), 13f, 12f)
                px(c, bx, by, 0xFFF4E2B4.toInt(), 11f, 10f)
                val q = listOf(1 to 0, 2 to 0, 3 to 0, 0 to 1, 4 to 1, 4 to 2, 3 to 3, 2 to 4, 2 to 5, 2 to 7)
                for ((dx, dy) in q) px(c, bx + 3 + dx, by + 1 + dy, siteColor[0])
                postInvalidateDelayed(90)
                return
            }
            State.REVEALED -> Unit
        }
        val wood = 0xFF6E4A2E.toInt(); val woodL = 0xFF9A6C44.toInt(); val red = siteColor[1]; val str = siteColor[2]
        // sonda: tmavá jáma s nasvíceným spodním okrajem
        for (y in -4..4) for (x in -8..8) {
            val d = (x * x) / 64f + (y * y) / 16f
            if (d > 1f) continue
            val col = when {
                d > 0.78f && y > 0 -> 0xFFE2A468.toInt()
                d > 0.78f -> 0xFF8A4A2A.toInt()
                y < -1 -> 0xFF5A2E1C.toInt()
                else -> 0xFF6E3A22.toInt()
            }
            px(c, cx + x, cy + y, col)
        }
        // hromádka vykopaného písku vpravo
        for (y in 0..3) for (x in 0..(6 - y * 2)) px(c, cx + 9 + x + y, cy + 1 - y, if (y == 3 || x == 0) 0xFFF0C490.toInt() else 0xFFD89658.toInt())
        // provázek a kolíky
        val l = cx - 12; val r = cx + 11; val tY = cy - 8; val bY = cy + 7
        for (x in l.toInt()..r.toInt()) { px(c, x.toFloat(), tY, str); px(c, x.toFloat(), bY, str) }
        for (y in tY.toInt()..bY.toInt()) { px(c, l, y.toFloat(), str); px(c, r, y.toFloat(), str) }
        for ((x, y) in listOf(l to tY, r to tY, l to bY, r to bY)) {
            px(c, x, y - 3, red); px(c, x, y - 2, woodL); px(c, x, y - 1, wood); px(c, x, y, wood); px(c, x + 1, y, 0x66000000)
        }
        // praporek v barvě naleziště na levém zadním kolíku (vlaje)
        val wave = if (sin(t * 4f) > 0f) 1f else 0f
        px(c, l, tY - 9, wood, 1f, 6f)
        for (fy in 0..3) for (fx in 0..(4 - fy)) px(c, l + 1 + fx, tY - 9 + fy + (if (fx >= 2) wave else 0f), if (fy == 0) siteColor[2] else if (fy == 3 || fx == 4 - fy) siteColor[0] else siteColor[1])
        // kopání: písek odlétá z jámy obloukem
        if (digging) {
            for (i in 0 until 5) {
                val ph = ((t * 1.3f + i / 5f) % 1f)
                val x = cx + 2 + ph * 10 * (if (i % 2 == 0) 1 else -1)
                val y = cy - 2 - sin(ph * Math.PI).toFloat() * 7
                px(c, x, y, Color.argb(((1 - ph) * 230).toInt(), 240, 196, 144))
            }
        }
        // čekající nález: kost se vznáší nad sondou, vzácnost neprozradí
        if (hasFind) {
            val bob = sin(t * 3f) * 1.4f
            val by = cy - 19 + bob
            val glow = (100 + 80 * sin(t * 4f)).toInt()
            for (y in -5..5) for (x in -8..8) if (x * x / 64f + y * y / 25f <= 1f && (x + y) % 2 == 0)
                px(c, cx + x, by + y, Color.argb(glow / 3, 255, 214, 120))
            val bone = 0xFFF4ECD8.toInt(); val boneD = 0xFFB4A48A.toInt(); val out = 0xFF2A1A14.toInt()
            // kost: obrys, pak tělo (dřík + dvě kulaté hlavice na každém konci)
            val shape = HashSet<Pair<Int, Int>>()
            for (x in -4..4) { shape += x to 0; shape += x to 1 }
            for ((ex, ey) in listOf(-5 to -1, -5 to 2, 5 to -1, 5 to 2)) for (dy in 0..1) for (dx in 0..1) shape += (ex + dx - (if (ex < 0) 1 else 0)) to (ey + dy - (if (ey < 0) 0 else 1))
            for ((x, y) in shape) for ((dx, dy) in listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1))
                if ((x + dx) to (y + dy) !in shape) px(c, cx + x + dx, by + y + dy, out)
            for ((x, y) in shape) px(c, cx + x, by + y, if (y >= 1) boneD else bone)
            // vzácnost je tajemství až do vykopání (docs/adr/0142): zlatý otazník na bronzovém štítku, kolem jiskra
            val gx = cx + 7; val gy = by - 8
            val rim = 0xFF7A4A1E.toInt(); val plate = 0xFF3A2414.toInt(); val gold = 0xFFF4C43A.toInt(); val goldL = 0xFFFFF0A0.toInt(); val goldD = 0xFFB0701A.toInt()
            for (y in -6..6) for (x in -5..5) {
                val corner = abs(x) == 5 && abs(y) >= 5 || abs(x) >= 4 && abs(y) == 6
                if (corner) continue
                val edge = abs(x) == 5 || abs(y) == 6 || (abs(x) == 4 && abs(y) == 5)
                px(c, gx + x, gy + y, if (edge) out else if (abs(x) == 4 || abs(y) == 5) rim else plate)
            }
            px(c, gx - 3, gy - 4, 0xFFA86E34.toInt(), 2f, 1f)                                          // odlesk hrany štítku
            // tučný otazník (tahy 2 px): světlá horní hrana, tmavší pravá strana tahu
            val glyph = listOf(".XXXX.", "XX..XX", "....XX", "...XX.", "..XX..", "..XX..", "......", "..XX..", "..XX..")
            glyph.forEachIndexed { y, row -> row.forEachIndexed { x, ch ->
                if (ch == 'X') {
                    val rightEdge = x + 1 >= row.length || row[x + 1] != 'X'
                    px(c, gx - 3 + x, gy - 4 + y, if (y == 0) goldL else if (rightEdge) goldD else gold)
                }
            } }
            // jiskra obíhá štítek
            val a = t * 2.2
            val sx = gx + (cos(a) * 8).toFloat(); val sy = gy + (sin(a) * 9).toFloat()
            val tw = Color.argb(glow + 60, 255, 240, 170)
            px(c, sx, sy, tw); px(c, sx - 1, sy, Color.argb(glow / 2, 255, 224, 140)); px(c, sx + 1, sy, Color.argb(glow / 2, 255, 224, 140))
            px(c, sx, sy - 1, Color.argb(glow / 2, 255, 224, 140)); px(c, sx, sy + 1, Color.argb(glow / 2, 255, 224, 140))
        }
        postInvalidateDelayed(if (digging || hasFind) 70 else 400)
    }
}
