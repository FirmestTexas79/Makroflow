package cz.uhk.macroflow.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface

/**
 * Widget Parťák 2×2 (docs/adr/0187): pixelový sprite (ostré pixely, celé násobky), pod ním stín vpravo dole
 * (světlo zleva shora), jméno, level a lišta XP do dalšího levelu.
 */
object PartnerWidgetRenderer {

    fun render(state: PartnerWidgetModel.State, sprite: Bitmap?, logo: Bitmap?, sizePx: Int, night: Boolean): Bitmap {
        val s = sizePx.coerceIn(96, 1024).toFloat()
        val bg = if (night) Color.parseColor("#283618") else Color.parseColor("#FEFAE0")
        val text = if (night) Color.parseColor("#FEFAE0") else Color.parseColor("#283618")
        val muted = if (night) Color.parseColor("#B3FEFAE0") else Color.parseColor("#99283618")
        val olive = if (night) Color.parseColor("#A3B46A") else Color.parseColor("#606C38")
        val bmp = Bitmap.createBitmap(s.toInt(), s.toInt(), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawRoundRect(RectF(0f, 0f, s, s), s * 0.2f, s * 0.2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bg })

        // Sprite: ořez průhledných okrajů a celé násobky zvětšení, ať pixel art zůstane ostrý
        val areaTop = s * 0.07f; val areaBottom = s * 0.6f
        val img = sprite?.let { crop(it) } ?: logo
        if (img != null) {
            val maxH = areaBottom - areaTop; val maxW = s * 0.8f
            val fit = minOf(maxH / img.height, maxW / img.width)
            val scale = if (sprite != null && fit >= 1f) kotlin.math.floor(fit) else fit
            val w = img.width * scale; val h = img.height * scale
            val left = (s - w) / 2; val top = areaBottom - h
            if (sprite != null) {
                // stín pod nohama, posunutý doprava (světlo zleva shora)
                c.drawOval(RectF(s / 2 - w * 0.36f + s * 0.03f, areaBottom - s * 0.035f, s / 2 + w * 0.36f + s * 0.03f, areaBottom + s * 0.03f),
                    Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (night) 0x55000000 else 0x33283618 })
            }
            c.drawBitmap(img, Rect(0, 0, img.width, img.height), RectF(left, top, left + w, top + h),
                Paint().apply { isFilterBitmap = sprite == null; isAntiAlias = false })
        }

        val title = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create("sans-serif-black", Typeface.NORMAL); textSize = s * 0.11f; color = text
        }
        val lvl = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create("sans-serif-black", Typeface.NORMAL); textSize = s * 0.075f; color = Color.parseColor("#BC6C25")
            textAlign = Paint.Align.RIGHT
        }
        val small = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL); textSize = s * 0.062f; color = muted
        }
        val pad = s * 0.09f
        val lvW = if (state.levelText.isNotEmpty()) lvl.measureText(state.levelText) + s * 0.04f else 0f
        fit(title, state.title, s - 2 * pad - lvW)
        c.drawText(state.title, pad, s * 0.74f, title)
        if (state.levelText.isNotEmpty()) c.drawText(state.levelText, s - pad, s * 0.74f, lvl)

        if (state.mode == PartnerWidgetModel.Mode.PARTNER) {
            val barTop = s * 0.79f; val barH = s * 0.035f
            val track = RectF(pad, barTop, s - pad, barTop + barH)
            c.drawRoundRect(track, barH, barH, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = olive; alpha = 60 })
            if (state.progress > 0f) c.drawRoundRect(RectF(pad, barTop, pad + (s - 2 * pad) * state.progress, barTop + barH), barH, barH,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = olive })
        }
        fit(small, state.sub, s - 2 * pad)
        c.drawText(state.sub, pad, s * 0.92f, small)
        return bmp
    }

    private fun crop(src: Bitmap): Bitmap {
        var minX = src.width; var maxX = -1; var minY = src.height; var maxY = -1
        val px = IntArray(src.width * src.height)
        src.getPixels(px, 0, src.width, 0, 0, src.width, src.height)
        for (y in 0 until src.height) for (x in 0 until src.width) {
            if ((px[y * src.width + x] ushr 24) > 30) {
                if (x < minX) minX = x; if (x > maxX) maxX = x
                if (y < minY) minY = y; if (y > maxY) maxY = y
            }
        }
        if (maxX < minX) return src
        return Bitmap.createBitmap(src, minX, minY, maxX - minX + 1, maxY - minY + 1)
    }

    private fun fit(p: Paint, t: String, max: Float) { val w = p.measureText(t); if (w > max) p.textSize *= max / w }
}
