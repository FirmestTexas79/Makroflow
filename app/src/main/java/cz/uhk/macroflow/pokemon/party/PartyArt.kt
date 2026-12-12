package cz.uhk.macroflow.pokemon.party

import android.animation.ValueAnimator
import android.content.Context
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.Shader
import android.view.View
import android.view.animation.DecelerateInterpolator
import cz.uhk.macroflow.R
import kotlin.math.ceil
import kotlin.math.sin

/**
 * Grafika týdenní výzvy (docs/adr/0173), kreslená z tools/mapgen/party_art.py: ikony kategorií 20 × 20,
 * truhly 44 × 44 (dřevo / bronz / stříbro / zlato, zavřená / otevřená), klenotnice 160 × 128 a plamen pochodně.
 * Vše se zvětšuje celočíselně bez vyhlazení (jednotné měřítko pixelů).
 */
enum class PartyIcon { ENERGY, PROTEIN, STRENGTH, CARDIO, STEPS, WATER, RITUAL, SLEEP, TIME, TEAM, ME;

    companion object {
        private const val N = 20
        private var sheet: Bitmap? = null
        private val cache = HashMap<Pair<PartyIcon, Int>, Bitmap>()

        /** Ikona zvětšená celočíselně, aby měla aspoň [sizePx]. */
        fun bitmap(res: Resources, icon: PartyIcon, sizePx: Int): Bitmap = cache.getOrPut(icon to sizePx) {
            val s = sheet ?: decode(res, R.drawable.party_icons).also { sheet = it }
            val cut = Bitmap.createBitmap(s, icon.ordinal * N, 0, N, N)
            val k = maxOf(1, ceil(sizePx / N.toFloat()).toInt())
            Bitmap.createScaledBitmap(cut, N * k, N * k, false)
        }
    }
}

internal fun decode(res: Resources, id: Int): Bitmap =
    BitmapFactory.decodeResource(res, id, BitmapFactory.Options().apply { inScaled = false })

/** Materiál truhly podle ranku: bez ranku dřevěná s železem. */
fun PartyRank.chestTier() = when (this) { PartyRank.NONE -> 0; PartyRank.BRONZE -> 1; PartyRank.SILVER -> 2; PartyRank.GOLD -> 3 }

/**
 * Klenotnice s velkou truhlou na podstavci: pochodně plápolají, truhla se lehce vznáší a za ní svítí záře v barvě ranku.
 * [pending] = truhla čeká na otevření (víc jisker, silnější záře). [open] ji zatřese a otevře.
 */
class PartyStage(ctx: Context) : View(ctx) {
    companion object {
        const val BG_W = 160
        const val BG_H = 128
        const val TOP = 32                         // zeď navíc nad klenotnicí (= party_art.py TOP), místo pro nadpis
        val TORCH_X = intArrayOf(24, 136)          // = party_art.py TORCH_X
        const val TORCH_TOP = TOP + 27
        const val CHEST = 44
        const val CHEST_X = 58
        const val CHEST_Y = TOP + 25               // spodek truhly sedí na podstavci
    }

    private val bg = decode(resources, R.drawable.party_vault)
    private val chests = decode(resources, R.drawable.party_chests)
    private val torch = decode(resources, R.drawable.party_torch)
    private val pix = Paint().apply { isFilterBitmap = false; isAntiAlias = false }
    private val glow = Paint(Paint.ANTI_ALIAS_FLAG)
    private val dot = Paint()
    private val src = Rect(); private val dst = Rect()
    private val start = System.currentTimeMillis()

    var tier = 0; set(v) { field = v; invalidate() }
    var glowColor = 0xFF8A6A3A.toInt(); set(v) { field = v; invalidate() }
    var pending = false; set(v) { field = v; invalidate() }
    private var opened = false
    private var shake = 0f

