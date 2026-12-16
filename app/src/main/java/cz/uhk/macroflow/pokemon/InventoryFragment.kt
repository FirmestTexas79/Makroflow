package cz.uhk.macroflow.pokemon

import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import cz.uhk.macroflow.common.MainActivity
import cz.uhk.macroflow.pokemon.balls.Makroball
import cz.uhk.macroflow.pokemon.bag.CollectionHost
import cz.uhk.macroflow.pokemon.skills.TreeArt
import cz.uhk.macroflow.pokemon.skills.ui.PlankDrawable
import cz.uhk.macroflow.pokemon.skills.ui.WoodPanelDrawable
import cz.uhk.macroflow.pokemon.skills.ui.WoodUi

/**
 * Kapsa a Batoh jako samostatná obrazovka (z hlavní navigace a z truhly v Domově) ve stylu Makrosvěta
 * (docs/adr/0196): tmavá prkna, dvě dřevěné záložky a pergamenová stránka se stejným obsahem jako Kapsa
 * a Batoh v deníku ([CollectionHost] + CollectionPages). Dřív Material karty s ikonami ze systému.
 */
class InventoryFragment : Fragment() {

    private enum class Tab { POCKET, BAG }

    private var tab = Tab.POCKET
    private lateinit var root: FrameLayout
    private lateinit var tabs: LinearLayout
    private lateinit var page: LinearLayout
    private lateinit var scroll: ScrollView

    private val host by lazy {
        CollectionHost(this, { if (::root.isInitialized) root else null }, { page }, { page },
            onTeamChanged = {
                (activity as? MainActivity)?.updateMakromonVisibility()
                (activity as? MainActivity)?.refreshStickyNotification()
            }, closeGap = false)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val ctx = requireContext()
        val ui = WoodUi(ctx)
        val inMain = activity is MainActivity
        root = FrameLayout(ctx).apply { background = PlankDrawable(3f * ui.dp) }
        scroll = ScrollView(ctx).apply { isVerticalScrollBarEnabled = false; clipToPadding = false; isFillViewport = true }
        val column = ui.column().apply {
            // v hlavní aplikaci jsou nahoře plovoucí tlačítka (rychlé jídlo, profil) a dole navigace
            setPadding(ui.px(12f), ui.px(if (inMain) 100f else 12f), ui.px(12f), ui.px(if (inMain) 120f else 24f))
        }
        tabs = ui.row().apply { gravity = Gravity.BOTTOM }
        // záložky lehce zajedou pod horní okraj stránky (stránka se kreslí až po nich)
        column.addView(tabs, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = -ui.px(5f) })
        page = ui.column().apply {
            background = WoodPanelDrawable(3f * ui.dp)
            setPadding(ui.px(18f), ui.px(18f), ui.px(18f), ui.px(20f))
        }
        column.addView(page, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        scroll.addView(column)
        root.addView(scroll, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        // výřez a stavový řádek: obsah nesmí pod hodiny
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val top = insets.getInsets(WindowInsetsCompat.Type.systemBars()).top
            v.setPadding(0, if (inMain) 0 else top, 0, 0)
            insets
        }
        return root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        show(tab)
    }

    private fun show(t: Tab) {
        tab = t
        val ui = WoodUi(requireContext())
        tabs.removeAllViews()
        listOf(Tab.POCKET to "Kapsa", Tab.BAG to "Batoh").forEach { (k, label) ->
            val on = k == tab
            val b = ui.row().apply {
                gravity = Gravity.CENTER
                // vybraná záložka je z pergamenu a navazuje na stránku, druhá je tmavé dřevo
                background = WoodPanelDrawable(2f * ui.dp, parchment = on)
                setPadding(ui.px(10f), ui.px(if (on) 12f else 9f), ui.px(10f), ui.px(if (on) 12f else 9f))
                alpha = if (on) 1f else 0.9f
                contentDescription = label
                setOnClickListener { if (tab != k) show(k) }
            }
            b.addView(if (k == Tab.POCKET) ui.icon(Makroball.entries.first().pixels, Makroball.SIZE, Makroball.SIZE, 24f)
                else ui.icon(TreeArt.BOOT, TreeArt.SIZE, TreeArt.SIZE, 24f))
            b.addView(ui.text(label, 22f, if (on) ui.ink else ui.cream).apply { setPadding(ui.px(8f), 0, 0, ui.px(2f)) })
            tabs.addView(b, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = if (k == Tab.POCKET) ui.px(6f) else 0
            })
        }
        scroll.scrollTo(0, 0)
        if (tab == Tab.POCKET) host.renderPocket() else host.renderBag()
    }

    override fun onResume() {
        super.onResume()
        // vrácení z evoluce nebo z jiné obrazovky: obsah se načte znovu
        if (::page.isInitialized && page.childCount > 0) { if (tab == Tab.POCKET) host.renderPocket() else host.renderBag() }
    }
}
