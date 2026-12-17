package cz.uhk.macroflow.common

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.GestureDetector
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentManager
import com.google.android.material.button.MaterialButton
import cz.uhk.macroflow.R
import kotlin.math.abs
import kotlin.math.sin

/**
 * Úvod pro testery (docs/adr/0136): šest stránek ve stylu tutoriálu při prvním spuštění. Nahoře pixelová scénka
 * s Makromony (obloha, kopce, tráva, hvězdy / jiskry), pod ní nadpis a pár bodů, dole tečky, Přeskočit a Dál.
 * Listovat jde i tahem prstu. Obsah je v [TesterIntroPages].
 */
class TesterIntro : DialogFragment() {

    companion object {
        private const val TAG = "TesterIntro"
        private const val PREF = "tester_intro_seen_version"

        fun shouldShow(ctx: Context): Boolean =
            TesterIntroPages.shouldShow(ctx.getSharedPreferences("AppSettings", Context.MODE_PRIVATE).getInt(PREF, 0))

        fun show(fm: FragmentManager) {
            if (fm.findFragmentByTag(TAG) != null || fm.isStateSaved) return
            TesterIntro().show(fm, TAG)
        }

        private fun markSeen(ctx: Context) =
            ctx.getSharedPreferences("AppSettings", Context.MODE_PRIVATE).edit().putInt(PREF, TesterIntroPages.VERSION).apply()
    }

