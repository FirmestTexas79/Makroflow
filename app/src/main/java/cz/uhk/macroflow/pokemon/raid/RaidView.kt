package cz.uhk.macroflow.pokemon.raid

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.Shader
import android.view.View
import androidx.core.content.res.ResourcesCompat
import cz.uhk.macroflow.R
import cz.uhk.macroflow.pokemon.BattleFactory
import cz.uhk.macroflow.pokemon.Makromon
import cz.uhk.macroflow.pokemon.MakromonType
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Scéna raidu na výšku (docs/adr/0175): lokace s bossem „jako živě“, dole tým zezadu jako siluety proti světlu bosse.
 * Vše v art pixelech scény (128 × 176) zvětšených celočíselně. Animace útoků: výpad, střela zdola nahoru,
 * záblesk, otřes, čísla zranění jako ve Final Fantasy. Logiku řídí [RaidFight], tenhle pohled jen přehrává.
 */
class RaidView(ctx: Context) : View(ctx) {
    companion object {
        const val W = 128
        const val H = 176
        const val FEET_Y = 120           // = raid_art.py FEET_Y
        /** Místa duchů (střed, nohy) v art pixelech, poloviční velikost. */
        private val SLOTS = listOf(28 to 156, 100 to 156, 17 to 142, 111 to 142, 64 to 134)
        private const val ME_FEET = H + 16

        fun typeColor(t: MakromonType): Int = when (t) {
            MakromonType.FIRE -> 0xFFFF8A2A.toInt(); MakromonType.WATER -> 0xFF4FA8F0.toInt(); MakromonType.GRASS -> 0xFF6EC25A.toInt()
            MakromonType.ELECTRIC -> 0xFFFFE04A.toInt(); MakromonType.GHOST -> 0xFF9A6CE0.toInt(); MakromonType.PSYCHIC -> 0xFFFF7AC0.toInt()
            MakromonType.DRAGON -> 0xFF6A5CFF.toInt(); MakromonType.POISON -> 0xFFB45AD8.toInt(); MakromonType.FAIRY -> 0xFFFFA8D8.toInt()
            MakromonType.GROUND -> 0xFFC8964A.toInt(); MakromonType.FLYING -> 0xFF9AC8F0.toInt(); MakromonType.BUG -> 0xFFA8C83A.toInt()
            MakromonType.NORMAL -> 0xFFF2EEE0.toInt()
        }

        /** Sprite Makromona v art pixelech (soubory jsou 10× zvětšené). */
        fun art(ctx: Context, name: String): Bitmap? {
            val id = ctx.resources.getIdentifier(name, "drawable", ctx.packageName).takeIf { it != 0 } ?: return null
            val b = BitmapFactory.decodeResource(ctx.resources, id, BitmapFactory.Options().apply { inScaled = false }) ?: return null
            return if (b.width >= 320) Bitmap.createScaledBitmap(b, b.width / 10, b.height / 10, false) else b
        }

        /** Silueta proti světlu: tmavá výplň s nádechem původních barev, světlý okraj nahoře a po stranách. */
        fun silhouette(src: Bitmap, light: Int, half: Boolean): Bitmap {
            val b = if (half) Bitmap.createScaledBitmap(src, src.width / 2, src.height / 2, false) else src
            val w = b.width; val h = b.height
            val px = IntArray(w * h); b.getPixels(px, 0, w, 0, 0, w, h)
            val out = IntArray(w * h)
            fun solid(x: Int, y: Int) = x in 0 until w && y in 0 until h && Color.alpha(px[y * w + x]) > 40
            val lr = Color.red(light); val lg = Color.green(light); val lb = Color.blue(light)
            for (y in 0 until h) for (x in 0 until w) {
                if (!solid(x, y)) continue
                val o = px[y * w + x]
                var r = 22 + (Color.red(o) * 0.16f).toInt(); var g = 18 + (Color.green(o) * 0.16f).toInt(); var bl = 28 + (Color.blue(o) * 0.16f).toInt()
                val top = !solid(x, y - 1)
                val side = (!solid(x - 1, y) || !solid(x + 1, y)) && y < h * 0.7f
                if (top) { r = lr; g = lg; bl = lb }
                else if (side) { r = (r + lr) / 2; g = (g + lg) / 2; bl = (bl + lb) / 2 }
                out[y * w + x] = Color.rgb(r, g, bl)
            }
            return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
        }
    }

