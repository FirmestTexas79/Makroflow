package cz.uhk.macroflow.pokemon.skills.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Prospektorování naleziště (Archeologie, docs/adr/0123) – „teplo / zima“: výřez písku 64 × 64 art px, hráč zapichuje
 * sondu (klepnutím). Každá sonda ukáže kroužek s barvou síly signálu (modrá = zima, rudá = horko) a pár čárek.
 * Trefa blízko skrytého místa → nalezeno. Pokusů je [probes].
 */
@SuppressLint("ViewConstructor")
class ProspectView(ctx: Context, private val probes: Int, seed: Int) : View(ctx) {
    var onProbe: ((strength: Float, warmer: Boolean?, left: Int) -> Unit)? = null
    var onFound: (() -> Unit)? = null
    var onFail: (() -> Unit)? = null

    private val N = 64
    private val rng = Random(seed)
    private val tx = 10 + rng.nextInt(N - 20)
    private val ty = 10 + rng.nextInt(N - 20)
    private val hits = mutableListOf<Triple<Int, Int, Float>>()
    private var found = false
    private var over = false
    private var foundAt = 0L
    private val p = Paint().apply { isAntiAlias = false; isFilterBitmap = false }
    private val buf = IntArray(N * N)
    private val bmp = Bitmap.createBitmap(N, N, Bitmap.Config.ARGB_8888)
    private val sand = IntArray(N * N)

    init {
        val cols = intArrayOf(0xFFCA844A.toInt(), 0xFFD89658.toInt(), 0xFFE6AC72.toInt(), 0xFFB4703C.toInt())
        for (y in 0 until N) for (x in 0 until N) {
            val r = sin(x * 0.4 + y * 0.9 + 2 * sin(x / 9.0))
            val n = rng.nextFloat()
            sand[y * N + x] = when { r > 0.85 -> cols[2]; r < -0.9 || n < 0.05 -> cols[3]; else -> cols[1] }
        }
        // pár drobností v písku
        repeat(6) { val x = rng.nextInt(N); val y = rng.nextInt(N); sand[y * N + x] = 0xFFF4ECD8.toInt() }
    }

    val probesLeft: Int get() = probes - hits.size

    private fun put(x: Int, y: Int, c: Int) { if (x in 0 until N && y in 0 until N) buf[y * N + x] = c }

    override fun onDraw(c: Canvas) {
        System.arraycopy(sand, 0, buf, 0, buf.size)
        val t = System.currentTimeMillis()
        for ((i, h) in hits.withIndex()) {
            val (x, y, s) = h
            val col = Color.rgb((60 + 195 * s).toInt(), (120 - 40 * s).toInt(), (220 - 200 * s).toInt())
            val r = 2 + (s * 4).toInt()
            for (k in 0 until 16) {
                val a = k / 16.0 * 6.283
                put((x + Math.cos(a) * r).toInt(), (y + Math.sin(a) * r).toInt(), col)
            }
            put(x, y, 0xFF5E3C22.toInt()); put(x, y - 1, 0xFF86603C.toInt()); put(x, y - 2, 0xFFC8443A.toInt())   // sonda
            if (i == hits.lastIndex && !found) {
                val pulse = ((t / 120) % 6).toInt()
                for (k in 0 until 16) { val a = k / 16.0 * 6.283; put((x + Math.cos(a) * (r + pulse)).toInt(), (y + Math.sin(a) * (r + pulse)).toInt(), Color.argb(120, Color.red(col), Color.green(col), Color.blue(col))) }
            }
        }
        if (found) {
            val ph = ((t - foundAt) / 80L).toInt()
            for (k in 0 until 24) { val a = k / 24.0 * 6.283; val r = 3 + ph % 10; put((tx + Math.cos(a) * r).toInt(), (ty + Math.sin(a) * r).toInt(), 0xFFFFE08A.toInt()) }
            for (y in -2..2) for (x in -3..3) if (x * x / 9f + y * y / 4f <= 1f) put(tx + x, ty + y, 0xFF6E3A22.toInt())
            put(tx, ty - 1, 0xFFF4ECD8.toInt()); put(tx + 1, ty - 1, 0xFFF4ECD8.toInt())
        }
        bmp.setPixels(buf, 0, N, 0, 0, N, N)
        val s = min(width, height)
        c.drawBitmap(bmp, Rect(0, 0, N, N), Rect((width - s) / 2, (height - s) / 2, (width + s) / 2, (height + s) / 2), p)
        postInvalidateDelayed(80)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.actionMasked != MotionEvent.ACTION_UP || found || over) return true
        val s = min(width, height).toFloat()
        val x = ((e.x - (width - s) / 2) / s * N).toInt(); val y = ((e.y - (height - s) / 2) / s * N).toInt()
        if (x !in 0 until N || y !in 0 until N) return true
        val d = hypot((x - tx).toFloat(), (y - ty).toFloat()) / N
        val strength = (1f - d / 0.75f).coerceIn(0f, 1f)
        val prev = hits.lastOrNull()?.third
        hits += Triple(x, y, strength)
        performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        if (d < 0.09f) { found = true; foundAt = System.currentTimeMillis(); onFound?.invoke(); return true }
        onProbe?.invoke(strength, prev?.let { strength > it }, probesLeft)
        if (probesLeft <= 0) { over = true; onFail?.invoke() }
        return true
    }
}
