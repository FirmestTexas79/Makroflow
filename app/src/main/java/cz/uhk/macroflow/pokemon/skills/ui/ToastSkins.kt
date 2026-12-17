package cz.uhk.macroflow.pokemon.skills.ui

import android.animation.ObjectAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

/**
 * Vzhledy oznámení podle kategorie (docs/adr/0198) – na první pohled je poznat, odkud zpráva je:
 * - [GameToast.Skin.WOOD] Makrosvět, Makromoni, XP: hranatá dřevěná deska, pixelové písmo.
 * - [GameToast.Skin.GOLD] rekordy a úspěchy: lesklý zlatý rám, přes kartu přeběhne odlesk, v rozích jiskry.
 * - [GameToast.Skin.PAPER] jídlo: krémový lístek s páskou, lehce nakřivo, zelené razítko s ikonou.
 * - [GameToast.Skin.STEEL] trénink: broušený ocelový plát se šrouby, ikona v gumovém kotouči.
 * - [GameToast.Skin.ALERT] chyby a varování: tmavě červená deska s výstražným pruhem, při příchodu se otřese.
 * - [GameToast.Skin.APP] nastavení, profil, systém: tmavě zelená zaoblená karta jako zbytek aplikace.
 */
internal object ToastSkins {

    /** [card] = co jde do okna, [row]/[col] = kam přidat ukazatel XP nebo tlačítko, [enter] = příchod karty. */
    class Built(val card: View, val row: LinearLayout, val col: LinearLayout, val title: TextView, val enter: (View, Float) -> Unit)

    /** Tlačítko na kartě (ZPĚT) ve stylu vzhledu. */
    fun action(ctx: Context, skin: GameToast.Skin, label: String): TextView {
        val dp = ctx.resources.displayMetrics.density
        val ui = WoodUi(ctx)
        return when (skin) {
            GameToast.Skin.WOOD, GameToast.Skin.GOLD -> ui.text(label, 18f, 0xFFF2C94A.toInt(), Gravity.CENTER).apply {
                background = BevelDrawable.slot(1.5f * ui.dp)
                setPadding(ui.px(12f), ui.px(6f), ui.px(12f), ui.px(8f))
            }
            else -> TextView(ctx).apply {
                text = label; gravity = Gravity.CENTER; typeface = Typeface.create("sans-serif", Typeface.BOLD)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                val (bg, fg) = when (skin) {
                    GameToast.Skin.PAPER -> 0xFF606C38.toInt() to 0xFFFEFAE0.toInt()
                    GameToast.Skin.STEEL -> 0xFF1E1E22.toInt() to 0xFFF2C94A.toInt()
                    GameToast.Skin.ALERT -> 0xFFE8A33A.toInt() to 0xFF2A0A0A.toInt()
                    else -> 0xFFE9B072.toInt() to 0xFF283618.toInt()
                }
                setTextColor(fg)
                background = GradientDrawable().apply { cornerRadius = 16 * dp; setColor(bg) }
                setPadding((14 * dp).toInt(), (8 * dp).toInt(), (14 * dp).toInt(), (8 * dp).toInt())
            }
        }
    }

    fun build(ctx: Context, skin: GameToast.Skin, icon: String, title: String, sub: String?, maxText: Int): Built {
        val dp = ctx.resources.displayMetrics.density
        fun px(v: Float) = (v * dp).toInt()
        val ui = WoodUi(ctx)
        val sans = Typeface.create("sans-serif", Typeface.NORMAL)
        val sansBold = Typeface.create("sans-serif", Typeface.BOLD)
        val condensed = Typeface.create("sans-serif-condensed", Typeface.BOLD)

        fun tv(s: String, size: Float, color: Int, face: Typeface?, pixel: Boolean) = TextView(ctx).apply {
            text = s; setTextColor(color); maxWidth = maxText; includeFontPadding = false
            if (pixel) { typeface = ui.font; setTextSize(TypedValue.COMPLEX_UNIT_SP, ui.readable(size)) }
            else { typeface = face; setTextSize(TypedValue.COMPLEX_UNIT_SP, size) }
        }

        val row = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val col = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; setPadding(px(12f), 0, 0, 0) }
        lateinit var titleView: TextView

