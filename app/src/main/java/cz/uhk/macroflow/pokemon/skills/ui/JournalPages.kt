package cz.uhk.macroflow.pokemon.skills.ui

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.BitmapDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.content.ContextCompat
import cz.uhk.macroflow.R
import cz.uhk.macroflow.pokemon.balls.Makroball
import cz.uhk.macroflow.pokemon.skills.Award
import cz.uhk.macroflow.pokemon.skills.AwardArt
import cz.uhk.macroflow.pokemon.skills.AwardCategory
import cz.uhk.macroflow.pokemon.skills.AwardFacts
import cz.uhk.macroflow.pokemon.skills.Awards
import cz.uhk.macroflow.pokemon.skills.Gear
import cz.uhk.macroflow.pokemon.skills.GearArt
import cz.uhk.macroflow.pokemon.skills.GearSlot
import cz.uhk.macroflow.pokemon.skills.GearTab
import cz.uhk.macroflow.pokemon.skills.ItemInfo
import cz.uhk.macroflow.pokemon.skills.Resource
import cz.uhk.macroflow.pokemon.skills.Skill
import cz.uhk.macroflow.pokemon.skills.SkillArt
import cz.uhk.macroflow.pokemon.skills.SkillMath
import cz.uhk.macroflow.pokemon.skills.SkillState
import cz.uhk.macroflow.pokemon.skills.Team
import cz.uhk.macroflow.pokemon.skills.TreeArt
import java.util.Locale

/**
 * Stránky deníku (docs/adr/0034) po vzoru Legends of IdleOn:
 * **Postava** – tři dovednosti pod sebou, po klepnutí rozpis (XP, pasivní bonus, násobitel XP,
 * body; strom dovedností má vlastní okno – docs/adr/0058); **Suroviny** – sklad v políčkách s počty.
 */
object JournalPages {

    private val WHITE = Color.parseColor("#FEFAE0")
    private val GOLD = Color.parseColor("#FFD54F")

    // ── Postava ─────────────────────────────────────────────────────────────

