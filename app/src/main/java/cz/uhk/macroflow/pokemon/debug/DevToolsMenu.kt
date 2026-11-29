package cz.uhk.macroflow.pokemon.debug

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import cz.uhk.macroflow.pokemon.skills.ui.BevelDrawable
import cz.uhk.macroflow.pokemon.skills.ui.WoodPanelDrawable
import cz.uhk.macroflow.pokemon.skills.ui.WoodUi
import cz.uhk.macroflow.pokemon.skills.ui.WorkshopMenus

/**
 * Vývojářské nástroje na mapě (jen debug build, podržení deníku; docs/adr/0124). Stejný dřevěný panel jako dílna:
 * záložky nahoře, pod nimi skupiny karet. První záložka patří mapě, na které hráč stojí – každá linka úkolu tu má
 * „Splnit fázi“ a „Reset“ (reset chce druhé klepnutí). Přepínače se přepnou na místě, ostatní akce menu zavřou.
 */
object DevToolsMenu {
    enum class Tab(val label: String, val icon: String) {
        MAP("Tato mapa", "📍"), TIME("Čas", "⏳"), STORY("Příběh", "📜"), UNLOCK("Odemčení", "🔓"), ITEMS("Předměty", "🎒"), SCENES("Cutscény", "🎬")
    }

    /**
     * Jedna akce. [on] != null = přepínač (zelené ZAP / dřevěné VYP), [danger] = červené tlačítko s potvrzením,
     * [stay] = menu po akci zůstane otevřené (a překreslí se).
     */
    class Action(
        val tab: Tab, val group: String, val icon: String, val title: String, val desc: String? = null,
        val button: String = "Spustit", val on: Boolean? = null, val danger: Boolean = false, val stay: Boolean = false,
        val run: () -> Unit
    )

    /** Linka úkolu na aktuální mapě se stavem (např. „Fáze 3/7 · Pět Mistrů“). */
    class MapLine(val line: DebugStory.Line, val status: String, val done: Boolean, val complete: () -> Unit, val reset: () -> Unit)

    private var lastTab = Tab.MAP

