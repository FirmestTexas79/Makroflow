package cz.uhk.macroflow.pokemon.skills.ui

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.ContextWrapper
import android.graphics.PixelFormat
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.Toast
import java.lang.ref.WeakReference

/**
 * Oznámení v celé aplikaci (docs/adr/0080, od 0197 všude místo Toastu a Snackbaru): dřevěná karta s ikonou
 * v dlaždici, textem pixelovým písmem, u XP s ukazatelem levelu, volitelně s tlačítkem (ZPĚT).
 *
 * Karta má vlastní okno nad aktivitou, takže je vidět i nad bottom sheety a dialogy (obyčejný přidaný pohled
 * by zůstal pod nimi). Jde volat s jakýmkoli Contextem, i s aplikačním – kartu ukáže na aktuální aktivitě
 * ([init] sleduje, která je vpředu). Víc oznámení jde po sobě. Bez aktivity (aplikace na pozadí) spadne
 * na obyčejný Toast.
 */
object GameToast {

    enum class Kind(val icon: String) {
        XP("⭐"), LEVEL("🎊"), COINS("🪙"), ITEM("🎒"), INFO("💬"), OK("✅"), ERROR("⚠️"), RECORD("🏆")
    }

    private class Item(
        val kind: Kind, val icon: String, val title: String, val sub: String?, val progress: Float?,
        val action: String?, val onAction: (() -> Unit)?, val atBottom: Boolean
    )

    private val queue = ArrayDeque<Item>()
    private var showing = false
    private var resumed: WeakReference<Activity>? = null
    private var current: Pair<WeakReference<Activity>, View>? = null
    private var registered = false
    private val main = Handler(Looper.getMainLooper())

