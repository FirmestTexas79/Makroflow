package cz.uhk.macroflow.common

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import androidx.core.content.res.ResourcesCompat
import cz.uhk.macroflow.R
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Vykukující Makromon (Samuelův nápad, docs/adr/0183): zpoza prostředního tlačítka vystřelí listy a jiskry,
 * vykoukne Makromon, rozhlédne se vlevo a vpravo, chvilku zůstane a zase se schová. Tlačítko je před ním
 * (výřez kruhu), pod středem tlačítka ho není vidět. Klepnutí na něj ukáže „Podrž tlačítko“.
 * Doteky mimo něj propadají dál.
 */
class MakromonPeekView(
    context: Context,
    private val cx: Float,
    private val cy: Float,
    private val fabR: Float,
    private val sprite: Bitmap,
    /** Skutečný tvar tlačítka (Material FAB je zaoblený čtverec), ať Makromon kouká zpoza něj. */
    private val fabRect: RectF = RectF(cx - fabR, cy - fabR, cx + fabR, cy + fabR),
    private val fabCorner: Float = fabR
) : View(context) {

    var onEnd: (() -> Unit)? = null

    private val dp = resources.displayMetrics.density
    private val u = max(2f, floor(2f * dp))
    private val size = sprite.width.toFloat()
    private val p = Paint()
    private val bmp = Paint(Paint.FILTER_BITMAP_FLAG)
    private val font = ResourcesCompat.getFont(context, R.font.jersey_15)
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFEFAE0.toInt(); typeface = font; textSize = 17 * dp; textAlign = Paint.Align.CENTER }
    private val fabHole = Path().apply {
        addRoundRect(RectF(fabRect).apply { inset(-1.5f * dp, -1.5f * dp) }, fabCorner + 1.5f * dp, fabCorner + 1.5f * dp, Path.Direction.CW)
    }
    private var started = SystemClock.uptimeMillis()
    private var end = TOTAL_MS
    private var hintAt = -1L
    private val spriteRect = RectF()

    private class Part(val x: Float, val y: Float, val vx: Float, val vy: Float, val leaf: Boolean, val shade: Int)
    private val parts = List(26) {
        val leaf = it % 3 != 0
        Part(cx + (Random.nextFloat() - 0.5f) * fabR, cy - fabR,
            (Random.nextFloat() - 0.5f) * 0.45f * dp, -(0.28f + Random.nextFloat() * 0.36f) * dp, leaf, Random.nextInt(3))
    }

    override fun onDraw(c: Canvas) {
        val t = SystemClock.uptimeMillis() - started
        if (t >= end) { post { (parent as? ViewGroup)?.removeView(this); onEnd?.invoke() }; return }
        drawBurst(c, t)

        // vynoření 150–600 ms, schování od end-500
        val rise = when {
            t < 150 -> 0f
            t < 600 -> easeOut((t - 150) / 450f)
            t > end - 500 -> 1f - easeIn(((t - (end - 500)) / 400f).coerceAtMost(1f))
            else -> 1f
        }
        val bob = if (rise >= 1f) ((sin(t / 260.0) + 1) / 2).toFloat() * u else 0f
        // v klidu je nad horním okrajem tlačítka vidět víc než půlka Makromona
        val restBottom = cy - size * 0.05f
        val hidden = cy + size * 0.02f
        val top = hidden + (restBottom - size - hidden) * rise - bob
        // rozhlédnutí: kouk doleva, doprava, zpátky (s posunem, ať je to znát i u souměrných)
        val look = when (t) { in 1100L..1800L -> -1; in 2300L..3000L -> 1; else -> 0 }
        val flip = look < 0
        val dx = look * 3 * u
        spriteRect.set(cx - size / 2 + dx, top, cx + size / 2 + dx, top + size)

        c.save()
        c.clipRect(0f, 0f, width.toFloat(), cy)          // pod středem tlačítka je lišta – tam ho není vidět
        c.clipOutPath(fabHole)                            // tlačítko je před ním
        if (flip) c.scale(-1f, 1f, spriteRect.centerX(), 0f)
        c.drawBitmap(sprite, null, spriteRect, bmp)
        c.restore()

        if (hintAt >= 0 && t - hintAt < HINT_MS) drawHint(c, top, t - hintAt)
        postInvalidateOnAnimation()
    }

    private fun drawBurst(c: Canvas, t: Long) {
        if (t > 1300) return
        val k = t / 1300f
        val alpha = (255 * (1f - k)).toInt()
        for (q in parts) {
            val x = q.x + q.vx * t
            val y = q.y + q.vy * t + 0.00045f * dp * t * t      // gravitace
            val sx = floor(x / u) * u; val sy = floor(y / u) * u
            if (q.leaf) {
                p.color = (alpha shl 24) or when (q.shade) { 0 -> 0x68A03C; 1 -> 0x4F7F2A; else -> 0x8CC152 }
                c.drawRect(sx, sy, sx + 3 * u, sy + 2 * u, p)
                p.color = (alpha shl 24) or 0x2E4A18
                c.drawRect(sx + 3 * u, sy + 2 * u, sx + 4 * u, sy + 3 * u, p)
            } else {
                p.color = (alpha shl 24) or if (q.shade == 0) 0xFEFAE0 else 0xE9B072
                c.drawRect(sx - u, sy, sx + 2 * u, sy + u, p)
                c.drawRect(sx, sy - u, sx + u, sy + 2 * u, p)
            }
        }
    }

    private fun drawHint(c: Canvas, spriteTop: Float, age: Long) {
        val label = "PODRŽ TLAČÍTKO ▸ MAKROSVĚT"
        val a = min(1f, min(age / 150f, (HINT_MS - age) / 250f))
        val y = spriteTop - 10 * dp
        val w = text.measureText(label) / 2 + 10 * dp
        p.color = Color.argb((230 * a).toInt(), 0x13, 0x1B, 0x0D)
        c.drawRect(cx - w, y - 19 * dp, cx + w, y + 7 * dp, p)
        text.alpha = (255 * a).toInt()
        c.drawText(label, cx, y, text)
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.actionMasked != MotionEvent.ACTION_DOWN) return hintAt >= 0
        if (!spriteRect.contains(e.x, e.y) || e.y > cy - fabR * 0.6f) return false   // mimo něj → propadne dál
        performHapticFeedback(Haptics.CONFIRM)
        val t = SystemClock.uptimeMillis() - started
        hintAt = t
        end = max(end, t + HINT_MS + 600)       // zůstane, dokud nápověda svítí
        return true
    }

    private fun easeOut(x: Float) = 1f - (1f - x) * (1f - x)
    private fun easeIn(x: Float) = x * x

    private companion object {
        const val TOTAL_MS = 4200L
        const val HINT_MS = 2600L
    }
}