    fun show(root: FrameLayout, mapName: String, lines: List<MapLine>, actions: () -> List<Action>) {
        WorkshopMenus.show(root, "Vývojářské nástroje", "Debug build · $mapName") { ui, body, close ->
            val chips = ui.row()
            val list = ui.column()
            var armed: String? = null                                  // karta čekající na potvrzení resetu

            fun render() {
                chips.removeAllViews()
                Tab.entries.forEachIndexed { i, t ->
                    val count = if (t == Tab.MAP) lines.size else actions().count { it.tab == t }
                    chips.addView(chip(ui, "${t.icon} ${t.label}", count, t == lastTab) { lastTab = t; armed = null; render() },
                        LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { if (i > 0) leftMargin = ui.px(6f) })
                }
                list.removeAllViews()
                if (lastTab == Tab.MAP) {
                    list.addView(header(ui, "Úkoly na mapě · $mapName"))
                    if (lines.isEmpty()) list.addView(ui.text("Tady nezačíná žádný úkol ani příběhová linka. Zkus Příběh nebo jinou mapu.", 15f, ui.inkSoft)
                        .apply { setPadding(0, ui.px(4f), 0, ui.px(8f)) })
                    lines.forEach { m ->
                        val c = card(ui, m.done)
                        val top = ui.row()
                        val info = ui.column()
                        info.addView(ui.text(m.line.title, 20f))
                        info.addView(ui.text(m.status, 15f, if (m.done) ui.olive else ui.rust).apply { setPadding(0, ui.px(2f), 0, 0) })
                        top.addView(info, ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                        c.addView(top)
                        c.addView(ui.text(m.line.desc, 14f, ui.inkSoft).apply { setPadding(0, ui.px(4f), 0, ui.px(6f)) })
                        val btns = ui.row()
                        btns.addView(button(ui, "✔ Splnit fázi", GREEN, m.line.canComplete && !m.done) { close(); m.complete() },
                            ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                        btns.addView(View(ui.ctx), LinearLayout.LayoutParams(ui.px(8f), 1))
                        val sure = armed == m.line.id
                        btns.addView(button(ui, if (sure) "Opravdu?" else "↺ Reset", RED, true) {
                            if (sure) { close(); m.reset() } else { armed = m.line.id; render() }
                        }, ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                        c.addView(btns)
                        list.addView(c)
                    }
                    if (lines.isNotEmpty()) list.addView(ui.text("Reset vrátí linku na začátek – postup, příznaky i předměty z ní.", 13f, ui.inkSoft)
                        .apply { setPadding(ui.px(2f), ui.px(2f), 0, 0) })
                } else {
                    actions().filter { it.tab == lastTab }.groupBy { it.group }.forEach { (group, items) ->
                        list.addView(header(ui, group))
                        items.forEach { a -> list.addView(actionCard(ui, a, armed == a.title, close, { armed = a.title; render() }) { render() }) }
                    }
                }
            }

            val pinned = ui.column().apply { tag = WorkshopMenus.PINNED }
            pinned.addView(HorizontalScrollView(ui.ctx).apply { isHorizontalScrollBarEnabled = false; addView(chips) },
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = ui.px(8f) })
            body.addView(pinned)
            body.addView(list)
            render()
        }
    }

    private const val GREEN = 0
    private const val RED = 1
    private const val WOOD = 2

    private fun actionCard(ui: WoodUi, a: Action, sure: Boolean, close: () -> Unit, arm: () -> Unit, rerender: () -> Unit): View {
        val c = card(ui, a.on == true)
        val row = ui.row()
        row.addView(ui.text(a.icon, 24f, gravity = Gravity.CENTER), LinearLayout.LayoutParams(ui.px(36f), ViewGroup.LayoutParams.WRAP_CONTENT))
        val info = ui.column().apply { setPadding(ui.px(6f), 0, ui.px(8f), 0) }
        info.addView(ui.text(a.title, 19f))
        a.desc?.let { info.addView(ui.text(it, 14f, ui.inkSoft).apply { setPadding(0, ui.px(2f), 0, 0) }) }
        row.addView(info, ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val btn = when {
            a.on != null -> button(ui, if (a.on) "ZAP" else "VYP", if (a.on) GREEN else WOOD, true) { a.run(); rerender() }
            a.danger -> button(ui, if (sure) "Opravdu?" else a.button, RED, true) { if (sure) { close(); a.run() } else arm() }
            else -> button(ui, a.button, WOOD, true) { if (a.stay) { a.run(); rerender() } else { close(); a.run() } }
        }
        row.addView(btn)
        c.addView(row)
        return c
    }

    /** Karta: pergamen s rezavým rámečkem; zapnutá / hotová má zelený nádech. */
    private fun card(ui: WoodUi, lit: Boolean): LinearLayout = ui.column().apply {
        setPadding(ui.px(10f), ui.px(8f), ui.px(10f), ui.px(9f))
        background = GradientDrawable().apply {
            cornerRadius = 4 * ui.dp
            setColor(Color.parseColor(if (lit) "#2E606C38" else "#26BC6C25"))
            setStroke((1.5f * ui.dp).toInt(), Color.parseColor(if (lit) "#99606C38" else "#55BC6C25"))
        }
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            .apply { bottomMargin = ui.px(8f) }
    }

    /** Nadpis skupiny: drobné písmo mezi dvěma linkami, jako oddíly v deníku. */
    private fun header(ui: WoodUi, label: String): View = ui.row().apply {
        setPadding(0, ui.px(6f), 0, ui.px(6f))
        fun line() = View(ui.ctx).apply { setBackgroundColor(0x55BC6C25) }
        addView(line(), ui.lp(ui.px(14f), ui.px(2f)))
        addView(ui.text(label.uppercase(), 14f, ui.rust).apply { setPadding(ui.px(6f), 0, ui.px(6f), 0); letterSpacing = 0.08f })
        addView(line(), ui.lp(0, ui.px(2f), 1f))
    }

    private fun chip(ui: WoodUi, label: String, count: Int, selected: Boolean, onClick: () -> Unit): View = ui.row().apply {
        setPadding(ui.px(8f), ui.px(5f), ui.px(9f), ui.px(6f))
        background = if (selected) WoodPanelDrawable(1.2f * ui.dp, parchment = false)
        else GradientDrawable().apply {
            cornerRadius = 3 * ui.dp; setColor(Color.parseColor("#33BC6C25")); setStroke((1.5f * ui.dp).toInt(), Color.parseColor("#88BC6C25"))
        }
        setOnClickListener { onClick() }
        addView(ui.text(label, 16f, if (selected) ui.cream else ui.ink))
        if (count > 0) addView(ui.text(" $count", 14f, if (selected) 0xFFFFD54F.toInt() else ui.inkSoft))
    }

    /** Tlačítko: zelené (splnit, zapnuto), červené (reset) nebo dřevěné. */
    private fun button(ui: WoodUi, label: String, kind: Int, enabled: Boolean, onClick: () -> Unit): TextView =
        ui.button(label, enabled, onClick).apply {
            textSize = 16f
            setPadding(ui.px(10f), ui.px(6f), ui.px(10f), ui.px(7f))
            when (kind) {
                GREEN -> background = BevelDrawable(1.5f * ui.dp, 0xFF4E7A2E.toInt(), 0xFF7CA94A.toInt(), 0xFF2F4A1A.toInt(), 0xFF1C2A10.toInt())
                RED -> background = BevelDrawable(1.5f * ui.dp, 0xFF9A3324.toInt(), 0xFFC4563E.toInt(), 0xFF5E1C12.toInt(), 0xFF2E0E08.toInt())
            }
        }
}