    private var page = 0
    private lateinit var scene: IntroSceneView
    private lateinit var content: LinearLayout
    private lateinit var dots: LinearLayout
    private lateinit var next: MaterialButton
    private lateinit var skip: TextView
    private val dp get() = resources.displayMetrics.density
    private fun px(v: Float) = (v * dp).toInt()
    private fun c(id: Int) = ContextCompat.getColor(requireContext(), id)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setStyle(STYLE_NO_FRAME, android.R.style.Theme_DeviceDefault_Light_NoActionBar)
        isCancelable = false
        page = savedInstanceState?.getInt("page") ?: 0
    }

    override fun onSaveInstanceState(outState: Bundle) { super.onSaveInstanceState(outState); outState.putInt("page", page) }

    override fun onStart() {
        super.onStart()
        dialog?.window?.let { w ->
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            // stavový řádek by se překrýval s počítadlem stránek ve scénce – schovat jako v aplikaci
            androidx.core.view.WindowCompat.getInsetsController(w, w.decorView).apply {
                hide(androidx.core.view.WindowInsetsCompat.Type.statusBars())
                systemBarsBehavior = androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val ctx = requireContext()
        val black = Typeface.create("sans-serif-black", Typeface.NORMAL)
        val root = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(c(R.color.brand_cream))
        }
        // scénka přes horních ~40 % obrazovky, dole zaoblená
        scene = IntroSceneView(ctx)
        val sceneBox = FrameLayout(ctx).apply {
            clipToOutline = true
            outlineProvider = object : android.view.ViewOutlineProvider() {
                override fun getOutline(view: View, outline: android.graphics.Outline) {
                    outline.setRoundRect(0, -px(40f), view.width, view.height, px(34f).toFloat())
                }
            }
            addView(scene, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        }
        root.addView(sceneBox, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 0.47f))

        content = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; setPadding(px(26f), px(22f), px(26f), 0) }
        root.addView(content, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 0.53f))

        // spodní lišta: Přeskočit · tečky · Dál
        val bar = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(px(18f), px(8f), px(18f), px(22f))
        }
        skip = TextView(ctx).apply {
            text = "Přeskočit"; textSize = 15f; setTextColor(c(R.color.brand_dark)); alpha = 0.6f
            setPadding(px(8f), px(10f), px(8f), px(10f))
            setOnClickListener { finish() }
        }
        bar.addView(skip, LinearLayout.LayoutParams(px(96f), ViewGroup.LayoutParams.WRAP_CONTENT))
        dots = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        bar.addView(dots, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        next = MaterialButton(ctx).apply {
            typeface = black; textSize = 15f; isAllCaps = false
            setTextColor(c(R.color.brand_cream)); backgroundTintList = android.content.res.ColorStateList.valueOf(c(R.color.brand_dark))
            cornerRadius = px(18f); insetTop = 0; insetBottom = 0
            setOnClickListener { if (page < TesterIntroPages.PAGES.lastIndex) go(page + 1) else finish() }
        }
        bar.addView(next, LinearLayout.LayoutParams(px(128f), px(52f)))
        root.addView(bar)

        // tah prstem doleva / doprava listuje
        val gd = GestureDetector(ctx, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent) = true
            override fun onFling(e1: MotionEvent?, e2: MotionEvent, vx: Float, vy: Float): Boolean {
                val dx = e2.x - (e1?.x ?: e2.x)
                if (abs(dx) < px(60f) || abs(vx) < abs(vy)) return false
                if (dx < 0 && page < TesterIntroPages.PAGES.lastIndex) go(page + 1)
                if (dx > 0 && page > 0) go(page - 1)
                return true
            }
        })
        root.setOnTouchListener { _, e -> gd.onTouchEvent(e) }
        scene.setOnTouchListener { _, e -> gd.onTouchEvent(e) }
        render(animate = false)
        return root
    }

    private fun go(to: Int) {
        val dir = if (to > page) 1 else -1
        page = to
        content.animate().cancel()
        content.animate().alpha(0f).translationX(-dir * px(30f).toFloat()).setDuration(120).withEndAction {
            render(animate = true)
            content.translationX = dir * px(30f).toFloat()
            content.animate().alpha(1f).translationX(0f).setInterpolator(DecelerateInterpolator(2f)).setDuration(220).start()
        }.start()
    }

    private fun render(animate: Boolean) {
        val ctx = requireContext()
        val p = TesterIntroPages.PAGES[page]
        scene.show(p, animate)
        content.removeAllViews()
        val black = Typeface.create("sans-serif-black", Typeface.NORMAL)
        content.addView(TextView(ctx).apply {
            text = p.kicker; textSize = 11f; letterSpacing = 0.16f; setTypeface(typeface, Typeface.BOLD)
            setTextColor(c(R.color.brand_accent_deep))
        })
        content.addView(TextView(ctx).apply {
            text = p.title; typeface = black; textSize = 32f; setTextColor(c(R.color.brand_dark))
            setPadding(0, px(2f), 0, px(6f))
        })
        content.addView(TextView(ctx).apply {
            text = p.lead; textSize = 16.5f; setTextColor(c(R.color.brand_dark)); alpha = 0.85f
            setLineSpacing(px(2f).toFloat(), 1f)
        })
        p.bullets.forEachIndexed { i, b ->
            val row = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, px(if (i == 0) 14f else 8f), 0, 0) }
            row.addView(View(ctx).apply {
                background = GradientDrawable().apply { cornerRadius = px(3f).toFloat(); setColor(c(R.color.brand_accent_warm)) }
            }, LinearLayout.LayoutParams(px(8f), px(8f)).apply { topMargin = px(7f); marginEnd = px(12f) })
            row.addView(TextView(ctx).apply {
                text = b; textSize = 16f; setTextColor(c(R.color.brand_dark)); setLineSpacing(px(1f).toFloat(), 1f)
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            content.addView(row)
        }
        // poslední stránka: rovnou napsat zpětnou vazbu
        if (page == TesterIntroPages.PAGES.lastIndex) {
            content.addView(TextView(ctx).apply {
                text = "✉  Napsat zpětnou vazbu"; textSize = 15f; setTypeface(typeface, Typeface.BOLD)
                setTextColor(c(R.color.brand_primary)); setPadding(0, px(18f), 0, px(6f))
                setOnClickListener { sendFeedback() }
            })
        }
        next.text = if (page == TesterIntroPages.PAGES.lastIndex) "Jdu na to" else "Dál"
        skip.visibility = if (page == TesterIntroPages.PAGES.lastIndex) View.INVISIBLE else View.VISIBLE
        dots.removeAllViews()
        TesterIntroPages.PAGES.indices.forEach { i ->
            dots.addView(View(ctx).apply {
                background = GradientDrawable().apply {
                    cornerRadius = px(4f).toFloat()
                    setColor(if (i == page) c(R.color.brand_dark) else c(R.color.brand_dark_alpha20))
                }
            }, LinearLayout.LayoutParams(px(if (i == page) 22f else 8f), px(8f)).apply { marginStart = px(3f); marginEnd = px(3f) })
        }
    }

    private fun sendFeedback() {
        val intent = android.content.Intent(android.content.Intent.ACTION_SENDTO, android.net.Uri.parse("mailto:")).apply {
            putExtra(android.content.Intent.EXTRA_EMAIL, arrayOf("samuel.matasovsk@gmail.com"))
            putExtra(android.content.Intent.EXTRA_SUBJECT, "Makroflow ${cz.uhk.macroflow.BuildConfig.VERSION_NAME} – zpětná vazba")
            putExtra(android.content.Intent.EXTRA_TEXT, "\n\n—\nVerze ${cz.uhk.macroflow.BuildConfig.VERSION_NAME} (${cz.uhk.macroflow.BuildConfig.VERSION_CODE}) · " +
                "${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL} · Android ${android.os.Build.VERSION.RELEASE}")
        }
        runCatching { startActivity(intent) }.onFailure {
            cz.uhk.macroflow.pokemon.skills.ui.GameToast.say(requireContext(), "Napiš na samuel.matasovsk@gmail.com", skin = cz.uhk.macroflow.pokemon.skills.ui.GameToast.Skin.APP)
        }
    }

    private fun finish() {
        markSeen(requireContext().applicationContext)
        dismissAllowingStateLoss()
    }

    override fun onDismiss(dialog: android.content.DialogInterface) {
        super.onDismiss(dialog)
        (activity as? MainActivity)?.onTesterIntroClosed()
    }
}