    class Ally(val name: String, var sil: Bitmap, var x: Int, var feet: Int, val big: Boolean) {
        var hp = 1f; var alive = true; var alpha = 1f; var lift = 0f; var flash = 0L
    }

    private class Proj(val x0: Float, val y0: Float, val x1: Float, val y1: Float, val color: Int, val t0: Long, val dur: Long, val big: Boolean)
    private class Spark(var x: Float, var y: Float, val vx: Float, val vy: Float, val color: Int, val t0: Long, val life: Long, val size: Int = 1)
    private class Floater(val text: String, val x: Float, val y: Float, val color: Int, val sizeArt: Float, val t0: Long)

    private val pix = Paint().apply { isFilterBitmap = false; isAntiAlias = false }
    private val fill = Paint()
    private val flashPaint = Paint().apply { colorFilter = PorterDuffColorFilter(Color.WHITE, PorterDuff.Mode.SRC_ATOP) }
    private val font = ResourcesCompat.getFont(ctx, R.font.jersey_15)
    private val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = font; textAlign = Paint.Align.CENTER }
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = font; textAlign = Paint.Align.CENTER; style = Paint.Style.STROKE; color = 0xFF120C10.toInt() }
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
    private var bossFlash = 0L
    private var bossKnock = 0L
    private var bossLunge = 0L
    private var shakeUntil = 0L
    private var shakeAmp = 0f
    private var bossGone = 0f

    fun setup(b: RaidBoss, me: Makromon?, ghosts: List<Pair<String, Makromon>>) {
        boss = b
        scene = BitmapFactory.decodeResource(resources, resources.getIdentifier(b.scene, "drawable", context.packageName),
            BitmapFactory.Options().apply { inScaled = false })
        bossArt = art(context, b.sprite)
        allies.clear()
        me?.let { allies += Ally(it.name, sil(it, false), 64, ME_FEET, true) }
        ghosts.take(SLOTS.size).forEachIndexed { i, (n, m) -> allies += Ally(n, sil(m, true), SLOTS[i].first, SLOTS[i].second, false) }
        bossGone = 0f
        invalidate()
    }

    private fun sil(m: Makromon, half: Boolean): Bitmap {
        val a = art(context, BattleFactory.drawableName(m)) ?: Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888)
        return silhouette(a, boss.light, half)
    }

    fun setMe(m: Makromon) { allies.firstOrNull { it.big }?.let { it.sil = sil(m, false); it.alive = true; it.alpha = 1f; it.hp = m.currentHp / m.maxHp.toFloat() }; invalidate() }

    // ── geometrie ──

    /** Měřítko podle šířky (celá šířka scény je vidět); nad scénou zbývá tmavá hlavička s HP bosse. */
    private val s get() = maxOf(1, ceil(width / W.toFloat()).toInt())
    private val ox get() = (width - W * s) / 2
    private val oy get() = height - H * s
    private fun X(ax: Float) = ox + ax * s
    private fun Y(ay: Float) = oy + ay * s

    private fun bossCenter(): Pair<Float, Float> { val b = bossArt; val h = b?.height ?: 64; return 64f to (FEET_Y - h * 0.55f) }
    private fun allyCenter(i: Int): Pair<Float, Float> {
        val a = allies[i]; val h = a.sil.height
        return a.x.toFloat() to (if (a.big) a.feet - h * 0.75f else a.feet - h * 0.5f)
    }
    private fun center(idx: Int) = if (idx == RaidFight.BOSS) bossCenter() else allyCenter(idx)

    // ── animace (volá fragment, po skončení zavolá done) ──

    private fun later(ms: Long, f: () -> Unit) = postDelayed(f, ms)

    fun hit(from: Int, to: Int, type: MakromonType, dmg: Int, crit: Boolean, miss: Boolean, eff: Float, done: () -> Unit) {
        val now = now()
        if (from == RaidFight.BOSS) bossLunge = now else allies.getOrNull(from)?.let { lunge(it) }
        val (x0, y0) = center(from); val (x1, y1) = center(to)
        val col = typeColor(type)
        val fast = from != RaidFight.BOSS && allies.getOrNull(from)?.big == false      // duchové rychleji
        projs += Proj(x0, y0, x1, y1, col, now + 120, if (fast) 260 else 340, from == RaidFight.BOSS)
        later(if (fast) 380 else 460) {
            if (miss) floaters += Floater("MINUL", x1, y1 - 6, 0xFFE8E0D0.toInt(), 7f, now())
            else {
                burst(x1, y1, col, if (crit) 22 else 14)
                if (to == RaidFight.BOSS) { bossFlash = now(); bossKnock = now() } else allies.getOrNull(to)?.flash = now()
                shake(if (crit) 2.2f else 1.2f, 220)
                val c = if (to == RaidFight.BOSS) (if (crit) 0xFFFFE04A.toInt() else 0xFFFFFFFF.toInt()) else 0xFFFF6A5A.toInt()
                floaters += Floater(if (dmg > 0) "$dmg" else "0", x1 + rnd(-6f, 6f), y1 - 4, c, if (crit) 13f else 10f, now())
                when {
                    crit -> floaters += Floater("KRITICKÝ!", x1, y1 - 16, 0xFFFFE04A.toInt(), 6f, now() + 80)
                    eff >= 2f -> floaters += Floater("SUPER ÚČINNÝ!", x1, y1 - 16, 0xFF8EF07A.toInt(), 6f, now() + 80)
                    eff in 0.01f..0.99f -> floaters += Floater("slabé…", x1, y1 - 16, 0xFFB0A8A0.toInt(), 6f, now() + 80)
                }
            }
            later(if (fast) 330 else 520, done)
        }
        tick()
    }

    fun aoe(type: MakromonType, hits: List<Triple<Int, Int, Int>>, done: () -> Unit) {
        bossLunge = now(); charging = false
        val col = typeColor(type)
        val (bx, by) = bossCenter()
        for (k in 0 until 26) {
            val a = Math.PI * (0.1 + 0.8 * k / 25)
            sparks += Spark(bx, by, (cos(a) * 2.2).toFloat(), (sin(a) * 2.6).toFloat(), col, now(), 700, 2)
        }
        shake(3.2f, 600)
        later(420) {
            hits.forEach { (t, d, _) ->
                val (x, y) = center(t)
                allies.getOrNull(t)?.flash = now()
                burst(x, y, col, 10)
                floaters += Floater("$d", x + rnd(-4f, 4f), y - 4, 0xFFFF6A5A.toInt(), 10f, now())
            }
            later(700, done)
        }
        tick()
    }

    fun chargeUp(done: () -> Unit) { charging = true; shake(0.8f, 900); later(1100, done); tick() }

    fun tickDamage(idx: Int, dmg: Int, color: Int, done: () -> Unit) {
        val (x, y) = center(idx)
        burst(x, y, color, 6)
        floaters += Floater("$dmg", x, y - 4, color, 8f, now())
        later(650, done); tick()
    }

    fun buff(idx: Int, up: Boolean, done: () -> Unit) {
        val (x, y) = center(idx)
        for (k in 0 until 10) sparks += Spark(x + rnd(-10f, 10f), y + rnd(-6f, 6f), 0f, if (up) -0.9f else 0.9f,
            if (up) 0xFF8EF0FF.toInt() else 0xFF9A90B0.toInt(), now() + k * 30, 600)
        later(700, done); tick()
    }

    fun faint(idx: Int, done: () -> Unit) {
        val a = allies.getOrNull(idx) ?: return done()
        a.alive = false
        val start = now()
        val r = object : Runnable { override fun run() {
            val f = ((now() - start) / 500f).coerceIn(0f, 1f); a.alpha = 1f - f; invalidate()
            if (f < 1f) postDelayed(this, 30) else done()
        } }
        post(r)
    }

    fun bossDown(done: () -> Unit) {
        shake(3f, 900); burst(64f, FEET_Y - 30f, boss.light, 40)
        val start = now()
        val r = object : Runnable { override fun run() {
            bossGone = ((now() - start) / 1200f).coerceIn(0f, 1f); invalidate()
            if (bossGone < 1f) postDelayed(this, 30) else done()
        } }
        post(r)
    }

    private fun lunge(a: Ally) {
        val start = now()
        val r = object : Runnable { override fun run() {
            val f = ((now() - start) / 260f).coerceIn(0f, 1f)
            a.lift = sin(f * Math.PI).toFloat() * if (a.big) 8f else 5f; invalidate()
            if (f < 1f) postDelayed(this, 16) else a.lift = 0f
        } }
        post(r)
    }

    private fun burst(x: Float, y: Float, col: Int, n: Int) {
        repeat(n) {
            val a = rng.nextDouble(0.0, Math.PI * 2); val v = rnd(0.6f, 2.4f)
            sparks += Spark(x, y, (cos(a) * v).toFloat(), (sin(a) * v).toFloat(), if (it % 4 == 0) Color.WHITE else col, now(), rnd(250f, 520f).toLong(), if (it % 5 == 0) 2 else 1)
        }
    }

    private fun shake(amp: Float, ms: Long) { shakeAmp = amp; shakeUntil = now() + ms }
    private fun rnd(a: Float, b: Float) = a + rng.nextFloat() * (b - a)
    private fun now() = System.currentTimeMillis()
    private fun tick() = invalidate()

    // ── kreslení ──

    override fun onDraw(c: Canvas) {
        val s = s; val now = now(); val t = (now - t0) / 1000f
        val sh = if (now < shakeUntil) shakeAmp * s else 0f
        c.save(); c.translate(rnd(-sh, sh), rnd(-sh, sh))
        scene?.let {
            if (oy > 0) {
                head.shader = android.graphics.LinearGradient(0f, 0f, 0f, oy.toFloat() + s, 0xFF0E0A10.toInt(), it.getPixel(W / 2, 1), Shader.TileMode.CLAMP)
                c.drawRect(0f, 0f, width.toFloat(), oy.toFloat() + s, head)
            }
            src.set(0, 0, W, H); dst.set(ox, oy, ox + W * s, oy + H * s); c.drawBitmap(it, src, dst, pix)
        }
        ambient(c, t)

        // boss: záře, dech, výpad, záblesk
        bossArt?.let { b ->
            val bw = b.width; val bh = b.height
            val breathe = if (sin(t * 2.4f) > 0.3f) 1 else 0
            val lunge = ((now - bossLunge) / 300f).let { if (it in 0f..1f) sin(it * Math.PI).toFloat() * 3f else 0f }
            val knock = ((now - bossKnock) / 200f).let { if (it in 0f..1f) -(1 - it) * 2f else 0f }
            val (cx, cy) = bossCenter()
            val gr = (if (charging) 46f + 6f * sin(t * 9f) else 36f + 3f * sin(t * 2f)) * s
            val ga = if (charging) 0xC0 else 0x50 + 0x18 * phase
            glowPaint.shader = RadialGradient(X(cx), Y(cy), gr, (boss.light and 0xFFFFFF) or (ga shl 24), boss.light and 0xFFFFFF, Shader.TileMode.CLAMP)
            c.drawCircle(X(cx), Y(cy), gr, glowPaint)
            val left = 64 - bw / 2; val top = FEET_Y - bh
            pix.alpha = (255 * (1 - bossGone)).toInt()
            src.set(0, 0, bw, bh)
            dst.set(X(left.toFloat()).toInt(), Y(top + knock - lunge * 0.3f - breathe).toInt(), X((left + bw).toFloat()).toInt(),
                Y(FEET_Y + knock + lunge).toInt())
            if (charging && (now / 90) % 2 == 0L) pix.colorFilter = PorterDuffColorFilter((boss.light and 0xFFFFFF) or 0x60000000, PorterDuff.Mode.SRC_ATOP)
            else if (phase >= 2) pix.colorFilter = PorterDuffColorFilter(0x30FF2020, PorterDuff.Mode.SRC_ATOP)
            c.drawBitmap(b, src, dst, pix)
            pix.colorFilter = null; pix.alpha = 255
            if (now - bossFlash < 140) c.drawBitmap(b, src, dst, flashPaint)
        }

        // tým (odzadu dopředu)
        allies.withIndex().sortedBy { it.value.feet }.forEach { (i, a) ->
            if (a.alpha <= 0.01f) return@forEach
            val w = a.sil.width; val h = a.sil.height
            val bob = if (a.alive && sin(t * 2.0f + i) > 0.6f) 1 else 0
            val left = a.x - w / 2f; val top = a.feet - h - a.lift - bob
            src.set(0, 0, w, h); dst.set(X(left).toInt(), Y(top).toInt(), X(left + w).toInt(), Y(top + h).toInt())
            pix.alpha = (255 * a.alpha).toInt(); c.drawBitmap(a.sil, src, dst, pix); pix.alpha = 255
            if (now - a.flash < 160) c.drawBitmap(a.sil, src, dst, flashPaint)
            if (!a.big) label(c, a, s)
        }

        // střely, jiskry, čísla
        projs.removeAll { now > it.t0 + it.dur }
        projs.forEach { p ->
            val f = ((now - p.t0) / p.dur.toFloat()).coerceIn(0f, 1f); if (now < p.t0) return@forEach
            val x = p.x0 + (p.x1 - p.x0) * f; val y = p.y0 + (p.y1 - p.y0) * f - sin(f * Math.PI).toFloat() * 10f
            val r = if (p.big) 4 else 3
            for (k in 1..4) { val g = (f - k * 0.05f).coerceAtLeast(0f)
                val tx = p.x0 + (p.x1 - p.x0) * g; val ty = p.y0 + (p.y1 - p.y0) * g - sin(g * Math.PI).toFloat() * 10f
                fill.color = p.color; fill.alpha = 200 - k * 40; square(c, tx, ty, r - 1, s) }
            fill.color = p.color; fill.alpha = 255; square(c, x, y, r, s)
            fill.color = Color.WHITE; square(c, x, y, r - 2, s)
        }
        sparks.removeAll { now > it.t0 + it.life }
        sparks.forEach { sp ->
            if (now < sp.t0) return@forEach
            val k = (now - sp.t0) / 16f
            fill.color = sp.color; fill.alpha = (255 * (1 - (now - sp.t0) / sp.life.toFloat())).toInt().coerceIn(0, 255)
            square(c, sp.x + sp.vx * k, sp.y + sp.vy * k + 0.02f * k * k, sp.size, s)
        }
        fill.alpha = 255
        floaters.removeAll { now > it.t0 + 1100 }
        floaters.forEach { fl ->
            if (now < fl.t0) return@forEach
            val f = (now - fl.t0) / 1100f
            val y = fl.y - 14f * (1 - (1 - f) * (1 - f))
            txt.textSize = fl.sizeArt * s; stroke.textSize = txt.textSize; stroke.strokeWidth = s * 0.9f
            val a = (255 * (1 - ((f - 0.7f) / 0.3f).coerceIn(0f, 1f))).toInt()
            txt.color = fl.color; txt.alpha = a; stroke.alpha = a
            c.drawText(fl.text, X(fl.x), Y(y), stroke); c.drawText(fl.text, X(fl.x), Y(y), txt)
        }
        c.restore()
        hud(c, s)
        postInvalidateDelayed(33)
    }

    private fun square(c: Canvas, x: Float, y: Float, r: Int, s: Int) {
        val l = X(x - r / 2f); val tp = Y(y - r / 2f)
        c.drawRect(l, tp, l + r * s, tp + r * s, fill)
    }

    private fun label(c: Canvas, a: Ally, s: Int) {
        val y = a.feet + 4f
        val w = 18f
        fill.color = 0xAA000000.toInt(); c.drawRect(X(a.x - w / 2 - 0.5f), Y(y - 1.5f), X(a.x + w / 2 + 0.5f), Y(y + 0.5f), fill)
        fill.color = if (a.hp > 0.5f) 0xFF6EC25A.toInt() else if (a.hp > 0.2f) 0xFFF2C94A.toInt() else 0xFFE0503A.toInt()
        c.drawRect(X(a.x - w / 2), Y(y - 1f), X(a.x - w / 2 + w * a.hp.coerceIn(0f, 1f)), Y(y), fill)
        txt.textSize = 5.5f * s; stroke.textSize = txt.textSize; stroke.strokeWidth = s * 0.7f
        txt.color = 0xFFFEFAE0.toInt(); txt.alpha = (255 * a.alpha).toInt(); stroke.alpha = txt.alpha
        c.drawText(a.name, X(a.x.toFloat()), Y(y + 5.5f), stroke); c.drawText(a.name, X(a.x.toFloat()), Y(y + 5.5f), txt)
    }

    /** Velký ukazatel HP party bosse přes celou šířku nahoře. */
    private fun hud(c: Canvas, s: Int) {
        val top = (maxOf(oy, 0) + 2 * s).toFloat() + paddingTop
        val l = 6f * s; val r = width - 6f * s; val h = 5f * s
        txt.textSize = 9f * s; stroke.textSize = txt.textSize; stroke.strokeWidth = s.toFloat()
        txt.color = 0xFFFEFAE0.toInt(); txt.alpha = 255; stroke.alpha = 255
        val name = boss.label.uppercase() + if (phase > 0) "  " + "✦".repeat(phase) else ""
        c.drawText(name, width / 2f, top + 7f * s, stroke); c.drawText(name, width / 2f, top + 7f * s, txt)
        val by = top + 9f * s
        fill.color = 0xFF120C10.toInt(); c.drawRect(l - s, by - s, r + s, by + h + s, fill)
        fill.color = 0xFF3A1A1A.toInt(); c.drawRect(l, by, r, by + h, fill)
        val f = (partyLeft / partyMax.toFloat()).coerceIn(0f, 1f)
        fill.color = 0xFFD83A2A.toInt(); c.drawRect(l, by, l + (r - l) * f, by + h, fill)
        fill.color = 0xFFFF7A5A.toInt(); c.drawRect(l, by, l + (r - l) * f, by + s, fill)
        fill.color = 0x66000000; for (q in 1..3) { val x = l + (r - l) * q / 4f; c.drawRect(x - s / 2f, by, x + s / 2f, by + h, fill) }
        txt.textSize = 6f * s; stroke.textSize = txt.textSize; stroke.strokeWidth = s * 0.8f
        val hpText = "%,d / %,d".format(partyLeft, partyMax).replace(',', ' ')
        c.drawText(hpText, width / 2f, by + h + 7f * s, stroke); c.drawText(hpText, width / 2f, by + h + 7f * s, txt)
    }

    /** Okolí: jiskry z lávy, sníh, prach a světlo lamp. */
    private fun ambient(c: Canvas, t: Float) {
        val n = 26
        for (k in 0 until n) {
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
                    val y = life * H
                    fill.color = Color.WHITE; fill.alpha = 200; square(c, x, y, if (k % 4 == 0) 2 else 1, s)
                }
                RaidBoss.VESSAN -> {
                    val life = ((t * 0.05f + k * 0.11f) % 1f)
                    val x = (seed % W) + sin(t * 0.7f + k) * 6
                    val y = 30 + life * 90
                    fill.color = 0xFFFFE0A0.toInt(); fill.alpha = (110 * sin(life * Math.PI)).toInt(); square(c, x, y, 1, s)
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