    /** Velikost art pixelu v px (celé číslo – ostré pixely). */
    val scale get() = maxOf(1, ceil(width / BG_W.toFloat()).toInt())

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val s = maxOf(1, ceil(w / BG_W.toFloat()).toInt())
        val maxH = (resources.displayMetrics.heightPixels * 0.42f).toInt()
        setMeasuredDimension(w, minOf(BG_H * s, maxH))
    }

    fun open(done: () -> Unit) {
        ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 650
            addUpdateListener { shake = it.animatedValue as Float; invalidate() }
            doOnEnd { shake = 0f; opened = true; invalidate(); postDelayed(done, 450) }
            start()
        }
    }

    fun close() { opened = false; invalidate() }

    override fun onDraw(c: Canvas) {
        val s = scale
        val ox = (width - BG_W * s) / 2
        val oy = height - BG_H * s                          // ořízne se strop, podlaha zůstane
        val t = (System.currentTimeMillis() - start) / 1000f
        src.set(0, 0, BG_W, BG_H); dst.set(ox, oy, ox + BG_W * s, oy + BG_H * s)
        c.drawBitmap(bg, src, dst, pix)

        // pochodně
        TORCH_X.forEachIndexed { i, tx ->
            val f = ((t * 8).toInt() + i * 2) % 4
            src.set(f * 8, 0, f * 8 + 8, 12)
            dst.set(ox + (tx - 4) * s, oy + TORCH_TOP * s, ox + (tx + 4) * s, oy + (TORCH_TOP + 12) * s)
            c.drawBitmap(torch, src, dst, pix)
        }

        // záře za truhlou
        val cx = ox + (CHEST_X + CHEST / 2f) * s
        val cy = oy + (CHEST_Y + 24) * s.toFloat()
        val pulse = 0.75f + 0.25f * sin(t * 2.2f)
        val r = (if (pending || opened) 34f else 26f) * s * pulse
        val a = if (pending || opened) 0xB0 else 0x60
        glow.shader = RadialGradient(cx, cy, r, (glowColor and 0x00FFFFFF) or (a shl 24), glowColor and 0x00FFFFFF, Shader.TileMode.CLAMP)
        c.drawCircle(cx, cy, r, glow)

        // truhla: vznáší se o 1 art pixel, při otevírání se třese
        val bob = if (sin(t * 2.2f) > 0.35f) -1 else 0
        val jit = if (shake > 0f) (sin(shake * 60f) * 1.5f * (1 - shake)).toInt() else 0
        val col = if (opened) 1 else 0
        src.set(col * CHEST, tier * CHEST, col * CHEST + CHEST, tier * CHEST + CHEST)
        val x0 = ox + (CHEST_X + jit) * s; val y0 = oy + (CHEST_Y + bob) * s
        dst.set(x0, y0, x0 + CHEST * s, y0 + CHEST * s)
        c.drawBitmap(chests, src, dst, pix)

        // jiskry (pixely kolem truhly)
        val n = if (pending || opened) 10 else 4
        for (k in 0 until n) {
            val ph = t * 1.3f + k * 1.7f
            val life = ph - ph.toInt()
            val seed = (ph.toInt() * 7919 + k * 104729) and 0x7fffffff
            val px = CHEST_X + 4 + seed % 36
            val py = CHEST_Y + 30 - (life * 30).toInt() - (seed / 36) % 8
            dot.color = if (k % 3 == 0) Color.WHITE else glowColor
            dot.alpha = (255 * (1 - life)).toInt()
            c.drawRect((ox + px * s).toFloat(), (oy + py * s).toFloat(), (ox + (px + 1) * s).toFloat(), (oy + (py + 1) * s).toFloat(), dot)
        }
        if (isShown) postInvalidateDelayed(50)
    }
}

/** ValueAnimator bez knihovny core-ktx animací. */
private fun ValueAnimator.doOnEnd(f: () -> Unit) = addListener(object : android.animation.AnimatorListenerAdapter() {
    override fun onAnimationEnd(animation: android.animation.Animator) = f()
})

/**
 * Pixelový ukazatel týdne, který se „nabíjí“ body: výplň vůči maximu celého týdne, značky bronz / stříbro / zlato
 * s malými truhlami, přes výplň běží lesk. Při zobrazení se naplní od nuly.
 */
class PartyBar(ctx: Context, private val u: Float) : View(ctx) {
    private val p = Paint().apply { isAntiAlias = false }
    private val chestPaint = Paint().apply { isFilterBitmap = false }
    private var share = 0f
    private var shown = 0f
    private val markers = listOf(PartyRank.BRONZE, PartyRank.SILVER, PartyRank.GOLD).associateWith { ChestArt.bitmap(it, (12 * u).toInt()) }

