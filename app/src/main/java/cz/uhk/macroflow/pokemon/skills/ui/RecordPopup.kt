package cz.uhk.macroflow.pokemon.skills.ui

import android.animation.ValueAnimator
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.drawable.BitmapDrawable
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Vyskakovací oslava nového osobního rekordu po zápisu série (docs/adr/0197): ztmavení, zlaté paprsky, trofej
 * (tvar podle partie cviku jako na polici v Domově), konfety a dřevěná cedule „NOVÝ REKORD!“ s váhou.
 * Ukáže se jen za novou nejvyšší zvednutou váhu, ne za lepší odhad 1RM. Zmizí klepnutím nebo sama po chvíli.
 * Má vlastní okno, aby byla nad bottom sheetem zápisu série.
 */
object RecordPopup {

    /**
     * [exercise] = název cviku, [set] = „80 kg × 5“, [gain] = „+2,5 kg proti minulému rekordu (77,5 kg)“,
     * [trophyRes] = obrázek trofeje (12 × 17 art px), [note] = řádek dole (trofej v Domově).
     */
    fun show(ctx: Context, exercise: String, set: String, gain: String, trophyRes: Int, note: String?) {
        val act = ctx.activity() ?: return
        if (act.isFinishing || act.isDestroyed || act.window?.decorView?.windowToken == null) return
        val ui = WoodUi(act)
        val dm = act.resources.displayMetrics
        val root = FrameLayout(act).apply {
            setBackgroundColor(0xB3140A04.toInt())
            alpha = 0f
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
            contentDescription = "Nový rekord: $exercise, $set. $gain"
        }
        // paprsky za trofejí
        val raysSize = (dm.widthPixels * 0.95f).toInt()
        val rays = RaysView(act).apply { alpha = 0f }
        root.addView(rays, FrameLayout.LayoutParams(raysSize, raysSize, Gravity.CENTER).apply { bottomMargin = ui.px(170f) })
        // konfety přes celou obrazovku
        val confetti = ConfettiView(act, ui.dp)
        root.addView(confetti, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        val column = ui.column().apply { gravity = Gravity.CENTER_HORIZONTAL }
        val trophy = ImageView(act).apply {
            val bmp = BitmapFactory.decodeResource(resources, trophyRes, BitmapFactory.Options().apply { inScaled = false })
            setImageDrawable(BitmapDrawable(resources, bmp).apply { isFilterBitmap = false })
            scaleType = ImageView.ScaleType.FIT_CENTER
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        column.addView(trophy, LinearLayout.LayoutParams(ui.px(96f), ui.px(136f)))
        val sign = ui.column().apply {
            gravity = Gravity.CENTER_HORIZONTAL
            background = WoodPanelDrawable(3f * ui.dp, parchment = false)
            setPadding(ui.px(22f), ui.px(16f), ui.px(22f), ui.px(18f))
        }
        sign.addView(ui.text("NOVÝ REKORD!", 34f, 0xFFF2C94A.toInt(), Gravity.CENTER))
        sign.addView(ui.text(exercise, 19f, ui.cream, Gravity.CENTER).apply { maxWidth = dm.widthPixels - ui.px(100f) })
        sign.addView(ui.text(set, 40f, 0xFFFFF6C0.toInt(), Gravity.CENTER).apply { setPadding(0, ui.px(4f), 0, ui.px(2f)) })
        sign.addView(ui.text(gain, 16f, 0xFFE8CFA0.toInt(), Gravity.CENTER).apply { maxWidth = dm.widthPixels - ui.px(100f) })
        note?.let { sign.addView(ui.text(it, 15f, 0xFFB8E0A0.toInt(), Gravity.CENTER).apply { setPadding(0, ui.px(10f), 0, 0); maxWidth = dm.widthPixels - ui.px(100f) }) }
        column.addView(sign, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = ui.px(8f) })
        column.addView(ui.text("klepni kamkoli", 14f, 0x99F5E6C8.toInt(), Gravity.CENTER).apply { setPadding(0, ui.px(14f), 0, 0) })
        root.addView(column, FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER))

        val lp = WindowManager.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply { token = act.window.attributes.token; windowAnimations = 0; title = "MakroflowRecord" }
        if (runCatching { act.windowManager.addView(root, lp) }.isFailure) return

        var closed = false
        val spin = ValueAnimator.ofFloat(0f, 360f).apply {
            duration = 9000; repeatCount = ValueAnimator.INFINITE
            interpolator = null
            addUpdateListener { rays.rotation = it.animatedValue as Float }
        }
        fun close() {
            if (closed) return
            closed = true
            root.animate().alpha(0f).setDuration(220).withEndAction {
                spin.cancel(); confetti.stop()
                runCatching { act.windowManager.removeView(root) }
            }.start()
        }
        root.setOnClickListener { close() }

        // vstup: ztmavení, cedule vyskočí s přestřelem, trofej spadne shora a dopruží, paprsky se rozzáří
        root.animate().alpha(1f).setDuration(180).start()
        sign.scaleX = 0.5f; sign.scaleY = 0.5f; sign.alpha = 0f
        sign.animate().scaleX(1f).scaleY(1f).alpha(1f).setStartDelay(120).setDuration(420).setInterpolator(OvershootInterpolator(2.2f)).start()
        trophy.translationY = -dm.heightPixels * 0.4f; trophy.alpha = 0f
        trophy.animate().translationY(0f).alpha(1f).setStartDelay(260).setDuration(560).setInterpolator(OvershootInterpolator(1.6f)).withEndAction {
            trophy.animate().scaleX(1.12f).scaleY(1.12f).setDuration(160).withEndAction {
                trophy.animate().scaleX(1f).scaleY(1f).setDuration(200).start()
            }.start()
        }.start()
        rays.animate().alpha(1f).setStartDelay(500).setDuration(500).start()
        spin.start()
        confetti.start()
        root.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        cz.uhk.macroflow.pokemon.audio.GameAudio.sfx(act, cz.uhk.macroflow.pokemon.audio.GameAudio.Sfx.VICTORY, 0.8f)
        root.postDelayed({ close() }, 5200)
    }

