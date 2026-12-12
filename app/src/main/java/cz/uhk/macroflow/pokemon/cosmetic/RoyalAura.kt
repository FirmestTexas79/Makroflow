package cz.uhk.macroflow.pokemon.cosmetic

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import kotlin.math.abs
import kotlin.math.sin

/**
 * Efekt královské koruny (docs/adr/0178) – jediný klobouk, který se hýbe: zlatá svatozář nad hlavou
 * (pulzuje a pohupuje se), jiskry, které kolem postavy vyskakují a hasnou, a zlatý prach padající podél těla.
 * Kreslí se po pixelech postavy (1 čtvereček = 1 px snímku), takže drží styl pixel artu.
 */
object RoyalAura {
    private const val GOLD = 0xFFFFC83A.toInt()
    private const val DEEP = 0xFFD08A10.toInt()
    private const val LIGHT = 0xFFFFF4B0.toInt()
    private const val WHITE = 0xFFFFFFFF.toInt()
    private const val SPARKS = 6
    private const val PERIOD = 1500L

    private val paint = Paint()

    /** Pseudonáhoda bez stavu – pozice jiskry se mění s každým jejím cyklem. */
    private fun hash(a: Int, b: Long): Int {
        var h = a * 73856093 xor (b * 19349663).toInt()
        h = h xor (h ushr 13); h *= 0x5bd1e995; h = h xor (h ushr 15)
        return h and 0x7fffffff
    }

    fun draw(c: Canvas, b: Rect, frameW: Int, frameH: Int, head: Pair<Int, Int>, now: Long) {
        val s = b.width().toFloat() / frameW
        fun px(x: Int, y: Int, color: Int, alpha: Int) {
            if (x < 0 || y < 0 || x >= frameW || y >= frameH || alpha <= 0) return
            paint.color = color; paint.alpha = alpha.coerceIn(0, 255)
            c.drawRect(b.left + x * s, b.top + y * s, b.left + (x + 1) * s, b.top + (y + 1) * s, paint)
        }
        val (hx, hy) = head

        // svatozář: prstenec 11 × 3 px nad korunou
        val bob = if (sin(now / 520.0) > 0) 0 else 1
        val glow = (170 + 70 * sin(now / 330.0)).toInt()
        val ry = hy - 19 + bob
        for (dx in -3..3) { px(hx + dx, ry - 1, LIGHT, glow); px(hx + dx, ry + 1, DEEP, glow) }
        for (dx in listOf(-5, -4, 4, 5)) px(hx + dx, ry, GOLD, glow)
        // záblesk, který po prstenci obíhá
        val run = ((now / 90) % 14).toInt() - 7
        if (abs(run) <= 3) px(hx + run, ry - 1, WHITE, 255)

        // jiskry kolem hlavy a ramen
        for (k in 0 until SPARKS) {
            val t = now + k * (PERIOD / SPARKS)
            val cycle = t / PERIOD
            val ph = (t % PERIOD) / PERIOD.toFloat()
            val h = hash(k + 1, cycle)
            val x = hx - 12 + h % 25
            val y = hy - 20 + (h / 25) % 26
            if (abs(x - hx) < 5 && y in hy - 15..hy + 4) continue   // ne přes obličej a korunu
            when {
                ph < 0.18f -> px(x, y, LIGHT, (ph / 0.18f * 255).toInt())
                ph < 0.55f -> {
                    px(x, y, WHITE, 255)
                    px(x - 1, y, GOLD, 230); px(x + 1, y, GOLD, 230); px(x, y - 1, GOLD, 230); px(x, y + 1, GOLD, 230)
                    if (ph in 0.3f..0.42f) { px(x - 2, y, LIGHT, 150); px(x + 2, y, LIGHT, 150); px(x, y - 2, LIGHT, 150); px(x, y + 2, LIGHT, 150) }
                }
                ph < 0.75f -> px(x, y, GOLD, ((0.75f - ph) / 0.2f * 255).toInt())
                else -> Unit
            }
        }

        // zlatý prach padá podél postavy
        for (k in 0 until 3) {
            val t = now + k * 700
            val cycle = t / 2100
            val ph = (t % 2100) / 2100f
            val h = hash(100 + k, cycle)
            val x = hx - 9 + h % 19
            val y = hy - 12 + (ph * 22).toInt()
            if (abs(x - hx) < 5) continue
            px(x, y, if (k % 2 == 0) GOLD else LIGHT, ((1f - ph) * 220).toInt())
        }
    }
}