    fun set(value: Double) {
        share = value.toFloat().coerceIn(0f, 1f)
        contentDescription = "Týden nabitý na ${(share * 100).toInt()} procent"
        ValueAnimator.ofFloat(0f, share).apply {
            duration = 1100; startDelay = 250; interpolator = DecelerateInterpolator()
            addUpdateListener { shown = it.animatedValue as Float; invalidate() }
            start()
        }
    }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val top = 14 * u; val bottom = height.toFloat() - 2 * u
        fun rect(l: Float, t: Float, r: Float, b: Float, col: Int) { p.color = col; c.drawRect(l, t, r, b, p) }
        // rám
        rect(u, top, w - u, bottom, 0xFF2E1B0E.toInt()); rect(0f, top + u, w, bottom - u, 0xFF2E1B0E.toInt())
        rect(2 * u, top + 2 * u, w - 2 * u, bottom - 2 * u, 0xFF1A120C.toInt())
        rect(2 * u, top + 2 * u, w - 2 * u, top + 3 * u, 0xFF120C08.toInt())
        // výplň: barva ranku, kterého je dosaženo vůči celému týdnu
        val inner = w - 4 * u
        val fw = inner * shown
        if (fw > 0) {
            val rank = PartyRank.of(shown.toDouble())
            val base = if (rank == PartyRank.NONE) 0xFF6E9E3A.toInt() else rank.color
            rect(2 * u, top + 2 * u, 2 * u + fw, bottom - 2 * u, base)
            rect(2 * u, top + 2 * u, 2 * u + fw, top + 4 * u, lighten(base, 1.35f))
            rect(2 * u, bottom - 4 * u, 2 * u + fw, bottom - 2 * u, lighten(base, 0.65f))
            // lesk běží přes výplň
            val t = (System.currentTimeMillis() % 2200) / 2200f
            val lx = 2 * u + (fw + 16 * u) * t - 8 * u
            p.color = 0x55FFFFFF
            c.save(); c.clipRect(2 * u, top + 2 * u, 2 * u + fw, bottom - 2 * u)
            for (k in 0 until 4) c.drawRect(lx + k * u, top + 2 * u, lx + (k + 2) * u, bottom - 2 * u, p)
            c.restore()
            postInvalidateDelayed(40)
        }
        // značky s truhlami
        markers.forEach { (rank, bmp) ->
            val x = 2 * u + inner * rank.share.toFloat()
            rect(x - u / 2, top + 2 * u, x + u / 2, bottom - 2 * u, if (shown >= rank.share) 0x88FFFFFF.toInt() else 0x88000000.toInt())
            c.drawBitmap(bmp, x - bmp.width / 2f, top - bmp.height - u, chestPaint.apply { alpha = if (shown >= rank.share) 255 else 150 })
        }
    }

    private fun lighten(c: Int, k: Float) = Color.rgb((Color.red(c) * k).toInt().coerceIn(0, 255), (Color.green(c) * k).toInt().coerceIn(0, 255), (Color.blue(c) * k).toInt().coerceIn(0, 255))
}

/** Tenký pixelový ukazatel kategorie. */
class MiniBar(ctx: Context, private val u: Float, private val share: Float, private val color: Int) : View(ctx) {
    private val p = Paint()
    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        p.color = 0x55000000; c.drawRect(0f, 0f, w, h, p)
        p.color = color; c.drawRect(0f, 0f, w * share.coerceIn(0f, 1f), h, p)
        p.color = 0x44FFFFFF; c.drawRect(0f, 0f, w * share.coerceIn(0f, 1f), u, p)
    }
}

/** Sedm teček týdne: barva podle bodů dne, budoucí dny prázdné, dnešek s rámečkem. */
class DayDots(ctx: Context, private val days: List<Int>, private val todayIdx: Int, private val u: Float) : View(ctx) {
    private val p = Paint()
    override fun onDraw(c: Canvas) {
        val step = width / 7f; val r = minOf(step, height.toFloat()) * 0.32f
        days.forEachIndexed { i, v ->
            val x = step * i + step / 2; val y = height / 2f
            if (i == todayIdx) { p.color = 0xFFFEFAE0.toInt(); c.drawRect(x - r - u, y - r - u, x + r + u, y + r + u, p) }
            p.color = when {
                v < 0 -> 0x33000000
                v >= PartyScore.DAY_MAX * 0.85 -> PartyRank.GOLD.color
                v >= PartyScore.DAY_MAX * 0.7 -> PartyRank.SILVER.color
                v >= PartyScore.DAY_MAX * 0.5 -> PartyRank.BRONZE.color
                v > 0 -> 0xFF8A7A66.toInt()
                else -> 0x55000000
            }
            c.drawRect(x - r, y - r, x + r, y + r, p)
        }
    }
}

/** Malá pixelová truhla v barvě ranku (12 × 10) – značky na ukazateli. */
object ChestArt {
    private val ROWS = listOf(
        "..OOOOOOOO..",
        ".OLLLLLLLLO.",
        "OLMMMMMMMMDO",
        "OBBBBYYBBBBO",
        "OOOOOYYOOOOO",
        "OLMMMYYMMMDO",
        "OLMMMMMMMMDO",
        "OLMMMMMMMMDO",
        "ODDDDDDDDDDO",
        ".OOOOOOOOOO.",
    )

    fun bitmap(rank: PartyRank, sizePx: Int): Bitmap {
        val base = rank.color
        fun shade(k: Float) = Color.rgb((Color.red(base) * k).toInt().coerceIn(0, 255), (Color.green(base) * k).toInt().coerceIn(0, 255), (Color.blue(base) * k).toInt().coerceIn(0, 255))
        val pal = mapOf('O' to 0xFF2A1D12.toInt(), 'L' to shade(1.25f), 'M' to base, 'D' to shade(0.6f), 'B' to 0xFF5A3A1E.toInt(), 'Y' to 0xFFF2C94A.toInt())
        val w = ROWS[0].length; val h = ROWS.size
        val small = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        ROWS.forEachIndexed { y, r -> r.forEachIndexed { x, ch -> pal[ch]?.let { small.setPixel(x, y, it) } } }
        val k = maxOf(1, sizePx / w)
        return Bitmap.createScaledBitmap(small, w * k, h * k, false)
    }
}
