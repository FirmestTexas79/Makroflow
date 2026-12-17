package cz.uhk.macroflow.pokemon

import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import cz.uhk.macroflow.data.AppDatabase
import cz.uhk.macroflow.R
import cz.uhk.macroflow.common.MainActivity
import cz.uhk.macroflow.pokemon.skills.TreeArt
import cz.uhk.macroflow.pokemon.skills.ui.BevelDrawable
import cz.uhk.macroflow.pokemon.skills.ui.CollectionPages
import cz.uhk.macroflow.pokemon.skills.ui.GameToast
import cz.uhk.macroflow.pokemon.skills.ui.PlankDrawable
import cz.uhk.macroflow.pokemon.skills.ui.WoodPanelDrawable
import cz.uhk.macroflow.pokemon.skills.ui.WoodUi
import coil.load
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ShopProduct(
    val id: String,
    val name: String,
    val desc: String,
    val price: Int,
    val quantityToGive: Int,
    val imageUrl: String,
    val category: Int,
    /** Makroball se kreslí z vlastního pixel artu (bez obrázku z internetu). */
    val ball: cz.uhk.macroflow.pokemon.balls.Makroball? = null,
    /** Lék na stavy – ikonka z vlastního pixel artu. */
    val med: cz.uhk.macroflow.pokemon.status.MedItem? = null,
    /** Semínko (docs/adr/0034) – ikonka z pixel artu surovin. */
    val resource: cz.uhk.macroflow.pokemon.skills.Resource? = null,
    /** Nakopávač – XP / levely Makromonovi (docs/adr/0086). */
    val boost: cz.uhk.macroflow.pokemon.boost.RareBoost? = null
)

/**
 * Obchod ve Městě ve stylu Makrosvěta (docs/adr/0199): tmavá prkna, dřevěná cedule se zůstatkem mincí,
 * záložky kategorií jako v Makrodexu a světlé dřevěné dlaždice s pixelovou ikonou a tlačítkem Koupit.
 * Dřív krémové karty fitness části (RecyclerView + Material záložky).
 */
class PokemonShopFragment : Fragment() {

    private enum class Cat(val label: String) { BALLS("Bally"), LURES("Návnady"), SEEDS("Semínka") }

    private lateinit var db: AppDatabase
    private lateinit var root: FrameLayout
    private lateinit var page: LinearLayout
    private var cat = Cat.BALLS
    private var balance = 0