/**
 * Pixelová scénka úvodu: obloha v pruzích s ditherem, dvě vrstvy kopců, tráva se stébly, jiskry / hvězdy
 * a Makromoni, kteří se pohupují a mají stín. Vše na mřížce art pixelů ([u]), sprity zvětšené celým násobkem.
 */
class IntroSceneView(ctx: Context) : View(ctx) {
    private val p = Paint().apply { isAntiAlias = false; isFilterBitmap = false }
    private var page: TesterIntroPages.Page? = null
    private var sprites: List<Bitmap> = emptyList()
    private var shownAt = 0L
    private val started = System.currentTimeMillis()
    private val cache = HashMap<String, Bitmap>()
    private val font = ResourcesCompat.getFont(ctx, R.font.jersey_15)

    fun show(pg: TesterIntroPages.Page, animate: Boolean) {
        page = pg
        sprites = pg.sprites.mapNotNull { name ->
            cache.getOrPut(name) {
                val id = resources.getIdentifier(name, "drawable", context.packageName)
                if (id == 0) return@mapNotNull null
                BitmapFactory.decodeResource(resources, id, BitmapFactory.Options().apply { inScaled = false }) ?: return@mapNotNull null
            }
        }
        shownAt = if (animate) System.currentTimeMillis() else 0L
        invalidate()
    }

    private fun rect(c: Canvas, l: Float, t: Float, r: Float, b: Float, col: Int) { p.color = col; c.drawRect(l, t, r, b, p) }

    private fun mix(a: Int, b: Int, t: Float) = Color.rgb(
        (Color.red(a) + (Color.red(b) - Color.red(a)) * t).toInt(),
        (Color.green(a) + (Color.green(b) - Color.green(a)) * t).toInt(),
        (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * t).toInt())

