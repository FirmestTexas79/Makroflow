package cz.uhk.macroflow.pokemon.cooking

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.view.View
import androidx.core.content.res.ResourcesCompat
import cz.uhk.macroflow.R

/**
 * Nad kamny při objevování receptu (docs/adr/0145): odpočet do konce a pruh, který se plní. Překresluje se každou
 * sekundu, dokud je na mapě.
 */
class StationTimerView(ctx: Context, private val since: Long, private val seconds: Long) : View(ctx) {
    private val dp = resources.displayMetrics.density
    private val bg = Paint().apply { color = 0xD91A101E.toInt() }
    private val track = Paint().apply { color = 0xFF3B2A1A.toInt() }
    private val fill = Paint().apply { color = 0xFFE0883A.toInt() }
    private val shine = Paint().apply { color = 0xFFFFC070.toInt() }
    private val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFEFAE0.toInt(); textAlign = Paint.Align.CENTER
        typeface = ResourcesCompat.getFont(ctx, R.font.jersey_15)
    }
    private val tick = object : Runnable {
        override fun run() { invalidate(); postDelayed(this, 1000) }
    }

    init { importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES }

    override fun onAttachedToWindow() { super.onAttachedToWindow(); post(tick) }
    override fun onDetachedFromWindow() { removeCallbacks(tick); super.onDetachedFromWindow() }

    override fun onDraw(c: Canvas) {
        val now = System.currentTimeMillis() / 1000
        val left = (since + seconds - now).coerceAtLeast(0)
        val p = if (seconds <= 0) 1f else ((now - since).toFloat() / seconds).coerceIn(0f, 1f)
        val w = width.toFloat(); val h = height.toFloat()
        val pad = 2.5f * dp
        c.drawRoundRect(0f, 0f, w, h, 3 * dp, 3 * dp, bg)
        val barH = h * 0.26f
        val by = h - pad - barH
        c.drawRect(pad, by, w - pad, by + barH, track)
        val fx = pad + (w - 2 * pad) * p
        c.drawRect(pad, by, fx, by + barH, fill)
        c.drawRect(pad, by, fx, by + barH * 0.35f, shine)
        txt.textSize = (by - pad) * 0.95f
        c.drawText(Cooking.timer(left), w / 2, by - pad * 0.9f, txt)
        contentDescription = "Objevování, zbývá ${Cooking.clock(left)}"
    }
}
