package cz.uhk.macroflow.pokemon.cave

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.os.SystemClock
import android.view.View
import kotlin.math.abs
import kotlin.math.sin

/**
 * Živé Mlžné jezero (docs/adr/0122): nad hladinou se pomalu převalují cáry mlhy (z hranatých art pixelů, jako pixel art),
 * ráno (5–10 h) a večer (17–22 h) je mlha hustší a leze i na břeh; občas vyskočí ryba – oblouček nad vodou
 * a rozbíhající se kroužky. Kreslí se nad mapu, pod postavy (addGroundDecor).
 */
class LakeFxView(context: Context, private val scale: Int, private val thick: Boolean) : View(context) {
    private val s = scale.toFloat()
    private val paint = Paint().apply { isAntiAlias = false }
    private val t0 = SystemClock.uptimeMillis()
    private val W = MistyLake.MAP.artW
    private val H = MistyLake.MAP.artH

    /** Hladina začíná zhruba tady (tools/mapgen/gen_lake.py, shore). */
    private fun shore(x: Float) = 150 + 5 * sin(x / 17) + 3 * sin(x / 7 + 1)

    private fun cell(c: Canvas, x: Int, y: Int, w: Int, color: Int) {
        paint.color = color
        c.drawRect(x * s, y * s, (x + w) * s, (y + 1) * s, paint)
    }

    override fun onDraw(canvas: Canvas) {
        val t = (SystemClock.uptimeMillis() - t0) / 1000f
        // cáry mlhy: protáhlé vodorovné pásy, každý se pomalu sune a „dýchá“
        val n = if (thick) 22 else 12
        val topY = if (thick) 60 else 160
        for (i in 0 until n) {
            val h = (i * 2654435761L).toInt() ushr 1
            val y0 = topY + (h / 7) % (H - topY - 10)
            val len = 18 + h % 34
            val speed = 1.5f + (h % 5) * 0.6f
            val dir = if (h % 2 == 0) 1 else -1
            val cx = ((h % (W + 60)) + dir * t * speed).mod((W + 60).toFloat()) - 30
            val breath = 0.65f + 0.35f * sin(t * 0.4f + i)
            val baseA = (if (thick) 70 else 46) * breath * (if (y0 < 150) 0.7f else 1f)
            for (row in 0 until 3) {                          // tři řádky: střed nejhustší, okraje kratší
                val rl = if (row == 1) len else len * 2 / 3
                val a = (baseA * if (row == 1) 1f else 0.55f).toInt().coerceIn(0, 255)
                val x = (cx - rl / 2 + (row - 1) * 3).toInt()
                // okraje cáru dithrované po 2 px, ať nemá rovný konec
                cell(canvas, x + 2, y0 + row, rl - 4, (a shl 24) or 0xDCE2E8)
                cell(canvas, x, y0 + row, 1, ((a / 2) shl 24) or 0xDCE2E8)
                cell(canvas, x + rl - 1, y0 + row, 1, ((a / 2) shl 24) or 0xDCE2E8)
            }
        }
        // skákající ryba: každých ~7 s jinde na vodě
        val period = 7f
        val k = (t / period).toInt()
        val ph = (t % period) / period
        val hx = ((k * 7919) % (W - 40)) + 20f
        val hy = shore(hx) + 30 + (k * 31) % 90
        if (hx !in 86f..124f) {                                // ne pod molem
            if (ph < 0.12f) {                                  // oblouček ryby nad hladinou
                val p = ph / 0.12f
                val fx = (hx - 4 + p * 8).toInt()
                val fy = (hy - sin(p * Math.PI).toFloat() * 5).toInt()
                cell(canvas, fx, fy, 2, 0xFFB8C4C8.toInt())
                cell(canvas, fx + 2, fy, 1, 0xFF6E8088.toInt())
                cell(canvas, fx - 1, fy + 1, 1, 0xC0D8E4E8.toInt())
            }
            if (ph in 0.1f..0.6f) {                            // kroužky po dopadu
                val p = (ph - 0.1f) / 0.5f
                val r = 1.5f + p * 8f
                val a = ((1 - p) * 170).toInt()
                for (sgm in 0 until 16) {
                    val ang = sgm / 16f * 2 * Math.PI
                    val x = (hx + 4 + Math.cos(ang) * r).toInt()
                    val y = (hy + Math.sin(ang) * r * 0.45).toInt()
                    if (abs(y - hy) <= r) cell(canvas, x, y, 1, (a shl 24) or 0xD2ECF4)
                }
            }
        }
        postInvalidateDelayed(90)
    }
}
