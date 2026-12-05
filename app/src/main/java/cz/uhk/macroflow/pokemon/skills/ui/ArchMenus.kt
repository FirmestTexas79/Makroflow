package cz.uhk.macroflow.pokemon.skills.ui

import android.graphics.Color
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import cz.uhk.macroflow.pokemon.skills.ArtCategory
import cz.uhk.macroflow.pokemon.skills.Archaeology
import cz.uhk.macroflow.pokemon.skills.Artifact
import cz.uhk.macroflow.pokemon.skills.ArtifactSet
import cz.uhk.macroflow.pokemon.skills.DigArt
import cz.uhk.macroflow.pokemon.skills.DigSites
import cz.uhk.macroflow.pokemon.skills.GatherSpot
import cz.uhk.macroflow.pokemon.skills.Quality
import cz.uhk.macroflow.pokemon.skills.Resource
import cz.uhk.macroflow.pokemon.skills.SariaTrade
import cz.uhk.macroflow.pokemon.skills.SkillArt

/**
 * Okna Archeologie (docs/adr/0123): archeoložka Saria (výměna mincí, restaurování, stopy, Sbírka) a Sbírka nálezů
 * (kategorie, kvalita hvězdami, bonusy, sady, kostra Prastarého). Nenalezené nálezy jsou tmavé siluety.
 */
object ArchMenus {

    data class SariaInfo(
        val line: String,
        val coins: Int,
        val shards: Int,
        val finds: Map<Artifact, Quality>,
        val pending: List<Artifact>,
        val target: GatherSpot?,
        val revealed: List<GatherSpot>,
        val nextLocked: GatherSpot?,
        val slots: Int = Archaeology.BASE_SLOTS,
        val crates: Int = 0,
        val nextCrateCost: Int? = null,
        /** 🪙 hráče a zásoba surovin, které Saria vykupuje (docs/adr/0142). */
        val balance: Int = 0,
        val stock: Map<Resource, Int> = emptyMap()
    )

    private fun silhouette(px: IntArray): IntArray = IntArray(px.size) { if ((px[it] ushr 24) != 0) 0xFF4A3426.toInt() else 0 }

    /** Kde naleziště leží, slovy – lokace a poloha v její mapě („v hrobce nahoře vlevo“, „v Pralese za portálem uprostřed“). */
    fun where(site: GatherSpot): String {
        val p = cz.uhk.macroflow.pokemon.skills.GatherLayout.PLACES[site] ?: return ""
        val jungle = site.biome == "ANCIENT_JUNGLE"
        val map = if (jungle) cz.uhk.macroflow.pokemon.cave.AncientJungle.MAP else cz.uhk.macroflow.pokemon.cave.SandTomb.MAP
        val v = when { p.baseY < map.artH / 3 -> "nahoře"; p.baseY > map.artH * 2 / 3 -> "dole"; else -> "uprostřed" }
        val h = when { p.baseX < map.artW / 3 -> "vlevo"; p.baseX > map.artW * 2 / 3 -> "vpravo"; else -> "" }
        val place = if (jungle) "v Pralese za portálem" else "v hrobce"
        return if (h.isEmpty()) "$place $v" else "$place $v $h"
    }

    fun stars(q: Quality?): String = if (q == null) "" else "★".repeat(q.code) + "☆".repeat(3 - q.code)

    /** Naposledy otevřená záložka Sarie – po nákupu / prodeji se okno otevře zpátky na ní. */
    var sariaTab: SariaTrade.Tab = SariaTrade.Tab.FINDS

