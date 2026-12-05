package cz.uhk.macroflow.pokemon.dig

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import cz.uhk.macroflow.R
import cz.uhk.macroflow.pokemon.skills.DigArt
import cz.uhk.macroflow.pokemon.skills.Excavation
import cz.uhk.macroflow.pokemon.skills.Gear
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Scéna vykopávky „Sonda za soumraku“ (Archeologie, docs/adr/0123). Pozadí (excavation_bg, 144 × 300 art px) nese
 * nebe, skály, siluetu Prastarého, stěny sondy a pracoviště; hra přes něj kreslí:
 * - **hlínu jako kvádry**: políčko s víc vrstvami je vyšší ([LAYER_H] px na vrstvu), vrch má texturu materiálu
 *   (navátý písek s čeřinami, okr s oblázky, rudý jíl s prasklinami, tmavá hlína s kameny), přední stěna ukazuje
 *   řez vrstvami, kvádry vrhají stín doprava a u paty je tma; poslední jemná vrstva nad nálezem je průsvitný prach;
 * - nález na dně (ikona ×2), praskliny a škrábance, při vyzvednutí stoupá a kymácí se;
 * - provázky mřížky napnuté nad sondou se stínem;
 * - nástroje na rohoži (klepnutím se vybírají, vybraný se zvedne a září);
 * - ukazatele: neporušenost v dřevěném rámu nahoře, tempo štětce / náklon nad přední hranou sondy;
 * - částice (hroudy, prach, písek ve větru) a prach poletující ve světle lampy.
 * Skládá se do pole art pixelů a kreslí jednou zvětšené (rychlé i na velkém displeji).
 */