    // Makrobally z jednoho registru (ceny, balení, popisy), pak ostatní předměty
    private val allProducts = cz.uhk.macroflow.pokemon.balls.Makroball.entries.map { b ->
        ShopProduct(b.id, "${b.label} (${b.packSize}×)", b.description, b.price, b.packSize, "", 0, b)
    } + cz.uhk.macroflow.pokemon.status.MedItem.entries.map { m ->
        ShopProduct(m.id, m.label, m.description, m.price, 1, "", 0, med = m)
    } + cz.uhk.macroflow.pokemon.boost.RareBoost.entries.filter { it.sold }.map { r ->
        ShopProduct(r.id, r.label, r.description, r.price, 1, "", 0, boost = r)
    } + listOf(
        ShopProduct("lure_lamp", "Spooky Plate", "Zvedne spawn Gengara v noci.", 150, 1, "https://img.pokemondb.net/sprites/items/spooky-plate.png", 1),
        ShopProduct("lure_protein", "Black Belt", "Zaručí spawn Machampa.", 100, 1, "https://img.pokemondb.net/sprites/items/black-belt.png", 1),
    ) + cz.uhk.macroflow.pokemon.skills.Berry.entries.map { b ->
        val r = cz.uhk.macroflow.pokemon.skills.Resource.from(b.seedItemId)!!
        ShopProduct(b.seedItemId, b.seedLabel, r.description, b.seedPrice, 1, "", 2, resource = r)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val ctx = requireContext()
        db = AppDatabase.getDatabase(ctx)
        val ui = WoodUi(ctx)
        val inMain = activity is MainActivity
        root = FrameLayout(ctx).apply { background = PlankDrawable(3f * ui.dp) }
        val scroll = ScrollView(ctx).apply { isVerticalScrollBarEnabled = false; clipToPadding = false; isFillViewport = true }
        val column = ui.column().apply {
            setPadding(ui.px(12f), ui.px(if (inMain) 100f else 12f), ui.px(12f), ui.px(if (inMain) 120f else 24f))
        }
        page = ui.column().apply {
            background = WoodPanelDrawable(3f * ui.dp)
            setPadding(ui.px(18f), ui.px(18f), ui.px(18f), ui.px(20f))
        }
        column.addView(page, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        scroll.addView(column)
        root.addView(scroll, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val top = insets.getInsets(WindowInsetsCompat.Type.systemBars()).top
            v.setPadding(0, if (inMain) 0 else top, 0, 0)
            insets
        }
        return root
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun refresh() {
        viewLifecycleOwner.lifecycleScope.launch {
            balance = withContext(Dispatchers.IO) { db.coinDao().getBalance()?.balance ?: 0 }
            if (isAdded) render()
        }
    }

    private fun render() {
        val ui = WoodUi(requireContext())
        page.removeAllViews()
        page.addView(CollectionPages.plaque(ui, TreeArt.COIN, TreeArt.SIZE, "Obchod", "$balance mincí"),
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        page.addView(ui.text("Mince dostaneš za denní úkoly a úspěchy.", 14f, ui.inkSoft, Gravity.CENTER),
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = ui.px(6f) })

        // záložky kategorií – stejné dřevěné přepínače jako v Makrodexu
        val tabs = ui.row().apply {
            background = BevelDrawable(2f * ui.dp, Color.parseColor("#5A3E32"), Color.parseColor("#7A5646"), Color.parseColor("#3B281F"), Color.parseColor("#1E140C"))
            setPadding(ui.px(5f), ui.px(5f), ui.px(5f), ui.px(5f))
        }
        Cat.entries.forEach { c ->
            val on = c == cat
            tabs.addView(ui.text(c.label, 16f, if (on) Color.WHITE else Color.parseColor("#C9B8A8"), Gravity.CENTER).apply {
                setShadowLayer(3f, 0f, 1.5f, Color.parseColor("#101828"))
                background = BevelDrawable(1.5f * ui.dp,
                    if (on) Color.parseColor("#8A6450") else Color.parseColor("#4A3328"),
                    if (on) Color.parseColor("#B08A74") else Color.parseColor("#5E4236"),
                    Color.parseColor("#2E1E16"), Color.parseColor("#1E140C"), selected = on)
                setPadding(ui.px(4f), ui.px(5f), ui.px(4f), ui.px(6f))
                setOnClickListener { if (cat != c) { cat = c; render() } }
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = ui.px(2f); marginEnd = ui.px(2f) })
        }
        page.addView(tabs, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = ui.px(10f); bottomMargin = ui.px(10f) })

        CollectionPages.grid(page, ui, allProducts.filter { it.category == cat.ordinal }.map { tile(ui, it) }, 2)
    }

    private fun tile(ui: WoodUi, p: ShopProduct): View {
        val t = ui.column().apply {
            gravity = Gravity.CENTER_HORIZONTAL
            background = BevelDrawable.slot(1.5f * ui.dp)
            setPadding(ui.px(10f), ui.px(12f), ui.px(10f), ui.px(10f))
        }
        t.addView(icon(ui, p), LinearLayout.LayoutParams(ui.px(52f), ui.px(52f)))
        t.addView(ui.text(p.name, 18f, ui.ink, Gravity.CENTER).apply { setPadding(0, ui.px(6f), 0, 0) },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        t.addView(ui.text(p.desc, 13f, ui.inkSoft, Gravity.CENTER).apply { setPadding(0, ui.px(3f), 0, ui.px(8f)) },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        val afford = balance >= p.price
        t.addView(ui.button("Koupit · ${p.price}") { buy(p, t) }.apply {
            setTextColor(if (afford) Color.parseColor("#FFD54F") else ui.cream)
            alpha = if (afford) 1f else 0.6f
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        return t
    }

    private fun icon(ui: WoodUi, p: ShopProduct): ImageView = ImageView(ui.ctx).apply {
        scaleType = ImageView.ScaleType.FIT_CENTER
        val px = ui.px(52f)
        val S = cz.uhk.macroflow.pokemon.balls.BallSprites
        when {
            p.boost != null -> setImageBitmap(S.pixelIcon(p.boost, p.boost.pixels, cz.uhk.macroflow.pokemon.boost.RareBoost.SIZE, px))
            p.resource != null -> setImageBitmap(S.pixelIcon(p.resource, cz.uhk.macroflow.pokemon.skills.SkillArt.resourceIcon(p.resource),
                cz.uhk.macroflow.pokemon.skills.SkillArt.ITEM, px))
            p.med != null -> setImageBitmap(S.pixelIcon(p.med, p.med.pixels, cz.uhk.macroflow.pokemon.status.MedItem.SIZE, px))
            p.ball != null -> setImageBitmap(S.icon(p.ball, px))
            else -> load(p.imageUrl) { crossfade(true); placeholder(R.drawable.ic_home); error(R.drawable.ic_home) }
        }
    }

    private fun buy(product: ShopProduct, tile: View) {
        viewLifecycleOwner.lifecycleScope.launch {
            val ok = withContext(Dispatchers.IO) {
                val current = db.coinDao().getBalance()?.balance ?: 0
                if (current < product.price || !db.coinDao().spendCoins(product.price)) return@withContext false
                db.userItemDao().addItem(product.id, product.quantityToGive)
                if (cz.uhk.macroflow.data.FirebaseRepository.isLoggedIn) runCatching {
                    db.userItemDao().getItem(product.id)?.let { cz.uhk.macroflow.data.FirebaseRepository.uploadUserItem(it) }
                }
                true
            }
            if (!isAdded) return@launch
            if (!ok) {
                GameToast.say(requireContext(), "Na tohle nemáš mince\nChybí ${(product.price - balance).coerceAtLeast(1)}. Splň denní úkol nebo se hýbej.",
                    GameToast.Kind.ERROR)
                tile.animate().translationX(10f).setDuration(60).withEndAction {
                    tile.animate().translationX(-8f).setDuration(60).withEndAction { tile.animate().translationX(0f).setDuration(60).start() }.start()
                }.start()
                return@launch
            }
            // Razítko S-7 na účtence (docs/adr/0047)
            val gp = requireContext().getSharedPreferences("GamePrefs", android.content.Context.MODE_PRIVATE)
            val seq = gp.getInt("receipt_seq", 4127) + 1
            gp.edit().putInt("receipt_seq", seq).apply()
            GameToast.say(requireContext(), "Koupeno: ${product.name}\n${cz.uhk.macroflow.pokemon.story.Insight.receipt(seq)}", GameToast.Kind.COINS)
            tile.animate().scaleX(1.06f).scaleY(1.06f).setDuration(110).withEndAction {
                tile.animate().scaleX(1f).scaleY(1f).setDuration(260).setInterpolator(OvershootInterpolator(3f)).start()
            }.start()
            refresh()
        }
    }
}
