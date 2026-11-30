package cz.uhk.macroflow.pokemon.alchemy

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import androidx.core.content.res.ResourcesCompat
import cz.uhk.macroflow.R
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/** Grafika Alchymie z tools/mapgen/gen_alchemy.py (pixel art; souřadnice zrcadlí generátor). */
object AlchemyArt {
    const val ICON = 20
    const val FLASK_W = 24
    const val FLASK_H = 32
    const val RELIC = 32
    // jádro scény a jeho poloha v pozadí
    const val SW = 180
    const val SH = 288
    const val CORE_X = 50
    const val CORE_Y = 40
    const val SLOT_X0 = 15
    const val SLOT_W = 30
    const val SHELF_Y0 = 34
    const val ROW_H = 38
    const val PLANK_T = 5
    const val CAUL_X = 54
    const val CAUL_Y = 228
    const val CW = 72
    const val CH = 50
    /** Střed hladiny v kotli a její poloosy (gen_alchemy.cauldron: rim 31 × 7, vnitřek −1). */
    const val LIQ_CX = 36
    const val LIQ_CY = 11
    const val LIQ_RX = 30
    const val LIQ_RY = 6
    /** Podstavce relikvií: střed horní plochy (jádro). */
    val PEDESTALS = listOf(28 to 262, 142 to 262, 166 to 262)
    /** Plameny svíček v pozadí (souřadnice pozadí) – aplikace jim kreslí blikající plamínek. */
    val CANDLES = listOf(52 to 97, 52 to 171, 52 to 248, 227 to 135, 227 to 209)

    fun plankTop(row: Int) = SHELF_Y0 + ROW_H * (row + 1) - PLANK_T
    /** Levý horní roh lahvičky na místě [i] (jádro). */
    fun slotX(i: Int) = SLOT_X0 + (i % Alchemy.COLS) * SLOT_W + 3
    fun slotY(i: Int) = plankTop(i / Alchemy.COLS) - FLASK_H

    /** Barvy tekutin tierů 1–20 (tmavá, střední, světlá, odlesk) – tools/skillart/alch_flasks.py. */
    val LIQUID = arrayOf(
        intArrayOf(0xFF921830.toInt(), 0xFFD23038.toInt(), 0xFFF66A52.toInt(), 0xFFFFB490.toInt()),
        intArrayOf(0xFF1C4690.toInt(), 0xFF2A7ED2.toInt(), 0xFF5EBAF6.toInt(), 0xFFB4EAFF.toInt()),
        intArrayOf(0xFF98226A.toInt(), 0xFFD64A9A.toInt(), 0xFFF68CC6.toInt(), 0xFFFFD0EA.toInt()),
        intArrayOf(0xFFBC4C1A.toInt(), 0xFFF08C26.toInt(), 0xFFFFC65A.toInt(), 0xFFFFECAA.toInt()),
        intArrayOf(0xFF566084.toInt(), 0xFF92A0BE.toInt(), 0xFFCCD6E8.toInt(), 0xFFF6FAFF.toInt()),
        intArrayOf(0xFF502284.toInt(), 0xFF843EC0.toInt(), 0xFFB672EA.toInt(), 0xFFE6C2FF.toInt()),
        intArrayOf(0xFF3874AE.toInt(), 0xFF6AB2E4.toInt(), 0xFFAAE0FA.toInt(), 0xFFEAFAFF.toInt()),
        intArrayOf(0xFFA65014.toInt(), 0xFFE08E1E.toInt(), 0xFFFFC84A.toInt(), 0xFFFFEEA2.toInt()),
        intArrayOf(0xFF206234.toInt(), 0xFF3A9A3C.toInt(), 0xFF7CCC52.toInt(), 0xFFC6F086.toInt()),
        intArrayOf(0xFF760C24.toInt(), 0xFFBE1830.toInt(), 0xFFEE464A.toInt(), 0xFFFF9E8C.toInt()),
        intArrayOf(0xFFA44C9A.toInt(), 0xFFE086C8.toInt(), 0xFFFABEE6.toInt(), 0xFFFFECFA.toInt()),
        intArrayOf(0xFF1C2486.toInt(), 0xFF2E46C6.toInt(), 0xFF5E82F0.toInt(), 0xFFAAC8FF.toInt()),
        intArrayOf(0xFF0C5C40.toInt(), 0xFF189856.toInt(), 0xFF4CD07A.toInt(), 0xFFAAF4B6.toInt()),
        intArrayOf(0xFF20102C.toInt(), 0xFF3C1C4A.toInt(), 0xFF642E72.toInt(), 0xFFA05AAC.toInt()),
        intArrayOf(0xFFC06610.toInt(), 0xFFF2A81C.toInt(), 0xFFFFDC46.toInt(), 0xFFFFFAB8.toInt()),
        intArrayOf(0xFFAA367C.toInt(), 0xFFE666AE.toInt(), 0xFFFFA6D6.toInt(), 0xFFFFE2F4.toInt()),
        intArrayOf(0xFF32226E.toInt(), 0xFF5C3EA8.toInt(), 0xFF9A74DA.toInt(), 0xFFD8C4FF.toInt()),
        intArrayOf(0xFFB02C1C.toInt(), 0xFFEE6622.toInt(), 0xFFFFAE3E.toInt(), 0xFFFFEA8E.toInt()),
        intArrayOf(0xFF6E8EC2.toInt(), 0xFFA6D2E6.toInt(), 0xFFDEF6EE.toInt(), 0xFFFFFFFF.toInt()),
        intArrayOf(0xFFB47E2A.toInt(), 0xFFF2C652.toInt(), 0xFFFFEEA4.toInt(), 0xFFFFFFF2.toInt())
    )
    fun liquid(tier: Int) = LIQUID[(tier - 1).coerceIn(0, LIQUID.size - 1)]

