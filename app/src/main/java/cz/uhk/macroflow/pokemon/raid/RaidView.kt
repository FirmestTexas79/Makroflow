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
import android.graphics.Path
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
import cz.uhk.macroflow.pokemon.cave.RootTrunk
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Scéna raidu na výšku (docs/adr/0175). Nahoře jmenovka bosse a velký ukazatel HP party v pixelovém rámu.
 * Uprostřed lokace s velkým bossem „jako živě“ a před ním na bojišti **tvůj aktivní Makromon** (menší, v plných
 * barvách – z něj letí útoky), po krajích ještě menší, našedlí Makromoni spoluhráčů. Dole úzký pruh
 * **postaviček hráčů** (tvoje i s kloboukem) s HP jejich Makromona. Tajný boss Trpitel je celá animovaná postava
 * v ráně Kmene (trpitel_sheet.png nad root_trunk.png). Logiku řídí [RaidFight], tenhle pohled jen přehrává.
 */
class RaidView(ctx: Context) : View(ctx) {
    companion object {
        const val W = 128
        const val H = 176
        const val FEET_Y = 120           // = raid_art.py FEET_Y
        /** Výřez Kmene pro Trpitele: postava od hlavy po pěnu (px mapy Kmene). */
        private const val TRUNK_TOP = 24
        private const val TRUNK_BOT = 400
        private const val TRUNK_CHEST_X = 216
        private const val TRUNK_CHEST_Y = 190
        /** Místa spoluhráčů (podíl šířky, posun nohou nahoru v dp – stojí kousek za tebou). */
        private val SLOTS = listOf(0.17f to 14f, 0.83f to 14f, 0.33f to 24f, 0.67f to 24f, 0.5f to 40f)

        fun typeColor(t: MakromonType): Int = when (t) {
            MakromonType.FIRE -> 0xFFFF8A2A.toInt(); MakromonType.WATER -> 0xFF4FA8F0.toInt(); MakromonType.GRASS -> 0xFF6EC25A.toInt()
            MakromonType.ELECTRIC -> 0xFFFFE04A.toInt(); MakromonType.GHOST -> 0xFF9A6CE0.toInt(); MakromonType.PSYCHIC -> 0xFFFF7AC0.toInt()
            MakromonType.DRAGON -> 0xFF6A5CFF.toInt(); MakromonType.POISON -> 0xFFB45AD8.toInt(); MakromonType.FAIRY -> 0xFFFFA8D8.toInt()
            MakromonType.GROUND -> 0xFFC8964A.toInt(); MakromonType.FLYING -> 0xFF9AC8F0.toInt(); MakromonType.BUG -> 0xFFA8C83A.toInt()
            MakromonType.NORMAL -> 0xFFF2EEE0.toInt()
            MakromonType.ICE -> 0xFF9AE8F2.toInt(); MakromonType.FIGHTING -> 0xFFE0704A.toInt()
        }

        /** Sprite Makromona v art pixelech (soubory jsou 10× zvětšené), volitelně oříznutý na obsah. */
        fun art(ctx: Context, name: String, crop: Boolean = false): Bitmap? {
            if (name.isEmpty()) return null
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

    /** Bojovník: Makromon na bojišti + postavička hráče v pruhu dole. [me] = ty (plné barvy, vpředu). */
    class Ally(var owner: String, var mon: Bitmap, var avatar: Bitmap?, val me: Boolean, var color: Int) {
        var hp = 0; var maxHp = 1; var alive = true; var status: String? = null
        internal var lift = 0f; internal var flash = 0L; internal var hurt = 0L; internal var fade = 1f
        internal val monBox = RectF(); internal val card = RectF()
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
    /** Spoluhráči na bojišti: našedlí, ať je jasné, kdo jsi ty. */
    private val mateCm = ColorMatrix().apply { setSaturation(0.15f); postConcat(ColorMatrix(floatArrayOf(0.8f, 0f, 0f, 0f, 14f, 0f, 0.8f, 0f, 0f, 14f, 0f, 0f, 0.84f, 0f, 20f, 0f, 0f, 0f, 1f, 0f))) }
    private val matePaint = Paint().apply { isFilterBitmap = false; colorFilter = ColorMatrixColorFilter(mateCm) }
    private val greyPaint = Paint().apply { isFilterBitmap = false; colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) }); alpha = 110 }
    private val font = ResourcesCompat.getFont(ctx, R.font.jersey_15)
    private val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = font; textAlign = Paint.Align.CENTER }
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = font; textAlign = Paint.Align.CENTER; style = Paint.Style.STROKE; color = 0xFF120C10.toInt(); strokeJoin = Paint.Join.ROUND }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val head = Paint()
    private val src = Rect(); private val dst = Rect(); private val dstF = RectF()
    private val rng = Random(7)
    private val t0 = System.currentTimeMillis()

    var boss: RaidBoss = RaidBoss.IGNILEO; private set
    /** Tajný boss bez zvoleného konce: jen tma a šest očí („V temnotě se něco hýbe…“). */
    var veiled = false
    private var scene: Bitmap? = null
    private var bossArt: Bitmap? = null
    /** Snímky Trpitele rozřezané z pásu (celý pás 5184 px je víc, než unese jedna textura GPU). */
    private var trpitel: List<Bitmap>? = null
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
        val opts = BitmapFactory.Options().apply { inScaled = false }
        scene = BitmapFactory.decodeResource(resources, resources.getIdentifier(b.scene, "drawable", context.packageName), opts)
        bossArt = art(context, b.sprite, crop = true)
        trpitel = if (b.secret) (trpitel ?: BitmapFactory.decodeResource(resources, R.drawable.trpitel_sheet, opts).let { sheet ->
            val fw = sheet.width / RootTrunk.TRPITEL_FRAMES
            List(RootTrunk.TRPITEL_FRAMES) { Bitmap.createBitmap(sheet, it * fw, 0, fw, sheet.height) }.also { sheet.recycle() }
        }) else null
        allies.clear(); allies += team
        bossGone = 0f
        invalidate()
    }

    /** Bojovník pro Makromona [m] hráče [owner] s postavičkou [avatar]. */
    fun ally(m: Makromon, owner: String, me: Boolean, avatar: Bitmap?) = Ally(owner, monSprite(m), avatar, me, typeColor(m.speciesType)).apply {
        hp = m.currentHp; maxHp = m.maxHp; alive = m.currentHp > 0
    }

    private fun monSprite(m: Makromon) = art(context, BattleFactory.drawableName(m), crop = true) ?: Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)

    /** Výměna tvého Makromona na bojišti. */
    fun setMe(m: Makromon) {
        allies.firstOrNull { it.me }?.let { it.mon = monSprite(m); it.alive = true; it.fade = 1f; it.hp = m.currentHp; it.maxHp = m.maxHp; it.status = null; it.color = typeColor(m.speciesType) }
        invalidate()
    }

    // ── rozvržení ──

    private var s = 1                  // art pixel scény v px
    private var oy = 0                 // posun scény
    private var ox = 0
    private var meK = 4                // zvětšení tvého Makromona (px na art pixel)
    private var mateK = 3
    private var ground = 0f            // nohy tvého Makromona
    private var cardsTop = 0f
    // Trpitel: plynulé měřítko výřezu Kmene
    private var tS = 1f; private var tOx = 0f; private var tOy = 0f

    private fun hudBottom() = paddingTop + (6 + 58 + 10 + 22 + 10).toFloat() * dp + if (chips != null) 36 * dp else 0f

    private fun layout() {
        s = maxOf(1, ceil(width / W.toFloat()).toInt())
        // pruh postaviček dole
        val n = allies.size.coerceAtLeast(1)
        val margin = 12 * dp; val gap = 6 * dp
        val cw = minOf((width - 2 * margin - gap * (n - 1)) / n, 86 * dp)
        val ch = 74 * dp
        cardsTop = height - 8 * dp - ch
        var x = (width - (n * cw + (n - 1) * gap)) / 2f
        allies.forEach { a -> a.card.set(x, cardsTop, x + cw, cardsTop + ch); x += cw + gap }
        // Makromoni na bojišti: ty zhruba na 40 % výšky bosse, spoluhráči o stupeň menší
        val artMax = allies.maxOfOrNull { it.mon.height } ?: 48
        meK = maxOf(2, (s * 0.42f).roundToInt()).coerceAtMost(maxOf(2, ((cardsTop - hudBottom()) * 0.3f / artMax).toInt()))
        mateK = maxOf(1, meK - 1)
        ground = cardsTop - 6 * dp
        var slot = 0
        allies.forEach { a ->
            val k = if (a.me) meK else mateK
            val w = a.mon.width * k; val h = a.mon.height * k
            val (cx, up) = if (a.me) 0.5f to 0f else SLOTS[slot++ % SLOTS.size]
            val feet = ground - up * dp
            a.monBox.set(width * cx - w / 2f, feet - h, width * cx + w / 2f, feet)
        }
        val meH = (allies.firstOrNull { it.me }?.mon?.height ?: 40) * meK
        val bossFeet = ground - meH * 0.55f
        if (boss.secret) {
            val top = hudBottom() + 4 * dp
            tS = minOf(width / 432f, (bossFeet + 40 * dp - top) / (TRUNK_BOT - TRUNK_TOP))
            tOx = (width - 432 * tS) / 2f
            tOy = top - TRUNK_TOP * tS
        } else {
            ox = (width - W * s) / 2
            oy = (bossFeet - FEET_Y * s).toInt()
            if (oy + H * s < height) oy = height - H * s
        }
    }

    private fun X(ax: Float) = ox + ax * s
    private fun Y(ay: Float) = oy + ay * s

    private fun bossCenter(): Pair<Float, Float> =
        if (boss.secret) (tOx + TRUNK_CHEST_X * tS) to (tOy + TRUNK_CHEST_Y * tS)
        else { val h = bossArt?.height ?: 64; X(64f) to Y(FEET_Y - h * 0.55f) }

    private fun monCenter(i: Int): Pair<Float, Float> { val b = allies[i].monBox; return b.centerX() to (b.centerY() - allies[i].lift) }
    private fun center(idx: Int) = if (idx == RaidFight.BOSS || idx !in allies.indices) bossCenter() else monCenter(idx)

    // ── animace (volá fragment, po skončení zavolá done) ──

    private fun later(ms: Long, f: () -> Unit) = postDelayed(f, ms)

    fun hit(from: Int, to: Int, type: MakromonType, dmg: Int, crit: Boolean, miss: Boolean, eff: Float, done: () -> Unit) {
        val now = now()
        val fast = from != RaidFight.BOSS && allies.getOrNull(from)?.me == false
        if (from == RaidFight.BOSS) bossLunge = now else allies.getOrNull(from)?.let { hop(it) }
        val (x0, y0) = center(from); val (x1, y1) = center(to)
        val col = typeColor(type)
        projs += Proj(x0, y0, x1, y1, col, now + 140, if (fast) 280 else 380, from == RaidFight.BOSS)
        later(if (fast) 420 else 520) {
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
        for (k in 0 until 32) {
            val a = Math.PI * (0.06 + 0.88 * k / 31)
            sparks += Spark(bx, by, (cos(a) * 7 * dp).toFloat(), (sin(a) * 9 * dp).toFloat(), col, now(), 750, 5 * dp)
        }
        shake(9f, 600)
        later(440) {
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
        val a = allies.getOrNull(idx) ?: return done()
        a.alive = false; a.hp = 0
        val start = now()
        val r = object : Runnable { override fun run() {
            a.fade = 1f - ((now() - start) / 500f).coerceIn(0f, 1f); invalidate()
            if (a.fade > 0f) postDelayed(this, 30) else done()
        } }
        post(r)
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
            val f = ((now() - start) / 300f).coerceIn(0f, 1f)
            a.lift = sin(f * Math.PI).toFloat() * (if (a.me) 22 else 14) * dp; invalidate()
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
        val now = now(); val t = (now - t0) / 1000f
        layout()
        val sh = if (now < shakeUntil) shakeAmp else 0f
        c.save(); c.translate(rnd(-sh, sh), rnd(-sh, sh))
        if (boss.secret) drawTrunk(c, now, t) else {
            scene?.let {
                if (oy > 0) {
                    head.shader = LinearGradient(0f, 0f, 0f, oy.toFloat() + s, 0xFF0E0A10.toInt(), it.getPixel(W / 2, 1), Shader.TileMode.CLAMP)
                    c.drawRect(0f, 0f, width.toFloat(), oy.toFloat() + s, head)
                }
                src.set(0, 0, W, H); dst.set(ox, oy, ox + W * s, oy + H * s); c.drawBitmap(it, src, dst, pix)
            }
            ambient(c, t)
            drawBoss(c, now, t)
        }
        // bojiště: spoluhráči vzadu, ty vpředu
        allies.filter { !it.me }.forEach { drawMon(c, it, now, t) }
        allies.filter { it.me }.forEach { drawMon(c, it, now, t) }
        // ztmavení pod pruhem postaviček
        head.shader = LinearGradient(0f, cardsTop - 24 * dp, 0f, height.toFloat(), 0x000E0A10, 0xD00E0A10.toInt(), Shader.TileMode.CLAMP)
        c.drawRect(0f, cardsTop - 24 * dp, width.toFloat(), height.toFloat(), head)
        allies.forEach { drawCard(c, it, now) }
        drawFx(c, now)
        c.restore()
        hud(c)
        postInvalidateDelayed(33)
    }

    private fun drawBoss(c: Canvas, now: Long, t: Float) {
        val b = bossArt ?: return
        val bw = b.width; val bh = b.height
        val breathe = if (sin(t * 2.4f) > 0.3f) 1 else 0
        val lunge = ((now - bossLunge) / 300f).let { if (it in 0f..1f) sin(it * Math.PI).toFloat() * 3f else 0f }
        val knock = ((now - bossKnock) / 200f).let { if (it in 0f..1f) -(1 - it) * 2f else 0f }
        val (cx, cy) = bossCenter()
        bossGlow(c, cx, cy, (if (charging) 46f + 6f * sin(t * 9f) else 36f + 3f * sin(t * 2f)) * s)
        val left = 64 - bw / 2; val topA = FEET_Y - bh
        pix.alpha = (255 * (1 - bossGone)).toInt()
        src.set(0, 0, bw, bh)
        dst.set(X(left.toFloat()).toInt(), Y(topA + knock - lunge * 0.3f - breathe).toInt(), X((left + bw).toFloat()).toInt(), Y(FEET_Y + knock + lunge).toInt())
        tintBoss(now)
        c.drawBitmap(b, src, dst, pix)
        pix.colorFilter = null; pix.alpha = 255
        if (now - bossFlash < 140) c.drawBitmap(b, src, dst, flashPaint)
    }

    private fun bossGlow(c: Canvas, cx: Float, cy: Float, r: Float) {
        val ga = if (charging) 0xC0 else 0x50 + 0x18 * phase
        glowPaint.shader = RadialGradient(cx, cy, r, (boss.light and 0xFFFFFF) or (ga shl 24), boss.light and 0xFFFFFF, Shader.TileMode.CLAMP)
        c.drawCircle(cx, cy, r, glowPaint)
    }

    private fun tintBoss(now: Long) {
        pix.colorFilter = when {
            charging && (now / 90) % 2 == 0L -> PorterDuffColorFilter((boss.light and 0xFFFFFF) or 0x60000000, PorterDuff.Mode.SRC_ATOP)
            phase >= 2 && !boss.secret -> PorterDuffColorFilter(0x30FF2020, PorterDuff.Mode.SRC_ATOP)   // Trpitel má vlastní barvy, sílí jen záře
            else -> null
        }
    }

    /** Trpitel: výřez Kmene a celá jeho animovaná postava (dech, ruce, mrknutí) – snímky jako na mapě. */
    private fun drawTrunk(c: Canvas, now: Long, t: Float) {
        fill.color = 0xFF07090C.toInt(); c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), fill)
        scene?.let { bg ->
            src.set(0, 0, bg.width, bg.height)
            dstF.set(tOx, tOy, tOx + bg.width * tS, tOy + bg.height * tS)
            pix.alpha = if (veiled) 40 else 255; c.drawBitmap(bg, src, dstF, pix); pix.alpha = 255
        }
        val (cx, cy) = bossCenter()
        bossGlow(c, cx, cy, (if (charging) 170f + 20f * sin(t * 9f) else 130f + 10f * sin(t * 2f)) * tS)
        if (veiled) {
            // jen šest očí v tmě, občas mrknou
            val blink = ((now - t0) / 1000) % 5 == 0L && (now % 1000) < 160
            if (!blink) for ((ex, ey) in listOf(207 to 92, 221 to 92, 205 to 101, 223 to 101, 207 to 110, 221 to 110)) {
                val x = tOx + ex * tS; val y = tOy + ey * tS
                glowPaint.shader = RadialGradient(x, y, 9 * tS, 0xC07AE8FF.toInt(), 0x007AE8FF, Shader.TileMode.CLAMP)
                c.drawCircle(x, y, 9 * tS, glowPaint)
                fill.color = 0xFFE8FFFF.toInt(); c.drawRect(x - 1.4f * tS, y - 1.4f * tS, x + 1.4f * tS, y + 1.4f * tS, fill)
            }
            return
        }
        trpitel?.let { frames ->
            val total = RootTrunk.TRPITEL_FRAME_MS.sum()
            var ms = ((now - t0) % total).toInt(); var f = 0
            while (ms >= RootTrunk.TRPITEL_FRAME_MS[f]) { ms -= RootTrunk.TRPITEL_FRAME_MS[f]; f++ }
            val lunge = ((now - bossLunge) / 300f).let { if (it in 0f..1f) sin(it * Math.PI).toFloat() * 10f else 0f }
            val knock = ((now - bossKnock) / 200f).let { if (it in 0f..1f) -(1 - it) * 6f else 0f }
            val sheet = frames[f]
            src.set(0, 0, sheet.width, sheet.height)
            val x0 = tOx + RootTrunk.TRPITEL_X0 * tS; val y0 = tOy + (RootTrunk.TRPITEL_Y0 + knock + lunge) * tS
            dstF.set(x0, y0, x0 + sheet.width * tS, y0 + sheet.height * tS)
            pix.alpha = (255 * (1 - bossGone)).toInt(); tintBoss(now)
            c.drawBitmap(sheet, src, dstF, pix)
            pix.colorFilter = null; pix.alpha = 255
            if (now - bossFlash < 140) c.drawBitmap(sheet, src, dstF, flashPaint)
        }
        // boky za Kmenem do tmy
        if (tOx > 0) {
            head.shader = LinearGradient(0f, 0f, tOx + 30 * dp, 0f, 0xFF07090C.toInt(), 0x0007090C, Shader.TileMode.CLAMP)
            c.drawRect(0f, 0f, tOx + 30 * dp, height.toFloat(), head)
            head.shader = LinearGradient(width.toFloat(), 0f, width - tOx - 30 * dp, 0f, 0xFF07090C.toInt(), 0x0007090C, Shader.TileMode.CLAMP)
            c.drawRect(width - tOx - 30 * dp, 0f, width.toFloat(), height.toFloat(), head)
        }
        // studené jiskry z rány
        for (k in 0 until 18) {
            val life = ((t * 0.18f + k * 0.11f) % 1f)
            val x = tOx + (120 + (k * 53) % 200) * tS + sin(t + k) * 4 * dp
            val y = tOy + (330 - life * 260) * tS
            fill.color = 0xFF9AF0FF.toInt(); fill.alpha = (200 * (1 - life)).toInt()
            c.drawRect(x, y, x + 2 * dp, y + 2 * dp, fill)
        }
        fill.alpha = 255
    }

    // ── bojiště a pruh postaviček ──

    private fun drawMon(c: Canvas, a: Ally, now: Long, t: Float) {
        if (a.fade <= 0.01f) return
        val k = if (a.me) meK else mateK
        val b = a.monBox
        val bob = if (a.alive && sin(t * 2.2f + b.left) > 0.6f) k else 0
        val shakeX = if (now - a.hurt < 260) sin((now - a.hurt) / 18f) * 4 * dp else 0f
        // stín pod nohama
        fill.color = 0x66000000; fill.alpha = (0x66 * a.fade).toInt()
        c.drawOval(b.left + b.width() * 0.12f, b.bottom - 5 * dp, b.right - b.width() * 0.12f, b.bottom + 5 * dp, fill)
        fill.alpha = 255
        src.set(0, 0, a.mon.width, a.mon.height)
        dstF.set(b.left + shakeX, b.top - a.lift - bob, b.right + shakeX, b.bottom - a.lift - bob)
        val p = if (a.me) pix else matePaint
        p.alpha = (255 * a.fade).toInt()
        c.drawBitmap(a.mon, src, dstF, p)
        p.alpha = 255
        if (now - a.flash < 140) c.drawBitmap(a.mon, src, dstF, flashPaint)
        else if (now - a.hurt < 260) c.drawBitmap(a.mon, src, dstF, hurtPaint)
        if (a.me) {                                                   // zlatá značka nad tebou
            fill.color = 0xFFE8C15A.toInt()
            val mx = dstF.centerX(); val my = dstF.top - 10 * dp + sin(t * 4f) * 2 * dp
            c.drawPath(Path().apply { moveTo(mx - 7 * dp, my - 6 * dp); lineTo(mx + 7 * dp, my - 6 * dp); lineTo(mx, my + 3 * dp); close() }, fill)
        }
    }

    private fun drawCard(c: Canvas, a: Ally, now: Long) {
        val b = RectF(a.card)
        if (now - a.hurt < 260) b.offset(sin((now - a.hurt) / 18f) * 3 * dp, 0f)
        val border = when { !a.alive -> 0xFF4A4250.toInt(); a.me -> 0xFFE8C15A.toInt(); else -> 0xFF8C7A9A.toInt() }
        plate(c, b, if (a.me) 0xF0281C24.toInt() else 0xE61A1420.toInt(), border)
        // postavička hráče, celočíselně
        a.avatar?.let { av ->
            val k = maxOf(1, floor(minOf((b.width() - 12 * dp) / av.width, 34 * dp / av.height)).toInt())
            val w = av.width * k; val h = av.height * k
            val l = (b.centerX() - w / 2f).toInt(); val tp = (b.top + 6 * dp + (34 * dp - h)).toInt()
            src.set(0, 0, av.width, av.height); dst.set(l, tp, l + w, tp + h)
            c.drawBitmap(av, src, dst, if (a.alive) pix else greyPaint)
        }
        label(c, if (a.me) "TY" else a.owner.uppercase().take(9), b.centerX(), b.top + 52 * dp, 12f, if (a.me) 0xFFFFE08A.toInt() else 0xFFD8CCE0.toInt())
        // HP Makromona
        val bl = b.left + 7 * dp; val br = b.right - 7 * dp; val by = b.bottom - 13 * dp
        fill.color = 0xFF0A070C.toInt(); c.drawRect(bl - u, by - u, br + u, by + 5 * dp + u, fill)
        fill.color = 0xFF3A2A30.toInt(); c.drawRect(bl, by, br, by + 5 * dp, fill)
        val f = (a.hp.coerceAtLeast(0) / a.maxHp.toFloat()).coerceIn(0f, 1f)
        fill.color = if (!a.alive) 0xFF4A4250.toInt() else if (f > 0.5f) 0xFF6EC25A.toInt() else if (f > 0.2f) 0xFFF2C94A.toInt() else 0xFFE0503A.toInt()
        c.drawRect(bl, by, bl + (br - bl) * f, by + 5 * dp, fill)
        fill.color = 0x55FFFFFF; c.drawRect(bl, by, bl + (br - bl) * f, by + 2 * dp, fill)
        // typ Makromona jako proužek, stav jako štítek
        fill.color = a.color; fill.alpha = if (a.alive) 255 else 90
        c.drawRect(b.left + 3 * u, b.top + 3 * u, b.right - 3 * u, b.top + 4 * u + u, fill); fill.alpha = 255
        if (!a.alive) label(c, "PADL", b.centerX(), b.top + 30 * dp, 14f, 0xFFE0503A.toInt())
        a.status?.let { st ->
            val w = 24 * dp
            fill.color = if (st == "HOŘÍ") 0xFFE0602A.toInt() else 0xFFA04AC8.toInt()
            c.drawRect(b.right - w - 4 * dp, b.top + 7 * dp, b.right - 4 * dp, b.top + 19 * dp, fill)
            label(c, st, b.right - w / 2 - 4 * dp, b.top + 17 * dp, 10f, Color.WHITE)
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
        txt.textSize = 30 * dp
        val name = if (veiled) "???" else boss.label.uppercase()
        val sub = if (veiled) "V TEMNOTĚ SE NĚCO HÝBE" else "VZPOMÍNKA · ${boss.place.uppercase()}"
        val tw = maxOf(txt.measureText(name), run { txt.textSize = 12 * dp; txt.measureText(sub) }) + 56 * dp
        val plateR = RectF(width / 2f - tw / 2, top, width / 2f + tw / 2, top + 58 * dp)
        val gold = if (boss.secret) 0xFF7AE8FF.toInt() else 0xFFC9A24A.toInt()
        plate(c, plateR, 0xF01A1420.toInt(), gold)
        fill.color = gold
        for (x in floatArrayOf(plateR.left + 12 * dp, plateR.right - 12 * dp)) diamond(c, x, plateR.centerY(), 4 * dp)
        label(c, name, width / 2f, plateR.top + 33 * dp, 30f, 0xFFFEFAE0.toInt())
        label(c, sub, width / 2f, plateR.top + 50 * dp, 12f, gold)

        val l = 18 * dp; val r = width - 18 * dp
        val by = plateR.bottom + 10 * dp; val bh = 22 * dp
        plate(c, RectF(l - 4 * u, by - 4 * u, r + 4 * u, by + bh + 4 * u), 0xFF2A1418.toInt(), 0xFF8A3A2E.toInt())
        val f = (partyLeft / partyMax.toFloat()).coerceIn(0f, 1f)
        val fx = l + (r - l) * f
        head.shader = LinearGradient(0f, by, 0f, by + bh, intArrayOf(0xFFFF7A5A.toInt(), 0xFFD83A2A.toInt(), 0xFF8E1E18.toInt()), floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP)
        c.drawRect(l, by, fx, by + bh, head)
        fill.color = 0x40FFFFFF; c.drawRect(l, by, fx, by + 3 * dp, fill)
        for ((q, ph) in listOf(0.75f to 1, 0.5f to 2, 0.25f to 3)) {
            val x = l + (r - l) * q
            fill.color = 0xAA0A070C.toInt(); c.drawRect(x - u, by, x + u, by + 5 * dp, fill); c.drawRect(x - u, by + bh - 5 * dp, x + u, by + bh, fill)
            fill.color = if (phase >= ph) 0xFFFF5A3A.toInt() else gold
            diamond(c, x, by - 4 * u, 4 * dp)
        }
        label(c, "%,d / %,d".format(partyLeft, partyMax).replace(',', ' '), width / 2f, by + bh - 5 * dp, 17f, 0xFFFEFAE0.toInt())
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
        c.drawPath(Path().apply { moveTo(x, y - r); lineTo(x + r, y); lineTo(x, y + r); lineTo(x - r, y); close() }, fill)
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

    private fun square(c: Canvas, x: Float, y: Float, r: Int) {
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
                    fill.color = if (k % 3 == 0) 0xFFFFD060.toInt() else 0xFFFF7A2A.toInt(); fill.alpha = (255 * (1 - life)).toInt()
                    square(c, (seed % W) + sin(t + k) * 3, H - life * (H - 20), 1)
                }
                RaidBoss.AQUAVULP -> {
                    val life = ((t * 0.12f + k * 0.071f) % 1f)
                    fill.color = Color.WHITE; fill.alpha = 200
                    square(c, ((seed % W) + t * 6 + sin(t * 1.3f + k) * 4) % W, life * H, if (k % 4 == 0) 2 else 1)
                }
                RaidBoss.VESSAN -> {
                    val life = ((t * 0.05f + k * 0.11f) % 1f)
                    fill.color = 0xFFFFE0A0.toInt(); fill.alpha = (110 * sin(life * Math.PI)).toInt()
                    square(c, (seed % W) + sin(t * 0.7f + k) * 6, 30 + life * 90, 1)
                }
                RaidBoss.TRPITEL -> Unit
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
