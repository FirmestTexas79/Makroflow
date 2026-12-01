package cz.uhk.macroflow.pokemon.skills.ui

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import cz.uhk.macroflow.pokemon.skills.AwardMedal
import kotlin.math.atan2
import kotlin.math.hypot

/**
 * Vitrína ocenění (docs/adr/0137): obrys, zkosený tmavý dřevěný rám, uvnitř samet se šikmým vzorem, světlo
 * shora a stín pod rámem, nahoře tenká linka v barvě kategorie. [rays] = zářící paprsky za získanou medailí (detail).
 * Vše po art pixelech [u].
 */
class ShowcaseDrawable(private val u: Float, private val accent: Int, private val rays: Boolean = false) : Drawable() {
    private val p = Paint().apply { isAntiAlias = false }

    private fun mix(a: Int, b: Int, t: Float) = Color.rgb(
        (Color.red(a) + (Color.red(b) - Color.red(a)) * t).toInt(),
        (Color.green(a) + (Color.green(b) - Color.green(a)) * t).toInt(),
        (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * t).toInt())

    override fun draw(c: Canvas) {
        val b = bounds
        val l = b.left.toFloat(); val t = b.top.toFloat(); val r = b.right.toFloat(); val bt = b.bottom.toFloat()
        fun rect(x0: Float, y0: Float, x1: Float, y1: Float, col: Int) { p.color = col; c.drawRect(x0, y0, x1, y1, p) }
        val out = Color.parseColor("#120A06")
        val woodL = Color.parseColor("#8C5A2A"); val wood = Color.parseColor("#5A3A1E"); val woodD = Color.parseColor("#2E1B0E")
        // obrys se zkosenými rohy
        rect(l + u, t, r - u, bt, out); rect(l, t + u, r, bt - u, out)
        // rám: světlo vlevo a nahoře, stín vpravo a dole
        val f = 3 * u
        rect(l + u, t + u, r - u, bt - u, wood)
        rect(l + u, t + u, r - u, t + 2 * u, woodL); rect(l + u, t + u, l + 2 * u, bt - u, woodL)
        rect(l + u, bt - 2 * u, r - u, bt - u, woodD); rect(r - 2 * u, t + u, r - u, bt - u, woodD)
        // vnitřní hrana rámu
        rect(l + f, t + f, r - f, bt - f, out)
        // samet
        val vd = AwardMedal.VELVET[0]; val vb = AwardMedal.VELVET[1]; val vl = AwardMedal.VELVET[2]
        val il = l + f + u; val ti = t + f + u; val ir = r - f - u; val ib = bt - f - u
        rect(il, ti, ir, ib, vb)
        // šikmý vzor sametu (každý 7. pixel na úhlopříčce)
        p.color = mix(vb, vl, 0.45f)
        var y = ti
        var row = 0
        while (y < ib) {
            var x = il + ((row * 1) % 7) * u
            while (x < ir) { c.drawRect(x, y, minOf(x + u, ir), minOf(y + u, ib), p); x += 7 * u }
            y += u; row++
        }
        // světlo shora (3 pásy) a stín pod horním rámem
        for (k in 0 until 3) rect(il, ti + (2 + k) * u, ir, ti + (3 + k) * u, Color.argb(18 - k * 5, 255, 220, 200))
        rect(il, ti, ir, ti + 2 * u, vd)
        rect(il, ib - u, ir, ib, vd)
        // linka v barvě kategorie
        rect(il + 2 * u, ti + 2 * u, ir - 2 * u, ti + 3 * u, Color.argb(150, Color.red(accent), Color.green(accent), Color.blue(accent)))
        // paprsky za medailí (detail získaného ocenění)
        if (rays) {
            val cx = (il + ir) / 2f; val cy = (ti + ib) / 2f + 4 * u
            val maxR = minOf(ir - il, ib - ti) * 0.55f
            var yy = ti
            while (yy < ib) {
                var xx = il
                while (xx < ir) {
                    val dx = xx + u / 2 - cx; val dy = yy + u / 2 - cy
                    val d = hypot(dx, dy)
                    if (d < maxR) {
                        val a = ((atan2(dy, dx) / Math.PI * 8 + 16) % 2).toFloat()
                        if (a < 1f) {
                            val alpha = ((1f - d / maxR) * 70).toInt()
                            p.color = Color.argb(alpha, 255, 214, 120); c.drawRect(xx, yy, xx + u, yy + u, p)
                        }
                    }
                    xx += u
                }
                yy += u
            }
        }
    }

    override fun setAlpha(alpha: Int) { p.alpha = alpha }
    override fun setColorFilter(cf: ColorFilter?) { p.colorFilter = cf }
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}

/** Svislá stužka kategorie s vykrojeným koncem (hlavička vitríny). [rib] = tmavá, základ, světlá. */
class RibbonTagDrawable(private val u: Float, private val rib: IntArray) : Drawable() {
    private val p = Paint().apply { isAntiAlias = false }
    override fun draw(c: Canvas) {
        val b = bounds
        val w = b.width().toFloat(); val h = b.height().toFloat()
        val l = b.left.toFloat(); val t = b.top.toFloat()
        val cols = (w / u).toInt(); val rows = (h / u).toInt()
        for (y in 0 until rows) for (x in 0 until cols) {
            val notch = y >= rows - cols / 2 && (y - (rows - cols / 2)) >= minOf(x, cols - 1 - x)
            if (notch) continue
            val edge = x == 0 || x == cols - 1 || y == 0
            val notchEdge = y >= rows - cols / 2 - 1 && (y - (rows - cols / 2) + 1) >= minOf(x, cols - 1 - x)
            p.color = when {
                edge || notchEdge -> Color.parseColor("#120A06")
                x == 1 -> rib[2]
                x == cols - 2 -> rib[0]
                x == cols / 2 -> rib[2]
                else -> rib[1]
            }
            c.drawRect(l + x * u, t + y * u, l + (x + 1) * u, t + (y + 1) * u, p)
        }
    }
    override fun setAlpha(alpha: Int) { p.alpha = alpha }
    override fun setColorFilter(cf: ColorFilter?) { p.colorFilter = cf }
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}

/** Zlatá výplň ukazatele: odlesk nahoře, stín dole a šikmé světlé proužky. */
class BarFillDrawable(private val u: Float) : Drawable() {
    private val p = Paint().apply { isAntiAlias = false }
    override fun draw(c: Canvas) {
        val b = bounds
        if (b.width() <= 0) return
        val l = b.left.toFloat(); val t = b.top.toFloat(); val r = b.right.toFloat(); val bt = b.bottom.toFloat()
        p.color = Color.parseColor("#D9A62A"); c.drawRect(l, t, r, bt, p)
        p.color = Color.parseColor("#FFE27A"); c.drawRect(l, t, r, t + u, p)
        p.color = Color.parseColor("#8A6410"); c.drawRect(l, bt - u, r, bt, p)
        p.color = Color.argb(70, 255, 255, 255)
        var x = l
        while (x < r) {
            var y = t + u; var k = 0
            while (y < bt - u) { c.drawRect(x + k * u, y, minOf(x + (k + 1) * u, r), y + u, p); y += u; k++ }
            x += 8 * u
        }
    }
    override fun setAlpha(alpha: Int) { p.alpha = alpha }
    override fun setColorFilter(cf: ColorFilter?) { p.colorFilter = cf }
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}
