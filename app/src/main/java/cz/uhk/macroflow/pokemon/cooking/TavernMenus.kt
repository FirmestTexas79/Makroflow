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
        val upgrades: Map<Cooking.Upgrade, Int> = emptyMap()
    )

    /** Výběr koření se pamatuje mezi otevřeními (jako záložky v ostatních menu). */
    private var lastChosen: Set<Spice> = setOf(Spice.SALT)

    private fun stars(tier: Int) = "●".repeat(tier) + "○".repeat(Cooking.MAX_SPICES - tier)

    fun station(root: FrameLayout, info: StationInfo, now: Long,
                onStart: (Set<Spice>) -> Unit, onClaim: () -> Unit, onCancel: () -> Unit, onBook: () -> Unit,
                onUpgrade: (Cooking.Upgrade) -> Unit, showUpgrades: Boolean = false) {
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
            Cooking.Mode.DISCOVER -> running(root, info, now, onClaim, onCancel)
            else -> if (showUpgrades) upgrades(root, info, onUpgrade, onStart, onBook) else discover(root, info, onStart, onBook, onUpgrade)
        }
    }

    private fun discover(root: FrameLayout, info: StationInfo, onStart: (Set<Spice>) -> Unit, onBook: () -> Unit, onUpgrade: (Cooking.Upgrade) -> Unit) {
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
                body.addView(ui.text("Vlož do hrnce 1–4 druhy koření. Z jakých jídel se dá objevit, prozradí až poklička.", 15f, ui.inkSoft)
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
                            if (p <= 0.0) "Všechno, co se z toho dá uvařit, už znáš – dostaneš jen XP."
                            else "Šance na nový recept: ${(p * 100).roundToInt().coerceAtLeast(1)} %"
                        }
                    }
                    card.addView(ui.text(line, 15f, if (cand.isEmpty()) ui.rust else ui.olive).apply { setPadding(0, ui.px(4f), 0, 0) })
                    if (missing.isNotEmpty()) card.addView(ui.text("Chybí: " + missing.joinToString { "${it.label} (máš ${info.spices[it] ?: 0}/$each)" }, 14f, ui.rust))
                    body.addView(card)
                    val ok = cand.isNotEmpty() && missing.isEmpty()
                    body.addView(ui.button("Začít objevovat", ok) { lastChosen = chosen; close(); onStart(chosen) }.apply {
                        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                    })
                    body.addView(ui.spacer(6f))
                }
                if (chosen.isEmpty()) body.addView(card)
                body.addView(ui.text("📖 Kuchařka: ${info.known.size} / ${Dish.entries.size} receptů", 16f, ui.rust, Gravity.CENTER).apply {
                    setPadding(0, ui.px(8f), 0, ui.px(2f)); setOnClickListener { close(); onBook() }
                })
                val up = Cooking.Upgrade.entries.joinToString(" · ") { "${it.label} ${info.upgrades[it] ?: 0}" }
                body.addView(ui.text("⚒ Vylepšit stanici ($up)", 16f, ui.rust, Gravity.CENTER).apply {
                    setPadding(0, ui.px(6f), 0, ui.px(2f)); setOnClickListener { close(); upgrades(root, info, onUpgrade, onStart, onBook) }
                })
            }
            render()
        }
    }

    /** Vylepšení stanice za koření: Oheň (rychlejší objevování) a Štěstí (vzácnější recepty), každé do levelu 10. */
    private fun upgrades(root: FrameLayout, info: StationInfo, onUpgrade: (Cooking.Upgrade) -> Unit,
                         onStart: (Set<Spice>) -> Unit, onBook: () -> Unit) {
        val n = info.station.index + 1
        WorkshopMenus.show(root, "Stanice $n", "Vylepšení za koření") { ui, body, close ->
            body.addView(ui.text("Přebytečné koření se dá přiložit pod kamna. Každá stanice se vylepšuje zvlášť.", 15f, ui.inkSoft)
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
                    c.addView(ui.button("Přiložit (${cost.keys.joinToString { it.label }})", ok) { close(); onUpgrade(u) }.apply {
                        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                    })
                }
                body.addView(c)
            }
            body.addView(ui.text("⬅ Zpět k objevování", 16f, ui.rust, Gravity.CENTER).apply {
                setPadding(0, ui.px(8f), 0, ui.px(2f)); setOnClickListener { close(); discover(root, info, onStart, onBook, onUpgrade) }
            })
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

    /** Kuchařka u dlouhého stolu: objevená jídla s kořením, neobjevená jen jako počet koření (nápověda). */
    fun cookbook(root: FrameLayout, ranks: Map<Dish, Int>) {
        val known = ranks.count { it.value > 0 }
        WorkshopMenus.show(root, "Kuchařka", "Objeveno $known z ${Dish.entries.size} receptů") { ui, body, _ ->
            Dish.entries.sortedBy { it.tier }.forEach { d ->
                val rank = ranks[d] ?: 0
                val c = WorkshopMenus.card(ui)
                val col = ui.column()
                col.addView(ui.text(if (rank > 0) d.label else "? ? ?", 18f, if (rank > 0) ui.ink else ui.inkSoft))
                col.addView(ui.text(if (rank > 0) "rank $rank · ${d.bonus}" else "neobjevený recept · ${d.tier} ${if (d.tier == 1) "koření" else "druhy koření"}",
                    13f, ui.inkSoft))
                c.addView(col, ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                val icons = ui.row()
                if (rank > 0) d.spices.forEach { s -> icons.addView(ui.icon(CookArt.spice(s), SkillArt.ITEM, SkillArt.ITEM, 22f)) }
                else icons.addView(ui.text(stars(d.tier), 16f, ui.inkSoft))
                c.addView(icons)
                body.addView(c)
            }
        }
    }
}
