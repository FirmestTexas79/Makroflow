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
    /** Barva vzácnosti čekajícího nálezu (záře kolem kosti). */
    var findColor: Int = 0xFFF2B43A.toInt()

    private val start = System.currentTimeMillis()
    private val p = Paint().apply { isAntiAlias = false }

    val wantedWidth: Int get() = (40 * k).toInt()
    val wantedHeight: Int get() = (44 * k).toInt()
    /** Kam v pohledu připadá střed sondy (art px). */
    val centerX = 20f
    val centerY = 26f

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
                // přerušovaný kruh, pomalu se otáčí; otazník na kolíku
                val pulse = 0.5f + 0.5f * sin(t * 2.4f)
                for (s in 0 until 28) {
                    if (s % 2 == 1) continue
                    val a = s / 28.0 * 2 * Math.PI + t * 0.3
                    px(c, cx + (cos(a) * 15).toFloat(), cy + (sin(a) * 9).toFloat(), Color.argb((120 + 100 * pulse).toInt(), 255, 236, 180))
                }
                px(c, cx, cy - 10, 0xFF5E3C22.toInt(), 1f, 10f)
                val q = listOf(0 to 0, 1 to 0, 2 to 1, 2 to 2, 1 to 3, 1 to 5)
                for ((dx, dy) in q) px(c, cx - 1 + dx, cy - 18 + dy, 0xFFFFE6A0.toInt())
                postInvalidateDelayed(90)
                return
            }
            State.REVEALED -> Unit
        }
        val wood = 0xFF6E4A2E.toInt(); val woodL = 0xFF9A6C44.toInt(); val red = 0xFFC8443A.toInt(); val str = 0xFFEEDCB0.toInt()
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
        // kopání: písek odlétá z jámy obloukem
        if (digging) {
            for (i in 0 until 5) {
                val ph = ((t * 1.3f + i / 5f) % 1f)
                val x = cx + 2 + ph * 10 * (if (i % 2 == 0) 1 else -1)
                val y = cy - 2 - sin(ph * Math.PI).toFloat() * 7
                px(c, x, y, Color.argb(((1 - ph) * 230).toInt(), 240, 196, 144))
            }
        }
        // čekající nález: kost s fajfkou se vznáší nad sondou
        if (hasFind) {
            val bob = sin(t * 3f) * 1.4f
            val by = cy - 19 + bob
            val glow = (100 + 80 * sin(t * 4f)).toInt()
            for (y in -5..5) for (x in -8..8) if (x * x / 64f + y * y / 25f <= 1f && (x + y) % 2 == 0)
                px(c, cx + x, by + y, Color.argb(glow / 3, Color.red(findColor), Color.green(findColor), Color.blue(findColor)))
            val bone = 0xFFF4ECD8.toInt(); val boneD = 0xFFB4A48A.toInt(); val out = 0xFF2A1A14.toInt()
            // kost: obrys, pak tělo (dřík + dvě kulaté hlavice na každém konci)
            val shape = HashSet<Pair<Int, Int>>()
            for (x in -4..4) { shape += x to 0; shape += x to 1 }
            for ((ex, ey) in listOf(-5 to -1, -5 to 2, 5 to -1, 5 to 2)) for (dy in 0..1) for (dx in 0..1) shape += (ex + dx - (if (ex < 0) 1 else 0)) to (ey + dy - (if (ey < 0) 0 else 1))
            for ((x, y) in shape) for ((dx, dy) in listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1))
                if ((x + dx) to (y + dy) !in shape) px(c, cx + x + dx, by + y + dy, out)
            for ((x, y) in shape) px(c, cx + x, by + y, if (y >= 1) boneD else bone)
            // zelená fajfka v kroužku
            val gx = cx + 6; val gy = by - 7
            for (y in -3..3) for (x in -3..3) if (x * x + y * y <= 10) px(c, gx + x, gy + y, if (x * x + y * y >= 7) out else 0xFF4CAF50.toInt())
            for ((dx, dy) in listOf(-2 to 0, -1 to 1, 0 to 0, 1 to -1, 2 to -2)) px(c, gx + dx, gy + dy, Color.WHITE)
        }
        postInvalidateDelayed(if (digging || hasFind) 70 else 400)
    }
}
