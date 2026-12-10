package cz.uhk.macroflow.pokemon.skills.ui

import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import cz.uhk.macroflow.pokemon.balls.Makroball
import cz.uhk.macroflow.pokemon.skills.Berry
import cz.uhk.macroflow.pokemon.skills.Crafting
import cz.uhk.macroflow.pokemon.skills.Garden
import cz.uhk.macroflow.pokemon.skills.Resource
import cz.uhk.macroflow.pokemon.skills.Skill
import cz.uhk.macroflow.pokemon.skills.SkillArt
import cz.uhk.macroflow.pokemon.skills.SkillState

/** Dřevěná menu dílny na louce: výběr semínka pro záhon a pracovní stůl (docs/adr/0034). */
object WorkshopMenus {

    /** Značka každého překryvného menu (i stromu dovedností) – zpět ho zavře. */
    const val TAG = "wood_menu"

    fun isOpen(root: ViewGroup) = root.findViewWithTag<View>(TAG) != null

    /** Část obsahu označená touto značkou stojí nad posuvným seznamem (záložky, filtry) a panel má pevnou výšku. */
    const val PINNED = "wood_pinned"

    /** Menu může ležet i hlouběji (v deníku) – odebere se z vlastního rodiče. */
    fun close(root: ViewGroup) { root.findViewWithTag<View>(TAG)?.let { (it.parent as? ViewGroup)?.removeView(it) } }

