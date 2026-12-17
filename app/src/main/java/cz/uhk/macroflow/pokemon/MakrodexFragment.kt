package cz.uhk.macroflow.pokemon

import android.os.Bundle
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
import cz.uhk.macroflow.pokemon.bag.CollectionHost
import cz.uhk.macroflow.pokemon.skills.ui.PlankDrawable
import cz.uhk.macroflow.pokemon.skills.ui.WoodPanelDrawable
import cz.uhk.macroflow.pokemon.skills.ui.WoodUi

/**
 * Makrodex jako samostatná obrazovka (z bočního menu a z budovy ve Městě) ve stylu Makrosvěta
 * (docs/adr/0199): tmavá prkna a dřevěná stránka se stejným obsahem jako Makrodex v deníku
 * ([CollectionHost.renderDex] + CollectionPages.dex). Dřív krémové karty fitness části.
 */
class MakrodexFragment : Fragment() {

    private lateinit var root: FrameLayout
    private lateinit var page: LinearLayout

    private val host by lazy {
        CollectionHost(this, { if (::root.isInitialized) root else null }, { null }, { null },
            closeGap = false, dexContainer = { page })
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val ctx = requireContext()
        val ui = WoodUi(ctx)
        val inMain = activity is MainActivity
        root = FrameLayout(ctx).apply { background = PlankDrawable(3f * ui.dp) }
        val scroll = ScrollView(ctx).apply { isVerticalScrollBarEnabled = false; clipToPadding = false; isFillViewport = true }
        val column = ui.column().apply {
            // v hlavní aplikaci jsou nahoře plovoucí tlačítka (rychlé jídlo, profil) a dole navigace
            setPadding(ui.px(12f), ui.px(if (inMain) 100f else 12f), ui.px(12f), ui.px(if (inMain) 120f else 24f))
        }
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

    override fun onResume() {
        super.onResume()
        // i po návratu z evoluce se obsah načte znovu
        host.renderDex()
    }
}
