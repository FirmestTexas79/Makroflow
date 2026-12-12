package cz.uhk.macroflow.pokemon.raid

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.view.View
import androidx.core.content.res.ResourcesCompat
import cz.uhk.macroflow.R
import cz.uhk.macroflow.pokemon.BattleFactory
import cz.uhk.macroflow.pokemon.Makromon
import cz.uhk.macroflow.pokemon.MakromonType
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.random.Random

/**
 * Scéna raidu na výšku (docs/adr/0175). Nahoře jmenovka bosse a velký ukazatel HP party v pixelovém rámu,
 * uprostřed lokace s bossem „jako živě“, dole karty týmu (tvůj Makromon zlatě, duchové party a pomocníci vedle)
 * v plných barvách a v ostrých celočíselných pixelech. Útoky: karta poskočí, střela letí nahoru do bosse,
 * záblesk, otřes a čísla zranění jako ve Final Fantasy. Logiku řídí [RaidFight], tenhle pohled jen přehrává.
 */
class RaidView(ctx: Context) : View(ctx) {
    companion object {
        const val W = 128
        const val H = 176
        const val FEET_Y = 120           // = raid_art.py FEET_Y

        fun typeColor(t: MakromonType): Int = when (t) {
            MakromonType.FIRE -> 0xFFFF8A2A.toInt(); MakromonType.WATER -> 0xFF4FA8F0.toInt(); MakromonType.GRASS -> 0xFF6EC25A.toInt()
            MakromonType.ELECTRIC -> 0xFFFFE04A.toInt(); MakromonType.GHOST -> 0xFF9A6CE0.toInt(); MakromonType.PSYCHIC -> 0xFFFF7AC0.toInt()
            MakromonType.DRAGON -> 0xFF6A5CFF.toInt(); MakromonType.POISON -> 0xFFB45AD8.toInt(); MakromonType.FAIRY -> 0xFFFFA8D8.toInt()
            MakromonType.GROUND -> 0xFFC8964A.toInt(); MakromonType.FLYING -> 0xFF9AC8F0.toInt(); MakromonType.BUG -> 0xFFA8C83A.toInt()
            MakromonType.NORMAL -> 0xFFF2EEE0.toInt()
        }

        /** Sprite Makromona v art pixelech (soubory jsou 10× zvětšené), oříznutý na obsah. */
        fun art(ctx: Context, name: String, crop: Boolean = false): Bitmap? {
            val id = ctx.resources.getIdentifier(name, "drawable", ctx.packageName).takeIf { it != 0 } ?: return null
            val b = BitmapFactory.decodeResource(ctx.resources, id, BitmapFactory.Options().apply { inScaled = false }) ?: return null
            val a = if (b.width >= 320) Bitmap.createScaledBitmap(b, b.width / 10, b.height / 10, false) else b
            return if (crop) cropToContent(a) else a
        }

        private fun cropToContent(b: Bitmap): Bitmap {
            var l = b.width; var t = b.height; var r = -1; var bt = -1
            for (y in 0 until b.height) for (x in 0 until b.width) if (Color.alpha(b.getPixel(x, y)) > 40) {
                if (x < l) l = x; if (x > r) r = x; if (y < t) t = y; if (y > bt) bt = y
            }
            return if (r < 0) b else Bitmap.createBitmap(b, l, t, r - l + 1, bt - t + 1)
        }
    }

    /** Karta bojovníka dole. [me] = tvůj aktivní Makromon (zlatý rám). */
    class Ally(var title: String, var owner: String, var sprite: Bitmap, val me: Boolean, var color: Int) {
        var hp = 0; var maxHp = 1; var alive = true; var status: String? = null
        internal var lift = 0f; internal var flash = 0L; internal var hurt = 0L
        internal val box = RectF()
    }

    private class Proj(val x0: Float, val y0: Float, val x1: Float, val y1: Float, val color: Int, val t0: Long, val dur: Long, val big: Boolean)
    private class Spark(val x: Float, val y: Float, val vx: Float, val vy: Float, val color: Int, val t0: Long, val life: Long, val size: Float)
    private class Floater(val text: String, val x: Float, val y: Float, val color: Int, val sizeDp: Float, val t0: Long)

