package cz.uhk.macroflow.pokemon.cave

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.os.SystemClock
import android.view.View
import kotlin.math.cos
import kotlin.math.sin

/**
 * Živá Bludná bažina (docs/adr/0125): nad tůněmi tančí bludičky (modrozelená a růžová světla se svatozáří z art pixelů,
 * občas zhasnou a rozsvítí se jinde), v trávě blikají světlušky, z komína věže stoupá růžovo-tyrkysový dým a okna věže
 * dýchají světlem. Kreslí se nad mapu, pod postavy (addGroundDecor).
 */
class SwampFxView(context: Context, private val scale: Int) : View(context) {
    private val s = scale.toFloat()
    private val paint = Paint().apply { isAntiAlias = false }
    private val t0 = SystemClock.uptimeMillis()

    private fun cell(c: Canvas, x: Int, y: Int, w: Int, h: Int, color: Int) {
        paint.color = color
        c.drawRect(x * s, y * s, (x + w) * s, (y + h) * s, paint)
    }

    /** Bludička: jádro 2 × 2, kolem řidší svatozář po pixelech (bez vyhlazení). */
    private fun wisp(c: Canvas, x: Int, y: Int, core: Int, halo: Int, a: Float) {
        val ah = (90 * a).toInt().coerceIn(0, 255); val ac = (255 * a).toInt().coerceIn(0, 255)
        for ((dx, dy) in listOf(-2 to 0, 3 to 0, 0 to -2, 0 to 3, 1 to -2, 1 to 3, -2 to 1, 3 to 1, -1 to -1, 2 to -1, -1 to 2, 2 to 2))
            cell(c, x + dx, y + dy, 1, 1, (ah shl 24) or halo)
        cell(c, x, y, 2, 2, (ac shl 24) or core)
        cell(c, x, y, 1, 1, (ac shl 24) or 0xFFFFFF)
    }

    override fun onDraw(canvas: Canvas) {
        val t = (SystemClock.uptimeMillis() - t0) / 1000f
        // bludičky: kolem středů tůní, každá po své lissajousově dráze, pomalu zhasíná a rozsvěcí se
        val pools = listOf(Triple(126f, 86f, 30f), Triple(14f, 168f, 18f), Triple(30f, 290f, 20f), Triple(150f, 226f, 14f))
        var i = 0
        for ((cx, cy, r) in pools) {
            val n = if (r > 25) 4 else 2
            for (k in 0 until n) {
                val ph = i * 1.7f
                val x = cx + cos(t * (0.23f + 0.05f * k) + ph) * r * 0.8f + sin(t * 0.61f + ph * 2) * 4
                val y = cy + sin(t * (0.31f + 0.04f * k) + ph) * r * 0.35f - 6 + sin(t * 2.2f + ph) * 1.5f
                val life = (sin(t * 0.5f + ph * 3) + 1) / 2                  // zhasíná a rozsvěcí se
                val a = (life * 1.4f - 0.2f).coerceIn(0f, 1f) * (0.75f + 0.25f * sin(t * 9f + ph))
                if (a > 0.05f) {
                    if (i % 3 == 2) wisp(canvas, x.toInt(), y.toInt(), 0xFFC8F0, 0xE070D0, a)
                    else wisp(canvas, x.toInt(), y.toInt(), 0xB8FFE8, 0x4ED8B8, a)
                    // odraz na hladině
                    cell(canvas, x.toInt(), (y + 9).toInt(), 2, 1, ((60 * a).toInt() shl 24) or 0x7EE8D0)
                }
                i++
            }
        }
        // světlušky v trávě
        for (k in 0 until 14) {
            val h = (k * 2654435761L).toInt() ushr 1
            val x = (h % 150) + 5 + (sin(t * 0.7f + k) * 6).toInt()
            val y = ((h / 151) % 290) + 20 + (cos(t * 0.5f + k * 1.3f) * 4).toInt()
            val b = sin(t * (1.5f + (h % 7) * 0.3f) + k)
            if (b > 0.3f) cell(canvas, x, y, 1, 1, (((b - 0.3f) / 0.7f * 255).toInt().coerceIn(0, 255) shl 24) or 0xE8FF90)
        }
        // dým z komína: hranaté obláčky, střídavě růžové a tyrkysové, stoupají a rostou
        val (chx, chy) = Swamp.CHIMNEY
        for (k in 0 until 6) {
            val p = (t * 0.22f + k / 6f) % 1f
            val x = (chx + sin(t * 0.8f + k * 2f) * 3 + p * 10).toInt()
            val y = (chy - p * 46).toInt()
            val size = 1 + (p * 4).toInt()
            val col = if (k % 2 == 0) 0xE8A8E0 else 0x9EE8D8
            cell(canvas, x - size / 2, y - size / 2, size, size, ((110 * (1 - p)).toInt() shl 24) or col)
        }
        // okna věže dýchají
        Swamp.WINDOWS.forEachIndexed { j, (wx, wy) ->
            val a = (40 + 30 * sin(t * 1.3f + j * 2f)).toInt()
            cell(canvas, wx - 3, wy - 5, 7, 10, (a shl 24) or (if (j == 0) 0xC890FF else 0x7EF0D8))
        }
        postInvalidateDelayed(80)
    }
}