@SuppressLint("ViewConstructor")
class ExcavationView(ctx: Context, val dig: Excavation, private val icon: IntArray, private val rarityColor: Int,
                     private val outline: Boolean, private val brushGear: Gear?) : View(ctx) {

    enum class Tool { TROWEL, BRUSH }
    var tool = Tool.TROWEL
        set(v) { field = v; onChange?.invoke() }
    var onChange: (() -> Unit)? = null
    var onCrack: (() -> Unit)? = null
    var onWind: (() -> Unit)? = null

    companion object {
        const val W = 144
        const val H = 300
        const val PIT_X = 16
        const val PIT_Y = 104
        const val LAYER_H = 4
        /** Nástroje na rohoži (art px): lopatka a štětec ×2. */
        const val TROWEL_X = 8; const val BRUSH_X = 42; const val TOOL_Y = 254
        private const val HUD_Y = 36
        private const val METER_Y = 251
        /** Kolik řádků nejvýš doplnit pod scénu a odkud brát čistý písek (pod rohoží už nic neleží). */
        private const val BOTTOM_PAD = 12
        private const val SAND_Y = 295

        /** Prostředí vykopávky podle naleziště (tools/mapgen/gen_excavation.py THEMES, docs/adr/0142). */
        fun sceneFor(site: cz.uhk.macroflow.pokemon.skills.GatherSpot): Int = when (site) {
            cz.uhk.macroflow.pokemon.skills.GatherSpot.DIG_DUNE -> R.drawable.excavation_bg_dune
            cz.uhk.macroflow.pokemon.skills.GatherSpot.DIG_STELE -> R.drawable.excavation_bg_stele
            cz.uhk.macroflow.pokemon.skills.GatherSpot.DIG_STEPS -> R.drawable.excavation_bg_steps
            cz.uhk.macroflow.pokemon.skills.GatherSpot.DIG_OSSUARY -> R.drawable.excavation_bg_ossuary
            cz.uhk.macroflow.pokemon.skills.GatherSpot.DIG_RAVINE -> R.drawable.excavation_bg_ravine
            cz.uhk.macroflow.pokemon.skills.GatherSpot.DIG_CHAMBER -> R.drawable.excavation_bg_chamber
            cz.uhk.macroflow.pokemon.skills.GatherSpot.DIG_HEART -> R.drawable.excavation_bg_heart
            // Prales Prastarého (docs/adr/0153)
            cz.uhk.macroflow.pokemon.skills.GatherSpot.DIG_RIVERBANK -> R.drawable.excavation_bg_river
            cz.uhk.macroflow.pokemon.skills.GatherSpot.DIG_OFFERING -> R.drawable.excavation_bg_offering
            cz.uhk.macroflow.pokemon.skills.GatherSpot.DIG_FLANK -> R.drawable.excavation_bg_flank
            else -> R.drawable.excavation_bg                                   // U Žeber a cokoli dalšího
        }
    }

    private val bg: Bitmap = BitmapFactory.decodeResource(resources, sceneFor(dig.artifact.site), BitmapFactory.Options().apply { inScaled = false })
    private val bgPx = IntArray(W * H).also { bg.getPixels(it, 0, W, 0, 0, W, H) }
    private val buf = IntArray(W * H)
    private val p = Paint().apply { isAntiAlias = false; isFilterBitmap = false }
    private var s = 1f
    private var ox = 0f
    private var oy = 0f
    /**
     * Celá obrazovka je scéna: plátno [wd] × [hd] art px vyplní displej beze zbytku, scéna 144 × 300 leží uprostřed
     * (posun [xOff], [yOff]) a okolí se doplní z jejích okrajů – nahoře nebe, po stranách a dole písek (zrcadlené pásy,
     * žádný šev ani prázdný pruh).
     */
    private var wd = W
    private var hd = H
    private var xOff = 0
    private var yOff = 0
    private var ext = IntArray(W * H)
    private var big: Bitmap = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
    private var bigPx = IntArray(W * H)
    /** Vyhlazená rychlost štětce pro ukazatel (art px/s) a dráha od posledního snímku. */
    private var shown = 0f
    private var moved = 0f
    private val rnd = Random(dig.artifact.code * 31 + 7)
    private val trowelIcon = DigArt.gear(Gear.COPPER_TROWEL)!!
    private val brushIcon = DigArt.gear(brushGear ?: Gear.OLD_BRUSH) ?: DigArt.oldBrush()

    private var lastX = 0f
    private var lastY = 0f
    private var lastT = 0L
    var speed = 0f
        private set
    private var fingerDown = false
    private var holding = false
    private var push = 0f
    private var lastDigAt = 0L
    private var windTimer = 0f
    private var windStreak = 0f
    private var shake = 0f
    private var crackFlash = 0f

    private data class Part(var x: Float, var y: Float, var vx: Float, var vy: Float, var life: Float, val col: Int, val grav: Float)
    private val parts = mutableListOf<Part>()
    private var lastFrame = System.nanoTime()

    private val jungle = dig.artifact.site.biome == "ANCIENT_JUNGLE"

    /** Materiály vrstev od povrchu: [světlo, střed, stín/řez]. V Pralese (docs/adr/0153) vlhká hlína místo písku. */
    private val MAT = if (jungle) arrayOf(
        intArrayOf(0xFF8E7A4A.toInt(), 0xFF746238.toInt(), 0xFF5A4A2A.toInt()),   // listí a humus
        intArrayOf(0xFFA88456.toInt(), 0xFF8C6A42.toInt(), 0xFF6E5032.toInt()),   // hnědá hlína s kořínky
        intArrayOf(0xFFB49470.toInt(), 0xFF9A7A58.toInt(), 0xFF7C5E44.toInt()),   // říční jíl
        intArrayOf(0xFF6A4E36.toInt(), 0xFF543C2A.toInt(), 0xFF3E2C20.toInt())    // tmavá vlhká hlína
    ) else arrayOf(
        intArrayOf(0xFFF2C88C.toInt(), 0xFFE2AE70.toInt(), 0xFFC89258.toInt()),   // navátý písek
        intArrayOf(0xFFD69A58.toInt(), 0xFFBC7E44.toInt(), 0xFF966034.toInt()),   // okr s oblázky
        intArrayOf(0xFFB86242.toInt(), 0xFF9A4C34.toInt(), 0xFF743626.toInt()),   // rudý jíl
        intArrayOf(0xFF7E4C36.toInt(), 0xFF643A2A.toInt(), 0xFF482A20.toInt())    // tmavá hlína
    )
    private val DUST = if (jungle) 0xFFA89068.toInt() else 0xFFECC892.toInt()

    /** Třpyt hrany a teček – neutrální, vzácnost se prozradí až září při vyzvednutí (docs/adr/0142). */
    private val sparkle = 0xFFF8DC
    /** Provázky mřížky v barvě naleziště (paleta lahviček) – každá vykopávka vypadá jinak. */
    private val stringCol = cz.uhk.macroflow.pokemon.skills.DigSites.colors(dig.artifact.site)[2] and 0xFFFFFF

    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) {
        if (w <= 0 || h <= 0) return
        val si = max(1, min(w / W, h / H))
        s = si.toFloat()
        wd = max(W, (w + si - 1) / si); hd = max(H, (h + si - 1) / si)
        // navíc přidané řádky: skoro všechny nahoru (nebe pod nápisy), dole jen pruh čistého písku nad gesty
        val extra = hd - H
        xOff = (wd - W) / 2; yOff = extra - min(extra, BOTTOM_PAD)
        ox = ((w - wd * s) / 2f).toInt().toFloat(); oy = ((h - hd * s) / 2f).toInt().toFloat()
        ext = IntArray(wd * hd)
        for (y in 0 until hd) for (x in 0 until wd) {
            var sx = x - xOff; var sy = y - yOff
            if (sx < 0) { val k = (-sx - 1) % 8; sx = if (k < 4) k else 7 - k }                     // zrcadlený pás u kraje
            if (sx >= W) { val k = (sx - W) % 8; sx = W - 1 - (if (k < 4) k else 7 - k) }
            if (sy < 0) sy = ((sy % 4) + 4) % 4                                                       // nebe: opakuje se dither horních řádků
            if (sy >= H) { val k = (sy - H) % 10; sy = SAND_Y + (if (k < 5) k else 9 - k) }          // dole čistý písek (ne zrcadlená rohož a nástroje)
            ext[y * wd + x] = bgPx[sy * W + sx]
        }
        bigPx = IntArray(wd * hd)
        big = Bitmap.createBitmap(wd, hd, Bitmap.Config.ARGB_8888)
    }

    /** Světlo naleziště (stejné jako „grade“ v gen_excavation.py): hlína a nářadí v noci a pod zemí ztmavnou. */
    private val light: FloatArray? = when (dig.artifact.site) {
        cz.uhk.macroflow.pokemon.skills.GatherSpot.DIG_OSSUARY -> floatArrayOf(0.66f, 0.72f, 0.92f)
        cz.uhk.macroflow.pokemon.skills.GatherSpot.DIG_RAVINE -> floatArrayOf(0.96f, 0.9f, 0.82f)
        cz.uhk.macroflow.pokemon.skills.GatherSpot.DIG_CHAMBER -> floatArrayOf(0.74f, 0.68f, 0.62f)
        cz.uhk.macroflow.pokemon.skills.GatherSpot.DIG_HEART -> floatArrayOf(0.8f, 0.64f, 0.56f)
        cz.uhk.macroflow.pokemon.skills.GatherSpot.DIG_STELE -> floatArrayOf(1f, 0.94f, 0.95f)
        // Prales Prastarého (docs/adr/0153) – zelené světlo pod korunami
        cz.uhk.macroflow.pokemon.skills.GatherSpot.DIG_RIVERBANK -> floatArrayOf(0.94f, 1f, 0.94f)
        cz.uhk.macroflow.pokemon.skills.GatherSpot.DIG_OFFERING -> floatArrayOf(0.96f, 0.99f, 0.92f)
        cz.uhk.macroflow.pokemon.skills.GatherSpot.DIG_FLANK -> floatArrayOf(0.88f, 0.95f, 0.86f)
        else -> null
    }
    private var shaded = false

    private fun put(x: Int, y: Int, col0: Int) {
        if (x !in 0 until W || y !in 0 until H) return
        val a = col0 ushr 24
        if (a == 0) return
        val l = light
        val col = if (shaded && l != null) (a shl 24) or Color.rgb((Color.red(col0) * l[0]).toInt(), (Color.green(col0) * l[1]).toInt(), (Color.blue(col0) * l[2]).toInt()) else col0
        val i = y * W + x
        buf[i] = if (a == 255) col else {
            val d = buf[i]; val f = a / 255f
            Color.rgb((Color.red(col) * f + Color.red(d) * (1 - f)).toInt(), (Color.green(col) * f + Color.green(d) * (1 - f)).toInt(),
                (Color.blue(col) * f + Color.blue(d) * (1 - f)).toInt())
        }
    }

    private fun rect(x: Float, y: Float, w: Float, h: Float, col: Int) {
        val x0 = Math.round(x); val y0 = Math.round(y)
        for (yy in y0 until y0 + max(1, Math.round(h))) for (xx in x0 until x0 + max(1, Math.round(w))) put(xx, yy, col)
    }

    private fun hash(x: Int, y: Int) = ((x * 73856093) xor (y * 19349663)) and 0xFFFF
    private fun mul(col: Int, f: Float) = Color.rgb((Color.red(col) * f).toInt().coerceIn(0, 255), (Color.green(col) * f).toInt().coerceIn(0, 255),
        (Color.blue(col) * f).toInt().coerceIn(0, 255))
    private fun alpha(col: Int, a: Float) = ((a.coerceIn(0f, 1f) * 255).toInt() shl 24) or (col and 0xFFFFFF)

    private fun cellX(c: Int) = PIT_X + c * Excavation.CELL
    private fun cellY(r: Int) = PIT_Y + r * Excavation.CELL

    /** Textura vrchu kvádru podle materiálu (souvislá přes políčka – počítá se z absolutních souřadnic). */
    private fun topTex(d: Int, x: Int, y: Int): Int {
        val m = MAT[d]; val h = hash(x, y)
        return when (d) {
            0 -> { val r = sin(x * 0.7 + y * 1.6 + sin(x / 5.0) * 1.5); if (r > 0.7) m[0] else if (r < -0.85) m[2] else m[1] }
            1 -> when { h % 61 == 0 -> 0xFFF0E0C8.toInt(); h % 61 == 1 -> 0xFF6A5644.toInt(); h % 5 == 0 -> m[0]; else -> m[1] }
            2 -> if ((x * 3 + y * 7) % 19 == 0 || (x * 5 - y * 2) % 23 == 0) m[2] else if (h % 6 == 0) m[0] else m[1]
            else -> when { h % 47 == 0 -> 0xFF8A847C.toInt(); h % 47 == 1 -> 0xFF504A44.toInt(); h % 4 == 0 -> m[0]; else -> m[1] }
        }
    }

    override fun onDraw(c: Canvas) {
        val now = System.nanoTime()
        val dt = ((now - lastFrame) / 1e9f).coerceIn(0f, 0.05f); lastFrame = now
        step(dt)
        System.arraycopy(bgPx, 0, buf, 0, buf.size)
        val lifting = dig.phase == Excavation.Phase.LIFT || dig.phase == Excavation.Phase.DONE
        if (!lifting) drawArtifact(0f, 0f)
        shaded = true; drawSoil(); shaded = false
        if (outline && !lifting) for (i in dig.artCells) if (dig.layers[i] > 1) {
            val t = (System.currentTimeMillis() % 1600) / 1600f
            val x0 = cellX(i % Excavation.COLS); val y0 = cellY(i / Excavation.COLS) - dig.layers[i] * LAYER_H
            rect(x0 + 1f, y0 + 1f, Excavation.CELL - 2f, Excavation.CELL - 2f, alpha(0xFFFFFF, 0.12f + 0.1f * sin(t * 6.28f)))
        }
        if (lifting) {
            val lift = dig.lift
            val cx = PIT_X + dig.iconX + 24; val cy = PIT_Y + dig.iconY + 46
            for (y in -3..3) for (x in -26..26) if (x * x / 676f + y * y / 9f <= 1f) put(cx + x, cy + y, alpha(0x1E0E08, 0.25f + 0.25f * lift))
            drawArtifact(0f, -lift * 14f - (if (holding) sin(System.currentTimeMillis() / 90f) * 0.6f else 0f), dig.tilt)
            if (lift > 0.05f) for (k in 0 until 10) {                                       // záře vzácnosti kolem stoupajícího nálezu
                val a = k / 10.0 * 6.283 + System.currentTimeMillis() / 600.0
                put(cx + (Math.cos(a) * 30).toInt(), (cy - 24 - lift * 14 + Math.sin(a) * 26).toInt(), alpha(rarityColor, 0.6f * lift))
            }
        }
        drawStrings()
        shaded = true; drawTools(); shaded = false
        for (pt in parts) put(pt.x.toInt(), pt.y.toInt(), alpha(pt.col, pt.life))
        // prach ve světle lampy
        val t = System.currentTimeMillis() / 1000f
        for (k in 0 until 10) {
            val life = (t * 0.2f + k / 10f) % 1f
            put((112 + (k * 7) % 26 + sin(t + k) * 2).toInt(), (96 - life * 30).toInt(), alpha(0xFFF0C0, (1 - life) * 0.7f))
        }
        if (windStreak > 0f) for (k in 0 until 22) {
            val y = 70 + (k * 37) % 190; val x = ((1 - windStreak) * 200 + k * 23) % 180 - 20
            rect(x, y.toFloat(), 7f, 1f, alpha(0xFAE0B0, windStreak * 0.7f))
        }
        if (crackFlash > 0f) for (y in PIT_Y until PIT_Y + Excavation.ROWS * Excavation.CELL step 2) for (x in PIT_X until PIT_X + Excavation.COLS * Excavation.CELL step 2)
            put(x, y, alpha(0xFF3020, crackFlash * 0.25f))
        drawHud()
        System.arraycopy(ext, 0, bigPx, 0, bigPx.size)
        for (y in 0 until H) System.arraycopy(buf, y * W, bigPx, (y + yOff) * wd + xOff, W)
        big.setPixels(bigPx, 0, wd, 0, 0, wd, hd)
        val sh = if (shake > 0f) ((rnd.nextFloat() - 0.5f) * shake * 2).toInt() * s else 0f
        c.drawColor(0xFF2A183A.toInt())
        c.drawBitmap(big, Rect(0, 0, wd, hd), Rect((ox + sh).toInt(), oy.toInt(), (ox + sh + wd * s).toInt(), (oy + hd * s).toInt()), p)
        postInvalidateOnAnimation()
    }

    private fun drawSoil() {
        val E = Excavation.CELL; val T = LAYER_H
        for (r in 0 until Excavation.ROWS) for (col in 0 until Excavation.COLS) {
            val i = dig.index(col, r); val L = dig.layers[i]
            val x0 = cellX(col); val yb = cellY(r)
            if (L == 0) {
                if (dig.glint(i)) {                                                       // lesk hrany nálezu v sousedním řezu
                    val ph = (System.currentTimeMillis() % 1400) / 1400f
                    put(x0 + 2 + (ph * 11).toInt(), yb + 2, alpha(sparkle, 0.8f)); put(x0 + 3 + (ph * 11).toInt(), yb + 2, alpha(sparkle, 0.4f))
                }
                continue
            }
            val dTop = (dig.startLayers[i] - L).coerceIn(0, 3)
            if (dig.art[i] && L == 1) {
                // jemná vrstva: průsvitný prach, víc prosvítá, čím víc je vyčištěno; tečky = varování pro lopatku
                val a = 0.25f + 0.7f * dig.fine[i]
                for (y in 0 until E) for (x in 0 until E) put(x0 + x, yb + y - 1, alpha(if (hash(x0 + x, yb + y) % 7 == 0) 0xD0A874 else DUST, a))
                for (x in 0 until E) put(x0 + x, yb + E - 1, alpha(0xB08458, a))
                if (dig.fine[i] > 0.55f) for (y in 1 until E step 3) for (x in (y % 2) until E step 4) if (hash(x0 + x, yb + y) % 3 == 0) put(x0 + x, yb + y - 1, sparkle or 0xFF000000.toInt())
                continue
            }
            val yTop = yb - L * T
            for (k in 0 until L) {                                                        // přední stěna – řez vrstvami
                val d = (dTop + k).coerceAtMost(3)
                for (t in 0 until T) {
                    val y = yTop + E + k * T + t
                    for (x in 0 until E) {
                        var cc = mul(MAT[d][2], (if (t == T - 1) 0.82f else 1f) * (if (k % 2 == 1) 0.93f else 1f))
                        if (k == 0 && t == 0) cc = mul(MAT[d][1], 1.05f)
                        if (x == 0) cc = mul(cc, 1.1f)
                        if (x == E - 1) cc = mul(cc, 0.75f)
                        if (hash(x0 + x, y) % 9 == 0) cc = mul(cc, 0.86f)
                        put(x0 + x, y, cc)
                    }
                }
            }
            for (y in 0 until E) for (x in 0 until E) {                                    // vrch
                var cc = topTex(dTop, x0 + x, yb + y)
                if (y == 0) cc = mul(cc, 1.12f)
                if (x == 0) cc = mul(cc, 1.06f)
                if (x == E - 1) cc = mul(cc, 0.86f)
                put(x0 + x, yTop + y, cc)
            }
            if (col + 1 < Excavation.COLS && dig.layers[i + 1] < L) {                     // vržený stín doprava
                val w = min(L * 2, E)
                for (y in yTop + 3 until yb + E) for (x in 0 until w) put(x0 + E + x, y, alpha(0x1E0E08, 0.28f * (1 - x / (w + 1f))))
            }
            if (r + 1 < Excavation.ROWS) {                                                // tma u paty na nižším políčku před kvádrem
                val Lf = dig.layers[i + Excavation.COLS]
                if (Lf < L) for (x in 0 until E) { put(x0 + x, yb + E - Lf * T, alpha(0x1E0E08, 0.35f)); put(x0 + x, yb + E - Lf * T + 1, alpha(0x1E0E08, 0.18f)) }
            }
        }
    }

    private fun drawStrings() {
        val E = Excavation.CELL
        val lift = dig.spec.layers * LAYER_H                                   // provázky leží ve výšce původního povrchu
        val top = PIT_Y - lift; val bot = PIT_Y + Excavation.ROWS * E - lift
        for (cc in 1 until Excavation.COLS) {
            val x = PIT_X + cc * E
            for (y in top until bot) { put(x + 2, y + 3, alpha(0x1E0E08, 0.12f)); put(x, y, alpha(stringCol, if (y % 2 == 0) 0.55f else 0.4f)) }
        }
        for (rr in 1 until Excavation.ROWS) {
            val y = PIT_Y + rr * E - lift
            for (x in PIT_X until PIT_X + Excavation.COLS * E) { put(x + 2, y + 3, alpha(0x1E0E08, 0.12f)); put(x, y, alpha(stringCol, if (x % 2 == 0) 0.55f else 0.4f)) }
        }
    }

    private fun drawIcon(px: IntArray, size: Int, x0: Int, y0: Int, scale: Int, glow: Boolean) {
        if (glow) for (y in 0 until size) for (x in 0 until size) if ((px[y * size + x] ushr 24) != 0)
            for ((dx, dy) in listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1)) rect(x0 + (x + dx) * scale.toFloat(), y0 + (y + dy) * scale.toFloat(), scale.toFloat(), scale.toFloat(), alpha(sparkle, 0.45f))
        for (y in 0 until size) for (x in 0 until size) {
            val col = px[y * size + x]
            if ((col ushr 24) != 0) rect(x0 + x * scale.toFloat(), y0 + y * scale.toFloat(), scale.toFloat(), scale.toFloat(), col)
        }
    }

    private fun drawTools() {
        val sel = dig.phase != Excavation.Phase.LIFT && dig.phase != Excavation.Phase.DONE
        val tUp = if (sel && tool == Tool.TROWEL) -3 else 0
        val bUp = if (sel && tool == Tool.BRUSH) -3 else 0
        drawIcon(trowelIcon, 16, TROWEL_X, TOOL_Y + tUp, 2, sel && tool == Tool.TROWEL)
        drawIcon(brushIcon, 16, BRUSH_X, TOOL_Y + bUp, 2, sel && tool == Tool.BRUSH)
    }

    private fun drawArtifact(dx: Float, dy: Float, tilt: Float = 0f) {
        val bx = PIT_X + dig.iconX + dx; val by = PIT_Y + dig.iconY + dy
        for (y in 0 until Excavation.ICON) for (x in 0 until Excavation.ICON) {
            val col = icon[y * Excavation.ICON + x]
            if ((col ushr 24) == 0) continue
            rect(bx + x * 2 + tilt * (y - 12) * 0.35f, by + y * 2, 2f, 2f, col)
        }
        for (i in dig.artCells) if (dig.cracked[i]) {
            var x = cellX(i % Excavation.COLS) + 3 + dx; var y = cellY(i / Excavation.COLS) + 4 + dy
            repeat(6) { k -> put(x.toInt(), y.toInt(), 0xFF2A1810.toInt()); put(x.toInt() + 1, y.toInt(), alpha(0xFFFFFF, 0.5f)); x += 2; y += if (k % 2 == 0) 2 else -1 }
        }
        for ((sx, sy) in dig.scratches) { rect(PIT_X + sx + dx, PIT_Y + sy + dy, 3f, 1f, alpha(0xFFFFFF, 0.8f)); rect(PIT_X + sx + dx + 1, PIT_Y + sy + dy + 1, 3f, 1f, alpha(0x402010, 0.5f)) }
    }

    /** Neporušenost v dřevěném rámu nahoře; dole nad přední hranou sondy tempo štětce nebo náklon při vyzvednutí. */
    private fun drawHud() {
        val bx = 16f; val bw = 50f
        rect(bx - 3, HUD_Y - 3f, bw + 6, 9f, 0xFF3A2414.toInt()); rect(bx - 2, HUD_Y - 2f, bw + 4, 1f, 0xFF8A6038.toInt())
        rect(bx - 2, HUD_Y + 4f, bw + 4, 1f, 0xFF1E1008.toInt())
        val f = dig.integrity / 100f
        val col = when { f >= 0.85f -> 0xFF7AD460.toInt(); f >= 0.5f -> 0xFFF2C14A.toInt(); else -> 0xFFE8523C.toInt() }
        rect(bx, HUD_Y.toFloat(), bw, 3f, 0xFF4A2A1C.toInt())
        rect(bx, HUD_Y.toFloat(), bw * f, 3f, col)
        rect(bx, HUD_Y.toFloat(), bw * f, 1f, alpha(0xFFFFFF, 0.4f))
        for (m in listOf(0.5f, 0.85f)) rect(bx + bw * m, HUD_Y - 2f, 1f, 7f, 0xFFF4E6C0.toInt())                 // hranice kvality
        rect(bx - 8, HUD_Y - 3f, 5f, 9f, 0xFF3A2414.toInt())                                                     // kost jako ikona
        put(bx.toInt() - 7, HUD_Y - 1, 0xFFF4ECD8.toInt()); put(bx.toInt() - 5, HUD_Y - 1, 0xFFF4ECD8.toInt())
        rect(bx - 6, HUD_Y.toFloat(), 1f, 3f, 0xFFF4ECD8.toInt())
        put(bx.toInt() - 7, HUD_Y + 3, 0xFFF4ECD8.toInt()); put(bx.toInt() - 5, HUD_Y + 3, 0xFFF4ECD8.toInt())
        val my = METER_Y.toFloat(); val mx = 22f; val mw = 100f
        fun needle(v: Float) {
            val nx = mx + mw * v.coerceIn(0f, 1f)
            rect(nx - 1, my - 3, 3f, 10f, 0xFF1E1008.toInt()); rect(nx, my - 2, 1f, 8f, 0xFFFFF4D8.toInt())
        }
        if (dig.phase == Excavation.Phase.LIFT) {
            rect(mx - 2, my - 2, mw + 4, 8f, 0xFF3A2414.toInt()); rect(mx, my, mw, 4f, 0xFF9A3A28.toInt())
            rect(mx + mw * 0.1875f, my, mw * 0.625f, 4f, 0xFF5EA03E.toInt()); rect(mx + mw * 0.1875f, my, mw * 0.625f, 1f, alpha(0xFFFFFF, 0.35f))
            needle(0.5f + dig.tilt / 1.6f / 2f)
            rect(mx, my + 6, mw, 2f, 0xFF3A2414.toInt()); rect(mx, my + 6, mw * dig.lift, 2f, 0xFFF2C14A.toInt())
        } else if (tool == Tool.BRUSH) {
            val maxS = dig.spec.bandHi * 2f
            rect(mx - 2, my - 2, mw + 4, 8f, 0xFF3A2414.toInt()); rect(mx, my, mw, 4f, 0xFF9A3A28.toInt())
            rect(mx, my, mw * dig.spec.bandLo / maxS, 4f, 0xFFC8A040.toInt())
            rect(mx + mw * dig.spec.bandLo / maxS, my, mw * (dig.spec.bandHi - dig.spec.bandLo) / maxS, 4f, 0xFF5EA03E.toInt())
            rect(mx, my, mw, 1f, alpha(0xFFFFFF, 0.25f))
            needle(shown / maxS)
        }
    }

    private fun step(dt: Float) {
        parts.removeAll { it.life <= 0f }
        for (pt in parts) { pt.x += pt.vx * dt; pt.y += pt.vy * dt; pt.vy += pt.grav * dt; pt.life -= dt * 1.4f }
        if (shake > 0f) shake = max(0f, shake - dt * 6f)
        if (crackFlash > 0f) crackFlash = max(0f, crackFlash - dt * 2.5f)
        if (windStreak > 0f) windStreak = max(0f, windStreak - dt * 0.9f)
        // rychlost štětce: dráha za snímek, vyhlazená v čase (dotyky chodí nepravidelně, ukazatel se netrhá)
        val inst = if (dt > 0f) moved / dt else 0f
        moved = 0f
        speed += (inst - speed) * (1f - kotlin.math.exp(-dt / 0.22f))
        if (!fingerDown) speed *= 0.85f
        shown += (speed - shown) * (1f - kotlin.math.exp(-dt / 0.12f))
        if (dig.phase == Excavation.Phase.BRUSH) {
            windTimer += dt
            if (windTimer >= dig.spec.windEverySec) {
                windTimer = 0f
                if (dig.wind(1 + rnd.nextInt(2)).isNotEmpty()) { windStreak = 1f; onWind?.invoke(); onChange?.invoke() }
            }
        }
        if (dig.phase == Excavation.Phase.LIFT) {
            val before = dig.phase
            dig.liftStep(dt, holding, push); push *= 0.6f
            if (dig.phase != before || holding) onChange?.invoke()
        }
    }

    private fun burst(x: Float, y: Float, cols: IntArray, n: Int, up: Float = 60f) {
        repeat(n) { parts += Part(x, y, (rnd.nextFloat() - 0.5f) * 70f, -rnd.nextFloat() * up, 1f, cols[rnd.nextInt(cols.size)], 160f) }
    }

    private fun toArt(e: MotionEvent): Pair<Float, Float> = ((e.x - ox) / s - xOff) to ((e.y - oy) / s - yOff)

    /** Políčko pod prstem – kvádry jsou zvednuté, takže se hledá i podle výšky (odpředu dozadu). */
    private fun cellAt(ax: Float, ay: Float): Int? {
        val E = Excavation.CELL
        val col = ((ax - PIT_X) / E).toInt()
        if (ax < PIT_X || col !in 0 until Excavation.COLS) return null
        for (r in Excavation.ROWS - 1 downTo 0) {
            val i = dig.index(col, r)
            val top = cellY(r) - dig.layers[i] * LAYER_H
            if (ay >= top && ay < cellY(r) + E) return i
        }
        return null
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(e: MotionEvent): Boolean {
        val (ax, ay) = toArt(e)
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                fingerDown = true; lastX = ax; lastY = ay; lastT = System.nanoTime(); speed = 0f
                if (dig.phase == Excavation.Phase.LIFT) {
                    holding = ax in (PIT_X + dig.iconX - 8f)..(PIT_X + dig.iconX + 56f) && ay in (PIT_Y + dig.iconY - 22f)..(PIT_Y + dig.iconY + 56f)
                    return true
                }
                if (ay >= TOOL_Y - 4 && ay < TOOL_Y + 36) {                                   // výběr nástroje na rohoži
                    if (ax in TROWEL_X.toFloat()..(TROWEL_X + 32f)) { tool = Tool.TROWEL; performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK); return true }
                    if (ax in BRUSH_X.toFloat()..(BRUSH_X + 32f)) { tool = Tool.BRUSH; performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK); return true }
                }
                if (tool == Tool.TROWEL) cellAt(ax, ay)?.let { trowel(it, ax, ay) }
            }
            MotionEvent.ACTION_MOVE -> {
                val t = System.nanoTime()
                val dts = ((t - lastT) / 1e9f).coerceAtLeast(0.001f)
                val d = hypot(ax - lastX, ay - lastY)
                if (dig.phase == Excavation.Phase.LIFT) {
                    if (holding) push += (ax - lastX)
                } else if (tool == Tool.BRUSH) {
                    moved += d
                    cellAt(ax, ay)?.let { i ->
                        if (dig.layers[i] == 1) {
                            val dmg = dig.brush(i, d, speed, dts, ax - PIT_X, ay - PIT_Y)
                            if (d > 0.5f && rnd.nextFloat() < 0.6f) parts += Part(ax, ay, (rnd.nextFloat() - 0.5f) * 30f, -10f - rnd.nextFloat() * 20f, 0.8f, DUST, 20f)
                            if (dmg > 0.05f) { shake = 0.5f; performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
                            onChange?.invoke()
                        }
                    }
                }
                lastX = ax; lastY = ay; lastT = t
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> { fingerDown = false; holding = false }
        }
        return true
    }

    private fun trowel(i: Int, ax: Float, ay: Float) {
        val now = System.currentTimeMillis()
        if (now - lastDigAt < 140) return
        lastDigAt = now
        val d = (dig.startLayers[i] - dig.layers[i]).coerceIn(0, 3)
        when (dig.dig(i)) {
            Excavation.DigResult.NOTHING -> return
            Excavation.DigResult.CRACK -> {
                shake = 2f; crackFlash = 1f; burst(ax, ay, intArrayOf(0xFFF4ECD8.toInt(), 0xFF2A1810.toInt()), 12, 80f)
                performHapticFeedback(HapticFeedbackConstants.LONG_PRESS); onCrack?.invoke()
            }
            Excavation.DigResult.SPECKS -> { burst(ax, ay, intArrayOf(MAT[d][0], MAT[d][2], 0xFFF4ECD8.toInt()), 9); performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
            else -> burst(ax, ay, intArrayOf(MAT[d][0], MAT[d][1], MAT[d][2]), 8)
        }
        onChange?.invoke()
    }
}
