package cz.uhk.macroflow.common

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RectF
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.ViewGroup
import androidx.core.content.res.ResourcesCompat
import cz.uhk.macroflow.R
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Podržení prostředního tlačítka (docs/adr/0183): kolem tlačítka se po pixelech roztáčí portál – prstenec se
 * plní od zelené přes jantar do krémové, dovnitř se vtahují listy a jiskry, uprostřed prosvítá silueta
 * Makromona. Po [MakrosvetGate.HOLD_MS] záblesk a [onComplete]; puštění dřív portál zase stáhne.
 * Překryv přes celé okno, doteky nebere ([cx], [cy] = střed tlačítka v souřadnicích okna).
 */
class PortalHoldView(
    context: Context,
    private val cx: Float,
    private val cy: Float,
    private val fabR: Float,
    private val sprite: Bitmap?,
    private val hint: Boolean
) : View(context) {

    var onComplete: (() -> Unit)? = null

    private val dp = resources.displayMetrics.density
    private val u = max(2f, floor(2f * dp))                  // jeden „pixel“ portálu
    private val ringR = fabR + 9 * dp
    private val p = Paint()
    private val spritePaint = Paint(Paint.FILTER_BITMAP_FLAG).apply { colorFilter = PorterDuffColorFilter(CREAM, PorterDuff.Mode.SRC_IN) }
    private val font = ResourcesCompat.getFont(context, R.font.jersey_15)
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CREAM; typeface = font; textSize = 17 * dp; textAlign = Paint.Align.CENTER }

    private enum class State { HOLD, CANCEL, DONE }
    private var state = State.HOLD
    private val started = SystemClock.uptimeMillis()
    private var cancelAt = 0L
    private var cancelFrom = 0f
    private var doneAt = 0L
    private var progress = 0f
    private var ticks = 0
    private var lastFrame = started

    private class Part(var ang: Float, val r0: Float, val born: Long, val life: Long, val leaf: Boolean, val shade: Int)
    private val parts = ArrayList<Part>()

    init { isClickable = false; isFocusable = false }

    /** Prst puštěn dřív – portál se stáhne a zmizí. */
    fun cancel() {
        if (state != State.HOLD) return
        state = State.CANCEL; cancelAt = SystemClock.uptimeMillis(); cancelFrom = progress
        invalidate()
    }

    val completed get() = state == State.DONE

    override fun onDraw(c: Canvas) {
        val now = SystemClock.uptimeMillis()
        val dt = (now - lastFrame).coerceIn(0, 50); lastFrame = now
        when (state) {
            State.HOLD -> {
                progress = min(1f, (now - started) / MakrosvetGate.HOLD_MS.toFloat())
                val third = (progress * 3).toInt()
                if (third > ticks && third < 3) { ticks = third; performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
                if (progress >= 1f) {
                    state = State.DONE; doneAt = now
                    performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    post { onComplete?.invoke() }
                    postDelayed({ (parent as? ViewGroup)?.removeView(this) }, 900)
                }
            }
            State.CANCEL -> {
                progress = cancelFrom * (1f - (now - cancelAt) / CANCEL_MS)
                if (progress <= 0f) { post { (parent as? ViewGroup)?.removeView(this) }; return }
            }
            State.DONE -> progress = 1f
        }
        spawn(now, dt)
        val t = (now - started) / 1000f
        drawVortex(c, t)
        drawParts(c, now)
        drawRing(c)
        drawSilhouette(c)
        if (hint && state != State.DONE) drawHint(c)
        if (state == State.DONE) drawFlash(c, now)
        postInvalidateOnAnimation()
    }

    private fun snap(v: Float) = floor(v / u) * u
    private fun px(c: Canvas, x: Float, y: Float, size: Float, color: Int) {
        p.color = color
        val sx = snap(x); val sy = snap(y)
        c.drawRect(sx, sy, sx + size, sy + size, p)
    }

    /** Tmavý pixelový kotouč s třemi rotujícími rameny – roste s podržením. */
    private fun drawVortex(c: Canvas, t: Float) {
        val e = ease(progress)
        val rv = fabR * 0.94f * e
        if (rv < u) return
        p.color = Color.argb((235 * min(1f, progress * 3)).toInt(), 0x13, 0x1B, 0x0D)
        var y = -rv
        while (y <= rv) {
            val hw = sqrt(max(0f, rv * rv - y * y))
            c.drawRect(snap(cx - hw), snap(cy + y), snap(cx + hw) + u, snap(cy + y) + u, p)
            y += u
        }
        val rot = t * (2.2f + 9f * progress)
        for (k in 0 until 3) for (s in 0..16) {
            val f = s / 16f
            val r = rv * (1f - f)
            val a = rot + k * (2 * PI.toFloat() / 3) + f * 3.4f
            val col = lerp(GRASS, AMBER, f)
            px(c, cx + cos(a) * r, cy + sin(a) * r, if (f < 0.5f) 2 * u else u, col)
        }
        px(c, cx - u, cy - u, 2 * u, Color.argb((255 * progress).toInt(), 0xFE, 0xFA, 0xE0))
    }

    /** Prstenec 24 pixelových segmentů: plní se po směru hodinových ručiček od horního okraje. */
    private fun drawRing(c: Canvas) {
        val lit = progress * N
        for (i in 0 until N) {
            val a = -PI.toFloat() / 2 + i * 2 * PI.toFloat() / N
            val x = cx + cos(a) * ringR; val y = cy + sin(a) * ringR
            val on = i < lit
            val f = i / (N - 1f)
            val col = if (!on) DIM else if (f < 0.5f) lerp(GRASS, AMBER, f * 2) else lerp(AMBER, CREAM, (f - 0.5f) * 2)
            px(c, x - u, y - u, 2 * u, col)
            if (on) px(c, x + cos(a) * 2.5f * u - u / 2, y + sin(a) * 2.5f * u - u / 2, u, (col and 0x00FFFFFF) or 0x66000000)
        }
    }

    /** Listy a jiskry zvenku se spirálou vtahují dovnitř. */
    private fun spawn(now: Long, dt: Long) {
        if (state != State.HOLD) return
        val rate = (0.012f + 0.03f * progress) * dt
        var n = rate
        while (n > 0f) {
            if (Random.nextFloat() < n) parts += Part(Random.nextFloat() * 2 * PI.toFloat(), ringR + (16 + Random.nextFloat() * 22) * dp,
                now, 520L + Random.nextLong(240), Random.nextFloat() < 0.6f, Random.nextInt(3))
            n -= 1f
        }
    }

    private fun drawParts(c: Canvas, now: Long) {
        val it = parts.iterator()
        while (it.hasNext()) {
            val q = it.next()
            val k = (now - q.born) / q.life.toFloat()
            if (k >= 1f) { it.remove(); continue }
            val e = k * k
            val r = q.r0 + (fabR * 0.25f - q.r0) * e
            val a = q.ang + e * 1.8f
            val x = cx + cos(a) * r; val y = cy + sin(a) * r
            val alpha = (255 * min(1f, (1f - k) * 3)).toInt()
            if (q.leaf) {
                val col = when (q.shade) { 0 -> 0x68A03C; 1 -> 0x4F7F2A; else -> 0x8CC152 }
                p.color = (alpha shl 24) or col
                val sx = snap(x); val sy = snap(y)
                c.drawRect(sx, sy, sx + 2 * u, sy + u, p)
                p.color = (alpha shl 24) or 0x2E4A18
                c.drawRect(sx + 2 * u, sy + u, sx + 3 * u, sy + 2 * u, p)
            } else {
                val col = if (q.shade == 0) 0xFEFAE0 else 0xE9B072
                p.color = (alpha shl 24) or col
                val sx = snap(x); val sy = snap(y)
                c.drawRect(sx - u, sy, sx + 2 * u, sy + u, p)
                c.drawRect(sx, sy - u, sx + u, sy + 2 * u, p)
            }
        }
    }

    /** Silueta Makromona prosvítá od poloviny podržení. */
    private fun drawSilhouette(c: Canvas) {
        val b = sprite ?: return
        val a = ((progress - 0.45f) / 0.55f).coerceIn(0f, 1f)
        if (a <= 0f) return
        val s = fabR * 1.25f
        spritePaint.alpha = (215 * a).toInt()
        c.drawBitmap(b, null, RectF(cx - s / 2, cy - s / 2 - (1f - a) * 6 * dp, cx + s / 2, cy + s / 2 - (1f - a) * 6 * dp), spritePaint)
    }

    private fun drawHint(c: Canvas) {
        val label = "PODRŽ PRO MAKROSVĚT"
        val y = cy - ringR - 20 * dp
        val w = text.measureText(label) / 2 + 10 * dp
        p.color = Color.argb((225 * min(1f, progress * 4 + 0.4f)).toInt(), 0x13, 0x1B, 0x0D)
        c.drawRect(snap(cx - w), snap(y - 18 * dp), snap(cx + w), snap(y + 7 * dp), p)
        text.alpha = (255 * min(1f, progress * 4 + 0.4f)).toInt()
        c.drawText(label, cx, y, text)
    }

    private fun drawFlash(c: Canvas, now: Long) {
        val k = ((now - doneAt) / 320f).coerceIn(0f, 1f)
        val r = ringR * (1f + k * 0.8f)
        p.color = Color.argb((200 * (1f - k)).toInt(), 0xFE, 0xFA, 0xE0)
        var y = -r
        while (y <= r) {
            val hw = sqrt(max(0f, r * r - y * y))
            c.drawRect(snap(cx - hw), snap(cy + y), snap(cx + hw) + u, snap(cy + y) + u, p)
            y += u
        }
    }

    private fun ease(x: Float) = 1f - (1f - x) * (1f - x)

    private companion object {
        const val N = 24
        const val CANCEL_MS = 260f
        const val CREAM = 0xFFFEFAE0.toInt()
        const val AMBER = 0xFFE9B072.toInt()
        const val GRASS = 0xFF68A03C.toInt()
        const val DIM = 0x55FEFAE0

        fun lerp(a: Int, b: Int, f: Float): Int {
            val t = f.coerceIn(0f, 1f)
            fun ch(s: Int) = (((a shr s) and 0xFF) + (((b shr s) and 0xFF) - ((a shr s) and 0xFF)) * t).toInt()
            return (0xFF shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
        }
    }
}