    /** Sledování aktivity vpředu; volá LoginActivity a MainActivity v onCreate (opakované volání nevadí). */
    fun init(app: Application) {
        if (registered) return
        registered = true
        app.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            override fun onActivityResumed(a: Activity) { resumed = WeakReference(a) }
            override fun onActivityDestroyed(a: Activity) {
                // karta na zavírané aktivitě: okno pryč hned (jinak „leaked window“), fronta pokračuje jinde
                val (host, view) = current ?: return
                if (host.get() === a) { runCatching { a.windowManager.removeViewImmediate(view) }; current = null; showing = false; main.post { next() } }
            }
            override fun onActivityCreated(a: Activity, b: Bundle?) {}
            override fun onActivityStarted(a: Activity) {}
            override fun onActivityPaused(a: Activity) {}
            override fun onActivityStopped(a: Activity) {}
            override fun onActivitySaveInstanceState(a: Activity, b: Bundle) {}
        })
    }

    /** Herní oznámení s nadpisem, podtitulkem a případně postupem levelu (XP). */
    fun show(ctx: Context?, kind: Kind, title: String, sub: String? = null, progress: Float? = null) {
        enqueue(ctx ?: return, Item(kind, kind.icon, title, sub, progress, null, null, false))
    }

    /**
     * Obyčejná zpráva – náhrada `Toast.makeText(…).show()`. První řádek je nadpis, další podtitulek. Emoji na začátku
     * se přesune do dlaždice s ikonou. Bez [kind] se druh odhadne z textu (chyba / hotovo / info).
     * [action] = tlačítko na kartě (např. „ZPĚT“ po smazání) – taková karta je dole u palce a čeká déle.
     * [bottom] = karta dole (texty na mapě Makrosvěta – nahoře je HUD a postava uprostřed).
     */
    fun say(ctx: Context?, text: String, kind: Kind? = null, action: Pair<String, () -> Unit>? = null, bottom: Boolean = false) {
        if (ctx == null) return
        val (icon, rest) = ToastText.splitIcon(text.trim())
        val k = kind ?: ToastText.guess(text)
        val lines = rest.split('\n').map { it.trim() }.filter { it.isNotEmpty() }
        val title = lines.firstOrNull() ?: return
        val sub = lines.drop(1).joinToString("\n").ifEmpty { null }
        enqueue(ctx, Item(k, icon ?: k.icon, title, sub, null, action?.first, action?.second, action != null || bottom))
    }

    private tailrec fun Context.activity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.activity()
        else -> null
    }

    private fun enqueue(ctx: Context, item: Item) {
        if (Looper.myLooper() != Looper.getMainLooper()) { main.post { enqueue(ctx, item) }; return }
        ctx.activity()?.let { init(it.application); if (resumed?.get() == null) resumed = WeakReference(it) }
        val host = ctx.activity()?.takeIf { !it.isFinishing } ?: resumed?.get()?.takeIf { !it.isFinishing }
        if (host == null) {
            // aplikace na pozadí: aspoň systémový toast
            Toast.makeText(ctx.applicationContext, listOfNotNull(item.title, item.sub).joinToString("\n"), Toast.LENGTH_SHORT).show()
            return
        }
        // rychlé klepání (mapa) nesmí nasypat frontu na půl minuty: čekají nejvýš 3 karty
        while (queue.size >= 3) queue.removeFirst()
        queue.addLast(item)
        if (!showing) next()
    }

    private fun host(): Activity? = resumed?.get()?.takeIf { !it.isFinishing && !it.isDestroyed }

    private fun next() {
        val act = host()
        if (act == null) { showing = false; queue.clear(); return }
        if (act.window?.decorView?.windowToken == null) { showing = true; act.window?.decorView?.post { next() } ?: run { showing = false }; return }
        val item = queue.removeFirstOrNull() ?: run { showing = false; return }
        showing = true
        val ui = WoodUi(act)
        val maxText = act.resources.displayMetrics.widthPixels - ui.px(130f)
        val card = ui.row().apply {
            background = WoodPanelDrawable(2f * ui.dp, parchment = false)
            setPadding(ui.px(12f), ui.px(10f), ui.px(16f), ui.px(10f))
            gravity = Gravity.CENTER_VERTICAL
        }
        card.addView(ui.text(item.icon, 24f, ui.cream, Gravity.CENTER).apply {
            background = BevelDrawable.slot(1.5f * ui.dp)
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }, LinearLayout.LayoutParams(ui.px(46f), ui.px(46f)))
        val col = ui.column().apply { setPadding(ui.px(12f), 0, 0, 0) }
        col.addView(ui.text(item.title, if (item.title.length <= 24) 22f else 18f, titleColor(item.kind, ui)).apply { maxWidth = maxText })
        item.sub?.let { col.addView(ui.text(it, 15f, 0xFFE8CFA0.toInt()).apply { maxWidth = maxText }) }
        item.progress?.let { p ->
            col.addView(LinearLayout(act).apply {
                background = BevelDrawable.slot(1f * ui.dp)
                setPadding(ui.px(2f), ui.px(2f), ui.px(2f), ui.px(2f))
                addView(View(act).apply { setBackgroundColor(0xFFF2C94A.toInt()) }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, p.coerceIn(0.02f, 1f)))
                addView(View(act), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, (1f - p).coerceIn(0f, 0.98f)))
            }, LinearLayout.LayoutParams(ui.px(160f), ui.px(10f)).apply { topMargin = ui.px(4f) })
        }
        card.addView(col)
        var done = false
        lateinit var frame: FrameLayout
        fun dismiss() {
            if (done) return
            done = true
            card.animate().cancel()
            card.animate().alpha(0f).translationY((if (item.atBottom) 1 else -1) * ui.px(30f).toFloat()).setStartDelay(0).setDuration(200).withEndAction {
                runCatching { act.windowManager.removeView(frame) }
                current = null
                next()
            }.start()
        }
        if (item.action != null) {
            card.addView(ui.text(item.action, 18f, 0xFFF2C94A.toInt(), Gravity.CENTER).apply {
                background = BevelDrawable.slot(1.5f * ui.dp)
                setPadding(ui.px(12f), ui.px(6f), ui.px(12f), ui.px(8f))
                contentDescription = item.action
                setOnClickListener { item.onAction?.invoke(); dismiss() }
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginStart = ui.px(12f) })
        }
        card.contentDescription = listOfNotNull(item.title, item.sub).joinToString(". ")
        frame = FrameLayout(act).apply {
            setPadding(ui.px(12f), ui.px(6f), ui.px(12f), ui.px(6f))
            addView(card, FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL))
        }
        val lp = WindowManager.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                (if (item.action == null) WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE else 0),
            PixelFormat.TRANSLUCENT
        ).apply {
            token = act.window.attributes.token
            gravity = (if (item.atBottom) Gravity.BOTTOM else Gravity.TOP) or Gravity.CENTER_HORIZONTAL
            y = ui.px(if (item.atBottom) 104f else 44f)
            windowAnimations = 0
            title = "MakroflowToast"
        }
        if (runCatching { act.windowManager.addView(frame, lp) }.isFailure) { showing = false; current = null; return }
        current = WeakReference(act) to frame
        card.announceForAccessibility(card.contentDescription)
        val from = (if (item.atBottom) 1 else -1) * ui.px(40f).toFloat()
        card.alpha = 0f; card.translationY = from
        // čas na přečtení: krátké 2 s, dlouhé texty z mapy až 7 s
        val stay = if (item.action != null) 4500L else (1700L + 38L * (item.title.length + (item.sub?.length ?: 0))).coerceAtMost(7000L)
        card.animate().alpha(1f).translationY(0f).setDuration(220).withEndAction {
            card.postDelayed({ dismiss() }, stay)
        }.start()
    }

    private fun titleColor(k: Kind, ui: WoodUi): Int = when (k) {
        Kind.ERROR -> 0xFFFFB38A.toInt()
        Kind.RECORD, Kind.LEVEL -> 0xFFF2C94A.toInt()
        else -> ui.cream
    }
}