    private var bg: Bitmap? = null
    private var cauldron: Bitmap? = null
    private var fire: List<Bitmap>? = null
    private var flasks: List<Bitmap>? = null
    private var icons: List<Bitmap>? = null
    private var relics: List<Bitmap>? = null
    private var lock: Bitmap? = null
    private var elixir: Bitmap? = null

    private fun decode(ctx: Context, id: Int) = BitmapFactory.decodeResource(ctx.resources, id, BitmapFactory.Options().apply { inScaled = false })
    private fun strip(b: Bitmap, w: Int, h: Int) = (0 until b.width / w).map { Bitmap.createBitmap(b, it * w, 0, w, h) }

    fun bg(ctx: Context) = bg ?: decode(ctx, R.drawable.alch_bg).also { bg = it }
    fun cauldron(ctx: Context) = cauldron ?: decode(ctx, R.drawable.alch_cauldron).also { cauldron = it }
    fun fire(ctx: Context) = fire ?: strip(decode(ctx, R.drawable.alch_fire), 36, 16).also { fire = it }
    fun flask(ctx: Context, tier: Int): Bitmap = (flasks ?: strip(decode(ctx, R.drawable.alch_flasks), FLASK_W, FLASK_H).also { flasks = it })[(tier - 1).coerceIn(0, 19)]
    fun icon(ctx: Context, i: Int): Bitmap = (icons ?: strip(decode(ctx, R.drawable.alch_icons), ICON, ICON).also { icons = it })[i]
    fun relic(ctx: Context, i: Int): Bitmap = (relics ?: strip(decode(ctx, R.drawable.alch_relics), RELIC, RELIC).also { relics = it })[i]
    fun lock(ctx: Context) = lock ?: decode(ctx, R.drawable.alch_lock).also { lock = it }
    fun elixir(ctx: Context) = elixir ?: decode(ctx, R.drawable.alch_elixir).also { elixir = it }

    val pixel = Paint().apply { isFilterBitmap = false; isAntiAlias = false }
    val RELIC_GLOW = intArrayOf(Color.parseColor("#FF5A6A"), Color.parseColor("#5FF0D2"), Color.parseColor("#FFD25A"))
}

/**
 * Laboratoř (docs/adr/0125): pozadí, police s lahvičkami, kotel s hladinou v barvě varu, čarovný oheň, svíčky,
 * relikvie na podstavcích a bublina s esencí. Lahvičky se přetahují prstem (dvě stejné se slijí), klepnutí na kotel
 * zamíchá, klepnutí na lahvičku ukáže její název a výnos, klepnutí na relikvii její bonus.
 * Všechno se kreslí ve stejném celočíselném měřítku pixelů.
 */
class LabView(ctx: Context) : View(ctx) {
    // ── stav, který nastavuje aktivita ──
    var shelf: List<Int> = List(Alchemy.MAX_SLOTS) { 0 }
        private set
    var slots = Alchemy.BASE_SLOTS
    var brew = 0.0
    var brewTier = 1
    var relics = 0
    var amount = ""
    var amountIcon: Bitmap? = null
    var rates = ""
    var shelfFull = false
    var flaskRate: (Int) -> String = { "" }
    var onStir: () -> Unit = {}
    var onPour: (from: Int, to: Int) -> Unit = { _, _ -> }

