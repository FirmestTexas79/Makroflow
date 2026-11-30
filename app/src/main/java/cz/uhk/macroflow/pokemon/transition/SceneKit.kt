package cz.uhk.macroflow.pokemon.transition

import kotlin.math.abs
import kotlin.math.hypot

/**
 * Společný základ pixelových přechodů (docs/adr/0042, 0130): scéna se v [inEnd] celá zavře, pod ní se vymění mapa,
 * od [outStart] se otevírá a v [end] je celá průhledná. [pin] a [pout] jsou vyhlazené průběhy 0..1 obou fází.
 */
abstract class PhasedScene(
    final override val w: Int, final override val h: Int,
    protected val inEnd: Long = 740L, protected val outStart: Long = 1000L, final override val end: Long = 1760L
) : TransitionScene {
    final override val coveredAt: Long get() = inEnd + 20
    final override val openAt: Long get() = outStart

    protected fun pin(t: Long) = LT.easeInOut(LT.progress(t, 0, inEnd))
    protected fun pout(t: Long) = if (t < outStart) 0f else LT.easeInOut(LT.progress(t, outStart, end - 40))
    protected fun linIn(t: Long) = LT.progress(t, 0, inEnd)
    protected fun linOut(t: Long) = if (t < outStart) 0f else LT.progress(t, outStart, end - 40)
    /** Jen pro snímky mezi zavřením a otevřením (i zdržené – mapa se ještě vykresluje). */
    protected fun held(t: Long) = t in inEnd..outStart

    protected fun put(out: IntArray, x: Int, y: Int, c: Int) { if (x in 0 until w && y in 0 until h) out[y * w + x] = c }
    /** Přepíše jen už neprůhledný pixel (detail na scéně, ne na mapě). */
    protected fun over(out: IntArray, x: Int, y: Int, c: Int) { if (x in 0 until w && y in 0 until h && (out[y * w + x] ushr 24) == 0xFF) out[y * w + x] = c }
    protected fun blend(out: IntArray, x: Int, y: Int, c: Int, k: Float) {
        if (x in 0 until w && y in 0 until h && (out[y * w + x] ushr 24) == 0xFF) out[y * w + x] = LT.mix(out[y * w + x], c, k)
    }
    protected fun ramp(r: IntArray, v: Float, x: Int, y: Int): Int =
        r[((v + LT.bayer(x, y) * 0.9f / r.size) * (r.size - 1) + 0.5f).toInt().coerceIn(0, r.size - 1)]

    protected val diag: Float get() = hypot(w.toFloat(), h.toFloat())
    protected fun d2c(x: Int, y: Int, cx: Float = w / 2f, cy: Float = h / 2f) = hypot(x + 0.5f - cx, y + 0.5f - cy)

    protected companion object {
        fun c(rgb: Int) = (0xFF shl 24) or rgb
        fun pal(vararg rgb: Int) = IntArray(rgb.size) { c(rgb[it]) }
        fun absf(v: Float) = abs(v)
    }
}

internal typealias LT = LocationTransitions