    private val dp = resources.displayMetrics.density
    private val u = 1.5f * dp                             // „pixel“ rámečků UI
    private val pix = Paint().apply { isFilterBitmap = false; isAntiAlias = false }
    private val fill = Paint()
    private val flashPaint = Paint().apply { colorFilter = PorterDuffColorFilter(Color.WHITE, PorterDuff.Mode.SRC_ATOP) }
    private val hurtPaint = Paint().apply { colorFilter = PorterDuffColorFilter(0x99FF3020.toInt(), PorterDuff.Mode.SRC_ATOP) }
    private val greyPaint = Paint().apply { colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) }); alpha = 110 }
    private val font = ResourcesCompat.getFont(ctx, R.font.jersey_15)
    private val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = font; textAlign = Paint.Align.CENTER }
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = font; textAlign = Paint.Align.CENTER; style = Paint.Style.STROKE; color = 0xFF120C10.toInt(); strokeJoin = Paint.Join.ROUND }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val head = Paint()
    private val src = Rect(); private val dst = Rect()
    private val rng = Random(7)
    private val t0 = System.currentTimeMillis()

    var boss: RaidBoss = RaidBoss.IGNILEO; private set
    private var scene: Bitmap? = null
    private var bossArt: Bitmap? = null
    val allies = mutableListOf<Ally>()
    private val projs = mutableListOf<Proj>()
    private val sparks = mutableListOf<Spark>()
    private val floaters = mutableListOf<Floater>()

    /** Velký ukazatel HP party nahoře: zbývá / max (jednotky). */
    var partyMax = 1; var partyLeft = 1
    var phase = 0
    var charging = false
    /** Žetony pod HP v boji: „KOLO 3 / 8“, „UKOUSNUTO 149“; null = předsíň. */
    var chips: Pair<String, String>? = null
    private var bossFlash = 0L
    private var bossKnock = 0L
    private var bossLunge = 0L
    private var shakeUntil = 0L
    private var shakeAmp = 0f
    private var bossGone = 0f

    fun setup(b: RaidBoss, team: List<Ally>) {
        boss = b
        scene = BitmapFactory.decodeResource(resources, resources.getIdentifier(b.scene, "drawable", context.packageName),
            BitmapFactory.Options().apply { inScaled = false })
        bossArt = art(context, b.sprite, crop = true)
        allies.clear(); allies += team
        bossGone = 0f
        invalidate()
    }

    /** Karta pro Makromona (ty = [me], jinak duch / pomocník s [owner]). */
    fun ally(m: Makromon, owner: String, me: Boolean) = Ally(m.name, owner, spriteOf(m), me, typeColor(m.speciesType)).apply {
        hp = m.currentHp; maxHp = m.maxHp; alive = m.currentHp > 0
    }

    private fun spriteOf(m: Makromon) = art(context, BattleFactory.drawableName(m), crop = true) ?: Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)

    fun setMe(m: Makromon) {
        allies.firstOrNull { it.me }?.let { it.title = m.name; it.sprite = spriteOf(m); it.alive = true; it.hp = m.currentHp; it.maxHp = m.maxHp; it.status = null; it.color = typeColor(m.speciesType) }
        invalidate()
    }

    // ── geometrie scény (art pixely) ──

    private val s get() = maxOf(1, ceil(width / W.toFloat()).toInt())
    private val ox get() = (width - W * s) / 2
    /** Svislý posun scény: boss stojí hned pod jmenovkou a HP, podlaha se případně ořízne pod kartami. */
    private var oy = 0
    private fun hudBottom() = paddingTop + (6 + 58 + 10 + 22 + 10).toFloat() * dp + if (chips != null) 36 * dp else 0f
    private fun placeScene() {
        val bh = bossArt?.height ?: 64
        val want = (hudBottom() + 6 * dp - (FEET_Y - bh) * s).toInt()
        oy = if (want + H * s < height) height - H * s else want
    }
    private fun X(ax: Float) = ox + ax * s
    private fun Y(ay: Float) = oy + ay * s

    private fun bossCenter(): Pair<Float, Float> { val h = bossArt?.height ?: 64; return X(64f) to Y(FEET_Y - h * 0.55f) }
    private fun cardCenter(i: Int): Pair<Float, Float> { val b = allies[i].box; return b.centerX() to (b.top + b.height() * 0.38f) }
    private fun center(idx: Int) = if (idx == RaidFight.BOSS) bossCenter() else if (idx in allies.indices) cardCenter(idx) else bossCenter()

    // ── animace (volá fragment, po skončení zavolá done) ──

    private fun later(ms: Long, f: () -> Unit) = postDelayed(f, ms)

    fun hit(from: Int, to: Int, type: MakromonType, dmg: Int, crit: Boolean, miss: Boolean, eff: Float, done: () -> Unit) {
        val now = now()
        val fast = from != RaidFight.BOSS && allies.getOrNull(from)?.me == false
        if (from == RaidFight.BOSS) bossLunge = now else allies.getOrNull(from)?.let { hop(it) }
        val (x0, y0) = center(from); val (x1, y1) = center(to)
        val col = typeColor(type)
        projs += Proj(x0, y0, x1, y1, col, now + 120, if (fast) 260 else 360, from == RaidFight.BOSS)
        later(if (fast) 380 else 480) {
            if (miss) floaters += Floater("MINUL", x1, y1 - 14 * dp, 0xFFE8E0D0.toInt(), 22f, now())
            else {
                burst(x1, y1, col, if (crit) 22 else 14)
                if (to == RaidFight.BOSS) { bossFlash = now(); bossKnock = now() } else allies.getOrNull(to)?.let { it.flash = now(); it.hurt = now() }
                shake(if (crit) 6f else 3f, 220)
                val c = if (to == RaidFight.BOSS) (if (crit) 0xFFFFE04A.toInt() else 0xFFFFFFFF.toInt()) else 0xFFFF6A5A.toInt()
                floaters += Floater("$dmg", x1 + rnd(-10f, 10f) * dp, y1 - 6 * dp, c, if (crit) 40f else 32f, now())
                when {
                    crit -> floaters += Floater("KRITICKÝ!", x1, y1 - 34 * dp, 0xFFFFE04A.toInt(), 18f, now() + 80)
                    eff >= 2f -> floaters += Floater("SUPER ÚČINNÝ!", x1, y1 - 34 * dp, 0xFF8EF07A.toInt(), 18f, now() + 80)
                    eff in 0.01f..0.99f -> floaters += Floater("slabé…", x1, y1 - 34 * dp, 0xFFB0A8A0.toInt(), 18f, now() + 80)
                }
            }
            later(if (fast) 330 else 520, done)
        }
        invalidate()
    }

    fun aoe(type: MakromonType, hits: List<Triple<Int, Int, Int>>, done: () -> Unit) {
        bossLunge = now(); charging = false
        val col = typeColor(type)
        val (bx, by) = bossCenter()
        for (k in 0 until 30) {
            val a = Math.PI * (0.08 + 0.84 * k / 29)
            sparks += Spark(bx, by, (cos(a) * 7 * dp).toFloat(), (sin(a) * 9 * dp).toFloat(), col, now(), 700, 5 * dp)
        }
        shake(9f, 600)
        later(420) {
            hits.forEach { (t, d, _) ->
                val (x, y) = center(t)
                allies.getOrNull(t)?.let { it.flash = now(); it.hurt = now() }
                burst(x, y, col, 10)
                floaters += Floater("$d", x + rnd(-6f, 6f) * dp, y - 6 * dp, 0xFFFF6A5A.toInt(), 30f, now())
            }
            later(700, done)
        }
        invalidate()
    }

    fun chargeUp(done: () -> Unit) { charging = true; shake(2f, 900); later(1100, done); invalidate() }

    fun tickDamage(idx: Int, dmg: Int, color: Int, done: () -> Unit) {
        val (x, y) = center(idx)
        burst(x, y, color, 6)
        floaters += Floater("$dmg", x, y - 6 * dp, color, 24f, now())
        later(650, done); invalidate()
    }

    fun buff(idx: Int, up: Boolean, done: () -> Unit) {
        val (x, y) = center(idx)
        for (k in 0 until 12) sparks += Spark(x + rnd(-22f, 22f) * dp, y + rnd(-14f, 14f) * dp, 0f, if (up) -2.5f * dp else 2.5f * dp,
            if (up) 0xFF8EF0FF.toInt() else 0xFF9A90B0.toInt(), now() + k * 30, 600, 3 * dp)
        later(700, done); invalidate()
    }

    fun faint(idx: Int, done: () -> Unit) {
        allies.getOrNull(idx)?.let { it.alive = false; it.hp = 0 }
        invalidate(); later(500, done)
    }

    fun bossDown(done: () -> Unit) {
        shake(8f, 900); val (bx, by) = bossCenter(); burst(bx, by, boss.light, 40)
        val start = now()
        val r = object : Runnable { override fun run() {
            bossGone = ((now() - start) / 1200f).coerceIn(0f, 1f); invalidate()
            if (bossGone < 1f) postDelayed(this, 30) else done()
        } }
        post(r)
    }

    private fun hop(a: Ally) {
        val start = now()
        val r = object : Runnable { override fun run() {
            val f = ((now() - start) / 280f).coerceIn(0f, 1f)
            a.lift = sin(f * Math.PI).toFloat() * 14 * dp; invalidate()
            if (f < 1f) postDelayed(this, 16) else a.lift = 0f
        } }
        post(r)
    }

    private fun burst(x: Float, y: Float, col: Int, n: Int) {
        repeat(n) {
            val a = rng.nextDouble(0.0, Math.PI * 2); val v = rnd(1.5f, 6f) * dp
            sparks += Spark(x, y, (cos(a) * v).toFloat(), (sin(a) * v).toFloat(), if (it % 4 == 0) Color.WHITE else col, now(),
                rnd(250f, 520f).toLong(), (if (it % 5 == 0) 5 else 3) * dp)
        }
    }

    private fun shake(ampDp: Float, ms: Long) { shakeAmp = ampDp * dp; shakeUntil = now() + ms }
    private fun rnd(a: Float, b: Float) = a + rng.nextFloat() * (b - a)
    private fun now() = System.currentTimeMillis()

    // ── kreslení ──

    override fun onDraw(c: Canvas) {
        val s = s; val now = now(); val t = (now - t0) / 1000f
        val sh = if (now < shakeUntil) shakeAmp else 0f
        layoutCards(); placeScene()
        c.save(); c.translate(rnd(-sh, sh), rnd(-sh, sh))
        scene?.let {
            if (oy > 0) {
                head.shader = LinearGradient(0f, 0f, 0f, oy.toFloat() + s, 0xFF0E0A10.toInt(), it.getPixel(W / 2, 1), Shader.TileMode.CLAMP)
                c.drawRect(0f, 0f, width.toFloat(), oy.toFloat() + s, head)
            }
            src.set(0, 0, W, H); dst.set(ox, oy, ox + W * s, oy + H * s); c.drawBitmap(it, src, dst, pix)
        }
        ambient(c, t)
        drawBoss(c, s, now, t)
        // jemné ztmavení pod kartami, ať čtou
        val top = allies.minOfOrNull { it.box.top } ?: height.toFloat()
        head.shader = LinearGradient(0f, top - 40 * dp, 0f, height.toFloat(), 0x000E0A10, 0xC00E0A10.toInt(), Shader.TileMode.CLAMP)
        c.drawRect(0f, top - 40 * dp, width.toFloat(), height.toFloat(), head)
        allies.forEach { drawCard(c, it, now) }
        drawFx(c, now)
        c.restore()
        hud(c)
        postInvalidateDelayed(33)
    }

    private fun drawBoss(c: Canvas, s: Int, now: Long, t: Float) {
        val b = bossArt ?: return
        val bw = b.width; val bh = b.height
        val breathe = if (sin(t * 2.4f) > 0.3f) 1 else 0
        val lunge = ((now - bossLunge) / 300f).let { if (it in 0f..1f) sin(it * Math.PI).toFloat() * 3f else 0f }
        val knock = ((now - bossKnock) / 200f).let { if (it in 0f..1f) -(1 - it) * 2f else 0f }
        val (cx, cy) = bossCenter()
        val gr = (if (charging) 46f + 6f * sin(t * 9f) else 36f + 3f * sin(t * 2f)) * s
        val ga = if (charging) 0xC0 else 0x50 + 0x18 * phase
        glowPaint.shader = RadialGradient(cx, cy, gr, (boss.light and 0xFFFFFF) or (ga shl 24), boss.light and 0xFFFFFF, Shader.TileMode.CLAMP)
        c.drawCircle(cx, cy, gr, glowPaint)
        val left = 64 - bw / 2; val topA = FEET_Y - bh
        pix.alpha = (255 * (1 - bossGone)).toInt()
        src.set(0, 0, bw, bh)
        dst.set(X(left.toFloat()).toInt(), Y(topA + knock - lunge * 0.3f - breathe).toInt(), X((left + bw).toFloat()).toInt(), Y(FEET_Y + knock + lunge).toInt())
        if (charging && (now / 90) % 2 == 0L) pix.colorFilter = PorterDuffColorFilter((boss.light and 0xFFFFFF) or 0x60000000, PorterDuff.Mode.SRC_ATOP)
        else if (phase >= 2) pix.colorFilter = PorterDuffColorFilter(0x30FF2020, PorterDuff.Mode.SRC_ATOP)
        c.drawBitmap(b, src, dst, pix)
        pix.colorFilter = null; pix.alpha = 255
        if (now - bossFlash < 140) c.drawBitmap(b, src, dst, flashPaint)
    }

    // ── karty týmu ──

    private var cardScale = 1

    private fun layoutCards() {
        val n = allies.size.coerceAtLeast(1)
        val margin = 12 * dp; val gap = 8 * dp
        val slots = maxOf(n, 3)                                    // jedna až dvě karty nejsou přes celou šířku
        val cw = minOf((width - 2 * margin - gap * (slots - 1)) / slots, 132 * dp)
        val maxArt = allies.maxOfOrNull { maxOf(it.sprite.width, it.sprite.height) } ?: 48
        cardScale = maxOf(1, floor(minOf(cw - 12 * dp, 74 * dp) / maxArt).toInt())
        val spriteH = maxArt * cardScale
        val ch = spriteH + 46 * dp
        val total = n * cw + (n - 1) * gap
        var x = (width - total) / 2f
        val bottom = height - 10 * dp
        // ty uprostřed, ostatní kolem
        allies.forEach { a ->
            a.box.set(x, bottom - ch - if (a.me) 8 * dp else 0f, x + cw, bottom - if (a.me) 8 * dp else 0f)
            x += cw + gap
        }
    }

    private fun drawCard(c: Canvas, a: Ally, now: Long) {
        val b = RectF(a.box); b.offset(0f, -a.lift)
        if (now - a.hurt < 260) b.offset(sin((now - a.hurt) / 18f) * 4 * dp, 0f)
        val border = when { !a.alive -> 0xFF4A4250.toInt(); a.me -> 0xFFE8C15A.toInt(); else -> 0xFF8C7A9A.toInt() }
        plate(c, b, if (a.me) 0xE6281C24.toInt() else 0xD91A1420.toInt(), border)
        // typová páska nahoře
        fill.color = a.color; fill.alpha = if (a.alive) 255 else 90
        c.drawRect(b.left + 3 * u, b.top + 3 * u, b.right - 3 * u, b.top + 4 * u + u, fill); fill.alpha = 255
        // sprite, celočíselně
        val sp = a.sprite; val k = cardScale
        val sw = sp.width * k; val shh = sp.height * k
        val areaTop = b.top + 6 * u; val areaH = b.height() - 46 * dp
        val l = (b.centerX() - sw / 2f).toInt(); val tp = (areaTop + (areaH - shh) / 2f + 4 * dp).toInt()
        src.set(0, 0, sp.width, sp.height); dst.set(l, tp, l + sw, tp + shh)
        c.drawBitmap(sp, src, dst, if (a.alive) pix else greyPaint)
        if (a.alive && now - a.flash < 140) c.drawBitmap(sp, src, dst, flashPaint)
        else if (a.alive && now - a.hurt < 260) c.drawBitmap(sp, src, dst, hurtPaint)
        // jméno a vlastník
        val nameY = b.bottom - 26 * dp
        label(c, if (a.me) "TY" else a.owner.uppercase(), b.centerX(), nameY, 13f, if (a.me) 0xFFFFE08A.toInt() else 0xFFD8CCE0.toInt())
        // HP
        val bl = b.left + 8 * dp; val br = b.right - 8 * dp; val by = b.bottom - 18 * dp
        fill.color = 0xFF0A070C.toInt(); c.drawRect(bl - u, by - u, br + u, by + 6 * dp + u, fill)
        fill.color = 0xFF3A2A30.toInt(); c.drawRect(bl, by, br, by + 6 * dp, fill)
        val f = (a.hp.coerceAtLeast(0) / a.maxHp.toFloat()).coerceIn(0f, 1f)
        fill.color = if (f > 0.5f) 0xFF6EC25A.toInt() else if (f > 0.2f) 0xFFF2C94A.toInt() else 0xFFE0503A.toInt()
        c.drawRect(bl, by, bl + (br - bl) * f, by + 6 * dp, fill)
        fill.color = 0x55FFFFFF; c.drawRect(bl, by, bl + (br - bl) * f, by + 2 * dp, fill)
        label(c, if (a.alive) "${a.hp.coerceAtLeast(0)}/${a.maxHp}" else "PADL", b.centerX(), b.bottom - 3 * dp, 11f, if (a.alive) 0xFFB8AEC0.toInt() else 0xFFE0503A.toInt())
        a.status?.let { st ->
            val w = 26 * dp
            fill.color = if (st == "BRN") 0xFFE0602A.toInt() else 0xFFA04AC8.toInt()
            c.drawRect(b.right - w - 5 * dp, b.top + 9 * dp, b.right - 5 * dp, b.top + 22 * dp, fill)
            label(c, st, b.right - w / 2 - 5 * dp, b.top + 20 * dp, 11f, Color.WHITE)
        }
    }

    private fun label(c: Canvas, s: String, x: Float, y: Float, sizeDp: Float, color: Int) {
        txt.textSize = sizeDp * dp; stroke.textSize = txt.textSize; stroke.strokeWidth = 3 * dp
        txt.color = color; txt.alpha = 255; stroke.alpha = 255
        c.drawText(s, x, y, stroke); c.drawText(s, x, y, txt)
    }

    /** Pixelový rámeček: tmavý obrys, barevná linka, výplň, světlá hrana nahoře, ořezané rohy. */
    private fun plate(c: Canvas, r: RectF, fillColor: Int, border: Int) {
        fun box(i: Float, col: Int) {
            fill.color = col
            c.drawRect(r.left + i + u, r.top + i, r.right - i - u, r.bottom - i, fill)
            c.drawRect(r.left + i, r.top + i + u, r.right - i, r.bottom - i - u, fill)
        }
        box(0f, 0xFF0A070C.toInt()); box(u, border); box(2 * u, 0xFF0A070C.toInt()); box(3 * u, fillColor)
        fill.color = 0x22FFFFFF; c.drawRect(r.left + 3 * u, r.top + 3 * u, r.right - 3 * u, r.top + 4 * u, fill)
    }

    // ── jmenovka a HP bosse ──

    private fun hud(c: Canvas) {
        val top = paddingTop + 6 * dp
        // jmenovka
        txt.textSize = 30 * dp
        val name = boss.label.uppercase()
        val sub = "VZPOMÍNKA · ${boss.place.uppercase()}"
        val tw = maxOf(txt.measureText(name), run { txt.textSize = 12 * dp; txt.measureText(sub) }) + 56 * dp
        val plateR = RectF(width / 2f - tw / 2, top, width / 2f + tw / 2, top + 58 * dp)
        plate(c, plateR, 0xF01A1420.toInt(), 0xFFC9A24A.toInt())
        // rohové kosočtverce
        fill.color = 0xFFC9A24A.toInt()
        for (x in floatArrayOf(plateR.left + 12 * dp, plateR.right - 12 * dp)) diamond(c, x, plateR.centerY(), 4 * dp)
        label(c, name, width / 2f, plateR.top + 33 * dp, 30f, 0xFFFEFAE0.toInt())
        label(c, sub, width / 2f, plateR.top + 50 * dp, 12f, 0xFFC9A24A.toInt())

        // ukazatel HP party
        val l = 18 * dp; val r = width - 18 * dp
        val by = plateR.bottom + 10 * dp; val bh = 22 * dp
        plate(c, RectF(l - 4 * u, by - 4 * u, r + 4 * u, by + bh + 4 * u), 0xFF2A1418.toInt(), 0xFF8A3A2E.toInt())
        val f = (partyLeft / partyMax.toFloat()).coerceIn(0f, 1f)
        val fx = l + (r - l) * f
        head.shader = LinearGradient(0f, by, 0f, by + bh, intArrayOf(0xFFFF7A5A.toInt(), 0xFFD83A2A.toInt(), 0xFF8E1E18.toInt()), floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP)
        c.drawRect(l, by, fx, by + bh, head)
        fill.color = 0x40FFFFFF; c.drawRect(l, by, fx, by + 3 * dp, fill)
        // značky fází 75 / 50 / 25 %
        for ((q, ph) in listOf(0.75f to 1, 0.5f to 2, 0.25f to 3)) {
            val x = l + (r - l) * q
            fill.color = 0xAA0A070C.toInt(); c.drawRect(x - u, by, x + u, by + 5 * dp, fill); c.drawRect(x - u, by + bh - 5 * dp, x + u, by + bh, fill)
            fill.color = if (phase >= ph) 0xFFFF5A3A.toInt() else 0xFFC9A24A.toInt()
            diamond(c, x, by - 4 * u, 4 * dp)
        }
        label(c, "%,d / %,d".format(partyLeft, partyMax).replace(',', ' '), width / 2f, by + bh - 5 * dp, 17f, 0xFFFEFAE0.toInt())
        // žetony v boji
        chips?.let { (a, b) ->
            val cy = by + bh + 12 * dp
            chip(c, a, l - 2 * dp, cy, alignLeft = true)
            chip(c, b, r + 2 * dp, cy, alignLeft = false)
        }
    }

    private fun chip(c: Canvas, s: String, x: Float, y: Float, alignLeft: Boolean) {
        txt.textSize = 14 * dp
        val w = txt.measureText(s) + 20 * dp
        val r = if (alignLeft) RectF(x, y, x + w, y + 24 * dp) else RectF(x - w, y, x, y + 24 * dp)
        plate(c, r, 0xE01A1420.toInt(), 0xFF6E5A7A.toInt())
        label(c, s, r.centerX(), r.bottom - 7 * dp, 14f, 0xFFE8DCC8.toInt())
    }

    private fun diamond(c: Canvas, x: Float, y: Float, r: Float) {
        val p = android.graphics.Path().apply { moveTo(x, y - r); lineTo(x + r, y); lineTo(x, y + r); lineTo(x - r, y); close() }
        c.drawPath(p, fill)
    }

    // ── efekty ──

    private fun drawFx(c: Canvas, now: Long) {
        projs.removeAll { now > it.t0 + it.dur }
        projs.forEach { p ->
            if (now < p.t0) return@forEach
            val f = ((now - p.t0) / p.dur.toFloat()).coerceIn(0f, 1f)
            val arc = 40 * dp
            fun at(g: Float) = (p.x0 + (p.x1 - p.x0) * g) to (p.y0 + (p.y1 - p.y0) * g - sin(g * Math.PI).toFloat() * arc)
            val r = (if (p.big) 9 else 7) * dp
            for (k in 1..5) { val (tx, ty) = at((f - k * 0.05f).coerceAtLeast(0f))
                fill.color = p.color; fill.alpha = 210 - k * 38; c.drawRect(tx - r / 2, ty - r / 2, tx + r / 2, ty + r / 2, fill) }
            val (x, y) = at(f)
            fill.color = p.color; fill.alpha = 255; c.drawRect(x - r, y - r, x + r, y + r, fill)
            fill.color = Color.WHITE; c.drawRect(x - r / 2, y - r / 2, x + r / 2, y + r / 2, fill)
        }
        sparks.removeAll { now > it.t0 + it.life }
        sparks.forEach { sp ->
            if (now < sp.t0) return@forEach
            val k = (now - sp.t0) / 16f
            fill.color = sp.color; fill.alpha = (255 * (1 - (now - sp.t0) / sp.life.toFloat())).toInt().coerceIn(0, 255)
            val x = sp.x + sp.vx * k; val y = sp.y + sp.vy * k + 0.06f * dp * k * k
            c.drawRect(x, y, x + sp.size, y + sp.size, fill)
        }
        fill.alpha = 255
        floaters.removeAll { now > it.t0 + 1100 }
        floaters.forEach { fl ->
            if (now < fl.t0) return@forEach
            val f = (now - fl.t0) / 1100f
            val y = fl.y - 34 * dp * (1 - (1 - f) * (1 - f))
            val a = (255 * (1 - ((f - 0.7f) / 0.3f).coerceIn(0f, 1f))).toInt()
            txt.textSize = fl.sizeDp * dp; stroke.textSize = txt.textSize; stroke.strokeWidth = fl.sizeDp * dp * 0.16f
            txt.color = fl.color; txt.alpha = a; stroke.alpha = a
            c.drawText(fl.text, fl.x, y, stroke); c.drawText(fl.text, fl.x, y, txt)
        }
    }

    private fun square(c: Canvas, x: Float, y: Float, r: Int, s: Int) {
        val l = X(x - r / 2f); val tp = Y(y - r / 2f)
        c.drawRect(l, tp, l + r * s, tp + r * s, fill)
    }

    /** Okolí: jiskry z lávy, sníh, prach a světlo lamp. */
    private fun ambient(c: Canvas, t: Float) {
        for (k in 0 until 26) {
            val seed = k * 7919
            when (boss) {
                RaidBoss.IGNILEO -> {
                    val life = ((t * 0.35f + k * 0.13f) % 1f)
                    val x = (seed % W) + sin(t + k) * 3
                    val y = H - life * (H - 20)
                    fill.color = if (k % 3 == 0) 0xFFFFD060.toInt() else 0xFFFF7A2A.toInt(); fill.alpha = (255 * (1 - life)).toInt()
                    square(c, x, y, 1, s)
                }
                RaidBoss.AQUAVULP -> {
                    val life = ((t * 0.12f + k * 0.071f) % 1f)
                    val x = ((seed % W) + t * 6 + sin(t * 1.3f + k) * 4) % W
                    fill.color = Color.WHITE; fill.alpha = 200; square(c, x, life * H, if (k % 4 == 0) 2 else 1, s)
                }
                RaidBoss.VESSAN -> {
                    val life = ((t * 0.05f + k * 0.11f) % 1f)
                    val x = (seed % W) + sin(t * 0.7f + k) * 6
                    fill.color = 0xFFFFE0A0.toInt(); fill.alpha = (110 * sin(life * Math.PI)).toInt(); square(c, x, 30 + life * 90, 1, s)
                }
            }
        }
        fill.alpha = 255
        if (boss == RaidBoss.VESSAN) {
            val fl = 0.85f + 0.15f * sin(t * 13f) * sin(t * 7f)
            for (lx in intArrayOf(24, 104)) {
                glowPaint.shader = RadialGradient(X(lx.toFloat()), Y(26f), 30f * s * fl, 0x40FFC870, 0x00FFC870, Shader.TileMode.CLAMP)
                c.drawCircle(X(lx.toFloat()), Y(26f), 30f * s * fl, glowPaint)
            }
        }
    }
}
