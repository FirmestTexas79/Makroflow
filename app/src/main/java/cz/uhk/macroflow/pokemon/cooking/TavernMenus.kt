package cz.uhk.macroflow.pokemon.cooking

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import cz.uhk.macroflow.pokemon.skills.SkillArt
import cz.uhk.macroflow.pokemon.skills.ui.WoodPanelDrawable
import cz.uhk.macroflow.pokemon.skills.ui.WoodUi
import cz.uhk.macroflow.pokemon.skills.ui.WorkshopMenus
import kotlin.math.roundToInt

/**
 * Menu hostince (docs/adr/0145): stanice (Objevování receptu – výběr až 4 koření, šance na nový recept, průběh,
 * odkrytí pokličky), plachta přes zamčenou stanici a Kuchařka (stůl s objevenými a neobjevenými jídly).
 */
object TavernMenus {

    data class StationInfo(
        val station: Cooking.Station,
        val owned: Int,
        val spices: Map<Spice, Int>,
        val known: Set<Dish>,
        val luck: Double,
        val speed: Double,
        val level: Int,
        val upgrades: Map<Cooking.Upgrade, Int> = emptyMap(),
        val ranks: Map<Dish, Int> = emptyMap(),
        val progs: Map<Dish, Int> = emptyMap(),
        val flour: Int = 0,
        val cookSpeed: Double = 0.0,
        val capHours: Int = 12,
        /** Co se vydalo při otevření vařící stanice. */
        val served: CookStore.Served? = null
    )

    /** Akce stanice (aktivita je provede mimo hlavní vlákno a stanici znovu otevře). */
    class Actions(
        val onStart: (Set<Spice>) -> Unit, val onClaim: () -> Unit, val onCancel: () -> Unit, val onBook: () -> Unit,
        /** Koupí vylepšení; aktivita pak zavolá zpětné volání s novým stavem stanice (překreslí se na místě). */
        val onUpgrade: (Cooking.Upgrade, (StationInfo) -> Unit) -> Unit, val onCook: (Dish, Boolean) -> Unit, val onStop: () -> Unit
    )

    enum class Page { MAIN, UPGRADES, PICK }

    /** Výběr koření se pamatuje mezi otevřeními (jako záložky v ostatních menu). */
    private var lastChosen: Set<Spice> = setOf(Spice.SALT)

    private fun stars(tier: Int) = "●".repeat(tier) + "○".repeat(Cooking.MAX_SPICES - tier)

    fun station(root: FrameLayout, info: StationInfo, now: Long, a: Actions, page: Page = Page.MAIN) {
        val st = info.station
        val n = st.index + 1
        if (st.index >= info.owned) {
            WorkshopMenus.show(root, "Stanice $n", "Pod plachtou") { ui, body, _ ->
                body.addView(ui.text("Kamna jsou zakrytá plachtou. Hostinský Mazánek ji sundá, až budeš umět víc – " +
                    "další stanice půjde koupit od levelu ${Cooking.STATION_LEVEL[st.index]} Vaření (máš ${info.level}).", 15f))
            }
            return
        }
        when (st.mode) {
            Cooking.Mode.DISCOVER -> running(root, info, now, a.onClaim, a.onCancel)
            else -> when (page) {
                Page.UPGRADES -> upgrades(root, info, a)
                Page.PICK -> pick(root, info, a)
                Page.MAIN -> if (st.mode == Cooking.Mode.COOK) cooking(root, info, a) else discover(root, info, a)
            }
        }
    }

