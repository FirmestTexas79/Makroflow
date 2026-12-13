package cz.uhk.macroflow.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface

/** Widget Voda 1×1 (docs/adr/0187): sklenice s dnešní hladinou, pod ní litry, vpravo nahoře „+250“. */
object WaterWidgetRenderer {

    private val WATER_TOP = Color.parseColor("#BFE2EC")
    private val WATER_BOTTOM = Color.parseColor("#93CADB")
    private val GOLD_TOP = Color.parseColor("#E8B84B")
    private val GOLD_BOTTOM = Color.parseColor("#C8923A")

    fun render(state: WaterWidgetModel.State, glassMl: Int, sizePx: Int, night: Boolean): Bitmap {
        val s = sizePx.coerceIn(72, 768).toFloat()
        val bg = if (night) Color.parseColor("#283618") else Color.parseColor("#FEFAE0")
        val text = if (night) Color.parseColor("#FEFAE0") else Color.parseColor("#283618")
        val muted = if (night) Color.parseColor("#B3FEFAE0") else Color.parseColor("#99283618")
        val accent = Color.parseColor("#BC6C25")
        val bmp = Bitmap.createBitmap(s.toInt(), s.toInt(), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawRoundRect(RectF(0f, 0f, s, s), s * 0.22f, s * 0.22f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bg })

        // Sklenice – lichoběžník, nahoře širší; světlo zleva shora (odlesk na levé stěně)
        val top = s * 0.12f; val bottom = s * 0.6f
        val cx = s * 0.5f
        val halfTop = s * 0.2f; val halfBottom = s * 0.155f
        val glass = Path().apply {
            moveTo(cx - halfTop, top); lineTo(cx + halfTop, top)
            lineTo(cx + halfBottom, bottom); lineTo(cx - halfBottom, bottom); close()
        }
        val inner = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (night) 0x22FEFAE0 else 0x14283618 }
        c.drawPath(glass, inner)

        if (state.fraction > 0f) {
            val level = bottom - (bottom - top) * (0.06f + 0.9f * state.fraction)
            val t = (level - top) / (bottom - top)
            val half = halfTop + (halfBottom - halfTop) * t
            val water = Path().apply {
                moveTo(cx - half, level)
                quadTo(cx - half / 2, level - s * 0.018f, cx, level)
                quadTo(cx + half / 2, level + s * 0.018f, cx + half, level)
                lineTo(cx + halfBottom, bottom); lineTo(cx - halfBottom, bottom); close()
            }
            val (a, b) = if (state.reached) GOLD_TOP to GOLD_BOTTOM else WATER_TOP to WATER_BOTTOM
            c.drawPath(water, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = LinearGradient(0f, level, 0f, bottom, a, b, Shader.TileMode.CLAMP) })
        }
        c.drawPath(glass, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = s * 0.028f; strokeJoin = Paint.Join.ROUND; color = text
        })
        // odlesk vlevo
        c.drawLine(cx - halfTop + s * 0.055f, top + s * 0.06f, cx - halfBottom + s * 0.05f, bottom - s * 0.1f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth = s * 0.022f; strokeCap = Paint.Cap.ROUND; color = 0x88FFFFFF.toInt() })

        // „+250“ – klepnutí přidá sklenici
        val plus = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER; typeface = Typeface.create("sans-serif-black", Typeface.NORMAL)
            textSize = s * 0.1f; color = Color.WHITE
        }
        val label = "+$glassMl"
        val pw = plus.measureText(label) + s * 0.08f
        val pill = RectF(s * 0.94f - pw, s * 0.06f, s * 0.94f, s * 0.2f)
        c.drawRoundRect(pill, s * 0.07f, s * 0.07f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent })
        c.drawText(label, pill.centerX(), pill.centerY() + s * 0.035f, plus)

        val big = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER; typeface = Typeface.create("sans-serif-black", Typeface.NORMAL)
            textSize = s * 0.17f; color = text
        }
        val small = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER; typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            textSize = s * 0.1f; color = muted
        }
        fit(big, state.amountText, s * 0.86f); fit(small, state.goalText, s * 0.86f)
        c.drawText(state.amountText, cx, s * 0.79f, big)
        c.drawText(state.goalText, cx, s * 0.92f, small)
        return bmp
    }

    private fun fit(p: Paint, t: String, max: Float) { val w = p.measureText(t); if (w > max) p.textSize *= max / w }
}
