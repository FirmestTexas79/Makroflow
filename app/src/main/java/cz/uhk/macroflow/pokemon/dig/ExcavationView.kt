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
import cz.uhk.macroflow.pokemon.skills.Excavation
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Scéna vykopávky (Archeologie, docs/adr/0123): pozadí sondy (excavation_bg, 128 × 232 art px), přes něj hlína po
 * vrstvách (hloubka = tmavší barva, schody mezi políčky stínované), provázek mřížky, nález pod hlínou, praskliny
 * a škrábance, částice (hroudy, prach, písek ve větru) a ukazatele: neporušenost nahoře, tempo štětce dole
 * a při vyzvednutí náklon. Vše v celých art pixelech bez vyhlazení.
 */
@SuppressLint("ViewConstructor")
class ExcavationView(ctx: Context, val dig: Excavation, private val icon: IntArray, private val rarityColor: Int,
                     private val outline: Boolean) : View(ctx) {

    enum class Tool { TROWEL, BRUSH }
    var tool = Tool.TROWEL
    /** Změna stavu (fáze, neporušenost) – aktivita aktualizuje texty. */
    var onChange: (() -> Unit)? = null
    var onCrack: (() -> Unit)? = null
    var onWind: (() -> Unit)? = null

    companion object {
        const val W = 128
        const val H = 232
        const val PIT_X = 15
        const val PIT_Y = 58
    }

    private val bg: Bitmap = BitmapFactory.decodeResource(resources, R.drawable.excavation_bg, BitmapFactory.Options().apply { inScaled = false })
    private val bgPx = IntArray(W * H).also { bg.getPixels(it, 0, W, 0, 0, W, H) }
    /** Snímek v art pixelech – skládá se do pole a kreslí se jednou zvětšený (rychlé i na velkém displeji). */
    private val buf = IntArray(W * H)
    private val frame: Bitmap = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
    private val p = Paint().apply { isAntiAlias = false; isFilterBitmap = false }
    private var s = 1f
    private var ox = 0f
    private var oy = 0f
    private val rnd = Random(dig.artifact.code)

    // stav dotyku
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

    private data class Part(var x: Float, var y: Float, var vx: Float, var vy: Float, var life: Float, val col: Int, val grav: Float)
    private val parts = mutableListOf<Part>()
    private var lastFrame = System.nanoTime()

    // barvy hlíny podle hloubky (povrch → hlouběji)
    private val SOIL = intArrayOf(0xFFDCA062.toInt(), 0xFFC07A44.toInt(), 0xFF9A5434.toInt(), 0xFF7A3E26.toInt(), 0xFF5E2E1C.toInt())
    private val DUST = 0xFFE8C08A.toInt()

    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) {
        s = max(1, min(w / W, h / H)).toFloat()
        ox = ((w - W * s) / 2f).toInt().toFloat(); oy = ((h - H * s) / 2f).toInt().toFloat()
    }

    @Suppress("UNUSED_PARAMETER")
    private fun px(c: Canvas?, x: Float, y: Float, col: Int, w: Float = 1f, h: Float = 1f) {
        val a = col ushr 24
        if (a == 0) return
        val x0 = Math.round(x); val y0 = Math.round(y)
        val x1 = min(W, x0 + max(1, Math.round(w))); val y1 = min(H, y0 + max(1, Math.round(h)))
        for (yy in max(0, y0) until y1) for (xx in max(0, x0) until x1) {
            val i = yy * W + xx
            buf[i] = if (a == 255) col else {
                val d = buf[i]; val f = a / 255f
                Color.rgb((Color.red(col) * f + Color.red(d) * (1 - f)).toInt(), (Color.green(col) * f + Color.green(d) * (1 - f)).toInt(),
                    (Color.blue(col) * f + Color.blue(d) * (1 - f)).toInt())
            }
        }
    }

    private fun hash(x: Int, y: Int) = ((x * 73856093) xor (y * 19349663)) and 0xFFFF

    private fun shade(col: Int, f: Float) = Color.rgb((Color.red(col) * f).toInt().coerceIn(0, 255), (Color.green(col) * f).toInt().coerceIn(0, 255),
        (Color.blue(col) * f).toInt().coerceIn(0, 255))

    private fun cellX(c: Int) = PIT_X + c * Excavation.CELL
    private fun cellY(r: Int) = PIT_Y + r * Excavation.CELL

    override fun onDraw(c: Canvas) {
        val now = System.nanoTime()
        val dt = ((now - lastFrame) / 1e9f).coerceIn(0f, 0.05f); lastFrame = now
        step(dt)
        c.drawColor(0xFFD89658.toInt())
        val sh = if (shake > 0f) ((rnd.nextFloat() - 0.5f) * shake * 2).toInt() * s else 0f
        System.arraycopy(bgPx, 0, buf, 0, buf.size)
        val E = Excavation.CELL
        val lifting = dig.phase == Excavation.Phase.LIFT || dig.phase == Excavation.Phase.DONE
        // nález (pod hlínou); při vyzvednutí se kreslí až nahoře
        if (!lifting) drawArtifact(c, 0f, 0f)
        // hlína po políčkách
        for (r in 0 until Excavation.ROWS) for (col in 0 until Excavation.COLS) {
            val i = dig.index(col, r)
            val L = dig.layers[i]
            if (L == 0) {
                if (dig.glint(i)) {                                                  // lesk hrany nálezu ve stěně
                    val t = (System.currentTimeMillis() % 1200) / 1200f
                    px(c, (cellX(col) + 2 + (t * 10).toInt()).toFloat(), cellY(r) + 2f, Color.argb(160, 255, 248, 220))
                }
                continue
            }
            val depth = (dig.startLayers[i] - L).coerceIn(0, SOIL.size - 1)
            val base = SOIL[depth]
            val x0 = cellX(col); val y0 = cellY(r)
            if (L == 1 && dig.art[i]) {
                // jemná vrstva nad nálezem: prach podle čištění, prosvítají tečky
                val a = (60 + 195 * dig.fine[i]).toInt().coerceIn(0, 255)
                for (y in 0 until E) for (x in 0 until E) {
                    val h = hash(x0 + x, y0 + y)
                    val col2 = if (h % 7 == 0) shade(DUST, 0.88f) else DUST
                    px(c, (x0 + x).toFloat(), (y0 + y).toFloat(), Color.argb(a, Color.red(col2), Color.green(col2), Color.blue(col2)))
                }
                if (dig.fine[i] > 0.6f) for (y in 0 until E step 3) for (x in (y % 2) until E step 4) if (hash(x0 + x, y0 + y) % 3 == 0)
                    px(c, (x0 + x).toFloat(), (y0 + y).toFloat(), 0xFFF4ECD8.toInt())
                continue
            }
            for (y in 0 until E) for (x in 0 until E) {
                val h = hash(x0 + x, y0 + y)
                val col2 = when { h % 11 == 0 -> shade(base, 0.8f); h % 13 == 0 -> shade(base, 1.12f); else -> base }
                px(c, (x0 + x).toFloat(), (y0 + y).toFloat(), col2)
            }
            // hroudy a kamínky
            if (hash(col, r) % 3 == 0) { px(c, x0 + 4f, y0 + 6f, shade(base, 0.7f), 2f, 1f); px(c, x0 + 4f, y0 + 5f, shade(base, 1.2f), 2f, 1f) }
        }
        // schody mezi políčky: vyšší soused nahoře vrhá stín, hrana vyššího políčka nasvícená
        for (r in 0 until Excavation.ROWS) for (col in 0 until Excavation.COLS) {
            val i = dig.index(col, r); val L = dig.layers[i]
            if (r > 0 && dig.layers[dig.index(col, r - 1)] > L) px(c, cellX(col).toFloat(), cellY(r).toFloat(), 0x66000000, E.toFloat(), 2f)
            if (col > 0 && dig.layers[dig.index(col - 1, r)] > L) px(c, cellX(col).toFloat(), cellY(r).toFloat(), 0x44000000, 1f, E.toFloat())
            if (r < Excavation.ROWS - 1 && dig.layers[dig.index(col, r + 1)] < L) px(c, cellX(col).toFloat(), cellY(r) + E - 1f, 0x55FFF0D0, E.toFloat(), 1f)
        }
        // obrys nálezu pod pískem (uzel Oko pod písek)
        if (outline && !lifting) for (i in dig.artCells) if (dig.layers[i] > 1) {
            val x0 = cellX(i % Excavation.COLS); val y0 = cellY(i / Excavation.COLS)
            val t = (System.currentTimeMillis() % 1600) / 1600f
            px(c, x0 + 1f, y0 + 1f, Color.argb((40 + 50 * sin(t * 6.28f)).toInt(), 255, 255, 255), E - 2f, E - 2f)
        }
        // provázek mřížky
        for (col in 0..Excavation.COLS) px(c, cellX(col).toFloat(), PIT_Y.toFloat(), 0x99F4E6C0.toInt(), 1f, (Excavation.ROWS * E).toFloat())
        for (r in 0..Excavation.ROWS) px(c, PIT_X.toFloat(), cellY(r).toFloat(), 0x99F4E6C0.toInt(), (Excavation.COLS * E).toFloat(), 1f)
        if (lifting) {
            val lift = dig.lift
            for (y in -3..3) for (x in -26..26) if (x * x / 676f + y * y / 9f <= 1f)                 // stín pod nálezem
                px(c, PIT_X + dig.iconX + 24f + x, PIT_Y + dig.iconY + 48f + y, Color.argb((50 + 60 * lift).toInt(), 40, 20, 10))
            drawArtifact(c, 0f, -lift * 10f - (if (holding) sin(System.currentTimeMillis() / 90f) * 0.6f else 0f), dig.tilt)
        }
        // částice
        for (pt in parts) px(c, pt.x, pt.y, Color.argb((255 * pt.life.coerceIn(0f, 1f)).toInt(), Color.red(pt.col), Color.green(pt.col), Color.blue(pt.col)))
        // vítr: pruhy písku přes scénu
        if (windStreak > 0f) for (k in 0 until 18) {
            val y = 40 + (k * 37) % 170; val x = ((1 - windStreak) * 180 + k * 23) % 160 - 20
            px(c, x, y.toFloat(), Color.argb((windStreak * 160).toInt(), 250, 220, 170), 6f, 1f)
        }
        drawHud(c)
        frame.setPixels(buf, 0, W, 0, 0, W, H)
        c.drawBitmap(frame, Rect(0, 0, W, H), Rect((ox + sh).toInt(), oy.toInt(), (ox + sh + W * s).toInt(), (oy + H * s).toInt()), p)
        postInvalidateOnAnimation()
    }

    private fun drawArtifact(c: Canvas, dx: Float, dy: Float, tilt: Float = 0f) {
        val bx = PIT_X + dig.iconX + dx; val by = PIT_Y + dig.iconY + dy
        for (y in 0 until Excavation.ICON) for (x in 0 until Excavation.ICON) {
            val col = icon[y * Excavation.ICON + x]
            if ((col ushr 24) == 0) continue
            val shear = tilt * (y - 12) * 0.35f
            px(c, bx + x * 2 + shear, by + y * 2, col, 2f, 2f)
        }
        // praskliny a škrábance
        for (i in dig.artCells) if (dig.cracked[i]) {
            val x0 = cellX(i % Excavation.COLS) + dx; val y0 = cellY(i / Excavation.COLS) + dy
            var x = x0 + 2; var y = y0 + 3
            repeat(6) { k -> px(c, x, y, 0xFF2A1810.toInt()); px(c, x + 1, y, 0x88FFFFFF.toInt()); x += 2; y += if (k % 2 == 0) 2 else -1 }
        }
        for ((sx, sy) in dig.scratches) { px(c, PIT_X + sx + dx, PIT_Y + sy + dy, 0xCCFFFFFF.toInt(), 3f, 1f); px(c, PIT_X + sx + dx + 1, PIT_Y + sy + dy + 1, 0x88402010.toInt(), 3f, 1f) }
    }

    /** Ukazatele: neporušenost nahoře (pod titulkem), tempo štětce / náklon dole. */
    private fun drawHud(c: Canvas) {
        // neporušenost
        val bx = 14f; val by = 44f; val bw = 100f
        px(c, bx - 1, by - 1, 0xFF2A1810.toInt(), bw + 2, 5f)
        val f = dig.integrity / 100f
        val col = when { f >= 0.85f -> 0xFF6FCF5A.toInt(); f >= 0.5f -> 0xFFF2C14A.toInt(); else -> 0xFFE0523C.toInt() }
        px(c, bx, by, 0xFF5A3A28.toInt(), bw, 3f)
        px(c, bx, by, col, bw * f, 3f)
        px(c, bx, by, 0x55FFFFFF, bw * f, 1f)
        px(c, bx + bw * 0.5f, by - 1, 0xFF2A1810.toInt(), 1f, 5f); px(c, bx + bw * 0.85f, by - 1, 0xFF2A1810.toInt(), 1f, 5f)
        // dolní ukazatel
        val my = 186f; val mx = 14f; val mw = 100f
        if (dig.phase == Excavation.Phase.LIFT) {
            px(c, mx - 1, my - 1, 0xFF2A1810.toInt(), mw + 2, 7f); px(c, mx, my, 0xFF8A3A28.toInt(), mw, 5f)
            px(c, mx + mw * 0.25f, my, 0xFF5E9A3E.toInt(), mw * 0.5f, 5f)                             // pásmo ±1
            val nx = mx + mw / 2 + dig.tilt / 1.6f * mw / 2
            px(c, nx - 1, my - 3, 0xFFFFF4D8.toInt(), 3f, 11f); px(c, nx, my - 2, 0xFF2A1810.toInt(), 1f, 9f)
            px(c, mx, my + 7, 0xFF2A1810.toInt(), mw, 3f); px(c, mx, my + 7, 0xFFF2C14A.toInt(), mw * dig.lift, 2f)
        } else if (tool == Tool.BRUSH) {
            val maxS = dig.spec.bandHi * 2f
            px(c, mx - 1, my - 1, 0xFF2A1810.toInt(), mw + 2, 7f); px(c, mx, my, 0xFF8A3A28.toInt(), mw, 5f)
            px(c, mx + mw * dig.spec.bandLo / maxS, my, 0xFF5E9A3E.toInt(), mw * (dig.spec.bandHi - dig.spec.bandLo) / maxS, 5f)
            px(c, mx, my, 0xFFC8A040.toInt(), mw * dig.spec.bandLo / maxS, 5f)
            val nx = mx + mw * (speed / maxS).coerceIn(0f, 1f)
            px(c, nx - 1, my - 3, 0xFFFFF4D8.toInt(), 3f, 11f); px(c, nx, my - 2, 0xFF2A1810.toInt(), 1f, 9f)
        }
    }

    private fun step(dt: Float) {
        parts.removeAll { it.life <= 0f }
        for (pt in parts) { pt.x += pt.vx * dt; pt.y += pt.vy * dt; pt.vy += pt.grav * dt; pt.life -= dt * 1.4f }
        if (shake > 0f) shake = max(0f, shake - dt * 6f)
        if (windStreak > 0f) windStreak = max(0f, windStreak - dt * 0.9f)
        if (!fingerDown) speed *= 0.85f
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
            if (dig.phase != before) onChange?.invoke()
            if (holding && System.currentTimeMillis() % 300 < 20) onChange?.invoke()
        }
    }

    private fun burst(x: Float, y: Float, cols: IntArray, n: Int, up: Float = 60f) {
        repeat(n) { parts += Part(x, y, (rnd.nextFloat() - 0.5f) * 70f, -rnd.nextFloat() * up, 1f, cols[rnd.nextInt(cols.size)], 160f) }
    }

    private fun toArt(e: MotionEvent): Pair<Float, Float> = ((e.x - ox) / s) to ((e.y - oy) / s)

    private fun cellAt(ax: Float, ay: Float): Int? {
        val cx = ((ax - PIT_X) / Excavation.CELL).toInt(); val cy = ((ay - PIT_Y) / Excavation.CELL).toInt()
        if (ax < PIT_X || ay < PIT_Y || cx !in 0 until Excavation.COLS || cy !in 0 until Excavation.ROWS) return null
        return dig.index(cx, cy)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(e: MotionEvent): Boolean {
        val (ax, ay) = toArt(e)
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                fingerDown = true; lastX = ax; lastY = ay; lastT = System.nanoTime(); speed = 0f
                if (dig.phase == Excavation.Phase.LIFT) {
                    val inside = ax in (PIT_X + dig.iconX - 6f)..(PIT_X + dig.iconX + 54f) && ay in (PIT_Y + dig.iconY - 16f)..(PIT_Y + dig.iconY + 54f)
                    holding = inside
                    return true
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
                    speed = speed * 0.7f + (d / dts) * 0.3f
                    cellAt(ax, ay)?.let { i ->
                        if (dig.layers[i] == 1) {
                            val dmg = dig.brush(i, d, speed, dts, ax - PIT_X, ay - PIT_Y)
                            if (d > 0.5f && rnd.nextFloat() < 0.5f) parts += Part(ax, ay, (rnd.nextFloat() - 0.5f) * 30f, -10f - rnd.nextFloat() * 20f, 0.8f, DUST, 20f)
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
        when (dig.dig(i)) {
            Excavation.DigResult.NOTHING -> return
            Excavation.DigResult.CRACK -> {
                shake = 2f; burst(ax, ay, intArrayOf(0xFFF4ECD8.toInt(), 0xFF2A1810.toInt()), 10, 80f)
                performHapticFeedback(HapticFeedbackConstants.LONG_PRESS); onCrack?.invoke()
            }
            Excavation.DigResult.SPECKS -> { burst(ax, ay, intArrayOf(SOIL[1], SOIL[2], 0xFFF4ECD8.toInt()), 8); performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
            else -> burst(ax, ay, intArrayOf(SOIL[0], SOIL[1], SOIL[2]), 7)
        }
        onChange?.invoke()
    }

    /** Nález sedí ve sondě – pro odhalení (střed v px obrazovky). */
    fun artifactCenter(): Pair<Float, Float> = (ox + (PIT_X + dig.iconX + 24) * s) to (oy + (PIT_Y + dig.iconY + 24) * s)
}
