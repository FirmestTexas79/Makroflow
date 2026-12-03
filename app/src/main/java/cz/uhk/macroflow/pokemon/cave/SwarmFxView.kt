package cz.uhk.macroflow.pokemon.cave

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.Shader
import android.os.SystemClock
import android.view.View
import kotlin.math.roundToInt

/**
 * Hejno hmyzu u místa chytání mimo Doly (docs/adr/0146): stejné mušky jako MinesFxView (MinesArt), jen jedno hejno
 * ve středu view. Velikost [W] × [H] art px, [scale] = násobek art pixelu.
 */
class SwarmFxView(context: Context, private val scale: Float, private val bug: MinesArt.Bug) : View(context) {
    companion object { const val W = 32; const val H = 24 }

    val wantedWidth = (W * scale).roundToInt()
    val wantedHeight = (H * scale).roundToInt()
    private val blit = Paint().apply { isFilterBitmap = false; isAntiAlias = false }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val t0 = SystemClock.uptimeMillis()
    private val sprites = HashMap<Int, Bitmap>()
    private val dst = Rect()

    private fun sprite(up: Boolean, lit: Boolean, alt: Boolean): Bitmap =
        sprites.getOrPut((if (up) 4 else 0) + (if (lit) 2 else 0) + (if (alt) 1 else 0)) {
            Bitmap.createBitmap(MinesArt.sprite(bug, up, lit, alt), MinesArt.SPRITE_W, MinesArt.SPRITE_H, Bitmap.Config.ARGB_8888)
        }

    override fun onDraw(canvas: Canvas) {
        val t = SystemClock.uptimeMillis() - t0
        val cx = W / 2f; val cy = H / 2f
        for (i in 0 until MinesArt.FLIES) {
            val (dx, dy) = MinesArt.flyOffset(bug, i, t)
            val ax = (cx + dx).roundToInt(); val ay = (cy + dy).roundToInt()
            val g = MinesArt.glow(bug, i, t)
            val a = ((0.2f + 0.4f * g).coerceIn(0f, 1f) * 255).toInt()
            val gx = (ax + 0.5f) * scale; val gy = (ay + 2f) * scale; val r = 5f * scale
            glowPaint.shader = RadialGradient(gx, gy, r, (a shl 24) or (bug.glow and 0xFFFFFF), bug.glow and 0xFFFFFF, Shader.TileMode.CLAMP)
            canvas.drawCircle(gx, gy, r, glowPaint)
            val left = ((ax - MinesArt.SPRITE_W / 2) * scale).toInt(); val top = (ay * scale).toInt()
            dst.set(left, top, left + (MinesArt.SPRITE_W * scale).toInt(), top + (MinesArt.SPRITE_H * scale).toInt())
            canvas.drawBitmap(sprite(MinesArt.wingsUp(i, t), MinesArt.lit(bug, i, t), (t / 300 + i) % 2 == 0L), null, dst, blit)
        }
        if (isAttachedToWindow && visibility == VISIBLE) postInvalidateOnAnimation()
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        sprites.values.forEach { it.recycle() }
        sprites.clear()
    }
}
