package cz.uhk.macroflow.pokemon.cave

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.os.SystemClock
import android.view.View
import kotlin.math.cos
import kotlin.math.sin

/**
 * Živé přízemí Charmirřiny věže (docs/adr/0129): v kotli bublá tyrkysová hladina a stoupá z něj růžovo-tyrkysová pára
 * do klobouku, svíce blikají (plamen poskočí, kolem řídká svatozář z art pixelů), v měsíčním světle z okna se vznáší
 * prach a za oknem občas přeletí bludička. Kreslí se nad mapu, pod postavy (addGroundDecor).
 */
class AlchTowerFxView(context: Context, private val scale: Int) : View(context) {
    private val s = scale.toFloat()
    private val paint = Paint().apply { isAntiAlias = false }
    private val t0 = SystemClock.uptimeMillis()

    private fun cell(c: Canvas, x: Int, y: Int, w: Int, h: Int, color: Int) {
        paint.color = color
        c.drawRect(x * s, y * s, (x + w) * s, (y + h) * s, paint)
    }

    private fun argb(a: Float, rgb: Int) = ((a * 255).toInt().coerceIn(0, 255) shl 24) or rgb

    override fun onDraw(canvas: Canvas) {
        val t = (SystemClock.uptimeMillis() - t0) / 1000f
        val (kx, ky) = AlchTower.CAULDRON
        // bubliny na hladině: naskočí, nafouknou se a prasknou
        for (k in 0 until 5) {
            val ph = (t * 0.9f + k * 0.37f) % 1f
            val h = (k * 2654435761L).toInt() ushr 1
            val x = kx - 11 + (h % 22) + if (k % 2 == 0) (sin(t + k) * 2).toInt() else 0
            val y = ky - 2 + (h / 23) % 4
            if (ph < 0.75f) {
                val r = if (ph < 0.35f) 1 else 2
                cell(canvas, x, y - r + 1, r, r, argb(0.9f, 0xA6FFEC))
                if (r == 2) cell(canvas, x, y - 1, 1, 1, argb(1f, 0xEAFFF8))
            } else cell(canvas, x - 1, y - 1, 1, 1, argb((1 - ph) * 3f, 0xEAFFF8))      // prasknutí
        }
        // pára: hranaté obláčky stoupají do klobouku a mizí v něm
        for (k in 0 until 8) {
            val p = (t * 0.28f + k / 8f) % 1f
            val x = (kx + sin(t * 0.9f + k * 1.9f) * (3 + p * 5)).toInt()
            val y = (ky - 4 - p * 22).toInt()
            val size = 1 + (p * 3).toInt()
            val col = if (k % 2 == 0) 0xF2A8DC else 0x9EF0DC
            cell(canvas, x - size / 2, y - size / 2, size, size, argb(0.45f * (1 - p), col))
        }
        // svíce: plamen poskočí, kolem řídká svatozář
        AlchTower.CANDLES.forEachIndexed { i, (fx, fy) ->
            val f = 0.7f + 0.3f * sin(t * (7f + i) + i * 1.3f) * sin(t * 3.1f + i)
            val jump = if (sin(t * 5f + i * 2.2f) > 0.6f) 1 else 0
            cell(canvas, fx, fy - jump, 1, 1, argb(f, 0xFFF2C0))
            for ((dx, dy) in listOf(-2 to 0, 2 to 0, 0 to -2, -1 to -1, 1 to -1, -1 to 1, 1 to 1, 0 to 2))
                cell(canvas, fx + dx, fy + dy, 1, 1, argb(0.22f * f, 0xFFC068))
        }
        // prach v měsíčním světle pod oknem
        val (wx, wy, ww) = AlchTower.WINDOW
        for (k in 0 until 12) {
            val h = (k * 40503L + 7).toInt() and 0x7FFFFFFF
            val p = (t * 0.03f + k / 12f) % 1f
            val x = wx + (h % ww) + (sin(t * 0.4f + k) * 3).toInt() - (p * 6).toInt()
            val y = wy + 44 + (p * 60).toInt()
            val b = (sin(t * 1.7f + k * 2f) + 1) / 2
            cell(canvas, x, y, 1, 1, argb(0.35f * b * (1 - p), 0xD8E0FF))
        }
        // za oknem občas přeletí bludička
        val wp = (t * 0.07f) % 1f
        if (wp < 0.35f) {
            val q = wp / 0.35f
            val x = wx + 1 + (q * (ww - 3)).toInt(); val y = wy + 26 + (sin(q * 9f) * 3).toInt()
            cell(canvas, x, y, 1, 1, argb(0.9f * sin(q * Math.PI.toFloat()), 0x7EF0D8))
        }
        postInvalidateDelayed(80)
    }
}
