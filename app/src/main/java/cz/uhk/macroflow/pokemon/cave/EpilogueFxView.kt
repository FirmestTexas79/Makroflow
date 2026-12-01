package cz.uhk.macroflow.pokemon.cave

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.os.SystemClock
import android.view.View
import kotlin.math.sin

/**
 * Proměna světa po konci hry (docs/adr/0132), kreslená v art pixelech přes mapu:
 *  [Mode.PETALS] Den kvetení – snášejí se bílé a růžové okvětní lístky, [flowers] = bílé květy na zemi (Svah bezejmenných);
 *  [Mode.LUMEN] Poslední přání – stoupají modré jiskry Lumenců;
 *  [Mode.DAWN] Probuzení – ve Městě se vznáší zlatavý ranní prach.
 */
class EpilogueFxView(
    context: Context, private val scale: Int, private val artW: Int, private val artH: Int,
    private val mode: Mode, private val flowers: List<Pair<Int, Int>> = emptyList()
) : View(context) {
    enum class Mode { PETALS, LUMEN, DAWN }

    private val s = scale.toFloat()
    private val paint = Paint().apply { isAntiAlias = false }
    private val t0 = SystemClock.uptimeMillis()
    private val n = (artW * artH / 900).coerceIn(14, 70)

    private fun cell(c: Canvas, x: Int, y: Int, color: Int) { paint.color = color; c.drawRect(x * s, y * s, (x + 1) * s, (y + 1) * s, paint) }
    private fun h(i: Int, k: Int): Float = (((i * 73856093) xor (k * 19349663)) and 0xFFFF) / 65535f

    override fun onDraw(canvas: Canvas) {
        val t = (SystemClock.uptimeMillis() - t0) / 1000f
        for ((fx, fy) in flowers) {                                          // bílé květy na Svahu
            cell(canvas, fx, fy, 0xFF3A6A2A.toInt()); cell(canvas, fx, fy - 1, 0xFF4E8A38.toInt())
            for ((dx, dy) in listOf(-1 to -2, 1 to -2, 0 to -3, 0 to -1)) cell(canvas, fx + dx, fy + dy, 0xFFF4F4EC.toInt())
            cell(canvas, fx, fy - 2, 0xFFF4D860.toInt())
        }
        when (mode) {
            Mode.PETALS -> for (i in 0 until n) {
                val sp = 8f + h(i, 1) * 10f
                val y = ((h(i, 2) * artH + t * sp) % (artH + 10f)) - 5f
                val x = (h(i, 3) * artW + sin(t * 0.9f + i) * 6f + t * 3f) % artW
                val pink = i % 3 == 0
                cell(canvas, x.toInt(), y.toInt(), if (pink) 0xFFF2B0C8.toInt() else 0xFFFFF6FA.toInt())
                if ((t * 3 + i).toInt() % 2 == 0) cell(canvas, x.toInt() + 1, y.toInt(), if (pink) 0xFFD890AC.toInt() else 0xFFE8D8E0.toInt())
            }
            Mode.LUMEN -> for (i in 0 until n * 2 / 3) {
                val sp = 4f + h(i, 4) * 6f
                val y = artH - ((h(i, 5) * artH + t * sp) % (artH + 10f)) + 5f
                val x = h(i, 6) * artW + sin(t * 0.7f + i * 1.3f) * 4f
                val tw = (sin(t * 3f + i * 2.1f) + 1f) / 2f
                val a = (110 + tw * 145).toInt() shl 24
                cell(canvas, x.toInt(), y.toInt(), a or 0x8AB0FF)
                if (tw > 0.7f) { cell(canvas, x.toInt() + 1, y.toInt(), (70 shl 24) or 0x8AB0FF); cell(canvas, x.toInt(), y.toInt() - 1, (70 shl 24) or 0xE0ECFF) }
            }
            Mode.DAWN -> for (i in 0 until n / 2) {
                val x = h(i, 7) * artW + sin(t * 0.3f + i) * 8f
                val y = h(i, 8) * artH + sin(t * 0.25f + i * 0.7f) * 6f
                val a = ((sin(t * 0.8f + i) + 1f) / 2f * 160).toInt() shl 24
                cell(canvas, x.toInt(), y.toInt(), a or 0xFFE0A0)
            }
        }
        postInvalidateDelayed(70)
    }
}