    /** Ztmavené pozadí + dřevěný panel uprostřed; klepnutí mimo panel menu zavře. */
    fun show(root: FrameLayout, title: String, subtitle: String?, build: (WoodUi, LinearLayout, () -> Unit) -> Unit) {
        close(root)
        val ui = WoodUi(root.context)
        val dim = FrameLayout(root.context).apply {
            tag = TAG
            setBackgroundColor(Color.parseColor("#A6100A04"))
            isClickable = true
            elevation = 150f
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        }
        val closeFn = { root.removeView(dim) }
        dim.setOnClickListener { closeFn() }
        val panel = ui.column().apply {
            background = WoodPanelDrawable(3f * ui.dp)
            isClickable = true
            setPadding(ui.px(20f), ui.px(18f), ui.px(20f), ui.px(18f))
        }
        val w = minOf(root.width - ui.px(32f), ui.px(380f))
        val head = ui.row()
        head.addView(ui.text(title, 26f).apply { layoutParams = ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f) })
        head.addView(ui.text("✕", 24f, ui.inkSoft).apply {
            setPadding(ui.px(10f), 0, ui.px(4f), ui.px(4f)); setOnClickListener { closeFn() }
        })
        panel.addView(head)
        subtitle?.let { panel.addView(ui.text(it, 15f, ui.inkSoft).apply { setPadding(0, ui.px(2f), 0, ui.px(8f)) }) }
        val body = ui.column()
        build(ui, body, closeFn)
        val pinned = body.findViewWithTag<View>(PINNED)?.takeIf { it.parent === body }
        pinned?.let { body.removeView(it); panel.addView(it) }
        val scroll = ScrollView(root.context).apply { addView(body); isVerticalScrollBarEnabled = false }
        panel.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
            if (pinned != null) (root.height * 0.58f).toInt() else ViewGroup.LayoutParams.WRAP_CONTENT))
        dim.addView(panel, FrameLayout.LayoutParams(w, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER).apply {
            topMargin = ui.px(40f); bottomMargin = ui.px(40f)
        })
        panel.scaleX = 0.92f; panel.scaleY = 0.92f; panel.alpha = 0f
        root.addView(dim)
        panel.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(160).start()
    }

    fun card(ui: WoodUi): LinearLayout = ui.row().apply {
        setPadding(ui.px(10f), ui.px(8f), ui.px(10f), ui.px(8f))
        background = android.graphics.drawable.GradientDrawable().apply {
            cornerRadius = 4 * ui.dp; setColor(Color.parseColor("#26BC6C25"))
            setStroke((1.5f * ui.dp).toInt(), Color.parseColor("#55BC6C25"))
        }
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            .apply { bottomMargin = ui.px(8f) }
    }

    private fun duration(sec: Long): String = when {
        sec >= 3600 && sec % 3600 == 0L -> "${sec / 3600} h"
        sec >= 3600 -> "${sec / 3600} h ${(sec % 3600) / 60} min"
        else -> "${(sec + 59) / 60} min"
    }

    /** Výběr semínka pro prázdný záhon. */
    fun seedMenu(root: FrameLayout, plotIndex: Int, owned: Map<String, Int>, state: SkillState, onPlant: (Berry) -> Unit) {
        show(root, "Záhon ${plotIndex + 1}", "Co zasadíš? Čím vzácnější bobule, tím déle roste.") { ui, body, close ->
            Berry.entries.forEach { b ->
                val n = owned[b.seedItemId] ?: 0
                val c = card(ui)
                c.addView(ui.icon(SkillArt.seed(b), SkillArt.ITEM, SkillArt.ITEM, 40f))
                val info = ui.column().apply { setPadding(ui.px(10f), 0, ui.px(6f), 0) }
                info.addView(ui.text("${b.seedLabel}  ×$n", 20f, if (n > 0) ui.ink else ui.inkSoft))
                val xp = state.gain(Skill.HARVESTING, b.harvestXp.toDouble())
                info.addView(ui.text("roste ${duration(Garden.growSeconds(b, state.growthSpeedup))} · +$xp XP Pěstování", 15f, ui.inkSoft))
                c.addView(info, ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                c.addView(ui.button("Zasadit", n > 0) { close(); onPlant(b) })
                body.addView(c)
            }
            body.addView(ui.text("Semínka koupíš v obchodě ve městě, občas padnou i z travních Makromonů.", 15f, ui.inkSoft).apply {
                setPadding(0, ui.px(4f), 0, 0)
            })
        }
    }

    // ── Pracovní stůl (docs/adr/0121): záložky, filtry, karty s mřížkou ingrediencí ──────────────────────────

    /** Záložky stolu; poslední vybraná se pamatuje po dobu běhu aplikace. */
    enum class BenchTab(val label: String) { BALLS("Makrobally"), TOOLS("Nástroje"), ARMOR("Výbava"), ACCESS("Doplňky") }

    private var lastTab = BenchTab.BALLS
    private var lastToolSlot: cz.uhk.macroflow.pokemon.skills.GearSlot? = null
    private var lastSet: cz.uhk.macroflow.pokemon.skills.GearSet? = null
    private var onlyCraftable = false

    private val TOOL_SLOTS = listOf(cz.uhk.macroflow.pokemon.skills.GearSlot.AXE, cz.uhk.macroflow.pokemon.skills.GearSlot.PICKAXE,
        cz.uhk.macroflow.pokemon.skills.GearSlot.NET, cz.uhk.macroflow.pokemon.skills.GearSlot.PICKER, cz.uhk.macroflow.pokemon.skills.GearSlot.ROD,
        cz.uhk.macroflow.pokemon.skills.GearSlot.TROWEL, cz.uhk.macroflow.pokemon.skills.GearSlot.BRUSH, cz.uhk.macroflow.pokemon.skills.GearSlot.SICKLE,
        cz.uhk.macroflow.pokemon.skills.GearSlot.SPADE)

    /** Malý přepínač (štítek) – vybraný je tmavé dřevo se světlým písmem, ostatní pergamen. */
    fun chip(ui: WoodUi, label: String, selected: Boolean, icon: IntArray? = null, iconW: Int = 16, onClick: () -> Unit): View {
        val r = ui.row().apply {
            setPadding(ui.px(8f), ui.px(5f), ui.px(9f), ui.px(6f))
            background = if (selected) WoodPanelDrawable(1.2f * ui.dp, parchment = false)
            else android.graphics.drawable.GradientDrawable().apply {
                cornerRadius = 3 * ui.dp; setColor(Color.parseColor("#33BC6C25")); setStroke((1.5f * ui.dp).toInt(), Color.parseColor("#88BC6C25"))
            }
            setOnClickListener { onClick() }
        }
        icon?.let { r.addView(ui.icon(it, iconW, iconW, 20f)); r.addView(View(ui.ctx), LinearLayout.LayoutParams(ui.px(4f), 1)) }
        r.addView(ui.text(label, 16f, if (selected) ui.cream else ui.ink))
        return r
    }

    /** Řada štítků, která se při nedostatku místa posouvá do strany. */
    fun chipRow(ui: WoodUi, chips: List<View>): View {
        val row = ui.row()
        chips.forEachIndexed { i, c -> row.addView(c, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { if (i > 0) leftMargin = ui.px(6f) }) }
        return android.widget.HorizontalScrollView(ui.ctx).apply {
            isHorizontalScrollBarEnabled = false; addView(row)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = ui.px(6f) }
        }
    }

    /** Ingredience po dvou v řádku: ikona + „mám/potřeba“ (červeně, když chybí) – vejdou se i čtyři. */
    private fun ingredientGrid(ui: WoodUi, items: List<Triple<IntArray, Int, Int>>, w: Int = SkillArt.ITEM): LinearLayout {
        val grid = ui.column()
        items.chunked(2).forEach { pair ->
            val row = ui.row()
            pair.forEach { (icon, got, need) ->
                val cell = ui.row().apply { setPadding(ui.px(4f), ui.px(2f), ui.px(4f), ui.px(2f)) }
                cell.addView(ui.icon(icon, w, w, 20f))
                cell.addView(ui.text(" $got / $need", 16f, if (got >= need) ui.inkSoft else 0xFFB03A2E.toInt()))
                row.addView(cell, ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            }
            if (pair.size == 1) row.addView(View(ui.ctx), ui.lp(0, 1, 1f))
            grid.addView(row)
        }
        return grid
    }

    /** Karta výrobku: nahoře ikona v políčku + název a popis, pod tím mřížka ingrediencí, dole XP a tlačítko. */
    private fun benchCard(ui: WoodUi, icon: IntArray, iw: Int, title: String, desc: String?, grid: View, xp: String?,
                          ready: Boolean, buttons: List<View>): LinearLayout {
        val card = ui.column().apply {
            setPadding(ui.px(10f), ui.px(8f), ui.px(10f), ui.px(8f))
            background = android.graphics.drawable.GradientDrawable().apply {
                cornerRadius = 4 * ui.dp
                setColor(Color.parseColor(if (ready) "#3B7FA04A" else "#26BC6C25"))
                setStroke((if (ready) 2.5f else 1.5f).let { (it * ui.dp).toInt() }, Color.parseColor(if (ready) "#CC606C38" else "#55BC6C25"))
            }
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = ui.px(8f) }
        }
        val top = ui.row()
        val slot = FrameLayout(ui.ctx).apply {
            background = BevelDrawable.slot(1.5f * ui.dp)
            setPadding(ui.px(5f), ui.px(5f), ui.px(5f), ui.px(5f))
            addView(ui.icon(icon, iw, iw, 40f))
        }
        top.addView(slot)
        val info = ui.column().apply { setPadding(ui.px(10f), 0, 0, 0) }
        info.addView(ui.text(title, 20f))
        desc?.let { info.addView(ui.text(it, 14f, ui.olive)) }
        top.addView(info, ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        card.addView(top)
        card.addView(grid, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = ui.px(6f) })
        val bottom = ui.row().apply { setPadding(0, ui.px(4f), 0, 0) }
        bottom.addView(ui.text(xp ?: "", 14f, ui.inkSoft), ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        buttons.forEachIndexed { i, b -> bottom.addView(b, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { if (i > 0) leftMargin = ui.px(6f) }) }
        card.addView(bottom)
        return card
    }

    /**
     * Pracovní stůl: Makrobally, nástroje, výbava (sety) a doplňky v záložkách; filtry podle druhu nástroje / setu
     * a „jen co jde vyrobit“. Záložky a filtry stojí nahoře, posouvá se jen seznam.
     */
    fun craftMenu(root: FrameLayout, owned: Map<String, Int>, state: SkillState, onCraft: (Makroball, Int) -> Unit,
                  onCraftGear: (cz.uhk.macroflow.pokemon.skills.Gear) -> Unit = {}) {
        val GC = cz.uhk.macroflow.pokemon.skills.GearCrafting
        val frags = owned[Resource.ENERGY.itemId] ?: 0
        val multi = (state.multiChance(Skill.CRAFTING) * 100).toInt()
        val sets = cz.uhk.macroflow.pokemon.skills.GearSet.entries.filter { s -> s.pieces.all { GC.recipe(it) != null } }
        fun canGear(g: cz.uhk.macroflow.pokemon.skills.Gear) = state.basicEquipment && (owned[g.id] ?: 0) == 0 && GC.canCraft(g, owned)
        fun tabItems(t: BenchTab): Int = when (t) {
            BenchTab.BALLS -> Makroball.entries.count { Crafting.maxCraftable(it, owned) > 0 }
            BenchTab.TOOLS -> GC.TOOLS.count(::canGear)
            BenchTab.ARMOR -> sets.sumOf { s -> s.pieces.count(::canGear) }
            BenchTab.ACCESS -> GC.ACCESSORIES.count(::canGear)
        }
        show(root, "Pracovní stůl", "Fragmenty energie: $frags · šance na dvojitou výrobu $multi %") { ui, body, close ->
            val header = ui.column().apply { tag = PINNED }
            val list = ui.column()
            body.addView(header)
            body.addView(list)

            fun render() {
                header.removeAllViews(); list.removeAllViews()
                (list.parent?.parent as? ScrollView)?.scrollTo(0, 0)
                // záložky (číslo = kolik toho teď jde vyrobit)
                val tabIcons = mapOf(
                    BenchTab.BALLS to (Makroball.entries.first().pixels to Makroball.SIZE),
                    BenchTab.TOOLS to (cz.uhk.macroflow.pokemon.skills.GearArt.gearIcon(cz.uhk.macroflow.pokemon.skills.Gear.COPPER_PICKAXE) to 16),
                    BenchTab.ARMOR to (cz.uhk.macroflow.pokemon.skills.GearArt.gearIcon(cz.uhk.macroflow.pokemon.skills.Gear.ADV_TUNIC) to 16),
                    BenchTab.ACCESS to (cz.uhk.macroflow.pokemon.skills.GearArt.gearIcon(cz.uhk.macroflow.pokemon.skills.Gear.GRASS_RING) to 16))
                header.addView(chipRow(ui, BenchTab.entries.map { t ->
                    val n = tabItems(t)
                    chip(ui, t.label + if (n > 0) " ($n)" else "", t == lastTab, tabIcons[t]!!.first, tabIcons[t]!!.second) { lastTab = t; render() }
                }))
                // druhá řada: filtr podle záložky
                when (lastTab) {
                    BenchTab.TOOLS -> header.addView(chipRow(ui, listOf(chip(ui, "Vše", lastToolSlot == null) { lastToolSlot = null; render() }) +
                        TOOL_SLOTS.map { sl -> chip(ui, sl.label, lastToolSlot == sl, cz.uhk.macroflow.pokemon.skills.GearArt.ghost(sl)) { lastToolSlot = sl; render() } }))
                    BenchTab.ARMOR -> {
                        if (lastSet == null) lastSet = sets.firstOrNull { s -> s.pieces.any { (owned[it.id] ?: 0) == 0 } } ?: sets.first()
                        header.addView(chipRow(ui, sets.map { st ->
                            val done = st.pieces.count { (owned[it.id] ?: 0) > 0 }
                            chip(ui, "${st.label.removeSuffix(" set")} $done/${st.pieces.size}", st == lastSet,
                                cz.uhk.macroflow.pokemon.skills.GearArt.gearIcon(st.pieces[1])) { lastSet = st; render() }
                        }))
                    }
                    else -> {}
                }
                header.addView(chipRow(ui, listOf(chip(ui, if (onlyCraftable) "☑ Jen co můžu vyrobit" else "☐ Jen co můžu vyrobit", onlyCraftable) {
                    onlyCraftable = !onlyCraftable; render() })))

                when (lastTab) {
                    BenchTab.BALLS -> {
                        var shown = 0
                        Makroball.entries.forEach { ball ->
                            val berry = Berry.forBall(ball)
                            val max = Crafting.maxCraftable(ball, owned)
                            if (onlyCraftable && max == 0) return@forEach
                            shown++
                            val grid = ingredientGrid(ui, listOf(Triple(SkillArt.energyFragment(), frags, 1), Triple(SkillArt.berry(berry), owned[berry.berryItemId] ?: 0, 1)))
                            val btns = mutableListOf<View>(ui.button("Vyrobit", max > 0) { close(); onCraft(ball, 1) })
                            if (max > 1) btns += ui.button("Vše ×$max") { close(); onCraft(ball, max) }
                            list.addView(benchCard(ui, ball.pixels, Makroball.SIZE, ball.label, null, grid,
                                "+${state.gain(Skill.CRAFTING, Crafting.baseXp(ball).toDouble())} XP Výroba", max > 0, btns))
                        }
                        if (shown == 0) list.addView(ui.text("Teď nemáš na žádný Makroball – chybí fragmenty energie nebo bobule.", 16f, ui.inkSoft))
                        list.addView(ui.text("Fragmenty energie padají z Makromonů, bobule sklidíš na záhonech vpravo pod mostem.", 15f, ui.inkSoft).apply { setPadding(0, ui.px(4f), 0, 0) })
                    }
                    else -> {
                        if (!state.basicEquipment) {
                            val lock = card(ui).apply { alpha = 0.85f }
                            lock.addView(ui.icon(SkillArt.skillIcon(Skill.CRAFTING), SkillArt.ICON, SkillArt.ICON, 40f))
                            lock.addView(ui.text("🔒 Odemkni uzel „Základní vybavení“ ve stromu Výroby (deník → Postava).", 16f, ui.inkSoft)
                                .apply { setPadding(ui.px(10f), 0, 0, 0) }, ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                            list.addView(lock)
                        }
                        val items = when (lastTab) {
                            BenchTab.TOOLS -> GC.TOOLS.filter { lastToolSlot == null || it.slot == lastToolSlot }
                            BenchTab.ARMOR -> lastSet!!.pieces
                            else -> GC.ACCESSORIES
                        }
                        if (lastTab == BenchTab.ARMOR) lastSet?.takeIf { it.hasBonus }?.let { set ->
                            list.addView(ui.text("Celá sada: ${set.bonusText}", 15f, ui.olive).apply { setPadding(ui.px(2f), 0, 0, ui.px(6f)) })
                        }
                        var shown = 0
                        items.forEach { g ->
                            val recipe = GC.recipe(g) ?: return@forEach
                            val have = (owned[g.id] ?: 0) > 0
                            val can = canGear(g)
                            if (onlyCraftable && !can) return@forEach
                            shown++
                            val grid = ingredientGrid(ui, recipe.mapNotNull { (id, n) ->
                                Resource.from(id)?.let { Triple(SkillArt.resourceIcon(it), owned[id] ?: 0, n) }
                            })
                            val c = benchCard(ui, cz.uhk.macroflow.pokemon.skills.GearArt.gearIcon(g), 16, g.label, bonusText(g), grid,
                                if (have) null else "+${state.gain(Skill.CRAFTING, GC.xp(g).toDouble())} XP Výroba", can,
                                listOf(ui.button(if (have) "Máš ✓" else "Vyrobit", can) { close(); onCraftGear(g) }))
                            if (!state.basicEquipment || have) c.alpha = if (have) 0.75f else 0.6f
                            list.addView(c)
                        }
                        if (shown == 0) list.addView(ui.text(if (onlyCraftable) "Teď tu nemáš na nic suroviny." else "Nic tu není.", 16f, ui.inkSoft))
                    }
                }
            }
            render()
        }
    }

    // ── Těžba a kácení (docs/adr/0035) ──────────────────────────────────────

    /** Údaje pro dřevěnou ceduli u stromu / žíly. */
    data class GatherInfo(
        val spot: cz.uhk.macroflow.pokemon.skills.GatherSpot,
        val tool: cz.uhk.macroflow.pokemon.skills.Gear?,
        val efficiency: Int,
        val secPerUnit: Long?,
        val xpPerUnit: Int,
        val multi: Double,
        val capHours: Int,
        /** Probíhající činnost (kdekoli), null = nic. */
        val active: cz.uhk.macroflow.pokemon.skills.Gathering.Activity?,
        val pendingHere: Int
    )

    fun gatherMenu(root: FrameLayout, info: GatherInfo, onStart: () -> Unit, onCollect: () -> Unit, onStop: () -> Unit) {
        val spot = info.spot
        val activeHere = info.active?.spot == spot
        val (px, w, h) = cz.uhk.macroflow.pokemon.skills.GearArt.spot(spot)
            ?: Triple(cz.uhk.macroflow.pokemon.skills.SkillArt.resourceIcon(spot.resource), cz.uhk.macroflow.pokemon.skills.SkillArt.ITEM, cz.uhk.macroflow.pokemon.skills.SkillArt.ITEM)
        show(root, spot.label, if (activeHere) "Právě tu ${spot.doing} – pokračuje i když odejdeš z Makrosvěta." else null) { ui, body, close ->
            val top = ui.row()
            top.addView(ui.icon(px, w, h, 56f))
            val col = ui.column().apply { setPadding(ui.px(12f), 0, 0, 0) }
            // úlovky: u rybářských míst tři ryby se šancí (docs/adr/0120)
            for ((r, pct) in spot.catchTable) col.addView(ui.row().apply {
                addView(ui.icon(cz.uhk.macroflow.pokemon.skills.SkillArt.resourceIcon(r), cz.uhk.macroflow.pokemon.skills.SkillArt.ITEM, cz.uhk.macroflow.pokemon.skills.SkillArt.ITEM, 22f))
                addView(ui.text("  ${r.label}" + if (pct < 100) "  $pct %" else "", 19f))
            })
            fun line(label: String, value: String, color: Int = ui.ink) {
                val r = ui.row().apply { setPadding(0, ui.px(2f), 0, 0) }
                r.addView(ui.text(label, 16f, ui.inkSoft).apply { layoutParams = ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f) })
                r.addView(ui.text(value, 17f, color))
                col.addView(r)
            }
            line("Potřebná efektivita", "${spot.required}")
            line("Tvoje efektivita", if (info.tool == null) "–" else "${info.efficiency}",
                if (info.tool != null && info.efficiency >= spot.required) ui.olive else ui.rust)
            line("1 kus za", info.secPerUnit?.let { Garden.clock(it) } ?: "–")
            line("XP za kus", "+${info.xpPerUnit} ${spot.skill.label}")
            line("Dvojitý kus", "${(info.multi * 100).toInt()} %")
            line("AFK nejvýš", "${info.capHours} h")
            top.addView(col, ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            body.addView(top)
            body.addView(ui.spacer(10f))
            when {
                info.tool == null -> body.addView(ui.text("🔒 Potřebuješ ${spot.toolSlot.label.lowercase()} – nasaď ji v deníku (Postava → TOOLS).", 16f, ui.rust))
                info.secPerUnit == null -> body.addView(ui.text("Na tohle je tvoje efektivita malá. Zvyš level ${spot.skill.label}, odemkni bonus ve stromu nebo sežeň lepší nástroj.", 16f, ui.rust))
                activeHere -> {
                    body.addView(ui.text("Hotovo k vybrání: ${info.pendingHere} ks", 18f))
                    val r = ui.row().apply { setPadding(0, ui.px(8f), 0, 0) }
                    r.addView(ui.button("Vybrat", info.pendingHere > 0) { close(); onCollect() })
                    r.addView(ui.spacer(1f).apply { layoutParams = LinearLayout.LayoutParams(ui.px(10f), 1) })
                    r.addView(ui.button("Přestat") { close(); onStop() })
                    body.addView(r)
                }
                else -> {
                    info.active?.let { a ->
                        body.addView(ui.text("Teď ${a.spot.doing}: ${a.spot.label}. Začátkem tady to ukončíš a hotové kusy se vyberou.", 15f, ui.inkSoft))
                        body.addView(ui.spacer(6f))
                    }
                    body.addView(ui.button("${spot.verb} (1 kus za ${Garden.clock(info.secPerUnit)})") { close(); onStart() })
                }
            }
        }
    }

    /** Návrat do Makrosvěta: jak dlouho jsi byl pryč a co se za tu dobu vytěžilo. */
    fun afkReport(root: FrameLayout, awaySec: Long, res: cz.uhk.macroflow.pokemon.skills.SkillStore.GatherResult, onClose: () -> Unit = {}) {
        val spot = res.spot
        show(root, "Vítej zpět!", "Byl jsi pryč ${cz.uhk.macroflow.pokemon.skills.Gathering.awayText(awaySec)}.") { ui, body, close ->
            val c = card(ui)
            c.addView(ui.icon(cz.uhk.macroflow.pokemon.skills.SkillArt.resourceIcon(spot.resource), cz.uhk.macroflow.pokemon.skills.SkillArt.ITEM, cz.uhk.macroflow.pokemon.skills.SkillArt.ITEM, 44f))
            val col = ui.column().apply { setPadding(ui.px(12f), 0, 0, 0) }
            col.addView(ui.text("${spot.label}: ${res.gotText}", 20f))
            if (res.claim.amount > res.claim.units) col.addView(ui.text("z toho ${res.claim.amount - res.claim.units}× navíc (dvojitý kus)", 15f, ui.olive))
            res.xp?.let { x ->
                col.addView(ui.text("+${x.gained} XP ${spot.skill.label}", 17f, ui.inkSoft))
                if (x.leveledUp) col.addView(ui.text("⭐ ${spot.skill.label} Lv ${x.newLevel}!" + (if (x.newPoints > 0) " Nový dovednostní bod." else ""), 16f, ui.rust))
            }
            if (res.claim.units == 0) col.addView(ui.text("Zatím nic hotového – další kus už se dělá.", 15f, ui.inkSoft))
            if (res.finds.isNotEmpty()) col.addView(ui.text("🦴 ${if (res.finds.size == 1) "Nález" else "${res.finds.size} nálezy"} čeká na vykopání! (${res.finds.joinToString { it.rarity.label.lowercase() }})", 16f, ui.rust))
            c.addView(col, ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            body.addView(c)
            if (res.claim.capped) body.addView(ui.text("Počítá se nejvýš ${res.claim.countedSeconds / 3600} h AFK – delší směnu odemkneš ve stromu.", 15f, ui.inkSoft))
            body.addView(ui.text("${spot.skill.label} pokračuje dál.", 15f, ui.inkSoft))
            body.addView(ui.button("Pokračovat") { close(); onClose() }.apply {
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = ui.px(10f) }
            })
        }
    }

    /** Bonusy kusu vybavení jedním řádkem. */
    fun bonusText(g: cz.uhk.macroflow.pokemon.skills.Gear): String {
        val parts = mutableListOf<String>()
        if (g.power > 0) parts += "síla ${g.power}"
        val eff = g.efficiencyBonus
        if (eff.isNotEmpty()) parts += "+${eff.values.first()} efektivita " + eff.keys.joinToString(" a ") { it.label.lowercase() }
        g.xpBonus.entries.groupBy({ it.value }, { it.key }).forEach { (v, skills) ->
            parts += "+${Math.round(v * 100)} % XP " + skills.joinToString(", ") { it.label.lowercase() }
        }
        g.multiBonus.forEach { (sk, v) -> parts += "+${Math.round(v * 100)} % dvojitý kus (${sk.label.lowercase()})" }
        if (g.dropRate > 0) parts += "kořist z Makromonů +${Math.round(g.dropRate * 100)} %"
        if (g.catchBonus > 0) parts += "útěk z ballu −${Math.round(g.catchBonus * 100)} %"
        g.afkHours.forEach { (_, h) -> parts += "AFK +$h h" }
        g.ability?.let { parts += "✦ ${it.label}: ${it.text}" }
        return parts.joinToString(", ")
    }
}