    private tailrec fun Context.activity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.activity()
        else -> null
    }

    /** Zlaté paprsky (16 klínů) s pixelovým okrajem – kreslí se jednou do bitmapy a jen se točí. */
    private class RaysView(ctx: Context) : View(ctx) {
        private var cache: Bitmap? = null
        private val paint = Paint().apply { isAntiAlias = false; isFilterBitmap = false }
        override fun onDraw(canvas: Canvas) {
            val w = width; val h = height
            if (w == 0 || h == 0) return
            val bmp = cache ?: run {
                // malá bitmapa (pixelový vzhled), na obrazovku se zvětší bez vyhlazení
                val s = 96
                val b = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
                val c = Canvas(b)
                val p = Paint().apply { isAntiAlias = false }
                val cx = s / 2f
                for (i in 0 until 16) {
                    val a0 = Math.toRadians(i * 22.5 - 5.0); val a1 = Math.toRadians(i * 22.5 + 5.0)
                    p.color = if (i % 2 == 0) 0x66F2C94A else 0x40FFE8A0
                    c.drawPath(Path().apply {
                        moveTo(cx, cx)
                        lineTo(cx + cos(a0).toFloat() * cx, cx + sin(a0).toFloat() * cx)
                        lineTo(cx + cos(a1).toFloat() * cx, cx + sin(a1).toFloat() * cx)
                        close()
                    }, p)
                }
                p.color = 0x55FFF2B0
                c.drawCircle(cx, cx, s * 0.18f, p)
                b.also { cache = it }
            }
            canvas.drawBitmap(bmp, null, android.graphics.Rect(0, 0, w, h), paint)
        }
    }

    /** Konfety: barevné čtverečky (2–3 art px) padají s kýváním a rotací. */
    private class ConfettiView(ctx: Context, private val dp: Float) : View(ctx) {
        private class P(var x: Float, var y: Float, val vx: Float, val vy: Float, val size: Float, val color: Int, var rot: Float, val vr: Float, val phase: Float)
        private val colors = intArrayOf(0xFFF2C94A.toInt(), 0xFFE8743B.toInt(), 0xFF7EC850.toInt(), 0xFF5AA0E0.toInt(), 0xFFF5E6C8.toInt(), 0xFFD04A4A.toInt())
        private val parts = mutableListOf<P>()
        private val paint = Paint().apply { isAntiAlias = false }
        private var anim: ValueAnimator? = null
        private var t = 0f

        fun start() {
            post {
                val r = Random(System.nanoTime())
                repeat(90) {
                    parts += P(r.nextFloat() * width, -r.nextFloat() * height * 0.6f, (r.nextFloat() - 0.5f) * 0.12f * dp,
                        (0.25f + r.nextFloat() * 0.35f) * dp, (4 + r.nextInt(3)) * dp, colors[r.nextInt(colors.size)],
                        r.nextFloat() * 90f, (r.nextFloat() - 0.5f) * 0.6f, r.nextFloat() * 6.28f)
                }
                var last = 0L
                anim = ValueAnimator.ofFloat(0f, 1f).apply {
                    duration = 4200
                    addUpdateListener {
                        val now = it.currentPlayTime
                        val dt = (now - last).coerceIn(0, 50).toFloat(); last = now
                        t += dt
                        parts.forEach { p ->
                            p.y += p.vy * dt; p.x += p.vx * dt + sin(t / 260f + p.phase) * 0.35f * dp; p.rot += p.vr * dt
                        }
                        alpha = if (it.animatedFraction > 0.8f) (1f - it.animatedFraction) / 0.2f else 1f
                        invalidate()
                    }
                    start()
                }
            }
        }

        fun stop() { anim?.cancel() }

        override fun onDraw(canvas: Canvas) {
            parts.forEach { p ->
                if (p.y < -p.size || p.y > height + p.size) return@forEach
                paint.color = p.color
                canvas.save()
                canvas.rotate((p.rot / 45f).toInt() * 45f, p.x, p.y)   // otáčení po 45° = pixelové
                canvas.drawRect(p.x - p.size / 2, p.y - p.size / 2, p.x + p.size / 2, p.y + p.size / 2, paint)
                canvas.restore()
            }
        }
    }
}
