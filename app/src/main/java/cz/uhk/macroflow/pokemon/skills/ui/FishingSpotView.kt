package cz.uhk.macroflow.pokemon.skills.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.View
import cz.uhk.macroflow.pokemon.skills.Gathering

/**
 * Rybářské místo – kaňon, rybník v Ozvěně, molo Mlžného jezera (Rybaření, docs/adr/0120). Kreslí se v art pixelech (k = velikost art pixelu):
 * na vodě se občas rozběhnou kroužky; když tu hráč rybaří, plave splávek, pohupuje se, a jak se blíží hotový úlovek,
 * škube čím dál víc (záběr) – po úlovku zase klidní.
 */
class FishingSpotView(ctx: Context, private val k: Float) : View(ctx) {
    var activity: Gathering.Activity? = null
        set(v) { field = v; invalidate() }
    var secPerUnit: Long = 0
    /** Směr vlasce od splávku k hráči na břehu (art px na krok). */
    var lineDx = -0.7f
    var lineDy = -1.1f

    private val start = System.currentTimeMillis()
    private val fill = Paint().apply { isAntiAlias = false }
    private val ring = Paint().apply { isAntiAlias = false; style = Paint.Style.STROKE }

    /** Velikost pohledu: 24 × 16 art px, střed = místo ve vodě. */
    val wantedWidth: Int get() = (24 * k).toInt()
    val wantedHeight: Int get() = (16 * k).toInt()

    private fun px(c: Canvas, x: Float, y: Float, color: Int, w: Float = 1f, h: Float = 1f) {
        fill.color = color
        val gx = Math.round(x) * k; val gy = Math.round(y) * k
        c.drawRect(gx, gy, gx + w * k, gy + h * k, fill)
    }

    override fun onDraw(c: Canvas) {
        val t = (System.currentTimeMillis() - start) / 1000f
        val cx = 12f; val cy = 8f
        val a = activity
        val p = if (a != null && secPerUnit > 0) Gathering.partial(a, System.currentTimeMillis() / 1000, secPerUnit).first else -1f
        // kroužky na vodě (z hranatých bodů, jako pixel art): pomalé, při záběru častější
        val period = if (p >= 0f) (if (p > 0.8f) 0.9f else 2.2f) else 4.5f
        for (i in 0 until 2) {
            val ph = ((t + i * period / 2) % period) / period
            val r = 1.5f + ph * 7f
            val alpha = ((1 - ph) * 170).toInt()
            if (alpha <= 0) continue
            ring.color = Color.argb(alpha, 210, 240, 250)
            for (s in 0 until 14) {
                val ang = s / 14f * 2 * Math.PI
                px(c, cx + (Math.cos(ang) * r).toFloat(), cy + (Math.sin(ang) * r * 0.5f).toFloat(), ring.color)
            }
        }
        if (p >= 0f) {
            // splávek: pohupování, při záběru (konec kusu) škubání pod hladinu
            val bite = if (p > 0.8f) ((p - 0.8f) / 0.2f) else 0f
            val bob = Math.sin(t * 2.4).toFloat() * 0.6f + if (bite > 0f && Math.sin(t * 17.0) > 0.3) bite * 1.6f else 0f
            val by = cy - 2 + bob
            px(c, cx, by, Color.rgb(0xF8, 0xF8, 0xF8))                     // bílá špička
            px(c, cx, by + 1, Color.rgb(0xE8, 0x34, 0x3A))                 // červené tělo
            px(c, cx, by + 2, Color.rgb(0xA8, 0x1E, 0x2A))
            px(c, cx - 1, by + 3, Color.argb(160, 220, 240, 250), 3f, 1f)   // obláček vody kolem
            // vlasec k břehu (šikmo nahoru)
            for (i in 1..5) px(c, cx + i * lineDx, by + i * lineDy, Color.argb(150 - i * 22, 230, 236, 244))
            postInvalidateDelayed(80)
        } else postInvalidateDelayed(160)
    }
}
