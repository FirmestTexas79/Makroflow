package cz.uhk.macroflow.pokemon.cave

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.os.SystemClock
import android.view.View
import kotlin.math.cos
import kotlin.math.sin

/**
 * Živá Písečná hrobka (docs/adr/0123): přes písek fouká vítr – zrnka letí v dlouhých pruzích, občas se zvedne
 * malý prachový vír, který se točí a putuje po mapě, a štěrbinou nahoře padá teplé světlo s poletujícím prachem.
 */
class TombFxView(context: Context, private val scale: Int) : View(context) {
    private val s = scale.toFloat()
    private val paint = Paint()
    private val t0 = SystemClock.uptimeMillis()
    private val W = SandTomb.MAP.artW
    private val H = SandTomb.MAP.artH

    private fun cell(c: Canvas, x: Float, y: Float, color: Int, w: Int = 1) {
        paint.color = color
        c.drawRect(x.toInt() * s, y.toInt() * s, (x.toInt() + w) * s, (y.toInt() + 1) * s, paint)
    }

    override fun onDraw(canvas: Canvas) {
        val t = (SystemClock.uptimeMillis() - t0) / 1000f
        // zrnka písku ve větru
        for (i in 0 until 70) {
            val h = (i * 2654435761L).toInt() ushr 1
            val y = 40 + (h / 13) % (H - 60)
            val speed = 22f + h % 26
            val x = ((h % W) + t * speed) % (W + 30) - 15
            val len = 1 + h % 3
            cell(canvas, x, y.toFloat(), if (h % 3 == 0) 0x80FFE2B0.toInt() else 0x55F0C890, len)
        }
        // prachový vír: každých 14 s jinde, točí se a putuje doprava
        val per = 14f
        val k = (t / per).toInt(); val ph = (t % per) / per
        if (ph < 0.6f) {
            val bx = (((k * 97) % (W - 80)) + 30) + ph * 60
            val by = (((k * 211) % (H - 200)) + 120).toFloat()
            val a = (sin(ph / 0.6f * Math.PI) * 150).toInt()
            for (j in 0 until 26) {
                val hh = j / 26f
                val r = 2 + hh * 7
                val ang = t * 9 + j * 0.9
                cell(canvas, (bx + cos(ang) * r).toFloat(), by - hh * 22 + (sin(ang) * r * 0.3).toFloat(), (a shl 24) or 0xF2CE98)
            }
        }
        // prach ve světle pod štěrbinou
        for (i in 0 until 12) {
            val life = (t * 0.25f + i / 12f) % 1f
            val x = 152 + (i * 7) % 16 + sin(t + i) * 2
            val y = 30 + life * 26
            cell(canvas, x, y, (((1 - life) * 140).toInt() shl 24) or 0xFFF0D0)
        }
        postInvalidateDelayed(70)
    }
}