        fun iconTile(bg: Drawable?, size: Float, emoji: Float) = TextView(ctx).apply {
            text = icon; gravity = Gravity.CENTER; setTextSize(TypedValue.COMPLEX_UNIT_SP, emoji); background = bg
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            layoutParams = LinearLayout.LayoutParams(px(size), px(size))
        }

        val big = title.length <= 24
        val slideDown: (View, Float) -> Unit = { v, from ->
            v.alpha = 0f; v.translationY = from
            v.animate().alpha(1f).translationY(0f).setDuration(220).setInterpolator(DecelerateInterpolator()).start()
        }

        return when (skin) {
            GameToast.Skin.WOOD, GameToast.Skin.GOLD -> {
                val gold = skin == GameToast.Skin.GOLD
                row.background = if (gold) GoldFrameDrawable(2f * dp) else WoodPanelDrawable(2f * dp, parchment = false)
                row.setPadding(px(12f), px(10f), px(16f), px(10f))
                row.addView(iconTile(if (gold) GoldFrameDrawable(1.5f * dp, inner = true) else BevelDrawable.slot(1.5f * ui.dp), 46f, 24f))
                titleView = tv(title, if (big) 22f else 18f, if (gold) 0xFFFFE27A.toInt() else ui.cream, null, true)
                col.addView(titleView)
                sub?.let { col.addView(tv(it, 15f, if (gold) 0xFFF3DDB0.toInt() else 0xFFE8CFA0.toInt(), null, true)) }
                row.addView(col)
                if (!gold) Built(row, row, col, titleView, slideDown) else {
                    // lesk: světlý pruh přeběhne přes kartu, v rozích jiskry
                    val frame = FrameLayout(ctx).apply { clipChildren = true; clipToPadding = true }
                    // pozor: FrameLayout dává dětem bez parametrů MATCH_PARENT a okno toastu je WRAP_CONTENT –
                    // karta by se roztáhla přes celou obrazovku. Řádek tedy WRAP_CONTENT a pruh lesku
                    // dostane výšku až po změření karty.
                    frame.addView(row, FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
                    val shine = View(ctx).apply { background = ShineDrawable(); alpha = 0.85f }
                    frame.addView(shine, FrameLayout.LayoutParams(px(70f), 1))
                    listOf(Gravity.TOP or Gravity.START, Gravity.BOTTOM or Gravity.END).forEachIndexed { i, g ->
                        val spark = TextView(ctx).apply { text = "✦"; setTextColor(0xFFFFF6C0.toInt()); setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f); alpha = 0f }
                        frame.addView(spark, FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, g).apply { setMargins(px(3f), 0, px(3f), 0) })
                        ObjectAnimator.ofFloat(spark, "alpha", 0f, 1f, 0f).apply { startDelay = 300L + i * 450L; duration = 700; repeatCount = 2; start() }
                    }
                    Built(frame, row, col, titleView) { v, from ->
                        v.alpha = 0f; v.scaleX = 0.6f; v.scaleY = 0.6f; v.translationY = from / 3
                        v.animate().alpha(1f).scaleX(1f).scaleY(1f).translationY(0f).setDuration(380).setInterpolator(OvershootInterpolator(2.4f)).start()
                        shine.translationX = -px(80f).toFloat()
                        var started = false
                        row.addOnLayoutChangeListener { _, _, top, right, bottom, _, _, _, _ ->
                            if (!started && bottom > top) {
                                started = true
                                shine.post {
                                    shine.layoutParams = shine.layoutParams.apply { height = bottom - top }
                                    ObjectAnimator.ofFloat(shine, "translationX", -px(80f).toFloat(), right.toFloat() + px(10f)).apply {
                                        startDelay = 380; duration = 750; repeatCount = 1; start()
                                    }
                                }
                            }
                        }
                    }
                }
            }
            GameToast.Skin.PAPER -> {
                row.background = PaperDrawable(dp)
                row.setPadding(px(14f), px(16f), px(18f), px(12f))
                row.addView(iconTile(GradientDrawable().apply {
                    shape = GradientDrawable.OVAL; setColor(0xFFDDE8C4.toInt()); setStroke(px(2f), 0xFF606C38.toInt())
                }, 42f, 20f))
                titleView = tv(title, if (big) 17f else 15f, 0xFF283618.toInt(), sansBold, false)
                col.addView(titleView)
                sub?.let { col.addView(tv(it, 13.5f, 0xFF606C38.toInt(), sans, false).apply { setPadding(0, px(2f), 0, 0) }) }
                row.addView(col)
                row.rotation = -1.5f
                Built(row, row, col, titleView) { v, from ->
                    v.alpha = 0f; v.translationY = from; v.rotation = -6f
                    v.animate().alpha(1f).translationY(0f).rotation(-1.5f).setDuration(320).setInterpolator(OvershootInterpolator(1.4f)).start()
                }
            }
            GameToast.Skin.STEEL -> {
                row.background = SteelPlateDrawable(dp)
                row.setPadding(px(16f), px(12f), px(20f), px(12f))
                row.addView(iconTile(GradientDrawable().apply {
                    shape = GradientDrawable.OVAL; setColor(0xFF1E1E22.toInt()); setStroke(px(3f), 0xFF3A3A42.toInt())
                }, 44f, 20f))
                titleView = tv(title, if (big) 18f else 16f, 0xFF16181C.toInt(), condensed, false).apply { letterSpacing = 0.02f }
                col.addView(titleView)
                sub?.let { col.addView(tv(it, 13.5f, 0xFF3A3E46.toInt(), sans, false).apply { setPadding(0, px(2f), 0, 0) }) }
                row.addView(col)
                Built(row, row, col, titleView) { v, from ->
                    // „cvaknutí“ plátu: krátký pád s malým odskokem
                    v.alpha = 0f; v.translationY = from
                    v.animate().alpha(1f).translationY(0f).setDuration(260).setInterpolator(OvershootInterpolator(3f)).start()
                }
            }
            GameToast.Skin.ALERT -> {
                row.background = AlertDrawable(dp)
                row.setPadding(px(22f), px(12f), px(18f), px(12f))
                row.addView(iconTile(GradientDrawable().apply {
                    cornerRadius = px(6f).toFloat(); setColor(0xFF3A1010.toInt()); setStroke(px(2f), 0xFFE8A33A.toInt())
                }, 42f, 20f))
                titleView = tv(title, if (big) 17f else 15f, 0xFFFFF1E6.toInt(), sansBold, false)
                col.addView(titleView)
                sub?.let { col.addView(tv(it, 13.5f, 0xFFF2C6B0.toInt(), sans, false).apply { setPadding(0, px(2f), 0, 0) }) }
                row.addView(col)
                Built(row, row, col, titleView) { v, from ->
                    slideDown(v, from)
                    ObjectAnimator.ofFloat(v, "translationX", 0f, -px(9f).toFloat(), px(9f).toFloat(), -px(6f).toFloat(), px(6f).toFloat(), -px(2f).toFloat(), 0f)
                        .apply { startDelay = 200; duration = 420; start() }
                }
            }
            GameToast.Skin.APP -> {
                row.background = GradientDrawable().apply { cornerRadius = px(20f).toFloat(); setColor(0xFF283618.toInt()); setStroke(px(1f), 0x33FEFAE0) }
                row.setPadding(px(10f), px(10f), px(20f), px(10f))
                row.addView(iconTile(GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(0x26FEFAE0) }, 38f, 18f))
                titleView = tv(title, if (big) 16f else 14.5f, 0xFFFEFAE0.toInt(), sansBold, false)
                col.addView(titleView)
                sub?.let { col.addView(tv(it, 13f, 0xFFE9B072.toInt(), sans, false).apply { setPadding(0, px(2f), 0, 0) }) }
                row.addView(col)
                Built(row, row, col, titleView, slideDown)
            }
        }
    }

    /** Lesklý zlatý rám po pixelových stupních (vnější tmavý obrys, světlá hrana nahoře vlevo), uvnitř tmavé zlato. */
    private class GoldFrameDrawable(private val u: Float, private val inner: Boolean = false) : Drawable() {
        private val p = Paint().apply { isAntiAlias = false }
        override fun draw(c: Canvas) {
            val b = bounds
            val l = b.left.toFloat(); val t = b.top.toFloat(); val r = b.right.toFloat(); val bo = b.bottom.toFloat()
            fun rect(x0: Float, y0: Float, x1: Float, y1: Float, col: Int) { p.color = col; c.drawRect(x0, y0, x1, y1, p) }
            rect(l, t, r, bo, 0xFF3A2406.toInt())                                            // obrys
            rect(l + u, t + u, r - u, bo - u, 0xFFB8861E.toInt())                            // rám
            rect(l + u, t + u, r - u, t + 2 * u, 0xFFFFF0A0.toInt())                        // světlo nahoře
            rect(l + u, t + u, l + 2 * u, bo - u, 0xFFF8D868.toInt())                       // světlo vlevo
            rect(l + u, bo - 2 * u, r - u, bo - u, 0xFF7E5812.toInt())                      // stín dole
            rect(r - 2 * u, t + u, r - u, bo - u, 0xFF7E5812.toInt())                       // stín vpravo
            val k = if (inner) 2 else 3
            p.shader = LinearGradient(0f, t, 0f, bo, if (inner) 0xFF6A4A10.toInt() else 0xFF4A300A.toInt(), 0xFF2A1A04.toInt(), Shader.TileMode.CLAMP)
            c.drawRect(l + k * u, t + k * u, r - k * u, bo - k * u, p)
            p.shader = null
            rect(l + k * u, t + k * u, r - k * u, t + (k + 1) * u, 0x55FFE27A)                // odlesk pod rámem
        }
        override fun setAlpha(a: Int) { p.alpha = a }
        override fun setColorFilter(cf: ColorFilter?) { p.colorFilter = cf }
        @Deprecated("Deprecated in Java") override fun getOpacity() = PixelFormat.TRANSLUCENT
    }

    /** Šikmý světlý pruh odlesku (přejíždí přes zlatou kartu). */
    private class ShineDrawable : Drawable() {
        private val p = Paint()
        override fun draw(c: Canvas) {
            val b = bounds
            p.shader = LinearGradient(b.left.toFloat(), 0f, b.right.toFloat(), 0f,
                intArrayOf(0x00FFFFFF, 0x66FFFFFF, 0xAAFFF8D0.toInt(), 0x66FFFFFF, 0x00FFFFFF), null, Shader.TileMode.CLAMP)
            c.save(); c.skew(-0.35f, 0f); c.translate(b.height() * 0.35f, 0f)
            c.drawRect(b.left.toFloat(), b.top.toFloat(), b.right.toFloat(), b.bottom.toFloat(), p); c.restore()
        }
        override fun setAlpha(a: Int) { p.alpha = a }
        override fun setColorFilter(cf: ColorFilter?) { p.colorFilter = cf }
        @Deprecated("Deprecated in Java") override fun getOpacity() = PixelFormat.TRANSLUCENT
    }

    /** Lístek papíru: krémový, jemné linky, stín, nahoře přelepený průsvitnou mátovou páskou. */
    private class PaperDrawable(private val dp: Float) : Drawable() {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        override fun draw(c: Canvas) {
            val b = bounds
            val r = RectF(b.left + 2 * dp, b.top + 6 * dp, b.right - 2 * dp, b.bottom - 3 * dp)
            p.color = 0x33000000; c.drawRoundRect(RectF(r.left + 1 * dp, r.top + 3 * dp, r.right + 1 * dp, r.bottom + 3 * dp), 6 * dp, 6 * dp, p)
            p.color = 0xFFFEFAE0.toInt(); c.drawRoundRect(r, 6 * dp, 6 * dp, p)
            p.color = 0x14606C38                                                             // linky sešitu
            var y = r.top + 18 * dp
            while (y < r.bottom - 6 * dp) { c.drawRect(r.left + 8 * dp, y, r.right - 8 * dp, y + 1 * dp, p); y += 14 * dp }
            p.color = 0x99B8DCC0.toInt()                                                     // páska
            c.save(); c.rotate(3f, r.centerX(), r.top)
            c.drawRect(r.centerX() - 26 * dp, r.top - 6 * dp, r.centerX() + 26 * dp, r.top + 8 * dp, p); c.restore()
        }
        override fun setAlpha(a: Int) { p.alpha = a }
        override fun setColorFilter(cf: ColorFilter?) { p.colorFilter = cf }
        @Deprecated("Deprecated in Java") override fun getOpacity() = PixelFormat.TRANSLUCENT
    }

    /** Broušený ocelový plát: svislý přechod, vodorovné rýhy, čtyři šrouby v rozích, tmavý okraj. */
    private class SteelPlateDrawable(private val dp: Float) : Drawable() {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        override fun draw(c: Canvas) {
            val b = bounds
            val r = RectF(b).apply { inset(1 * dp, 1 * dp) }
            p.shader = null; p.color = 0xFF2A2C32.toInt(); c.drawRoundRect(RectF(b), 5 * dp, 5 * dp, p)
            p.shader = LinearGradient(0f, r.top, 0f, r.bottom, intArrayOf(0xFFE4E7EC.toInt(), 0xFFB9BEC7.toInt(), 0xFFD2D6DD.toInt(), 0xFF9EA4AE.toInt()), null, Shader.TileMode.CLAMP)
            c.drawRoundRect(r, 4 * dp, 4 * dp, p)
            p.shader = null; p.color = 0x10000000                                           // rýhy broušení
            var y = r.top + 2 * dp
            while (y < r.bottom) { c.drawRect(r.left + 3 * dp, y, r.right - 3 * dp, y + 0.6f * dp, p); y += 3 * dp }
            for ((x, yy) in listOf(r.left + 7 * dp to r.top + 7 * dp, r.right - 7 * dp to r.top + 7 * dp, r.left + 7 * dp to r.bottom - 7 * dp, r.right - 7 * dp to r.bottom - 7 * dp)) {
                p.color = 0xFF6E747E.toInt(); c.drawCircle(x, yy, 3 * dp, p)
                p.color = 0xFFF2F4F7.toInt(); c.drawCircle(x - 0.7f * dp, yy - 0.7f * dp, 1.4f * dp, p)
                p.color = 0xFF4A4E56.toInt(); c.drawRect(x - 2 * dp, yy - 0.4f * dp, x + 2 * dp, yy + 0.4f * dp, p)   // drážka šroubu
            }
        }
        override fun setAlpha(a: Int) { p.alpha = a }
        override fun setColorFilter(cf: ColorFilter?) { p.colorFilter = cf }
        @Deprecated("Deprecated in Java") override fun getOpacity() = PixelFormat.TRANSLUCENT
    }

    /** Varování: tmavě červená deska, vlevo žluto-černý výstražný pruh. */
    private class AlertDrawable(private val dp: Float) : Drawable() {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        override fun draw(c: Canvas) {
            val b = RectF(bounds)
            p.color = 0xFF5A1414.toInt(); c.drawRoundRect(b, 8 * dp, 8 * dp, p)
            p.color = 0xFF8A2A1E.toInt(); c.drawRoundRect(RectF(b.left + 1.5f * dp, b.top + 1.5f * dp, b.right - 1.5f * dp, b.bottom - 1.5f * dp), 7 * dp, 7 * dp, p)
            c.save()
            c.clipRect(b.left + 1.5f * dp, b.top + 1.5f * dp, b.left + 11 * dp, b.bottom - 1.5f * dp)
            p.color = 0xFFE8A33A.toInt(); c.drawRect(b.left, b.top, b.left + 12 * dp, b.bottom, p)
            p.color = 0xFF1A1010.toInt()
            var y = b.top - 12 * dp
            while (y < b.bottom + 12 * dp) {
                c.drawPath(android.graphics.Path().apply {
                    moveTo(b.left, y); lineTo(b.left + 12 * dp, y - 8 * dp); lineTo(b.left + 12 * dp, y - 2 * dp); lineTo(b.left, y + 6 * dp); close()
                }, p)
                y += 13 * dp
            }
            c.restore()
        }
        override fun setAlpha(a: Int) { p.alpha = a }
        override fun setColorFilter(cf: ColorFilter?) { p.colorFilter = cf }
        @Deprecated("Deprecated in Java") override fun getOpacity() = PixelFormat.TRANSLUCENT
    }
}