    /**
     * Archeoložka Saria po záložkách (docs/adr/0142): Nálezy (čekající nálezy bez vzácnosti, stopy), Výkup (suroviny
     * po dávkách za 🪙), Bedny (místa na nálezy) a Dílna (restaurování). Bedny a restaurování jdou zaplatit Střepy i 🪙.
     */
    fun saria(root: FrameLayout, info: SariaInfo, onSell: (Resource, Int) -> Unit, onRestore: (Artifact, Boolean) -> Unit,
              onCollection: () -> Unit, onCrate: (Boolean) -> Unit) {
        WorkshopMenus.show(root, "Archeoložka Saria", info.line) { ui, body, close ->
            val header = ui.column().apply { tag = WorkshopMenus.PINNED }
            val list = ui.column()
            body.addView(header); body.addView(list)
            val damaged = info.finds.filterValues { it == Quality.DAMAGED }.keys

            fun wallet(): LinearLayout = ui.row().apply {
                gravity = Gravity.CENTER_VERTICAL
                addView(ui.icon(SkillArt.resourceIcon(Resource.DIG_SHARD), SkillArt.ITEM, SkillArt.ITEM, 22f))
                addView(ui.text(" ${info.shards} Střepů    ", 15f))
                addView(ui.text("🪙 ${info.balance}", 15f))
                setPadding(0, 0, 0, ui.px(6f))
            }

            /** Dvě tlačítka platby: Střepy / 🪙 (zašedlé, když na ně nemáš). */
            fun payButtons(row: LinearLayout, shards: Int, onPay: (Boolean) -> Unit) {
                val col = ui.column()
                col.addView(ui.button("$shards Střepů", info.shards >= shards) { close(); onPay(false) })
                val coins = SariaTrade.coinPrice(shards)
                col.addView(ui.button("$coins 🪙", info.balance >= coins) { close(); onPay(true) },
                    LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = ui.px(4f) })
                row.addView(col)
            }

            fun render() {
                header.removeAllViews(); list.removeAllViews()
                val counts = mapOf(SariaTrade.Tab.FINDS to info.pending.size, SariaTrade.Tab.SELL to 0,
                    SariaTrade.Tab.CRATES to 0, SariaTrade.Tab.RESTORE to damaged.size)
                val icons = mapOf(SariaTrade.Tab.FINDS to (DigArt.mystery() to DigArt.FIND_SIZE), SariaTrade.Tab.SELL to (SkillArt.resourceIcon(Resource.DIG_COIN) to SkillArt.ITEM),
                    SariaTrade.Tab.CRATES to (SkillArt.resourceIcon(Resource.DIG_SHARD) to SkillArt.ITEM), SariaTrade.Tab.RESTORE to (DigArt.oldBrush() to 16))
                header.addView(WorkshopMenus.chipRow(ui, SariaTrade.Tab.entries.map { t ->
                    val n = counts[t] ?: 0
                    WorkshopMenus.chip(ui, t.label + if (n > 0) " ($n)" else "", t == sariaTab, icons[t]!!.first, icons[t]!!.second) { sariaTab = t; render() }
                }))
                header.addView(wallet())
                when (sariaTab) {
                    SariaTrade.Tab.FINDS -> {
                        val c = WorkshopMenus.card(ui)
                        c.addView(ui.icon(DigArt.mystery(), DigArt.FIND_SIZE, DigArt.FIND_SIZE, 40f))
                        // vzácnost se ukáže až po vykopání (docs/adr/0142) – Saria ví jen, kde co leží
                        val bySite = info.pending.groupBy { it.site }.entries.joinToString { (s, l) -> "${l.size}× ${s.label}" }
                        c.addView(ui.text(if (info.pending.isEmpty()) "Na vykopání teď nic nečeká. Kopej – občas se v sondě něco zaleskne."
                            else "Na vykopání čeká ${info.pending.size}× ? ? ? – $bySite. Co to je, poznáš až v hlíně. " +
                                "Jdi k nalezišti s kostí a otazníkem nad sondou.", 15f).apply { setPadding(ui.px(10f), 0, 0, 0) }, ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                        list.addView(c)
                        val c2 = WorkshopMenus.card(ui)
                        val clueText = when {
                            info.target != null -> "🗺️ Máš stopu: „${info.target.label}“. ${where(info.target).replaceFirstChar { it.uppercase() }} je v zemi přerušovaný kruh " +
                                "s cedulkou a otazníkem. Dojdi k němu, klepni na něj a hledej sondou " +
                                "(${Archaeology.prospectCost(DigSites.index(info.target))} Střepů za hledání)."
                            info.nextLocked != null && info.nextLocked.biome == "ANCIENT_JUNGLE" -> "🗺️ V hrobce už další naleziště nejsou. " +
                                "Vykopej v Srdci hrobky ${Archaeology.CLUE_AFTER} nálezy – a od Archeologie lv ${cz.uhk.macroflow.pokemon.cave.AncientJungle.UNLOCK_LEVEL} " +
                                "tě stopa povede vírem písku nad lebkou do minulosti."
                            info.nextLocked != null -> "🗺️ Další naleziště zatím neznáš. Vykopej na posledním odkrytém místě ${Archaeology.CLUE_AFTER} nálezy – v hlíně najdeš stopu."
                            else -> "🗺️ Odkryl jsi všechna naleziště – v hrobce i v Pralese."
                        }
                        c2.addView(ui.text(clueText, 15f), ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                        list.addView(c2)
                    }
                    SariaTrade.Tab.SELL -> {
                        list.addView(ui.text("Saria vykupuje, co písek vydá. Za vzácnější kus dá víc. Střepy si nech – jimi se u ní platí.", 14f, ui.inkSoft)
                            .apply { setPadding(0, 0, 0, ui.px(6f)) })
                        for ((res, each) in SariaTrade.BUYBACK) {
                            val have = info.stock[res] ?: 0
                            val c = WorkshopMenus.card(ui).apply { orientation = LinearLayout.VERTICAL }
                            val top = ui.row().apply { gravity = Gravity.CENTER_VERTICAL }
                            top.addView(ui.icon(SkillArt.resourceIcon(res), SkillArt.ITEM, SkillArt.ITEM, 32f))
                            val col = ui.column().apply { setPadding(ui.px(10f), 0, 0, 0) }
                            col.addView(ui.text("${res.label}: ${have}×", 17f))
                            col.addView(ui.text("$each 🪙 za kus", 14f, ui.inkSoft))
                            top.addView(col, ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                            c.addView(top)
                            val lots = SariaTrade.lots(have)
                            if (lots.isEmpty()) c.addView(ui.text("Zatím nemáš co prodat.", 14f, ui.inkSoft).apply { setPadding(0, ui.px(4f), 0, 0) })
                            else c.addView(WorkshopMenus.chipRow(ui, lots.map { n ->
                                val label = (if (n == have && lots.size > 1) "Vše $n×" else "$n×") + " → ${n * each} 🪙"
                                WorkshopMenus.chip(ui, label, false) { close(); onSell(res, n) }
                            }))
                            list.addView(c)
                        }
                    }
                    SariaTrade.Tab.CRATES -> {
                        val c = WorkshopMenus.card(ui)
                        c.addView(ui.text("📦", 28f))
                        val col = ui.column().apply { setPadding(ui.px(10f), 0, 0, 0) }
                        col.addView(ui.text("Místa na nálezy: ${info.pending.size} / ${info.slots}", 18f))
                        col.addView(ui.text(if (info.nextCrateCost != null)
                            "Bedny ${info.crates}/${Archaeology.CRATE_COSTS.size}. Další bedna = +1 místo pro čekající nález. Zaplatit jde Střepy, nebo mincemi."
                            else "Máš všechny bedny. Další místa dá strom dovedností (Trpělivost) a Žebra Prastarého.", 14f, ui.inkSoft))
                        c.addView(col, ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                        info.nextCrateCost?.let { cost -> payButtons(c, cost, onCrate) }
                        list.addView(c)
                        // přehled cen všech beden – vidět, kolik stojí každá další
                        val prices = Archaeology.CRATE_COSTS.mapIndexed { i, cost ->
                            val st = if (i < info.crates) "✔" else if (i == info.crates) "▶" else "·"
                            "$st ${i + 1}. bedna: $cost Střepů / ${SariaTrade.coinPrice(cost)} 🪙"
                        }
                        list.addView(ui.text(prices.joinToString("\n"), 14f, ui.inkSoft).apply { setPadding(ui.px(4f), ui.px(4f), 0, 0) })
                    }
                    SariaTrade.Tab.RESTORE -> {
                        list.addView(ui.text("Poškozený nález Saria slepí na „dobrý“. Dokonalý jen z nové, pečlivé vykopávky.", 14f, ui.inkSoft)
                            .apply { setPadding(0, 0, 0, ui.px(6f)) })
                        if (damaged.isEmpty()) list.addView(ui.text("Nemáš nic poškozeného. 🧩", 15f))
                        for (a in damaged) {
                            val r = WorkshopMenus.card(ui)
                            r.addView(ui.icon(DigArt.find(a), 24, 24, 40f))
                            val cc = ui.column().apply { setPadding(ui.px(10f), 0, 0, 0) }
                            cc.addView(ui.text(a.label, 17f))
                            cc.addView(ui.text("${a.rarity.label} · ${stars(Quality.DAMAGED)}", 14f, ui.inkSoft))
                            r.addView(cc, ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                            payButtons(r, a.rarity.restoreShards) { coins -> onRestore(a, coins) }
                            list.addView(r)
                        }
                    }
                }
                list.addView(ui.spacer(6f))
                list.addView(ui.button("Sbírka nálezů") { close(); onCollection() })
            }
            render()
        }
    }

    /** Sbírka: souhrn, nálezy po kategoriích (siluety nenalezených), sady s bonusy, kostra Prastarého. */
    fun collection(root: FrameLayout, finds: Map<Artifact, Quality>, revealed: Set<GatherSpot>) {
        val owned = finds.keys
        WorkshopMenus.show(root, "Sbírka nálezů", "Nalezeno ${owned.size} / ${Artifact.entries.size} · bonusy platí v celé hře") { ui, body, _ ->
            for (cat in ArtCategory.entries) {
                val list = Artifact.entries.filter { it.category == cat }
                body.addView(ui.text("${cat.label}  ${list.count { it in owned }}/${list.size}", 20f, ui.rust).apply { setPadding(0, ui.px(8f), 0, ui.px(4f)) })
                for (a in list) {
                    val q = finds[a]
                    val c = WorkshopMenus.card(ui)
                    val frame = FrameLayout(root.context).apply {
                        background = android.graphics.drawable.GradientDrawable().apply {
                            cornerRadius = 4 * ui.dp; setColor(if (q != null) (a.rarity.color.toInt() and 0x00FFFFFF) or 0x44000000 else 0x22000000)
                            setStroke((2 * ui.dp).toInt(), if (q != null) a.rarity.color.toInt() else 0x55000000)
                        }
                        setPadding(ui.px(4f), ui.px(4f), ui.px(4f), ui.px(4f))
                    }
                    frame.addView(ui.icon(if (q != null) DigArt.find(a) else silhouette(DigArt.find(a)), 24, 24, 48f))
                    c.addView(frame)
                    val col = ui.column().apply { setPadding(ui.px(10f), 0, 0, 0) }
                    if (q != null) {
                        col.addView(ui.text("${a.label}  ${stars(q)}", 17f))
                        col.addView(ui.text("${a.rarity.label} · ${q.label}", 13f, a.rarity.color.toInt().let { if (a.rarity.ordinal == 0) ui.inkSoft else it }))
                        col.addView(ui.text(Archaeology.bonusText(a.bonus, q.mult), 14f, ui.olive))
                    } else {
                        col.addView(ui.text("???", 17f, ui.inkSoft))
                        col.addView(ui.text("${a.rarity.label} · " + if (a.site in revealed) "naleziště ${a.site.label}" else "neznámé naleziště", 13f, ui.inkSoft))
                    }
                    c.addView(col, ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                    body.addView(c)
                }
            }
            body.addView(ui.text("Sady", 20f, ui.rust).apply { setPadding(0, ui.px(10f), 0, ui.px(4f)) })
            for (s in ArtifactSet.entries) {
                val have = s.members.count { it in owned }
                val done = have == s.members.size
                val c = WorkshopMenus.card(ui)
                val col = ui.column()
                col.addView(ui.text("${if (done) "✅" else "▫️"} ${s.label}  $have/${s.members.size}", 17f))
                col.addView(ui.text(s.description + "  " + (s.bonus?.let { "Bonus sady: " + Archaeology.bonusText(it) } ?: "Odměna: vzkříšení Prastarého u jeho lebky."),
                    14f, if (done) ui.olive else ui.inkSoft))
                c.addView(col, ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                body.addView(c)
            }
        }
    }
}