    private fun discover(root: FrameLayout, info: StationInfo, a: Actions) {
        val onStart = a.onStart; val onBook = a.onBook
        val n = info.station.index + 1
        WorkshopMenus.show(root, "Stanice $n", "Objevování receptu") { ui, body, close ->
            var chosen = lastChosen.filter { (info.spices[it] ?: 0) > 0 }.toSet()
            lateinit var render: () -> Unit

            fun spiceTile(s: Spice): View {
                val have = info.spices[s] ?: 0
                if (s.rare && have == 0 && info.level < Cooking.RARE_LEVEL) return ui.column().apply {
                    gravity = Gravity.CENTER_HORIZONTAL
                    setPadding(ui.px(4f), ui.px(6f), ui.px(4f), ui.px(5f))
                    background = GradientDrawable().apply { cornerRadius = 3 * ui.dp; setColor(Color.parseColor("#14000000")) }
                    contentDescription = "Vzácné koření, padá od levelu ${Cooking.RARE_LEVEL} Vaření"
                    addView(ui.text("?", 26f, ui.inkSoft, Gravity.CENTER))
                    addView(ui.text("od lv ${Cooking.RARE_LEVEL}", 12f, ui.inkSoft, Gravity.CENTER))
                }
                val sel = s in chosen
                val tile = ui.column().apply {
                    gravity = Gravity.CENTER_HORIZONTAL
                    setPadding(ui.px(4f), ui.px(6f), ui.px(4f), ui.px(5f))
                    background = if (sel) WoodPanelDrawable(1.2f * ui.dp, parchment = false)
                    else GradientDrawable().apply {
                        cornerRadius = 3 * ui.dp; setColor(Color.parseColor(if (have > 0) "#33BC6C25" else "#14000000"))
                        setStroke((1.5f * ui.dp).toInt(), Color.parseColor(if (have > 0) "#88BC6C25" else "#33000000"))
                    }
                    alpha = if (have > 0 || sel) 1f else 0.45f
                    contentDescription = "${s.label}, máš $have" + if (sel) ", vloženo" else ""
                    setOnClickListener {
                        if (have <= 0 && !sel) return@setOnClickListener
                        chosen = if (sel) chosen - s else if (chosen.size < Cooking.MAX_SPICES) chosen + s else chosen
                        render()
                    }
                }
                tile.addView(ui.icon(CookArt.spice(s), SkillArt.ITEM, SkillArt.ITEM, 34f))
                tile.addView(ui.text(s.label, 13f, if (sel) ui.cream else ui.ink, Gravity.CENTER))
                tile.addView(ui.text("×$have", 13f, if (sel) ui.cream else ui.inkSoft, Gravity.CENTER))
                return tile
            }

            render = {
                body.removeAllViews()
                body.addView(ui.text("Vlož do hrnce 1–4 druhy koření. Na stole pod tím uvidíš obrysy jídel, která z nich můžou vzniknout.", 15f, ui.inkSoft)
                    .apply { setPadding(0, 0, 0, ui.px(8f)) })
                Spice.entries.chunked(4).forEach { row ->
                    val r = ui.row()
                    row.forEachIndexed { i, s ->
                        r.addView(spiceTile(s), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { if (i > 0) leftMargin = ui.px(6f) })
                    }
                    body.addView(r, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = ui.px(6f) })
                }
                val card = WorkshopMenus.card(ui).apply { orientation = LinearLayout.VERTICAL }
                if (chosen.isEmpty()) {
                    card.addView(ui.text("Hrnec je prázdný.", 17f))
                    card.addView(ui.text("Koření padá při sběru v ostatních povoláních – každé má svoje: sůl Těžba, kmín Pěstování, pepř Kácení, med hmyz…", 14f, ui.inkSoft))
                } else {
                    val each = Cooking.costEach(chosen.size)
                    val missing = chosen.filter { (info.spices[it] ?: 0) < each }
                    val cand = Cooking.candidates(chosen)
                    card.addView(ui.text(chosen.joinToString(" + ") { it.label }, 18f))
                    card.addView(ui.text("Spotřebuje $each ks od každého · ${Cooking.clock(Cooking.discoverSeconds(chosen.size, info.speed))}", 14f, ui.inkSoft))
                    val line = when {
                        cand.isEmpty() -> "Z téhle kombinace nic nejde. Zkus jinou – koření ti zůstane."
                        else -> {
                            val p = Cooking.newChance(chosen, info.known, info.luck)
                            if (p <= 0.0) "Z tohohle koření už máš všechno objevené. Zkus přidat další koření."
                            else "Šance na nový recept: ${(p * 100).roundToInt().coerceAtLeast(1)} %"
                        }
                    }
                    card.addView(ui.text(line, 15f, if (cand.isEmpty()) ui.rust else ui.olive).apply { setPadding(0, ui.px(4f), 0, 0) })
                    if (missing.isNotEmpty()) card.addView(ui.text("Chybí: " + missing.joinToString { "${it.label} (máš ${info.spices[it] ?: 0}/$each)" }, 14f, ui.rust))
                    body.addView(card)
                    body.addView(discoveryTable(ui, chosen, info))
                    val allKnown = cand.isNotEmpty() && cand.all { it in info.known }
                    val ok = cand.isNotEmpty() && missing.isEmpty() && !allKnown
                    body.addView(ui.button(if (allKnown) "Všechno už je objevené" else "Začít objevovat", ok) { lastChosen = chosen; close(); onStart(chosen) }.apply {
                        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                    })
                    body.addView(ui.spacer(6f))
                }
                if (chosen.isEmpty()) { body.addView(card); body.addView(discoveryTable(ui, chosen, info)) }
                body.addView(ui.text("📖 Kuchařka: ${info.known.size} / ${Dish.entries.size} receptů", 16f, ui.rust, Gravity.CENTER).apply {
                    setPadding(0, ui.px(8f), 0, ui.px(2f)); setOnClickListener { close(); onBook() }
                })
                val known = info.ranks.count { it.value > 0 }
                if (known > 0) body.addView(ui.text("🍲 Vařit porce ($known ${if (known == 1) "recept" else "receptů"})", 16f, ui.rust, Gravity.CENTER).apply {
                    setPadding(0, ui.px(6f), 0, ui.px(2f)); setOnClickListener { close(); pick(root, info, a) }
                })
                body.addView(upgradeLink(ui, info) { close(); upgrades(root, info, a) })
            }
            render()
        }
    }

    /**
     * Stůl pod výběrem koření: neobjevená jídla, která z vloženého koření můžou vzniknout, jako tmavé obrysy na
     * podtácku se šancí (od nejvyšší), už objevená v barvě. Prázdný, dokud není nic vybráno.
     */
    private fun discoveryTable(ui: WoodUi, chosen: Set<Spice>, info: StationInfo): View {
        val box = ui.column().apply {
            background = WoodPanelDrawable(1.2f * ui.dp, parchment = false)
            setPadding(ui.px(8f), ui.px(8f), ui.px(8f), ui.px(8f))
            minimumHeight = ui.px(96f)
            gravity = Gravity.CENTER
        }
        val odds = Cooking.odds(chosen, info.luck).sortedByDescending { it.second }
        val line: String? = when {
            chosen.isEmpty() -> "Stůl je zatím prázdný – vyber koření."
            odds.isEmpty() -> "Z tohohle koření se nic uvařit nedá."
            odds.all { it.first in info.known } -> "Z tohohle koření už máš všechno objevené."
            else -> null
        }
        if (line != null) box.addView(ui.text(line, 15f, ui.cream, Gravity.CENTER))
        if (chosen.isNotEmpty() && odds.isNotEmpty()) {
            val r = ui.row().apply { gravity = Gravity.CENTER }
            odds.forEach { (d, p) ->
                val knownDish = d in info.known
                val cell = ui.column().apply {
                    gravity = Gravity.CENTER_HORIZONTAL
                    contentDescription = (if (knownDish) d.label else "Neznámé jídlo") + ", šance ${(p * 100).roundToInt()} %"
                }
                val px = if (knownDish) CookArt.served(d, (info.ranks[d] ?: 1).coerceAtLeast(1)) else CookArt.shadowServed(d)
                cell.addView(ui.icon(px, CookArt.SERVED_W, CookArt.SERVED_H, 54f).apply { alpha = if (knownDish) 0.7f else 1f })
                cell.addView(ui.text("${(p * 100).roundToInt().coerceAtLeast(1)} %", 15f, if (knownDish) ui.cream else 0xFFFFD27A.toInt(), Gravity.CENTER))
                r.addView(cell, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            }
            box.addView(r, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }
        box.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = ui.px(6f); bottomMargin = ui.px(8f)
        }
        return box
    }

    private fun upgradeLink(ui: WoodUi, info: StationInfo, go: () -> Unit): View {
        val up = Cooking.Upgrade.entries.joinToString(" · ") { "${it.label} ${info.upgrades[it] ?: 0}" }
        return ui.text("⚒ Vylepšit stanici ($up)", 16f, ui.rust, Gravity.CENTER).apply {
            setPadding(0, ui.px(6f), 0, ui.px(2f)); setOnClickListener { go() }
        }
    }

    private fun fullWidth(v: View) = v.apply {
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
    }

    /** Vařící stanice: co se vydalo, rank a porce do dalšího, doba porce, mouka. */
    private fun cooking(root: FrameLayout, info: StationInfo, a: Actions) {
        val st = info.station
        val d = Dish.fromCode(st.dish) ?: return discover(root, info, a)
        val rank = (info.ranks[d] ?: 1).coerceAtLeast(1)
        WorkshopMenus.show(root, "Stanice ${st.index + 1}", "Vaří se: ${d.label}") { ui, body, close ->
            info.served?.let { sv ->
                if (sv.portions > 0) body.addView(ui.text("Vydáno ${sv.portions} ${if (sv.portions == 1) "porce" else "porcí"} · +${sv.xp?.gained ?: 0} XP Vaření", 15f, ui.olive))
                if (sv.noFlour) body.addView(ui.text("Došla mouka – další porce se uvaří, až ji koupíš u Mazánka.", 15f, ui.rust))
            }
            val c = WorkshopMenus.card(ui).apply { orientation = LinearLayout.VERTICAL }
            c.addView(ui.row().apply {
                gravity = Gravity.CENTER_VERTICAL
                addView(ui.icon(CookArt.dish(d), SkillArt.ITEM, SkillArt.ITEM, 40f))
                addView(ui.text("${d.label} · rank $rank / ${Cooking.MAX_RANK}", 18f).apply { setPadding(ui.px(8f), 0, 0, 0) })
            })
            if (rank < Cooking.MAX_RANK) {
                val need = Cooking.portionsToRank(rank)
                val prog = info.progs[d] ?: 0
                c.addView(progress(ui, prog.toFloat() / need))
                c.addView(ui.text(if (prog >= need) "Dost porcí na rank ${rank + 1} – zvýšíš ho v Kuchařce." else "Porce do ranku ${rank + 1}: $prog / $need",
                    14f, if (prog >= need) ui.olive else ui.inkSoft).apply { setPadding(0, ui.px(4f), 0, 0) })
            }
            c.addView(ui.text("1 porce za ${Cooking.clock(Cooking.portionSeconds(d, rank, info.cookSpeed))} · stojí 1 mouku (máš ${info.flour})", 14f, ui.inkSoft))
            c.addView(ui.text("Vaří i bez tebe, nejvýš ${info.capHours} h.", 14f, ui.inkSoft))
            body.addView(c)
            body.addView(fullWidth(ui.button("Vařit jiné jídlo") { close(); pick(root, info, a) }))
            body.addView(ui.spacer(6f))
            body.addView(fullWidth(ui.button("Přestat vařit") { close(); a.onStop() }))
            body.addView(upgradeLink(ui, info) { close(); upgrades(root, info, a) })
        }
    }

    /** Výběr jídla k vaření: tady, nebo „Na všech“ stanicích, které zrovna neobjevují. */
    private fun pick(root: FrameLayout, info: StationInfo, a: Actions) {
        WorkshopMenus.show(root, "Stanice ${info.station.index + 1}", "Co vařit?") { ui, body, close ->
            body.addView(ui.text("Každá porce stojí 1 mouku (máš ${info.flour}) a počítá se k ranku jídla. Na všech stanicích se vaří stejné jídlo rychleji.",
                15f, ui.inkSoft).apply { setPadding(0, 0, 0, ui.px(8f)) })
            Dish.entries.filter { (info.ranks[it] ?: 0) > 0 }.sortedBy { it.tier }.forEach { d ->
                val rank = info.ranks[d] ?: 1
                val c = WorkshopMenus.card(ui).apply { orientation = LinearLayout.VERTICAL }
                val head = ui.row().apply { gravity = Gravity.CENTER_VERTICAL }
                head.addView(ui.icon(CookArt.dish(d), SkillArt.ITEM, SkillArt.ITEM, 36f))
                head.addView(ui.column().apply {
                    setPadding(ui.px(8f), 0, 0, 0)
                    addView(ui.text("${d.label} · rank $rank", 17f))
                    addView(ui.text("1 porce za ${Cooking.clock(Cooking.portionSeconds(d, rank, info.cookSpeed))} · ${d.bonus}", 13f, ui.inkSoft))
                })
                c.addView(head)
                val r = ui.row().apply { setPadding(0, ui.px(4f), 0, 0) }
                r.addView(ui.button("Vařit") { close(); a.onCook(d, false) }, ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                r.addView(ui.button("Na všech") { close(); a.onCook(d, true) }, ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { leftMargin = ui.px(6f) })
                c.addView(r)
                body.addView(c)
            }
            body.addView(ui.text("⬅ Zpět", 16f, ui.rust, Gravity.CENTER).apply {
                setPadding(0, ui.px(8f), 0, ui.px(2f))
                setOnClickListener { close(); if (info.station.mode == Cooking.Mode.COOK) cooking(root, info.copy(served = null), a) else discover(root, info, a) }
            })
        }
    }

    /** Vylepšení stanice za koření: Oheň, Štěstí a Rychlost, každé do levelu 10. */
    private fun upgrades(root: FrameLayout, info0: StationInfo, a: Actions) {
        val n = info0.station.index + 1
        WorkshopMenus.show(root, "Stanice $n", "Vylepšení za koření") { ui, body, close ->
            var info = info0
            var busy = false
            lateinit var render: () -> Unit
            render = {
                body.removeAllViews()
                body.addView(ui.text("Přebytečné koření se dá přiložit pod plotnu. Každá stanice se vylepšuje zvlášť.", 15f, ui.inkSoft)
                    .apply { setPadding(0, 0, 0, ui.px(8f)) })
                for (u in Cooking.Upgrade.entries) {
                    val lv = info.upgrades[u] ?: 0
                    val c = WorkshopMenus.card(ui).apply { orientation = LinearLayout.VERTICAL }
                    c.addView(ui.text("${u.label} · level $lv / ${Cooking.MAX_UPGRADE}", 18f))
                    c.addView(ui.text("+${(u.bonus(lv) * 100).roundToInt()} % ${u.what}" +
                        (if (lv < Cooking.MAX_UPGRADE) " → +${(u.bonus(lv + 1) * 100).roundToInt()} %" else " (maximum)"), 14f, ui.inkSoft))
                    val cost = u.cost(lv)
                    if (cost.isNotEmpty()) {
                        val r = ui.row().apply { gravity = Gravity.CENTER_VERTICAL; setPadding(0, ui.px(4f), 0, ui.px(4f)) }
                        cost.forEach { (s, need) ->
                            val have = info.spices[s] ?: 0
                            r.addView(ui.icon(CookArt.spice(s), SkillArt.ITEM, SkillArt.ITEM, 26f).apply { contentDescription = s.label })
                            r.addView(ui.text("$have/$need  ", 14f, if (have >= need) ui.olive else ui.rust))
                        }
                        c.addView(r)
                        val ok = cost.all { (s, need) -> (info.spices[s] ?: 0) >= need }
                        c.addView(fullWidth(ui.button("Přiložit (${cost.keys.joinToString { it.label }})", ok) {
                            if (!busy) { busy = true; a.onUpgrade(u) { info = it; busy = false; render() } }
                        }))
                    }
                    body.addView(c)
                }
                body.addView(ui.text("⬅ Zpět", 16f, ui.rust, Gravity.CENTER).apply {
                    setPadding(0, ui.px(8f), 0, ui.px(2f))
                    setOnClickListener { close(); if (info.station.mode == Cooking.Mode.COOK) cooking(root, info.copy(served = null), a) else discover(root, info, a) }
                })
            }
            render()
        }
    }

    private fun running(root: FrameLayout, info: StationInfo, now: Long, onClaim: () -> Unit, onCancel: () -> Unit) {
        val st = info.station
        val done = st.done(now)
        WorkshopMenus.show(root, "Stanice ${st.index + 1}", if (done) "Objevování je hotové" else "Objevování receptu") { ui, body, close ->
            val r = ui.row().apply { gravity = Gravity.CENTER }
            st.chosen.forEach { s -> r.addView(ui.icon(CookArt.spice(s), SkillArt.ITEM, SkillArt.ITEM, 34f).apply { contentDescription = s.label }) }
            body.addView(r, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            body.addView(ui.text(st.chosen.joinToString(" + ") { it.label }, 18f, ui.ink, Gravity.CENTER).apply { setPadding(0, ui.px(4f), 0, ui.px(8f)) })
            if (done) {
                body.addView(ui.text("Z hrnce se valí pára a voní to. Co se uvařilo, uvidíš, až zvedneš pokličku.", 15f))
                body.addView(ui.spacer(12f))
                body.addView(ui.button("Zvednout pokličku") { close(); onClaim() }.apply {
                    layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                })
            } else {
                body.addView(progress(ui, st.progress(now)))
                body.addView(ui.text("Hotovo za ${Cooking.clock(st.remaining(now))} – vaří se, i když tu nejsi.", 15f, ui.inkSoft, Gravity.CENTER)
                    .apply { setPadding(0, ui.px(6f), 0, ui.px(12f)) })
                body.addView(ui.button("Zrušit a vrátit koření") { close(); onCancel() }.apply {
                    layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                })
            }
        }
    }

    private fun progress(ui: WoodUi, p: Float): View {
        val bar = FrameLayout(ui.ctx).apply {
            background = GradientDrawable().apply { cornerRadius = 3 * ui.dp; setColor(Color.parseColor("#33000000")); setStroke((1.5f * ui.dp).toInt(), Color.parseColor("#663B2A1A")) }
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ui.px(16f))
        }
        bar.addView(View(ui.ctx).apply {
            background = GradientDrawable().apply { cornerRadius = 3 * ui.dp; setColor(Color.parseColor("#E0883A")) }
        }, FrameLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT).also { lp ->
            bar.post { lp.width = (bar.width * p.coerceIn(0.02f, 1f)).toInt(); bar.getChildAt(0).layoutParams = lp }
        })
        return bar
    }

    /** Odkrytí pokličky: nový recept (velký nápis) nebo už známé jídlo (jen XP). */
    fun reveal(root: FrameLayout, f: CookStore.Found, levelText: String) {
        WorkshopMenus.show(root, if (f.isNew) "Nový recept!" else f.dish.label, null) { ui, body, close ->
            body.addView(ui.row().apply { gravity = Gravity.CENTER; addView(ui.icon(CookArt.dish(f.dish), SkillArt.ITEM, SkillArt.ITEM, 72f)) },
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            body.addView(ui.text(f.dish.label, 30f, ui.ink, Gravity.CENTER))
            body.addView(ui.text(stars(f.dish.tier) + "   " + f.dish.spices.joinToString(" + ") { it.label }, 15f, ui.inkSoft, Gravity.CENTER)
                .apply { setPadding(0, ui.px(2f), 0, ui.px(10f)) })
            body.addView(ui.text(if (f.isNew) "Recept se zapsal do Kuchařky. Až ho budeš umět vařit, bude dávat: ${f.dish.bonus}."
                else "Tohle jídlo už znáš. Mazánek ho stejně ochutná a pochválí.", 15f))
            body.addView(ui.text("+${f.xp.gained} XP Vaření$levelText", 16f, ui.olive, Gravity.CENTER).apply { setPadding(0, ui.px(10f), 0, ui.px(10f)) })
            body.addView(ui.button("Dobrou chuť") { close() }.apply {
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            })
        }
    }

    /** Kuchařka u dlouhého stolu: objevená jídla s kořením, porcemi do dalšího ranku a zvýšením ranku; neobjevená jen jako počet koření. */
    data class Book(val ranks: Map<Dish, Int>, val progs: Map<Dish, Int>, val have: Map<String, Int>)

    fun cookbook(root: FrameLayout, book0: Book, onRankUp: (Dish, (Book) -> Unit) -> Unit) {
        val known = book0.ranks.count { it.value > 0 }
        WorkshopMenus.show(root, "Kuchařka", "Objeveno $known z ${Dish.entries.size} receptů") { ui, body, _ ->
          var book = book0
          var busy = false
          lateinit var render: () -> Unit
          render = {
            body.removeAllViews()
            val ranks = book.ranks; val progs = book.progs; val have = book.have
            Dish.entries.sortedWith(compareBy({ (ranks[it] ?: 0) == 0 }, { it.tier })).forEach { d ->
                val rank = ranks[d] ?: 0
                val outer = WorkshopMenus.card(ui).apply { orientation = LinearLayout.VERTICAL }
                val c = ui.row().apply { gravity = Gravity.CENTER_VERTICAL }
                if (rank > 0) c.addView(ui.icon(CookArt.dish(d), SkillArt.ITEM, SkillArt.ITEM, 40f).apply { contentDescription = d.label })
                val col = ui.column().apply { setPadding(if (rank > 0) ui.px(8f) else 0, 0, 0, 0) }
                col.addView(ui.text(if (rank > 0) d.label else "? ? ?", 18f, if (rank > 0) ui.ink else ui.inkSoft))
                col.addView(ui.text(if (rank > 0) "rank $rank · ${Cooking.boostText(d, rank)}" else "neobjevený recept · ${d.tier} ${if (d.tier == 1) "koření" else "druhy koření"}",
                    13f, ui.inkSoft))
                c.addView(col, ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                val icons = ui.row()
                if (rank > 0) d.spices.forEach { s -> icons.addView(ui.icon(CookArt.spice(s), SkillArt.ITEM, SkillArt.ITEM, 22f)) }
                else icons.addView(ui.text(stars(d.tier), 16f, ui.inkSoft))
                c.addView(icons)
                outer.addView(c)
                if (rank in 1 until Cooking.MAX_RANK) {
                    val need = Cooking.portionsToRank(rank)
                    val prog = progs[d] ?: 0
                    outer.addView(ui.text("Porce do ranku ${rank + 1}: ${minOf(prog, need)} / $need", 13f, ui.inkSoft))
                    if (prog >= need) {
                        val cost = Cooking.rankUpCost(d, rank)
                        val r = ui.row().apply { gravity = Gravity.CENTER_VERTICAL; setPadding(0, ui.px(3f), 0, ui.px(3f)) }
                        cost.forEach { (res, n) ->
                            val h = have[res.itemId] ?: 0
                            SkillArt.resourceIcon(res)?.let { r.addView(ui.icon(it, SkillArt.ITEM, SkillArt.ITEM, 22f).apply { contentDescription = res.label }) }
                            r.addView(ui.text("$h/$n ", 13f, if (h >= n) ui.olive else ui.rust))
                        }
                        outer.addView(r)
                        val ok = cost.all { (res, n) -> (have[res.itemId] ?: 0) >= n }
                        outer.addView(fullWidth(ui.button("Zvýšit na rank ${rank + 1}", ok) {
                            if (!busy) { busy = true; onRankUp(d) { book = it; busy = false; render() } }
                        }))
                    }
                }
                body.addView(outer)
            }
          }
          render()
        }
    }

    /** Dlouhý stůl zblízka: každé jídlo na svém podtácku (materiál a zdobení podle ranku), neobjevená jako prázdné místo. */
    fun table(root: FrameLayout, ranks: Map<Dish, Int>, onBook: () -> Unit) {
        val known = ranks.count { it.value > 0 }
        WorkshopMenus.show(root, "Dlouhý stůl", "Na stole je $known z ${Dish.entries.size} jídel") { ui, body, close ->
            body.addView(ui.text("Podtácek se mění s rankem: hliněný, měděný, stříbrný, zlatý, nefritový a ametystový – a v každém " +
                "materiálu je čím dál zdobenější.", 14f, ui.inkSoft).apply { setPadding(0, 0, 0, ui.px(8f)) })
            Dish.entries.chunked(3).forEach { row ->
                val r = ui.row()
                row.forEachIndexed { idx, d ->
                    val rank = ranks[d] ?: 0
                    val cell = ui.column().apply {
                        gravity = Gravity.CENTER_HORIZONTAL
                        setPadding(ui.px(2f), ui.px(4f), ui.px(2f), ui.px(6f))
                        contentDescription = if (rank > 0) "${d.label}, rank $rank" else "Prázdné místo"
                    }
                    val px = if (rank > 0) CookArt.served(d, rank) else CookArt.emptyPlate()
                    cell.addView(ui.icon(px, CookArt.SERVED_W, CookArt.SERVED_H, 64f).apply { alpha = if (rank > 0) 1f else 0.45f })
                    cell.addView(ui.text(if (rank > 0) d.label else "? ? ?", 13f, if (rank > 0) ui.ink else ui.inkSoft, Gravity.CENTER))
                    if (rank > 0) cell.addView(ui.text("rank $rank · ${Cooking.boostValue(d, rank)}",
                        12f, ui.olive, Gravity.CENTER))
                    r.addView(cell, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { if (idx > 0) leftMargin = ui.px(4f) })
                }
                repeat(3 - row.size) { r.addView(View(ui.ctx), LinearLayout.LayoutParams(0, 1, 1f)) }
                body.addView(r, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            }
            body.addView(ui.spacer(6f))
            body.addView(fullWidth(ui.button("📖 Kuchařka") { close(); onBook() }))
        }
    }

    data class ShopInfo(val coins: Int, val flour: Int, val stations: Int, val level: Int, val have: Map<String, Int>)

    /** Hostinský Mazánek: replika, mouka, další stanice, Kuchařka. */
    /** Hostinský Mazánek: replika, mouka, další stanice, Kuchařka. Nákup se překreslí na místě (bez zavření okna). */
    fun innkeeper(root: FrameLayout, title: String, line: String, shop0: ShopInfo,
                  onFlour: (Int, (ShopInfo) -> Unit) -> Unit, onStation: ((ShopInfo) -> Unit) -> Unit, onBook: () -> Unit) {
        WorkshopMenus.show(root, title, null) { ui, body, close ->
            var shop = shop0
            var busy = false
            lateinit var render: () -> Unit
            val refresh: (ShopInfo) -> Unit = { shop = it; busy = false; render() }
            render = {
                body.removeAllViews()
                body.addView(ui.text(line, 15f).apply { setPadding(0, 0, 0, ui.px(6f)) })
                body.addView(ui.text("Máš ${shop.coins} 🪙", 16f, ui.rust).apply { setPadding(0, 0, 0, ui.px(6f)) })
                val f = WorkshopMenus.card(ui).apply { orientation = LinearLayout.VERTICAL }
                f.addView(ui.text("Mouka · ${Cooking.FLOUR_PRICE} 🪙 za kus (máš ${shop.flour})", 17f))
                f.addView(ui.text("Každá porce na stanici spotřebuje 1 mouku.", 13f, ui.inkSoft))
                val r = ui.row().apply { setPadding(0, ui.px(4f), 0, 0) }
                listOf(50, 200, 500).forEachIndexed { idx, n ->
                    r.addView(ui.button("$n ks", shop.coins >= n * Cooking.FLOUR_PRICE) { if (!busy) { busy = true; onFlour(n, refresh) } },
                        ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { if (idx > 0) leftMargin = ui.px(6f) })
                }
                f.addView(r)
                body.addView(f)
                val k = shop.stations
                val sc = WorkshopMenus.card(ui).apply { orientation = LinearLayout.VERTICAL }
                if (k >= Cooking.MAX_STATIONS) sc.addView(ui.text("Máš všech ${Cooking.MAX_STATIONS} stanic.", 17f))
                else {
                    val lvl = Cooking.STATION_LEVEL[k]
                    val coins = Cooking.STATION_COINS[k]
                    val cost = Cooking.stationCost(k)
                    sc.addView(ui.text("Stanice ${k + 1} · $coins 🪙", 17f))
                    val cr = ui.row().apply { gravity = Gravity.CENTER_VERTICAL; setPadding(0, ui.px(3f), 0, ui.px(3f)) }
                    cost.forEach { (res, n) ->
                        val h = shop.have[res.itemId] ?: 0
                        SkillArt.resourceIcon(res)?.let { cr.addView(ui.icon(it, SkillArt.ITEM, SkillArt.ITEM, 22f).apply { contentDescription = res.label }) }
                        cr.addView(ui.text("$h/$n ", 13f, if (h >= n) ui.olive else ui.rust))
                    }
                    sc.addView(cr)
                    if (shop.level < lvl) sc.addView(ui.text("Mazánek sundá plachtu od levelu $lvl Vaření (máš ${shop.level}).", 13f, ui.rust))
                    val ok = shop.level >= lvl && shop.coins >= coins && cost.all { (res, n) -> (shop.have[res.itemId] ?: 0) >= n }
                    sc.addView(fullWidth(ui.button("Koupit stanici", ok) { if (!busy) { busy = true; onStation(refresh) } }))
                }
                body.addView(sc)
                body.addView(ui.spacer(6f))
                body.addView(fullWidth(ui.button("📖 Kuchařka") { close(); onBook() }))
            }
            render()
        }
    }
}
