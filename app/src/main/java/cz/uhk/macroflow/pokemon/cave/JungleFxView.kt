package cz.uhk.macroflow.pokemon.cave

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.os.SystemClock
import android.view.View
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Živé detaily Pralesa Prastarého (docs/adr/0153) přes celý svět mapy, v art pixelech: padající listí, motýli na
 * mýtinách, dým z ohniště u chýše, proudící vodopád, odlesky na řece a pyl ve skvrnách slunce.
 */
class JungleFxView(context: Context, private val scale: Int) : View(context) {
    private val s = scale.toFloat()
    private val paint = Paint()
    private val t0 = SystemClock.uptimeMillis()
    private val W = AncientJungle.MAP.artW
    private val H = AncientJungle.MAP.artH

    private fun cell(c: Canvas, x: Float, y: Float, color: Int, w: Int = 1, h: Int = 1) {
        paint.color = color
        c.drawRect(x.toInt() * s, y.toInt() * s, (x.toInt() + w) * s, (y.toInt() + h) * s, paint)
    }

    override fun onDraw(canvas: Canvas) {
        val t = (SystemClock.uptimeMillis() - t0) / 1000f
        // vodopád: světlé pruhy stékají dolů, u hladiny pěna bublá
        for (i in 0 until 18) {
            val x = 148 + (i * 7) % 25
            val y = ((i * 37 + t * 46) % 72)
            cell(canvas, x.toFloat(), y, 0xB0E8F8FF.toInt(), 1, 3)
        }
        for (i in 0 until 10) {
            val a = i / 10f * 2 * PI.toFloat() + t * 0.8f
            cell(canvas, 160 + cos(a) * (10 + (i % 3) * 3), 70 + sin(a) * 3, 0xC0FFFFFF.toInt())
        }
        // odlesky na řece
        for (i in 0 until 26) {
            val h = (i * 2654435761L).toInt() ushr 1
            val x = (h % W + t * (8 + h % 6)) % W
            val y = 398 + (h / 7) % 34
            if (((t * 2 + i) % 3f) < 1.2f) cell(canvas, x, y.toFloat(), 0x90D8F4F0.toInt(), 2)
        }
        // dým z ohniště: obláčky stoupají, rozšiřují se a mizí
        for (i in 0 until 6) {
            val ph = ((t * 0.18f + i / 6f) % 1f)
            val x = 126 + sin(ph * 6f + i) * 4 + ph * 6
            val y = 138 - ph * 46
            val a = ((1 - ph) * 110).toInt()
            val r = (1 + ph * 3).toInt()
            cell(canvas, x - r / 2, y, (a shl 24) or 0xC8C8C0, r + 1, r)
        }
        // padající listí (kývá se ze strany na stranu)
        for (i in 0 until 16) {
            val h = (i * 40503 + 17).toLong()
            val x0 = (h * 31 % W).toFloat()
            val speed = 7f + (h % 5)
            val y = ((h * 13 % H) + t * speed) % (H + 20) - 10
            val x = x0 + sin(t * 1.3f + i) * 6
            cell(canvas, x, y, if (i % 3 == 0) 0xFFC8A040.toInt() else 0xFF5E9650.toInt(), 2)
        }
        // motýli na mýtinách: mávají křídly (střídá se šířka) a kličkují
        val spots = arrayOf(floatArrayOf(96f, 160f), floatArrayOf(150f, 300f), floatArrayOf(250f, 380f), floatArrayOf(180f, 520f),
            floatArrayOf(60f, 360f), floatArrayOf(230f, 140f))
        for ((i, p) in spots.withIndex()) {
            val x = p[0] + sin(t * 0.7f + i) * 18 + sin(t * 1.9f + i * 2) * 5
            val y = p[1] + cos(t * 0.9f + i * 1.3f) * 10
            val open = sin(t * 14f + i) > 0
            val col = if (i % 2 == 0) 0xFF4AA8FF.toInt() else 0xFFFFC84A.toInt()
            if (open) { cell(canvas, x - 1, y, col); cell(canvas, x + 1, y, col) }
            cell(canvas, x, y, 0xFF201810.toInt())
            if (!open) cell(canvas, x, y - 1, col)
        }
        // pyl a světlušky ve skvrnách slunce
        for (i in 0 until 40) {
            val h = (i * 2246822519L).toInt() ushr 1
            val x = (h % W).toFloat() + sin(t * 0.5f + i) * 3
            val y = (70 + (h / 11) % (H - 80)).toFloat() + cos(t * 0.4f + i) * 4
            val tw = ((sin(t * 2f + i * 1.7f) + 1) * 70).toInt()
            cell(canvas, x, y, (tw shl 24) or 0xF0F0A0)
        }
        postInvalidateDelayed(50)
    }
}

/**
 * Portál z písku (docs/adr/0153): písek se propadá do trychtýře (tmavé soustředné kruhy), zrnka se točí po spirále
 * dovnitř a ze středu svítí teplé světlo. V hrobce u lebky (od Archeologie lv [AncientJungle.UNLOCK_LEVEL]) a v Pralese
 * uprostřed kruhu menhirů. Velikost 64 × 36 art px, střed = místo.
 */
class SandVortexView(context: Context, private val k: Float) : View(context) {
    private val paint = Paint()
    private val t0 = SystemClock.uptimeMillis()
    val wantedWidth: Int get() = (64 * k).toInt()
    val wantedHeight: Int get() = (36 * k).toInt()

    private fun cell(c: Canvas, x: Float, y: Float, color: Int) {
        paint.color = color
        val gx = Math.round(x) * k; val gy = Math.round(y) * k
        c.drawRect(gx, gy, gx + k, gy + k, paint)
    }

    override fun onDraw(c: Canvas) {
        val t = (SystemClock.uptimeMillis() - t0) / 1000f
        val cx = 32f; val cy = 18f
        for (r in 16 downTo 1) {                                                   // trychtýř: čím blíž středu, tím tmavší
            val a = (40 + (16 - r) * 9).coerceAtMost(170)
            val n = (r * 7).coerceAtLeast(8)
            for (j in 0 until n) {
                val an = j.toFloat() / n * 2 * PI.toFloat() + t * (1.6f - r * 0.06f)
                if ((j + r) % 3 == 0) continue                                     // mezery = pruhy, které se točí
                cell(c, cx + cos(an) * r * 1.6f, cy + sin(an) * r * 0.9f, (a shl 24) or 0x6A3C18)
            }
        }
        for (i in 0 until 140) {                                                   // zrnka padají po spirále do středu
            val ph = (i * 0.618f + t * 0.35f) % 1f
            val r = 24f * (1 - ph) + 1f
            val an = i * 2.4f + t * 2.2f + ph * 9f
            val a = (sin(ph * PI.toFloat()) * 255).toInt().coerceIn(0, 255)
            val col = when (i % 5) { 0, 1 -> 0xFFF6E4; 2 -> 0x8A5424; else -> 0xE6B868 }
            cell(c, cx + cos(an) * r * 1.25f, cy + sin(an) * r * 0.62f, (a shl 24) or col)
        }
        for (i in 0 until 4) {                                                     // teplé světlo ze středu (pulzuje)
            val a = ((0.55f + 0.25f * sin(t * 2.4f)) * (1 - i / 4f) * 255).toInt()
            for (j in 0 until 12) {
                val an = j / 12f * 2 * PI.toFloat()
                cell(c, cx + cos(an) * i * 1.4f, cy + sin(an) * i * 0.8f, (a shl 24) or 0xFFE8A8)
            }
        }
        postInvalidateDelayed(40)
    }
}