    private val dp = resources.displayMetrics.density
    private val font: Typeface? = ResourcesCompat.getFont(ctx, R.font.jersey_15)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = font; textAlign = Paint.Align.CENTER }
    private var s = 1f                                     // měřítko pixelů
    private var ox = 0f; private var oy = 0f               // levý horní roh jádra na displeji
    private val start = System.currentTimeMillis()
    private fun t() = (System.currentTimeMillis() - start) / 1000f

    // přetahování
    private var dragFrom = -1
    private var dragging = false
    private var dragX = 0f; private var dragY = 0f
    private var downX = 0f; private var downY = 0f
    private var info: Pair<Int, Long>? = null              // místo a čas – štítek s názvem lahvičky
    private var relicInfo = -1

    // efekty
    private class Spark(var x: Float, var y: Float, var vx: Float, var vy: Float, var life: Float, val color: Int, val size: Float = 1f)
    private val sparks = mutableListOf<Spark>()
    private class Fly(val slot: Int, val tier: Int, val start: Long)
    private val flying = mutableListOf<Fly>()
    private class Pop(val slot: Int, val start: Long, val big: Boolean)
    private val pops = mutableListOf<Pop>()
    private class Label(val text: String, val x: Float, val y: Float, val start: Long, val color: Int)
    private val labels = mutableListOf<Label>()
    private var stirKick = 0f
    private var elixirAnim = -1L
    private var relicAnim: Pair<Int, Long>? = null

    /** Nová police; místa, kde nově přibyla lahvička z kotle, dostanou animaci letu z kotle. */
    fun setShelf(next: List<Int>, brewed: Boolean) {
        if (brewed) for (i in next.indices) if (shelf[i] == 0 && next[i] > 0 && i != dragFrom) flying += Fly(i, next[i], System.currentTimeMillis())
        shelf = next
    }

    fun mergeFx(slot: Int, tier: Int, skipped: Boolean) {
        pops += Pop(slot, System.currentTimeMillis(), skipped)
        val (cx, cy) = slotCenter(slot)
        val col = AlchemyArt.liquid(tier)
        repeat(if (skipped) 34 else 18) {
            val a = Random.nextFloat() * 6.283f; val v = (1.5f + Random.nextFloat() * 3f) * (if (skipped) 1.4f else 1f)
            sparks += Spark(cx, cy, cos(a) * v, sin(a) * v - 1f, 1f, if (Random.nextBoolean()) col[3] else col[2], 1f + Random.nextInt(2))
        }
        labels += Label(if (skipped) "DVOJITÁ DESTILACE!" else Alchemy.name(tier).uppercase(), cx, cy - 22 * s, System.currentTimeMillis(),
            if (skipped) Color.parseColor("#FFE07A") else Color.WHITE)
        performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
    }

    fun elixirFx() { elixirAnim = System.currentTimeMillis(); performHapticFeedback(HapticFeedbackConstants.LONG_PRESS) }

    /** Transmutace: kotel vzplane, z hladiny vystoupá relikvie a přeletí na svůj podstavec. [onDone] při dopadu. */
    private var relicDone: (() -> Unit)? = null
    fun playRelic(index: Int, onDone: () -> Unit) { relicAnim = index to System.currentTimeMillis(); relicDone = onDone; relicInfo = -1 }
    val busy get() = relicAnim != null || elixirAnim > 0

    // ── rozložení ──
    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) {
        val top = 0f
        s = max(1, min((w / AlchemyArt.SW.toFloat()).toInt(), ((h - top) / AlchemyArt.SH.toFloat()).toInt())).toFloat()
        ox = Math.round((w - AlchemyArt.SW * s) / 2f).toFloat()
        oy = Math.round(top + (h - top - AlchemyArt.SH * s) / 2f).toFloat()
    }

    private fun X(ax: Float) = ox + ax * s
    private fun Y(ay: Float) = oy + ay * s
    private fun slotCenter(i: Int) = X(AlchemyArt.slotX(i) + 12f) to Y(AlchemyArt.slotY(i) + 18f)
    private fun slotRect(i: Int) = RectF(X(AlchemyArt.SLOT_X0 + (i % Alchemy.COLS) * AlchemyArt.SLOT_W.toFloat()), Y(AlchemyArt.slotY(i) - 2f),
        X(AlchemyArt.SLOT_X0 + (i % Alchemy.COLS + 1) * AlchemyArt.SLOT_W.toFloat()), Y(AlchemyArt.plankTop(i / Alchemy.COLS) + 4f))
    private fun cauldronRect() = RectF(X(AlchemyArt.CAUL_X.toFloat()), Y(AlchemyArt.CAUL_Y - 6f), X(AlchemyArt.CAUL_X + AlchemyArt.CW.toFloat()), Y(AlchemyArt.CAUL_Y + AlchemyArt.CH.toFloat()))
    private fun relicRect(i: Int): RectF {
        val (cx, top) = AlchemyArt.PEDESTALS[i]
        return RectF(X(cx - 14f), Y(top - 34f), X(cx + 14f), Y(top + 18f))
    }
    private fun slotAt(x: Float, y: Float) = (0 until slots).firstOrNull { slotRect(it).contains(x, y) }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (busy) return true
        val x = e.x; val y = e.y
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = x; downY = y; dragging = false
                val i = slotAt(x, y)
                dragFrom = if (i != null && shelf[i] > 0) i else -1
                if (dragFrom < 0) {
                    val r = (0 until min(relics, 3)).firstOrNull { relicRect(it).contains(x, y) }
                    when {
                        r != null -> { relicInfo = if (relicInfo == r) -1 else r; performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP) }
                        cauldronRect().contains(x, y) -> stir()
                        else -> relicInfo = -1
                    }
                }
            }
            MotionEvent.ACTION_MOVE -> if (dragFrom >= 0) {
                if (!dragging && hypot(x - downX, y - downY) > 8 * dp) { dragging = true; info = null; parent?.requestDisallowInterceptTouchEvent(true) }
                dragX = x; dragY = y
            }
            MotionEvent.ACTION_UP -> {
                if (dragFrom >= 0) {
                    if (dragging) {
                        val to = slotAt(x, y)
                        val from = dragFrom
                        dragFrom = -1; dragging = false
                        if (to != null && to != from) onPour(from, to)
                    } else {
                        info = dragFrom to System.currentTimeMillis(); dragFrom = -1
                    }
                }
            }
            MotionEvent.ACTION_CANCEL -> { dragFrom = -1; dragging = false }
        }
        return true
    }

    private fun stir() {
        onStir()
        stirKick = 1f
        val cx = X(AlchemyArt.CAUL_X + AlchemyArt.LIQ_CX.toFloat()); val cy = Y(AlchemyArt.CAUL_Y + AlchemyArt.LIQ_CY.toFloat())
        val col = AlchemyArt.liquid(brewTier)
        repeat(6) {
            sparks += Spark(cx + (Random.nextFloat() - 0.5f) * 40 * s, cy, (Random.nextFloat() - 0.5f) * 1.5f, -(1.5f + Random.nextFloat() * 2.5f), 1f,
                if (Random.nextBoolean()) col[2] else col[3])
        }
        performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
    }

    // ── kreslení ──
    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        val t = t(); val now = System.currentTimeMillis()
        paint.shader = null; paint.color = Color.parseColor("#0E0A14"); c.drawRect(0f, 0f, w, h, paint)
        val bg = AlchemyArt.bg(context)
        val bx = ox - AlchemyArt.CORE_X * s; val by = oy - AlchemyArt.CORE_Y * s
        c.drawBitmap(bg, Rect(0, 0, bg.width, bg.height), RectF(bx, by, bx + bg.width * s, by + bg.height * s), AlchemyArt.pixel)

        // svíčky: blikající plamínek a dýchající záře
        AlchemyArt.CANDLES.forEachIndexed { i, (cx, cy) ->
            val fx = bx + cx * s; val fy = by + cy * s
            val fl = 0.85f + 0.15f * sin(t * 9f + i * 2.1f) + 0.08f * sin(t * 23f + i)
            paint.shader = RadialGradient(fx, fy, 22 * s * fl, Color.argb((70 * fl).toInt(), 255, 170, 80), Color.TRANSPARENT, Shader.TileMode.CLAMP)
            c.drawCircle(fx, fy, 22 * s * fl, paint); paint.shader = null
            val sway = if (sin(t * 3f + i) > 0.6f) 1 else 0
            pxRect(c, fx - s + sway * s, fy - 2 * s, 1, 1, Color.parseColor("#FFF6D0"))
            pxRect(c, fx - s, fy - s, 1, 2, Color.parseColor("#FFD25A"))
            pxRect(c, fx - 2 * s, fy, 1, 1, Color.parseColor("#FF8A2A"))
            pxRect(c, fx, fy, 1, 1, Color.parseColor("#FF8A2A"))
        }

        // relikvie na podstavcích (vznášejí se, pod nimi záře)
        for (i in 0 until min(relics, 3)) {
            if (relicAnim?.first == i) continue
            drawRelicAt(c, i, t)
        }

        drawCauldron(c, t)

        // police
        for (i in 0 until Alchemy.MAX_SLOTS) {
            val fx = X(AlchemyArt.slotX(i).toFloat()); val fy = Y(AlchemyArt.slotY(i).toFloat())
            if (i >= slots) {
                val lk = AlchemyArt.lock(context)
                c.drawBitmap(lk, Rect(0, 0, lk.width, lk.height), RectF(fx, fy, fx + lk.width * s, fy + lk.height * s), AlchemyArt.pixel)
                continue
            }
            val tier = shelf[i]
            if (tier <= 0 || (dragging && i == dragFrom) || flying.any { it.slot == i }) continue
            // cíl tažení: stejná lahvička = zelený rámeček (slije se)
            if (dragging && dragFrom >= 0 && slotAt(dragX, dragY) == i) {
                val same = shelf[dragFrom] == tier && (tier < Alchemy.TIERS)
                highlight(c, i, if (same) Color.parseColor("#7CF0D2") else Color.parseColor("#C9A25A"))
            }
            drawFlask(c, i, tier, fx, fy, t, now)
        }
        if (dragging && dragFrom >= 0) {
            val to = slotAt(dragX, dragY)
            if (to != null && shelf[to] == 0) highlight(c, to, Color.parseColor("#C9A25A"))
        }

        // lahvičky letící z kotle na polici
        val fit = flying.iterator()
        while (fit.hasNext()) {
            val f = fit.next()
            val p = ((now - f.start) / 520f).coerceIn(0f, 1f)
            if (p >= 1f) { fit.remove(); pops += Pop(f.slot, now, false); continue }
            val sx = X(AlchemyArt.CAUL_X + AlchemyArt.LIQ_CX - 12f); val sy = Y(AlchemyArt.CAUL_Y - 20f)
            val ex = X(AlchemyArt.slotX(f.slot).toFloat()); val ey = Y(AlchemyArt.slotY(f.slot).toFloat())
            val q = 1 - p; val kx = (sx + ex) / 2; val ky = min(sy, ey) - 40 * s
            val x = q * q * sx + 2 * q * p * kx + p * p * ex; val y = q * q * sy + 2 * q * p * ky + p * p * ey
            val b = AlchemyArt.flask(context, f.tier)
            c.drawBitmap(b, Rect(0, 0, b.width, b.height), RectF(x, y, x + b.width * s, y + b.height * s), AlchemyArt.pixel)
            if (Random.nextFloat() < 0.6f) sparks += Spark(x + 12 * s, y + 20 * s, 0f, 0.3f, 0.6f, AlchemyArt.liquid(f.tier)[3])
        }

        // jiskry a páry
        val it = sparks.iterator()
        while (it.hasNext()) {
            val p = it.next()
            p.x += p.vx * s * 0.5f; p.y += p.vy * s * 0.5f; p.vy += 0.05f; p.life -= 0.02f
            if (p.life <= 0) { it.remove(); continue }
            paint.color = p.color; paint.alpha = (255 * min(1f, p.life * 1.5f)).toInt()
            val q = Math.round(p.size) * s
            c.drawRect(Math.round(p.x / s) * s, Math.round(p.y / s) * s, Math.round(p.x / s) * s + q, Math.round(p.y / s) * s + q, paint)
        }
        paint.alpha = 255

        // tažená lahvička – zvednutá, se stínem
        if (dragging && dragFrom >= 0) {
            val b = AlchemyArt.flask(context, shelf[dragFrom])
            val k = s * 1.25f
            val x = dragX - 12 * k; val y = dragY - 26 * k
            paint.color = Color.argb(90, 0, 0, 0); c.drawOval(dragX - 10 * s, dragY + 6 * s, dragX + 10 * s, dragY + 10 * s, paint)
            c.drawBitmap(b, Rect(0, 0, b.width, b.height), RectF(x, y, x + b.width * k, y + b.height * k), AlchemyArt.pixel)
        }

        // nápisy (název slité lahvičky, štítek po klepnutí)
        text.textAlign = Paint.Align.CENTER
        val lt = labels.iterator()
        while (lt.hasNext()) {
            val l = lt.next(); val p = (now - l.start) / 1300f
            if (p >= 1f) { lt.remove(); continue }
            text.textSize = 17 * dp; text.color = (l.color and 0x00FFFFFF) or ((255 * (1 - p * p)).toInt() shl 24)
            outlined(c, l.text, l.x.coerceIn(70 * dp, w - 70 * dp), l.y - p * 18 * dp)
        }
        info?.let { (i, at) ->
            if (now - at > 2600 || shelf.getOrNull(i) == 0) { info = null; return@let }
            val (cx, cy) = slotCenter(i)
            tooltip(c, "${Alchemy.name(shelf[i])} · tier ${shelf[i]}", "+${flaskRate(shelf[i])}/s", cx, cy - 24 * s)
        }

        drawHeader(c, w)
        if (relicInfo in 0 until min(relics, 3)) drawRelicInfo(c, relicInfo)
        relicAnim?.let { drawRelicAnim(c, it.first, (now - it.second) / 1000f, t) }
        if (elixirAnim > 0) drawElixir(c, (now - elixirAnim) / 1000f, t)
        stirKick = max(0f, stirKick - 0.05f)
        postInvalidateOnAnimation()
    }

    private fun pxRect(c: Canvas, x: Float, y: Float, w: Int, h: Int, col: Int) {
        paint.color = col; c.drawRect(x, y, x + w * s, y + h * s, paint)
    }

    private fun highlight(c: Canvas, i: Int, col: Int) {
        val r = slotRect(i)
        paint.style = Paint.Style.STROKE; paint.strokeWidth = s; paint.color = col
        c.drawRect(r.left + s, r.top, r.right - s, r.bottom - 5 * s, paint)
        paint.style = Paint.Style.FILL
        paint.color = (col and 0x00FFFFFF) or (0x30 shl 24); c.drawRect(r.left + s, r.top, r.right - s, r.bottom - 5 * s, paint)
    }

    private fun drawFlask(c: Canvas, i: Int, tier: Int, fx: Float, fy: Float, t: Float, now: Long) {
        // záře vysokých tierů (od 10. tieru, pulsuje)
        if (tier >= 10) {
            val col = AlchemyArt.liquid(tier)[2]
            val k = 0.5f + 0.5f * sin(t * 2f + i)
            val r = (10 + tier * 0.5f) * s
            paint.shader = RadialGradient(fx + 12 * s, fy + 20 * s, r, (col and 0x00FFFFFF) or ((40 + 40 * k).toInt() shl 24), Color.TRANSPARENT, Shader.TileMode.CLAMP)
            c.drawCircle(fx + 12 * s, fy + 20 * s, r, paint); paint.shader = null
        }
        // stín na prkně
        paint.color = Color.argb(70, 0, 0, 0); c.drawRect(fx + 4 * s, fy + 31 * s, fx + 21 * s, fy + 32 * s, paint)
        val pop = pops.firstOrNull { it.slot == i }
        var k = 1f
        if (pop != null) {
            val p = (now - pop.start) / 380f
            if (p >= 1f) pops.remove(pop) else k = 1f + (if (pop.big) 0.45f else 0.25f) * sin(p * Math.PI.toFloat())
        }
        val b = AlchemyArt.flask(context, tier)
        val w = b.width * s * k; val h = b.height * s * k
        val cx = fx + 12 * s
        c.drawBitmap(b, Rect(0, 0, b.width, b.height), RectF(cx - w / 2, fy + 32 * s - h, cx + w / 2, fy + 32 * s), AlchemyArt.pixel)
    }

    private fun drawRelicAt(c: Canvas, i: Int, t: Float) {
        val (cx, top) = AlchemyArt.PEDESTALS[i]
        val bob = Math.round(sin(t * 1.6f + i * 1.3f) * 1.5f).toFloat()
        val col = AlchemyArt.RELIC_GLOW[i]
        val gx = X(cx.toFloat()); val gy = Y(top - 16f + bob)
        paint.shader = RadialGradient(gx, gy, 22 * s, (col and 0x00FFFFFF) or (0x60 shl 24), Color.TRANSPARENT, Shader.TileMode.CLAMP)
        c.drawCircle(gx, gy, 22 * s, paint); paint.shader = null
        val r = AlchemyArt.relic(context, i)
        val x = X(cx - 16f); val y = Y(top - 33f + bob)
        c.drawBitmap(r, Rect(0, 0, r.width, r.height), RectF(x, y, x + r.width * s, y + r.height * s), AlchemyArt.pixel)
        if (Random.nextFloat() < 0.04f) sparks += Spark(gx + (Random.nextFloat() - 0.5f) * 24 * s, gy, 0f, -0.6f, 0.9f, col)
    }

    private fun drawCauldron(c: Canvas, t: Float) {
        val cx0 = X(AlchemyArt.CAUL_X.toFloat()); val cy0 = Y(AlchemyArt.CAUL_Y.toFloat())
        // oheň (rychleji, když se míchá)
        val fires = AlchemyArt.fire(context)
        val fr = fires[((t * (7 + stirKick * 10)).toInt()) % fires.size]
        val fx = cx0 + 18 * s; val fy = cy0 + (AlchemyArt.CH - 15) * s
        paint.shader = RadialGradient(fx + 18 * s, fy + 10 * s, 40 * s, Color.argb(110, 230, 90, 220), Color.TRANSPARENT, Shader.TileMode.CLAMP)
        c.drawCircle(fx + 18 * s, fy + 10 * s, 40 * s, paint); paint.shader = null
        c.drawBitmap(fr, Rect(0, 0, fr.width, fr.height), RectF(fx, fy, fx + fr.width * s, fy + fr.height * s), AlchemyArt.pixel)
        // hladina: pixel po pixelu – barva varu, vlnky, odlesk; čím blíž je lahvička hotová, tím víc svítí
        val col = AlchemyArt.liquid(brewTier)
        val glow = brew.toFloat()
        val lcx = AlchemyArt.LIQ_CX; val lcy = AlchemyArt.LIQ_CY
        for (dy in -AlchemyArt.LIQ_RY..AlchemyArt.LIQ_RY) for (dx in -AlchemyArt.LIQ_RX..AlchemyArt.LIQ_RX) {
            val e = (dx * dx) / (AlchemyArt.LIQ_RX * AlchemyArt.LIQ_RX).toFloat() + (dy * dy) / (AlchemyArt.LIQ_RY * AlchemyArt.LIQ_RY).toFloat()
            if (e > 1f) continue
            val wave = sin(dx * 0.45f + t * 3f + dy * 0.8f) + sin(dx * 0.17f - t * 2.1f) * 0.8f + stirKick * sin(dx * 0.9f + t * 12f) * 2f
            var v = 1.2f - dy * 0.12f + wave * 0.35f + glow * 0.8f - e * 0.6f
            if (dx in -18..-8 && dy == -3) v += 1.2f                           // odlesk měsíce
            val ci = v.toInt().coerceIn(0, 3)
            paint.color = col[ci]
            c.drawRect(cx0 + (lcx + dx) * s, cy0 + (lcy + dy) * s, cx0 + (lcx + dx + 1) * s, cy0 + (lcy + dy + 1) * s, paint)
        }
        // bublinky na hladině
        for (k in 0 until 5) {
            val ph = (t * (0.7f + 0.15f * k + stirKick) + k * 0.37f) % 1f
            val bxx = lcx - 22 + ((k * 13 + (t * 0.5f).toInt() * 7) % 44)
            val byy = lcy - 3 + (k % 3) * 2
            val r = if (ph < 0.7f) 1 else 2
            paint.color = if (ph < 0.85f) col[3] else col[2]
            c.drawRect(cx0 + bxx * s, cy0 + byy * s, cx0 + (bxx + r) * s, cy0 + (byy + r) * s, paint)
            if (ph > 0.93f && Random.nextFloat() < 0.3f) sparks += Spark(cx0 + bxx * s, cy0 + byy * s, (Random.nextFloat() - 0.5f), -1.2f, 0.7f, col[3])
        }
        // pára
        for (k in 0 until 6) {
            val p = ((t * 0.28f + k / 6f) % 1f)
            val sx = cx0 + (lcx - 20 + k * 8 + sin(t + k) * 3) * s
            val sy = cy0 + (lcy - 4 - p * 44) * s
            val size = Math.round(1 + p * 3) * s
            paint.color = Color.argb((80 * (1 - p)).toInt(), 200, 230, 225)
            c.drawRect(Math.round(sx / s) * s, Math.round(sy / s) * s, Math.round(sx / s) * s + size, Math.round(sy / s) * s + size, paint)
        }
        val k = AlchemyArt.cauldron(context)
        val shake = if (stirKick > 0.5f) Math.round(sin(t * 60f)) * s else 0f
        c.drawBitmap(k, Rect(0, 0, k.width, k.height), RectF(cx0 + shake, cy0, cx0 + shake + k.width * s, cy0 + k.height * s), AlchemyArt.pixel)
        // var: proužek pod kotlem (pixelový) a hláška při plné polici
        val bw = 40; val bx0 = cx0 + (AlchemyArt.CW / 2 - bw / 2) * s; val byy = cy0 + (AlchemyArt.CH + 3) * s
        pxRect(c, bx0 - s, byy - s, bw + 2, 4, Color.parseColor("#140A1A"))
        pxRect(c, bx0, byy, bw, 2, Color.parseColor("#2A1634"))
        val filled = (bw * brew).toInt().coerceIn(0, bw)
        if (filled > 0) { pxRect(c, bx0, byy, filled, 2, col[2]); pxRect(c, bx0, byy, filled, 1, col[3]) }
        if (shelfFull) {
            text.textSize = 15 * dp; text.color = Color.parseColor("#FFB4C8")
            outlined(c, "Police je plná – slij lahvičky", X(AlchemyArt.SW / 2f), byy + 18 * dp)
        }
    }

    private fun drawHeader(c: Canvas, w: Float) {
        text.textSize = 28 * dp; text.textAlign = Paint.Align.CENTER
        val tw = text.measureText(amount) + 46 * dp
        val br = RectF(w / 2 - tw / 2, 8 * dp, w / 2 + tw / 2, 8 * dp + 42 * dp)
        paint.color = Color.parseColor("#E63C2048"); c.drawRoundRect(br, 21 * dp, 21 * dp, paint)
        paint.style = Paint.Style.STROKE; paint.strokeWidth = 3 * dp; paint.color = Color.parseColor("#160A1C"); c.drawRoundRect(br, 21 * dp, 21 * dp, paint)
        paint.strokeWidth = 1.2f * dp; paint.color = Color.parseColor("#C9A25A")
        c.drawRoundRect(RectF(br.left + 3 * dp, br.top + 3 * dp, br.right - 3 * dp, br.bottom - 3 * dp), 18 * dp, 18 * dp, paint)
        paint.style = Paint.Style.FILL
        amountIcon?.let { c.drawBitmap(it, Rect(0, 0, it.width, it.height), RectF(br.right - 37 * dp, br.top + 6 * dp, br.right - 7 * dp, br.top + 36 * dp), AlchemyArt.pixel) }
        text.color = Color.parseColor("#F8EEFF")
        c.drawText(amount, br.centerX() - 15 * dp, br.bottom - 11 * dp, text)
        text.textSize = 16 * dp; text.color = Color.parseColor("#E4D4F0")
        outlined(c, rates, w / 2, br.bottom + 19 * dp)
    }

    private fun tooltip(c: Canvas, a: String, b: String, cx: Float, bottom: Float) {
        text.textSize = 16 * dp
        val tw = max(text.measureText(a), text.measureText(b)) + 20 * dp
        val r = RectF((cx - tw / 2).coerceIn(4 * dp, width - tw - 4 * dp), bottom - 44 * dp, 0f, bottom)
        r.right = r.left + tw
        paint.color = Color.parseColor("#F02A1634"); c.drawRoundRect(r, 8 * dp, 8 * dp, paint)
        paint.style = Paint.Style.STROKE; paint.strokeWidth = 2 * dp; paint.color = Color.parseColor("#C9A25A"); c.drawRoundRect(r, 8 * dp, 8 * dp, paint)
        paint.style = Paint.Style.FILL
        text.color = Color.parseColor("#F8EEFF"); c.drawText(a, r.centerX(), r.top + 19 * dp, text)
        text.color = Color.parseColor("#7CF0D2"); c.drawText(b, r.centerX(), r.top + 37 * dp, text)
    }

    private fun drawRelicInfo(c: Canvas, i: Int) {
        val rel = Alchemy.Relic.entries[i]
        text.textSize = 16 * dp
        val pad = 12 * dp
        val lines = wrap(rel.text, width - 16 * dp - 2 * pad)
        val boxH = pad + 26 * dp + lines.size * 20 * dp + pad * 0.5f
        val bottom = relicRect(i).top - 6 * dp
        val box = RectF(8 * dp, bottom - boxH, width - 8 * dp, bottom)
        paint.color = Color.parseColor("#F2241230"); c.drawRoundRect(box, 10 * dp, 10 * dp, paint)
        paint.style = Paint.Style.STROKE; paint.strokeWidth = 3 * dp; paint.color = AlchemyArt.RELIC_GLOW[i]; c.drawRoundRect(box, 10 * dp, 10 * dp, paint)
        paint.style = Paint.Style.FILL
        text.textAlign = Paint.Align.LEFT
        text.textSize = 21 * dp; text.color = AlchemyArt.RELIC_GLOW[i]
        outlined(c, rel.label.uppercase(), box.left + pad, box.top + pad + 16 * dp)
        text.textSize = 16 * dp; text.color = Color.parseColor("#F8EEFF")
        var y = box.top + pad + 26 * dp + 14 * dp
        for (l in lines) { outlined(c, l, box.left + pad, y); y += 20 * dp }
        text.textAlign = Paint.Align.CENTER
    }

    private fun ease(p: Float) = p * p * (3 - 2 * p)

    /** Transmutace: 0–1,3 s kotel vzkypí do běla, 1,3–3,3 s relikvie nad kotlem v paprscích s nápisem, pak let na podstavec. */
    private fun drawRelicAnim(c: Canvas, i: Int, t: Float, tt: Float) {
        val col = AlchemyArt.RELIC_GLOW[i]
        val lx = X(AlchemyArt.CAUL_X + AlchemyArt.LIQ_CX.toFloat()); val ly = Y(AlchemyArt.CAUL_Y + AlchemyArt.LIQ_CY.toFloat())
        if (t < 1.3f) {
            stirKick = 1f
            val k = t / 1.3f
            paint.shader = RadialGradient(lx, ly, (40 + 120 * k) * s, Color.argb((200 * k).toInt(), 230, 255, 245), Color.TRANSPARENT, Shader.TileMode.CLAMP)
            c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint); paint.shader = null
            repeat(3) { sparks += Spark(lx + (Random.nextFloat() - 0.5f) * 50 * s, ly, (Random.nextFloat() - 0.5f) * 3, -(2 + Random.nextFloat() * 4), 1f, if (Random.nextBoolean()) Color.WHITE else col) }
            return
        }
        if (t < 1.7f) { paint.color = Color.argb((220 * (1 - (t - 1.3f) / 0.4f)).toInt(), 245, 255, 250); c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint) }
        val (pcx, ptop) = AlchemyArt.PEDESTALS[i]
        val center = width / 2f to Y(AlchemyArt.SH * 0.42f)
        val big = AlchemyArt.RELIC * s * 2.2f; val small = AlchemyArt.RELIC * s
        val ex = X(pcx.toFloat()); val ey = Y(ptop - 17f)
        val (x, y, size) = when {
            t < 2.2f -> { val p = ease(((t - 1.3f) / 0.9f).coerceIn(0f, 1f)); Triple(lx + (center.first - lx) * p, ly + (center.second - ly) * p, big * (0.2f + 0.8f * p)) }
            t < 3.4f -> Triple(center.first, center.second + sin((t - 2.2f) * 3f) * 3 * dp, big)
            else -> {
                val p = ease(((t - 3.4f) / 0.8f).coerceIn(0f, 1f)); val q = 1 - p
                val kx = (center.first + ex) / 2; val ky = min(center.second, ey) - 50 * dp
                Triple(q * q * center.first + 2 * q * p * kx + p * p * ex, q * q * center.second + 2 * q * p * ky + p * p * ey, big + (small - big) * p)
            }
        }
        val rays = if (t < 3.4f) min(1f, (t - 1.3f) / 0.6f) else max(0f, 1 - (t - 3.4f) / 0.5f)
        if (rays > 0f) {
            paint.shader = RadialGradient(x, y, size * 1.5f, (col and 0x00FFFFFF) or ((170 * rays).toInt() shl 24), Color.TRANSPARENT, Shader.TileMode.CLAMP)
            c.drawCircle(x, y, size * 1.5f, paint); paint.shader = null
            c.save(); c.rotate(tt * 30f, x, y)
            paint.color = (col and 0x00FFFFFF) or ((90 * rays).toInt() shl 24)
            val path = Path()
            for (k in 0 until 12) {
                val a0 = Math.toRadians(k * 30.0 - 5); val a1 = Math.toRadians(k * 30.0 + 5)
                path.moveTo(x, y)
                path.lineTo(x + cos(a0).toFloat() * size * 1.7f, y + sin(a0).toFloat() * size * 1.7f)
                path.lineTo(x + cos(a1).toFloat() * size * 1.7f, y + sin(a1).toFloat() * size * 1.7f)
                path.close()
            }
            c.drawPath(path, paint); c.restore()
        }
        val r = AlchemyArt.relic(context, i)
        c.drawBitmap(r, Rect(0, 0, r.width, r.height), RectF(x - size / 2, y - size / 2, x + size / 2, y + size / 2), AlchemyArt.pixel)
        if (t in 1.7f..3.5f) {
            val al = (min(1f, (t - 1.7f) / 0.4f) * min(1f, (3.5f - t) / 0.3f)).coerceIn(0f, 1f)
            text.textSize = 18 * dp; text.color = Color.argb((255 * al).toInt(), 230, 255, 245)
            outlined(c, "✦ TRANSMUTACE ✦", width / 2f, center.second + big / 2 + 26 * dp)
            text.textSize = 30 * dp; text.color = (col and 0x00FFFFFF) or ((255 * al).toInt() shl 24)
            outlined(c, Alchemy.Relic.entries[i].label.uppercase(), width / 2f, center.second + big / 2 + 58 * dp)
        }
        if (t >= 4.2f) {
            repeat(24) { k ->
                val a = k / 24f * 6.283f
                sparks += Spark(ex, ey, cos(a) * 4, sin(a) * 4, 1f, col, 1.5f)
            }
            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            relicAnim = null
            relicDone?.invoke(); relicDone = null
            relicInfo = i
        }
    }

    /** Elixír života: tma, zlatozelené paprsky, elixír v ruce velký uprostřed, nápis. Trvá ~5 s. */
    private fun drawElixir(c: Canvas, t: Float, tt: Float) {
        if (t > 5.2f) { elixirAnim = -1; return }
        val w = width.toFloat(); val h = height.toFloat()
        val fade = min(1f, t / 0.5f) * min(1f, (5.2f - t) / 0.5f)
        paint.color = Color.argb((190 * fade).toInt(), 6, 10, 8); c.drawRect(0f, 0f, w, h, paint)
        val cx = w / 2; val cy = h * 0.42f
        val col = Color.parseColor("#B6FF8A")
        paint.shader = RadialGradient(cx, cy, 150 * dp, (col and 0x00FFFFFF) or ((160 * fade).toInt() shl 24), Color.TRANSPARENT, Shader.TileMode.CLAMP)
        c.drawCircle(cx, cy, 150 * dp, paint); paint.shader = null
        c.save(); c.rotate(tt * 20f, cx, cy)
        paint.color = Color.argb((80 * fade).toInt(), 255, 236, 150)
        val path = Path()
        for (k in 0 until 16) {
            val a0 = Math.toRadians(k * 22.5 - 4); val a1 = Math.toRadians(k * 22.5 + 4)
            path.moveTo(cx, cy)
            path.lineTo(cx + cos(a0).toFloat() * 260 * dp, cy + sin(a0).toFloat() * 260 * dp)
            path.lineTo(cx + cos(a1).toFloat() * 260 * dp, cy + sin(a1).toFloat() * 260 * dp); path.close()
        }
        c.drawPath(path, paint); c.restore()
        val e = AlchemyArt.elixir(context)
        val k = max(3f, s * 2f) * (0.6f + 0.4f * ease(min(1f, t / 0.8f)))
        val bob = sin(tt * 2f) * 4 * dp
        c.drawBitmap(e, Rect(0, 0, e.width, e.height), RectF(cx - e.width * k / 2, cy - e.height * k / 2 + bob, cx + e.width * k / 2, cy + e.height * k / 2 + bob), AlchemyArt.pixel)
        if (Random.nextFloat() < 0.5f) sparks += Spark(cx + (Random.nextFloat() - 0.5f) * 120 * dp, cy + 80 * dp, 0f, -1.4f, 1f, if (Random.nextBoolean()) col else Color.parseColor("#FFE08A"))
        text.textAlign = Paint.Align.CENTER
        text.textSize = 18 * dp; text.color = Color.argb((255 * fade).toInt(), 230, 255, 220)
        outlined(c, "✦ DVA ELIXÍRY MUDRCŮ SE SLILY ✦", cx, cy + e.height * k / 2 + 34 * dp)
        text.textSize = 34 * dp; text.color = (col and 0x00FFFFFF) or ((255 * fade).toInt() shl 24)
        outlined(c, "ELIXÍR ŽIVOTA", cx, cy + e.height * k / 2 + 72 * dp)
        text.textSize = 16 * dp; text.color = Color.argb((255 * fade).toInt(), 248, 238, 255)
        outlined(c, "Prastarý z Písečné hrobky čeká.", cx, cy + e.height * k / 2 + 98 * dp)
    }

    private fun outlined(c: Canvas, s: String, x: Float, y: Float) {
        val col = text.color
        text.color = (Color.parseColor("#0E0612") and 0x00FFFFFF) or (Color.alpha(col) shl 24)
        c.drawText(s, x + dp, y + dp, text)
        text.color = col; c.drawText(s, x, y, text)
    }

    private fun wrap(s: String, maxW: Float): List<String> {
        val out = mutableListOf<String>(); var cur = ""
        for (word in s.split(" ")) {
            val t = if (cur.isEmpty()) word else "$cur $word"
            if (text.measureText(t) <= maxW) cur = t else { if (cur.isNotEmpty()) out += cur; cur = word }
        }
        if (cur.isNotEmpty()) out += cur
        return out
    }

}