    fun character(
        container: FrameLayout,
        state: SkillState,
        teamSize: Int,
        selected: Skill,
        equipped: Map<GearSlot, Gear>,
        gearTab: GearTab,
        onSelect: (Skill) -> Unit,
        onTree: () -> Unit,
        onGearTab: (GearTab) -> Unit,
        onSlot: (GearSlot) -> Unit,
        /** Nasazený klobouk (docs/adr/0174) a otevření výběru; null = řádek se nezobrazí. */
        hatLabel: String? = null,
        onHat: (() -> Unit)? = null
    ) {
        // posun stránky zůstane i po překreslení (odemknutí uzlu, výběr dovednosti)
        val oldScroll = (container.getChildAt(0) as? ScrollView)?.scrollY ?: 0
        container.removeAllViews()
        val ui = WoodUi(container.context)
        val u = 2f * ui.dp
        val root = ui.column().apply { setPadding(ui.px(14f), ui.px(14f), ui.px(14f), ui.px(18f)) }

        // Hlavička: portrét, jméno, celkový level
        val head = ui.row().apply {
            background = BevelDrawable.navy(u)
            setPadding(ui.px(10f), ui.px(8f), ui.px(10f), ui.px(8f))
        }
        head.addView(ImageView(container.context).apply {
            portrait(container)?.let { setImageDrawable(BitmapDrawable(resources, it).apply { isFilterBitmap = false }) }
            scaleType = ImageView.ScaleType.FIT_CENTER
            background = BevelDrawable(u, Color.parseColor("#2E4677"), Color.parseColor("#4B6BA3"), Color.parseColor("#1B2A4A"))
            setPadding(ui.px(6f), ui.px(4f), ui.px(6f), ui.px(4f))
        }, LinearLayout.LayoutParams(ui.px(52f), ui.px(60f)))
        val names = ui.column().apply { setPadding(ui.px(12f), 0, 0, 0) }
        names.addView(outlined(ui.text("Trenér", 24f, WHITE)))
        val total = Skill.entries.sumOf { state.level(it) }
        names.addView(outlined(ui.text("Celkový level $total", 17f, GOLD)))
        names.addView(ui.text("Tým ${teamSize.coerceAtLeast(0)}/${state.teamSlots} (max ${Team.MAX})", 15f, Color.parseColor("#C9D6F0")))
        if (onHat != null) names.addView(outlined(ui.text("🎩 ${hatLabel ?: "Bez klobouku"} ›", 15f, GOLD)).apply {
            setPadding(0, ui.px(2f), 0, 0)
            contentDescription = "Klobouk: ${hatLabel ?: "bez klobouku"}. Klepni a vyber jiný."
            setOnClickListener { onHat() }
        })
        head.addView(names, ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        // vpravo nahoře je v knize zavírací křížek – hlavička mu uhne
        root.addView(head, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            .apply { marginEnd = ui.px(40f) })

        // Vybavení (docs/adr/0035): záložky EQUIPS / ACCESS / TOOLS a jeden sloupec čtyř slotů
        root.addView(equipment(ui, u, equipped, gearTab, onGearTab, onSlot),
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = ui.px(10f) })

        val body = ui.row().apply { gravity = Gravity.TOP }
        // Levý sloupec: dovednosti pod sebou
        val tiles = ui.column().apply { setPadding(0, ui.px(10f), ui.px(10f), 0) }
        Skill.entries.forEach { s ->
            val tile = FrameLayout(container.context).apply {
                background = BevelDrawable.navy(u, selected = s == selected)
                setOnClickListener { onSelect(s) }
                contentDescription = "${s.label}, level ${state.level(s)}"
            }
            val col = ui.column().apply { gravity = Gravity.CENTER_HORIZONTAL; setPadding(0, ui.px(6f), 0, ui.px(4f)) }
            col.addView(ui.icon(SkillArt.skillIcon(s), SkillArt.ICON, SkillArt.ICON, 34f))
            col.addView(outlined(ui.text("LV ${state.level(s)}", 16f, WHITE, Gravity.CENTER)))
            tile.addView(col, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            if (state.freePoints(s) > 0) {
                tile.addView(outlined(ui.text("+${state.freePoints(s)}", 15f, GOLD)).apply {
                    setPadding(0, ui.px(3f), ui.px(6f), 0)
                }, FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.END or Gravity.TOP))
            }
            tiles.addView(tile, LinearLayout.LayoutParams(ui.px(70f), ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = ui.px(8f) })
        }
        body.addView(tiles)

        // Pravý sloupec: rozpis vybrané dovednosti
        val detail = ui.column().apply { setPadding(0, ui.px(10f), 0, ui.px(6f)) }
        skillDetail(ui, detail, state, selected, onTree)
        body.addView(detail, ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        root.addView(body, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        val scroll = ScrollView(container.context).apply {
            isVerticalScrollBarEnabled = false; isVerticalFadingEdgeEnabled = true; setFadingEdgeLength(ui.px(14f))
            addView(root)
        }
        container.addView(scroll, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        if (oldScroll > 0) scroll.post { scroll.scrollTo(0, oldScroll) }
    }

    /** Panel vybavení ve stylu IdleOn: hnědý rám, tři záložky, čtyři sloty. */
    private fun equipment(ui: WoodUi, u: Float, equipped: Map<GearSlot, Gear>, tab: GearTab,
                          onTab: (GearTab) -> Unit, onSlot: (GearSlot) -> Unit): View {
        val panel = ui.column().apply {
            background = BevelDrawable(u, Color.parseColor("#5A3E32"), Color.parseColor("#7A5646"), Color.parseColor("#3B281F"), Color.parseColor("#1E140C"))
            setPadding(ui.px(8f), ui.px(8f), ui.px(8f), ui.px(8f))
        }
        val tabs = ui.row().apply { gravity = Gravity.CENTER }
        GearTab.entries.forEach { t ->
            tabs.addView(outlined(ui.text(t.label, if (GearTab.entries.size > 4) 13f else 16f, if (t == tab) WHITE else Color.parseColor("#C9B8A8"), Gravity.CENTER)).apply {
                background = BevelDrawable(1.5f * ui.dp,
                    if (t == tab) Color.parseColor("#8A6450") else Color.parseColor("#4A3328"),
                    if (t == tab) Color.parseColor("#B08A74") else Color.parseColor("#5E4236"),
                    Color.parseColor("#2E1E16"), Color.parseColor("#1E140C"), selected = t == tab)
                setPadding(ui.px(4f), ui.px(5f), ui.px(4f), ui.px(6f))
                setOnClickListener { if (t != tab) onTab(t) }
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = ui.px(3f); marginEnd = ui.px(3f) })
        }
        panel.addView(tabs)
        val slots = ui.row().apply { gravity = Gravity.CENTER; setPadding(0, ui.px(8f), 0, 0) }
        GearSlot.of(tab).forEach { slot ->
            val g = equipped[slot]
            val f = FrameLayout(ui.ctx).apply {
                background = BevelDrawable(2f * ui.dp, Color.parseColor("#B39384"), Color.parseColor("#CDB2A4"), Color.parseColor("#8A6F62"), Color.parseColor("#2E1E16"))
                contentDescription = "${slot.label}: ${g?.label ?: "prázdné"}"
                alpha = if (slot.locked) 0.6f else 1f
                setOnClickListener { onSlot(slot) }
            }
            val pix = g?.let { GearArt.gearIcon(it) } ?: GearArt.ghost(slot)
            f.addView(ui.icon(pix, GearArt.ICON, GearArt.ICON, 44f), FrameLayout.LayoutParams(ui.px(44f), ui.px(44f), Gravity.CENTER))
            slots.addView(f, LinearLayout.LayoutParams(ui.px(62f), ui.px(62f)).apply { marginStart = ui.px(4f); marginEnd = ui.px(4f) })
        }
        panel.addView(slots)
        val names = GearSlot.of(tab).joinToString("  ·  ") { sl -> equipped[sl]?.label ?: sl.label }
        panel.addView(ui.text(names, 14f, Color.parseColor("#E8D8C8"), Gravity.CENTER).apply {
            setPadding(0, ui.px(6f), 0, 0)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        })
        return panel
    }

    /**
     * Karta vybrané dovednosti (docs/adr/0058): pergamen v dřevěném rámu, hlavička s ikonou
     * a levelem, XP pruh, bonusy v políčkách a tlačítko, které otevře grafický strom.
     */
    private fun skillDetail(ui: WoodUi, box: LinearLayout, state: SkillState, s: Skill, onTree: () -> Unit) {
        val u = 2f * ui.dp
        val prog = state.progress(s)
        val card = ui.column().apply {
            background = WoodPanelDrawable(2f * ui.dp)
            setPadding(ui.px(14f), ui.px(14f), ui.px(14f), ui.px(14f))
        }
        box.addView(card, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        // hlavička: ikona v modré dlaždici, název, štítek s levelem
        val titleRow = ui.row()
        titleRow.addView(FrameLayout(box.context).apply {
            background = BevelDrawable.navy(u)
            addView(ui.icon(SkillArt.skillIcon(s), SkillArt.ICON, SkillArt.ICON, 26f),
                FrameLayout.LayoutParams(ui.px(28f), ui.px(28f), Gravity.CENTER))
        }, LinearLayout.LayoutParams(ui.px(38f), ui.px(38f)))
        titleRow.addView(ui.text(s.label, 23f).apply {
            setPadding(ui.px(8f), 0, ui.px(4f), 0)
            layoutParams = ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        })
        titleRow.addView(outlined(ui.text("Lv ${prog.level}", 18f, WHITE, Gravity.CENTER)).apply {
            background = BevelDrawable(1.5f * ui.dp, Color.parseColor("#BC6C25"), Color.parseColor("#E09A50"), Color.parseColor("#7A4416"), Color.parseColor("#3B2A1A"))
            setPadding(ui.px(8f), ui.px(3f), ui.px(8f), ui.px(5f))
        })
        card.addView(titleRow)

        // XP pruh
        val bar = FrameLayout(box.context).apply { background = BevelDrawable(1.5f * ui.dp, Color.parseColor("#2A1C11"), Color.parseColor("#1A110A"), Color.parseColor("#4F3016")) }
        val fill = View(box.context).apply { setBackgroundColor(Color.parseColor("#7F9148")) }
        val shine = View(box.context).apply { setBackgroundColor(Color.parseColor("#A9BC6A")) }
        bar.addView(fill, FrameLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT).apply { setMargins(ui.px(3f), ui.px(3f), ui.px(3f), ui.px(3f)) })
        bar.addView(shine, FrameLayout.LayoutParams(0, ui.px(3f)).apply { setMargins(ui.px(3f), ui.px(3f), ui.px(3f), 0) })
        val xpText = if (prog.xpNeeded > 0) "${prog.xpInLevel} / ${prog.xpNeeded} XP" else "MAX"
        bar.addView(outlined(ui.text(xpText, 15f, WHITE, Gravity.CENTER)), FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        card.addView(bar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ui.px(26f)).apply { topMargin = ui.px(10f); bottomMargin = ui.px(10f) })
        bar.post {
            val w = ((bar.width - ui.px(6f)) * prog.fraction).toInt()
            fill.layoutParams = (fill.layoutParams as FrameLayout.LayoutParams).apply { width = w }
            shine.layoutParams = (shine.layoutParams as FrameLayout.LayoutParams).apply { width = w }
            fill.pivotX = 0f; shine.pivotX = 0f
            fill.scaleX = 0f; shine.scaleX = 0f
            fill.animate().scaleX(1f).setDuration(450).start(); shine.animate().scaleX(1f).setDuration(450).start()
        }

        // bonusy: každý v pergamenovém políčku, hodnota v tmavém štítku
        card.addView(ui.text("Bonusy", 18f, ui.rust).apply { setPadding(0, 0, 0, ui.px(4f)) })
        fun stat(label: String, value: String) {
            val r = ui.row().apply {
                background = BevelDrawable(1.5f * ui.dp, Color.parseColor("#EAD6AE"), Color.parseColor("#F8EBCF"), Color.parseColor("#CDB083"), Color.parseColor("#9C7A4E"))
                setPadding(ui.px(9f), ui.px(5f), ui.px(5f), ui.px(5f))
            }
            r.addView(ui.text(label, 15f, ui.inkSoft).apply { layoutParams = ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f) })
            r.addView(outlined(ui.text(value, 16f, WHITE, Gravity.CENTER)).apply {
                background = BevelDrawable(1.5f * ui.dp, Color.parseColor("#5A3E32"), Color.parseColor("#7A5646"), Color.parseColor("#3B281F"), Color.parseColor("#1E140C"))
                setPadding(ui.px(7f), ui.px(2f), ui.px(7f), ui.px(4f))
                minWidth = ui.px(48f)
            })
            card.addView(r, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = ui.px(4f) })
        }
        val passive = state.passive(s)
        fun pct(v: Double) = String.format(Locale.US, "%.0f %%", v * 100)
        when (s) {
            Skill.CATCHING -> {
                stat("Šance na útěk z ballu", "−${pct(state.catchReduction)}")
                stat("Míst v týmu", "${state.teamSlots} / ${Team.MAX}")
            }
            Skill.CRAFTING -> stat("Dvojitá výroba", pct(passive))
            Skill.MINING -> {
                stat("Dvojitá ruda", pct(passive))
                if (state.efficiencyBonus(s) > 0) stat("Efektivita krumpáče", "+" + pct(state.efficiencyBonus(s)))
                stat("AFK nejvýš", "${state.afkCapHours(s)} h")
            }
            Skill.BUG_CATCHING -> {
                stat("Dvojitý úlovek", pct(state.multiChance(s)))
                if (state.efficiencyBonus(s) > 0) stat("Efektivita síťky", "+" + pct(state.efficiencyBonus(s)))
                stat("AFK nejvýš", "${state.afkCapHours(s)} h")
            }
            Skill.FISHING -> {
                stat("Dvojitý úlovek", pct(state.multiChance(s)))
                if (state.efficiencyBonus(s) > 0) stat("Efektivita prutu", "+" + pct(state.efficiencyBonus(s)))
                stat("AFK nejvýš", "${state.afkCapHours(s)} h")
            }
            Skill.ARCHAEOLOGY -> {
                stat("Dvojitý kus", pct(state.multiChance(s)))
                if (state.efficiencyBonus(s) > 0) stat("Efektivita lopatky", "+" + pct(state.efficiencyBonus(s)))
                stat("Šance na nález", pct(cz.uhk.macroflow.pokemon.skills.Archaeology.findChance(state.findBonus)) + " za TIK")
                if (state.rarityLuck > 0) stat("Štěstí na vzácnost", "+" + pct(state.rarityLuck))
                stat("Čekající nálezy", "nejvýš ${state.findSlots}")
                stat("AFK nejvýš", "${state.afkCapHours(s)} h")
            }
            Skill.COOKING -> {
                if (state.discoverSpeed > 0) stat("Rychlejší objevování", pct(state.discoverSpeed))
                if (state.cookSpeed > 0) stat("Rychlejší vaření", pct(state.cookSpeed))
                if (state.spiceFind > 0) stat("Koření padá častěji", "+" + pct(state.spiceFind))
                if (state.recipeLuck > 0) stat("Štěstí na recepty", "+" + pct(state.recipeLuck))
                stat("AFK nejvýš", "${state.afkCapHours(s)} h")
            }
            Skill.HERBALISM -> {
                stat("Dvojitý trs", pct(state.multiChance(s)))
                if (state.efficiencyBonus(s) > 0) stat("Efektivita srpu", "+" + pct(state.efficiencyBonus(s)))
                stat("AFK nejvýš", "${state.afkCapHours(s)} h")
            }
            Skill.ROOTCRAFT -> {
                stat("Dvojitý kořen", pct(state.multiChance(s)))
                if (state.efficiencyBonus(s) > 0) stat("Efektivita rýče", "+" + pct(state.efficiencyBonus(s)))
                stat("AFK nejvýš", "${state.afkCapHours(s)} h")
            }
            Skill.ORCHARD -> {
                stat("Dvojitý kus ovoce", pct(state.multiChance(s)))
                if (state.efficiencyBonus(s) > 0) stat("Efektivita česáku", "+" + pct(state.efficiencyBonus(s)))
                stat("AFK nejvýš", "${state.afkCapHours(s)} h")
            }
            Skill.LOGGING -> {
                stat("Dvojité poleno", pct(passive))
                if (state.efficiencyBonus(s) > 0) stat("Efektivita sekery", "+" + pct(state.efficiencyBonus(s)))
                stat("AFK nejvýš", "${state.afkCapHours(s)} h")
            }
            Skill.HARVESTING -> {
                stat("Dvojitá sklizeň", pct(passive))
                stat("Otevřené záhony", "${state.plotsOpen} / 4")
                if (state.growthSpeedup > 0) stat("Rychlejší růst", pct(state.growthSpeedup))
            }
        }
        stat("XP multiplikátor", "×" + String.format(Locale("cs"), "%.2f", state.xpMultiplier(s)))
        stat("Body ve stromu", "${state.spentPoints(s)} / ${SkillMath.skillPointsEarned(prog.level)}")
        if (prog.level < SkillMath.MASTERY_FROM) stat("Další bod na", SkillMath.nextSkillPointLevel(prog.level)?.let { "Lv $it" } ?: "Lv ${SkillMath.MASTERY_FROM} (Strom II)")
        else {
            stat("Body ve Stromu II", "${state.spentPoints(s, 2)} / ${SkillMath.masteryPointsEarned(prog.level)}")
            stat("Další mistrovský bod", SkillMath.nextPointLevel(prog.level, 2)?.let { "Lv $it" } ?: "všechny")
        }
        card.addView(ui.text("XP získáváš ${s.verb}. Každý level přidá +1 % k pasivnímu bonusu, do Lv ${SkillMath.POINT_CAP} bod do stromu a od Lv ${SkillMath.MASTERY_FROM} mistrovský bod do Stromu II.", 14f, ui.inkSoft).apply {
            setPadding(ui.px(2f), ui.px(4f), 0, ui.px(10f))
        })

        // tlačítko stromu: dřevo, ikona stromu, zlatý štítek s volnými body (ten pulzuje)
        val pts = state.freePoints(s)
        val btn = FrameLayout(box.context).apply {
            background = WoodPanelDrawable(2f * ui.dp, parchment = false)
            contentDescription = "Strom dovedností"
            isClickable = true
            setOnClickListener { performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK); onTree() }
        }
        val inner = ui.row().apply { gravity = Gravity.CENTER; setPadding(0, ui.px(2f), 0, ui.px(4f)) }
        inner.addView(ui.icon(TreeArt.TREE, TreeArt.SIZE, TreeArt.SIZE, 24f))
        inner.addView(outlined(ui.text("Strom dovedností", 20f, WHITE)).apply { setPadding(ui.px(8f), 0, 0, ui.px(2f)) })
        btn.addView(inner, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER))
        card.addView(btn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ui.px(56f)))
        if (pts > 0) {
            val badge = outlined(ui.text("+$pts", 16f, WHITE, Gravity.CENTER)).apply {
                background = BevelDrawable(1.5f * ui.dp, Color.parseColor("#C9961A"), GOLD, Color.parseColor("#8A6410"), Color.parseColor("#3B2A1A"))
                setPadding(ui.px(6f), ui.px(1f), ui.px(6f), ui.px(3f))
            }
            btn.addView(badge, FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.END or Gravity.TOP)
                .apply { topMargin = -ui.px(2f); marginEnd = -ui.px(2f) })
            btn.clipChildren = false
            android.animation.ObjectAnimator.ofPropertyValuesHolder(badge,
                android.animation.PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 1.18f),
                android.animation.PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 1.18f)).apply {
                duration = 520; repeatCount = android.animation.ValueAnimator.INFINITE; repeatMode = android.animation.ValueAnimator.REVERSE
            }.also { anim ->
                // pulz běží jen, dokud je štítek na obrazovce (stránka se při změně překresluje)
                badge.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
                    override fun onViewAttachedToWindow(v: View) { anim.start() }
                    override fun onViewDetachedFromWindow(v: View) { anim.cancel() }
                })
            }
        }
    }

    /** Bílý text s tmavým obrysem jako v IdleOn. */
    private fun outlined(t: TextView): TextView = t.apply { setShadowLayer(3f, 0f, 1.5f, Color.parseColor("#101828")) }

    /** Trenér z mapy (sprite postavy bez oranžového pozadí). */
    private fun portrait(v: View): Bitmap? {
        // postava ze Sunnyside World (docs/adr/0051) – první snímek stání dolů
        return runCatching { cz.uhk.macroflow.pokemon.HeroSprite(v.context).portrait() }.getOrNull()
    }

    // ── Suroviny ────────────────────────────────────────────────────────────

    private data class Entry(val id: String, val label: String, val description: String, val pixels: IntArray, val size: Int)

    /**
     * Suroviny (docs/adr/0062): dřevěná cedule s počtem kusů, každý zdroj v pergamenovém rámu
     * s barevnou stužkou, ikonou a „máš 3 / 7 druhů“; políčka s názvem pod sebou, prázdná ztlumená.
     */
    fun resources(container: LinearLayout, counts: Map<String, Int>, menuRoot: FrameLayout) {
        container.removeAllViews()
        val ui = WoodUi(container.context)

        fun res(r: Resource) = Entry(r.itemId, r.label, r.description, SkillArt.resourceIcon(r), SkillArt.ITEM)
        // název, barva stužky, ikona stužky, položky
        data class Section(val title: String, val color: String, val icon: Entry, val entries: List<Entry>)
        val sections = listOf(
            Section("Z Makromonů", "#8E3B2E", res(Resource.ENERGY), listOf(res(Resource.ENERGY)) + Resource.entries.filter { it.isMonsterMaterial }.map { res(it) }),
            Section("Ze záhonů", "#4E6B2A", res(Resource.BERRY_GREEN), listOf(res(Resource.BERRY_GREEN), res(Resource.BERRY_BLUE), res(Resource.BERRY_BLACK))),
            Section("Semínka", "#6B7A2A", res(Resource.SEED_GREEN), listOf(res(Resource.SEED_GREEN), res(Resource.SEED_BLUE), res(Resource.SEED_BLACK))),
            Section("Z dolů", "#5A5F6B", res(Resource.ORE_SILVER), listOf(res(Resource.ORE_COPPER), res(Resource.ORE_SILVER), res(Resource.ORE_GOLD), res(Resource.ORE_COBALT), res(Resource.ORE_OBSIDIAN), res(Resource.ORE_STAR), res(Resource.ORE_SILENT), res(Resource.ORE_LUMENITE), res(Resource.ORE_SAPCRYSTAL))),
            Section("Ze stromů", "#7A5428", res(Resource.LOG_OAK), listOf(res(Resource.LOG_OAK), res(Resource.LOG_BIRCH), res(Resource.LOG_MAPLE), res(Resource.LOG_ASH), res(Resource.LOG_CYPRESS), res(Resource.LOG_DRAGON), res(Resource.LOG_PALEBIRCH), res(Resource.LOG_FOGFIR), res(Resource.LOG_CROWN))),
            Section("Hmyz", "#2E5A8A", res(Resource.BUG_CRYSTAL), listOf(res(Resource.BUG_SPARK), res(Resource.BUG_CRYSTAL), res(Resource.BUG_MAGMA), res(Resource.BUG_MOTH), res(Resource.BUG_DRAGONFLY), res(Resource.BUG_SCARAB), res(Resource.BUG_CRICKET), res(Resource.BUG_GLOWFLY), res(Resource.BUG_BLINDBEETLE))),
            Section("Z vody", "#2A5A8A", res(Resource.FISH_GRAYLING), listOf(res(Resource.FISH_PERCH), res(Resource.FISH_TROUT), res(Resource.FISH_GRAYLING), res(Resource.FISH_INKFISH), res(Resource.FISH_LUMENFIN), res(Resource.FISH_CROWNEEL))),
            Section("Ze sadu", "#8A3A2A", res(Resource.FRUIT_APPLE), listOf(res(Resource.FRUIT_APPLE), res(Resource.FRUIT_PEAR), res(Resource.FRUIT_ORANGE), res(Resource.FRUIT_BANANA), res(Resource.FRUIT_MISTPLUM), res(Resource.FRUIT_ROOTPEAR), res(Resource.FRUIT_LANTERN))),
            Section("Z hrobky", "#8A6A3A", res(Resource.DIG_SHARD), listOf(res(Resource.DIG_SHARD), res(Resource.DIG_BONE), res(Resource.DIG_VERTEBRA), res(Resource.DIG_AMBER), res(Resource.DIG_COIN))),
            Section("Z Pralesa", "#4A6A3A", res(Resource.DIG_STARGLASS), listOf(res(Resource.DIG_CLAY), res(Resource.DIG_SEAL), res(Resource.DIG_STARGLASS))),
            Section("Z bažiny", "#3E6A3A", res(Resource.HERB_MARIGOLD), listOf(res(Resource.HERB_PEATMOSS), res(Resource.HERB_MARIGOLD), res(Resource.HERB_GLOWCAP), res(Resource.HERB_WISPBLOOM))),
            Section("Z Hlubiny", "#3A5A50", res(Resource.ROOT_GLOWTUBER), listOf(res(Resource.ROOT_HAIR), res(Resource.ROOT_GLOWTUBER), res(Resource.ROOT_SLEEPER), res(Resource.ROOT_HEARTSHOOT))),
            Section("Koření", "#9A5A2A", res(Resource.SPICE_SALT), Resource.entries.filter { it.isSpice }.map { res(it) } + res(Resource.FLOUR)),
            Section("Vyrobené", "#6B4A8A", Makroball.entries.first().let { Entry(it.id, it.label, it.description, it.pixels, Makroball.SIZE) },
                Makroball.entries.map { Entry(it.id, it.label, it.description, it.pixels, Makroball.SIZE) })
        )
        val allIds = sections.flatMap { it.entries }.map { it.id }.toSet()
        val pieces = allIds.sumOf { counts[it] ?: 0 }
        val kinds = allIds.count { (counts[it] ?: 0) > 0 }
        CollectionPages.header(container, ui, SkillArt.resourceIcon(Resource.LOG_OAK), SkillArt.ITEM, "Suroviny",
            "${if (pieces > 9999) "9999+" else "$pieces"} ks", "Máš $kinds z ${allIds.size} druhů. Klepni na políčko – kde to získat a jak často to padá.")

        sections.forEach { sec ->
            val col = Color.parseColor(sec.color)
            val have = sec.entries.count { (counts[it.id] ?: 0) > 0 }
            val panel = ui.column().apply {
                background = WoodPanelDrawable(2f * ui.dp)
                setPadding(ui.px(12f), ui.px(12f), ui.px(12f), ui.px(8f))
            }
            // stužka: barevný pruh s ikonou, názvem a počtem druhů
            val ribbon = ui.row().apply {
                background = BevelDrawable(1.5f * ui.dp, col, SkillTreeView.blend(col, Color.WHITE, 0.3f), SkillTreeView.blend(col, Color.BLACK, 0.35f), Color.parseColor("#1E140C"))
                setPadding(ui.px(6f), ui.px(3f), ui.px(8f), ui.px(4f))
            }
            ribbon.addView(ui.icon(sec.icon.pixels, sec.icon.size, sec.icon.size, 18f))
            ribbon.addView(outlined(ui.text(sec.title, 18f, WHITE)).apply { setPadding(ui.px(6f), 0, 0, ui.px(1f)) }, ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            ribbon.addView(outlined(ui.text("$have / ${sec.entries.size}", 15f, if (have == sec.entries.size) GOLD else Color.parseColor("#E8D8C8"))))
            panel.addView(ribbon, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = ui.px(8f) })

            val tiles = sec.entries.map { e ->
                val n = counts[e.id] ?: 0
                ui.column().apply {
                    gravity = Gravity.CENTER_HORIZONTAL
                    addView(slot(ui, e, n) { showInfo(menuRoot, e, n) }, LinearLayout.LayoutParams(ui.px(58f), ui.px(58f)))
                    addView(ui.text(e.label, 12f, if (n > 0) ui.ink else ui.inkSoft, Gravity.CENTER).apply {
                        maxLines = 2; setPadding(0, ui.px(2f), 0, 0); alpha = if (n > 0) 1f else 0.6f
                    }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
                }
            }
            CollectionPages.grid(panel, ui, tiles, 4)
            container.addView(panel, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = ui.px(10f) })
        }
    }

    /** Dřevěná cedule: jméno, kolik máš, popis a kde se to dá získat (s šancí). */
    private fun showInfo(root: FrameLayout, e: Entry, n: Int) {
        WorkshopMenus.show(root, e.label, "Máš: $n ks") { ui, body, _ ->
            val top = ui.row().apply { gravity = Gravity.TOP }
            val frame = FrameLayout(ui.ctx).apply { background = BevelDrawable.slot(2f * ui.dp) }
            frame.addView(ui.icon(e.pixels, e.size, e.size, 48f), FrameLayout.LayoutParams(ui.px(48f), ui.px(48f), Gravity.CENTER))
            top.addView(frame, LinearLayout.LayoutParams(ui.px(66f), ui.px(66f)))
            top.addView(ui.text(e.description, 16f, ui.ink).apply { setPadding(ui.px(12f), ui.px(2f), 0, 0) },
                ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            body.addView(top)
            val sources = ItemInfo.sources(e.id)
            if (sources.isNotEmpty()) {
                body.addView(ui.text("Kde získat", 21f, ui.rust).apply { setPadding(0, ui.px(12f), 0, ui.px(6f)) })
                sources.forEach { src ->
                    val c = WorkshopMenus.card(ui)
                    val col = ui.column()
                    col.addView(ui.text(src.where, 17f))
                    col.addView(ui.text(src.rate, 15f, ui.olive))
                    c.addView(col, ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                    body.addView(c)
                }
            }
        }
    }

    private fun slot(ui: WoodUi, e: Entry, n: Int, onClick: () -> Unit): View {
        val f = FrameLayout(ui.ctx).apply {
            background = BevelDrawable.slot(2f * ui.dp)
            alpha = if (n > 0) 1f else 0.45f
            contentDescription = "${e.label}: $n"
            setOnClickListener { onClick() }
        }
        f.addView(ui.icon(e.pixels, e.size, e.size, 40f), FrameLayout.LayoutParams(ui.px(40f), ui.px(40f), Gravity.CENTER))
        f.addView(outlined(ui.text(if (n > 999) "999+" else "$n", 16f, WHITE)).apply { setPadding(0, 0, ui.px(5f), ui.px(2f)) },
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.END or Gravity.BOTTOM))
        return f
    }

    // ── Ocenění (docs/adr/0037, nový vzhled 0137) ──

    private val TIER_TEXT = mapOf(
        cz.uhk.macroflow.pokemon.skills.AwardTier.BRONZE to Color.parseColor("#E0A066"),
        cz.uhk.macroflow.pokemon.skills.AwardTier.SILVER to Color.parseColor("#D6DEE8"),
        cz.uhk.macroflow.pokemon.skills.AwardTier.GOLD to Color.parseColor("#FFD45A"),
        cz.uhk.macroflow.pokemon.skills.AwardTier.PLATINUM to Color.parseColor("#AEEBF4"))

    /**
     * Stránka Ocenění: nahoře souhrn (odznaky obtížností s počty a celkový postup), pod ním pro každou kategorii
     * vitrína – dřevěný rám, samet, stuha kategorie – a v ní medaile po čtyřech s názvem a stavem.
     * Nezískané jsou otisky v sametu se zlatým obloukem postupu. Klepnutí = detail.
     */
    fun awards(container: LinearLayout, facts: AwardFacts, unlocked: Map<String, Int>, menuRoot: FrameLayout) {
        container.removeAllViews()
        val ui = WoodUi(container.context)
        val u = 2f * ui.dp
        container.addView(ui.text("Ocenění", 27f, container.context.getColor(R.color.journal_chapter_title_ink), Gravity.CENTER).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        })

        // souhrn: čtyři obtížnosti a celkový postup
        val summary = ui.column().apply {
            background = ShowcaseDrawable(u, Color.parseColor("#B08A3A"))
            setPadding(ui.px(14f), ui.px(12f), ui.px(14f), ui.px(12f))
        }
        val tally = ui.row().apply { gravity = Gravity.CENTER }
        cz.uhk.macroflow.pokemon.skills.AwardTier.entries.forEach { t ->
            val all = Awards.ALL.filter { it.tier == t }
            val got = all.count { it.id in unlocked }
            val cell = ui.row().apply { gravity = Gravity.CENTER_VERTICAL }
            cell.addView(ui.icon(AwardArt.tierBadge(t), AwardArt.BADGE, AwardArt.BADGE, 20f))
            cell.addView(outlined(ui.text("$got/${all.size}", 16f, TIER_TEXT.getValue(t))).apply { setPadding(ui.px(5f), 0, 0, ui.px(2f)) })
            tally.addView(cell, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        }
        summary.addView(tally)
        val frac = unlocked.size / Awards.ALL.size.toFloat()
        summary.addView(pixelBar(ui, frac, "${unlocked.size} z ${Awards.ALL.size} ocenění"),
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ui.px(22f)).apply { topMargin = ui.px(10f) })
        container.addView(summary, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            .apply { topMargin = ui.px(6f); bottomMargin = ui.px(10f) })

        AwardCategory.entries.forEach { cat ->
            val list = Awards.byCategory(cat)
            val got = list.count { it.id in unlocked }
            val rib = AwardArt.ribbon(cat)
            val box = ui.column().apply {
                background = ShowcaseDrawable(u, rib[1])
                setPadding(ui.px(10f), ui.px(10f), ui.px(10f), ui.px(8f))
            }
            // hlavička vitríny: stužka kategorie, název a počet
            val head = ui.row().apply { gravity = Gravity.CENTER_VERTICAL; setPadding(ui.px(2f), 0, ui.px(2f), ui.px(6f)) }
            head.addView(View(ui.ctx).apply { background = RibbonTagDrawable(u, rib) }, LinearLayout.LayoutParams(ui.px(14f), ui.px(22f)))
            head.addView(outlined(ui.text(cat.label, 19f, WHITE)).apply { setPadding(ui.px(8f), 0, 0, ui.px(2f)) }, ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            head.addView(outlined(ui.text("$got / ${list.size}", 16f, if (got == list.size) GOLD else Color.parseColor("#C9B8A8"))))
            box.addView(head)
            list.chunked(4).forEach { chunk ->
                val row = ui.row().apply { gravity = Gravity.TOP }
                chunk.forEach { a -> row.addView(awardCell(ui, a, facts, a.id in unlocked) { showAward(menuRoot, a, facts, unlocked[a.id]) },
                    LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)) }
                repeat(4 - chunk.size) { row.addView(View(ui.ctx), LinearLayout.LayoutParams(0, 1, 1f)) }
                box.addView(row)
            }
            container.addView(box, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                .apply { bottomMargin = ui.px(10f) })
        }
    }

    /** Medaile ve vitríně: obrázek, pod ním název a stav (obtížnost u získané, postup u nezískané). */
    private fun awardCell(ui: WoodUi, a: Award, f: AwardFacts, done: Boolean, onClick: () -> Unit): View {
        val target = Awards.target(a, f)
        val value = minOf(Awards.value(a, f), target)
        val col = ui.column().apply {
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(ui.px(2f), ui.px(2f), ui.px(2f), ui.px(8f))
            contentDescription = a.title + if (done) ", získáno" else ", $value z $target"
            isClickable = true
            setOnClickListener {
                performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
                animate().scaleX(0.92f).scaleY(0.92f).setDuration(70).withEndAction { animate().scaleX(1f).scaleY(1f).setDuration(110).start() }.start()
                onClick()
            }
        }
        col.addView(ui.icon(AwardArt.medal(a, done, Awards.fraction(a, f)), AwardArt.SIZE, AwardArt.SIZE, 62f).apply {
            (layoutParams as LinearLayout.LayoutParams).gravity = Gravity.CENTER_HORIZONTAL
        })
        col.addView(outlined(ui.text(a.title, 12.5f, if (done) WHITE else Color.parseColor("#A8968A"), Gravity.CENTER)).apply {
            maxLines = 2; setLineSpacing(0f, 0.85f)
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        col.addView(outlined(ui.text(if (done) a.tier.label else "$value / $target", 11f,
            if (done) TIER_TEXT.getValue(a.tier) else Color.parseColor("#7E6C62"), Gravity.CENTER)),
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        return col
    }

    /** Pixelový ukazatel postupu: tmavý žlab, zlatá výplň s odleskem a text uprostřed. */
    private fun pixelBar(ui: WoodUi, frac: Float, label: String): View {
        val bar = FrameLayout(ui.ctx).apply { background = BevelDrawable(1.5f * ui.dp, Color.parseColor("#1A0E10"), Color.parseColor("#0C0608"), Color.parseColor("#3A2028")) }
        val fill = View(ui.ctx).apply { background = BarFillDrawable(2f * ui.dp) }
        bar.addView(fill, FrameLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT).apply { setMargins(ui.px(3f), ui.px(3f), ui.px(3f), ui.px(3f)) })
        bar.addView(outlined(ui.text(label, 13f, WHITE, Gravity.CENTER)), FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        bar.post { fill.layoutParams = (fill.layoutParams as FrameLayout.LayoutParams).apply { width = ((bar.width - ui.px(6f)) * frac.coerceIn(0f, 1f)).toInt() } }
        return bar
    }

    /** Detail ocenění: medaile velká ve vitríně (získaná se zářícími paprsky), popis, postup a den získání. */
    private fun showAward(root: FrameLayout, a: Award, f: AwardFacts, day: Int?) {
        val done = day != null
        WorkshopMenus.show(root, a.title, "${a.tier.label} · ${a.category.label}") { ui, body, _ ->
            val u = 2f * ui.dp
            val stage = FrameLayout(ui.ctx).apply { background = ShowcaseDrawable(u, AwardArt.ribbon(a.category)[1], rays = done) }
            stage.addView(ui.icon(AwardArt.medal(a, done, Awards.fraction(a, f)), AwardArt.SIZE, AwardArt.SIZE, 128f),
                FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER))
            body.addView(stage, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ui.px(170f)))
            body.addView(ui.text(a.description, 17f, ui.ink, Gravity.CENTER).apply { setPadding(ui.px(4f), ui.px(12f), ui.px(4f), 0) },
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

            val target = Awards.target(a, f)
            val value = if (done) target else minOf(Awards.value(a, f), target)
            val frac = if (done) 1f else Awards.fraction(a, f)
            body.addView(pixelBar(ui, frac, "$value / $target"), LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ui.px(24f)).apply { topMargin = ui.px(12f) })

            val status = if (day != null) {
                val d = java.time.LocalDate.ofEpochDay(day.toLong())
                "🏅 Získáno ${d.dayOfMonth}. ${d.monthValue}. ${d.year}"
            } else "Zatím nezískáno"
            body.addView(ui.text(status, 17f, if (done) ui.olive else ui.inkSoft, Gravity.CENTER).apply { setPadding(0, ui.px(10f), 0, 0) },
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }
    }

}