    override fun onDraw(c: Canvas) {
        val pg = page ?: return
        val now = System.currentTimeMillis()
        val t = (now - started) / 1000f
        val w = width.toFloat(); val h = height.toFloat()
        val u = maxOf(2f, (w / 180f).toInt().toFloat())           // art pixel
        val sky = Color.rgb(pg.sky shr 16 and 255, pg.sky shr 8 and 255, pg.sky and 255)
        val skyLow = Color.rgb(pg.skyLow shr 16 and 255, pg.skyLow shr 8 and 255, pg.skyLow and 255)
        val ground = Color.rgb(pg.ground shr 16 and 255, pg.ground shr 8 and 255, pg.ground and 255)
        val night = (Color.red(sky) * 299 + Color.green(sky) * 587 + Color.blue(sky) * 114) / 1000 < 90
        val horizon = h * 0.70f

        // obloha: 10 pruhů, mezi nimi šachovnicový dither
        val bands = 10
        val bh = horizon / bands
        for (i in 0 until bands) {
            val col = mix(sky, skyLow, i / (bands - 1f))
            rect(c, 0f, i * bh, w, (i + 1) * bh + 1, col)
            if (i < bands - 1) {
                val nextCol = mix(sky, skyLow, (i + 1) / (bands - 1f))
                p.color = nextCol
                var x = 0f; var k = 0
                val y = (i + 1) * bh - u
                while (x < w) { if (k % 2 == 0) c.drawRect(x, y, x + u, y + u, p); x += u; k++ }
            }
        }
        // hvězdy v noci, jinak pár mráčků z pixelů
        val rnd = java.util.Random(pg.title.hashCode().toLong())
        if (night) repeat(34) {
            val x = (rnd.nextFloat() * w / u).toInt() * u; val y = (rnd.nextFloat() * horizon * 0.8f / u).toInt() * u
            val tw = ((sin(t * 2.2 + rnd.nextFloat() * 6.28) + 1) / 2).toFloat()
            rect(c, x, y, x + u, y + u, Color.argb((90 + 160 * tw).toInt(), 255, 248, 220))
            if (tw > 0.8f) { val a = Color.argb(110, 210, 200, 255); rect(c, x - u, y, x, y + u, a); rect(c, x + u, y, x + 2 * u, y + u, a); rect(c, x, y - u, x + u, y, a); rect(c, x, y + u, x + u, y + 2 * u, a) }
        } else repeat(3) { k ->
            val cw = (14 + rnd.nextInt(10)) * u
            val cx = ((rnd.nextFloat() * (w + cw) + t * (6 + k * 3) * u) % (w + cw)) - cw
            val cy = (6 + rnd.nextInt(14)) * u
            val white = Color.argb(200, 255, 255, 250)
            rect(c, cx + 2 * u, cy, cx + cw - 2 * u, cy + 3 * u, white)
            rect(c, cx, cy + u, cx + cw, cy + 3 * u, white)
            rect(c, cx + 4 * u, cy - u, cx + cw / 2, cy, white)
            rect(c, cx + u, cy + 3 * u, cx + cw - u, cy + 4 * u, Color.argb(90, 120, 140, 170))
        }
        // vzdálené kopce (tmavší obloha) a bližší kopce (tlumená tráva)
        fun hills(base: Float, amp: Float, freq: Float, phase: Float, col: Int) {
            p.color = col
            var x = 0f
            while (x < w) {
                val y = base - amp * (0.5f + 0.5f * sin((x / w) * freq + phase))
                c.drawRect(x, (y / u).toInt() * u, x + u, horizon + u, p)
                x += u
            }
        }
        hills(horizon - 2 * u, 14 * u, 5.2f, pg.title.length.toFloat(), mix(skyLow, ground, 0.35f))
        hills(horizon, 8 * u, 8.5f, 1.3f, mix(ground, skyLow, 0.25f))
        // tráva: pás se světlejší hranou a stébly
        rect(c, 0f, horizon, w, h, ground)
        rect(c, 0f, horizon, w, horizon + u, mix(ground, Color.WHITE, 0.25f))
        val dark = mix(ground, Color.BLACK, 0.25f)
        val grass = java.util.Random(5)
        repeat((w / (3 * u)).toInt()) {
            val x = (grass.nextFloat() * w / u).toInt() * u; val y = horizon + (2 + grass.nextInt(((h - horizon) / u).toInt().coerceAtLeast(3))) * u
            rect(c, x, y, x + u, y + 2 * u, dark)
            if (grass.nextInt(3) == 0) rect(c, x + u, y - u, x + 2 * u, y + u, mix(ground, Color.WHITE, 0.18f))
        }

        // Makromoni: rozestavení podle počtu, pohupování, stín, při změně stránky vyskočí
        val n = sprites.size
        if (n > 0) {
            val target = h * 0.34f
            val appear = if (shownAt == 0L) 1f else ((now - shownAt) / 420f).coerceIn(0f, 1f)
            sprites.forEachIndexed { i, bmp ->
                // vejít se vedle sebe (do šířky) i nad trávu (do výšky): malé sprity celým násobkem, velké
                // (640 px) zmenšit – dřív je „aspoň 1×“ nechalo v plné velikosti a překrývaly se (docs/adr/0181)
                val fit = minOf(target / bmp.height, w * 0.74f / n / bmp.width)
                val scale = if (fit >= 1f) fit.toInt().toFloat() else fit
                val sw = bmp.width * scale; val sh = bmp.height * scale
                val cx = w * (i + 1f) / (n + 1f)
                val delay = (i * 0.18f)
                val a = ((appear - delay) / (1f - delay).coerceAtLeast(0.01f)).coerceIn(0f, 1f)
                val hop = if (a < 1f) (1f - a) * (1f - a) * 40 * u else 0f
                val bob = ((sin(t * 2.4 + i * 1.7) + 1) / 2 * 2).toInt() * u
                val feet = horizon + 6 * u
                // stín
                p.color = Color.argb(60, 0, 0, 0)
                c.drawRect(cx - sw * 0.22f, feet - u, cx + sw * 0.22f, feet + u, p)
                c.drawRect(cx - sw * 0.15f, feet - 2 * u, cx + sw * 0.15f, feet + 2 * u, p)
                p.alpha = (255 * a).toInt()
                val top = feet - sh - bob - hop
                p.isFilterBitmap = scale < 1f          // zmenšený velký sprite vyhladit, malé zůstanou ostré
                c.drawBitmap(bmp, Rect(0, 0, bmp.width, bmp.height), RectF(cx - sw / 2, top, cx + sw / 2, top + sh), p)
                p.isFilterBitmap = false
                p.alpha = 255
            }
        }
        // jiskry stoupající z trávy
        val sp = java.util.Random(9)
        repeat(10) {
            val sx = sp.nextFloat() * w; val speed = 10 + sp.nextFloat() * 18
            val life = ((t * speed / 60f + sp.nextFloat()) % 1f)
            val x = ((sx + sin(t + it.toDouble()).toFloat() * 6 * u) / u).toInt() * u
            val y = ((horizon - life * horizon * 0.6f) / u).toInt() * u
            val al = (sin(life * Math.PI) * 200).toInt()
            rect(c, x, y, x + u, y + u, if (night) Color.argb(al, 200, 190, 255) else Color.argb(al, 255, 244, 190))
        }
        // malý štítek s číslem stránky v rohu (pixelové písmo)
        val idx = TesterIntroPages.PAGES.indexOf(pg)
        p.typeface = font; p.textSize = 9 * u; p.isAntiAlias = true
        p.color = Color.argb(150, 0, 0, 0)
        c.drawText("${idx + 1}/${TesterIntroPages.PAGES.size}", 6 * u + u, 12 * u + u, p)
        p.color = Color.argb(230, 255, 255, 255)
        c.drawText("${idx + 1}/${TesterIntroPages.PAGES.size}", 6 * u, 12 * u, p)
        p.isAntiAlias = false
        if (isAttachedToWindow) postInvalidateOnAnimation()
    }
}
