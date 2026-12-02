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
        val nextCrateCost: Int? = null
    )

    private fun silhouette(px: IntArray): IntArray = IntArray(px.size) { if ((px[it] ushr 24) != 0) 0xFF4A3426.toInt() else 0 }

    /** Kde v hrobce naleziště leží, slovy (podle polohy v mapě 320 × 640). */
    fun where(site: GatherSpot): String {
        val p = cz.uhk.macroflow.pokemon.skills.GatherLayout.PLACES[site] ?: return ""
        val map = cz.uhk.macroflow.pokemon.cave.SandTomb.MAP
        val v = when { p.baseY < map.artH / 3 -> "nahoře"; p.baseY > map.artH * 2 / 3 -> "dole"; else -> "uprostřed" }
        val h = when { p.baseX < map.artW / 3 -> "vlevo"; p.baseX > map.artW * 2 / 3 -> "vpravo"; else -> "" }
        return if (h.isEmpty()) v else "$v $h"
    }

    fun stars(q: Quality?): String = if (q == null) "" else "★".repeat(q.code) + "☆".repeat(3 - q.code)

    fun saria(root: FrameLayout, info: SariaInfo, onExchange: () -> Unit, onRestore: (Artifact) -> Unit, onCollection: () -> Unit, onCrate: () -> Unit = {}) {
        WorkshopMenus.show(root, "Archeoložka Saria", info.line) { ui, body, close ->
            // čekající nálezy
            if (info.pending.isNotEmpty()) {
                val c = WorkshopMenus.card(ui)
                c.addView(ui.text("🦴", 28f))
                c.addView(ui.text("Na vykopání čeká ${info.pending.size}× nález: " + info.pending.joinToString { "${it.rarity.label.lowercase()} (${it.site.label})" } +
                    ". Jdi k nalezišti s kostí nad sondou.", 15f).apply { setPadding(ui.px(10f), 0, 0, 0) }, ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                body.addView(c)
            }
            // stopy a prospektorování
            val c2 = WorkshopMenus.card(ui)
            val clueText = when {
                info.target != null -> "🗺️ Máš stopu: „${info.target.label}“. Přímo v hrobce ${where(info.target)} je v písku přerušovaný kruh " +
                    "s cedulkou a otazníkem. Dojdi k němu, klepni na něj a hledej sondou " +
                    "(${Archaeology.prospectCost(DigSites.index(info.target))} Střepů za hledání)."
                info.nextLocked != null -> "🗺️ Další naleziště zatím neznáš. Vykopej na posledním odkrytém místě ${Archaeology.CLUE_AFTER} nálezy – v hlíně najdeš stopu."
                else -> "🗺️ Odkryl jsi všechna naleziště hrobky."
            }
            c2.addView(ui.text(clueText, 15f), ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            body.addView(c2)
            // výměna mincí
            val c3 = WorkshopMenus.card(ui)
            c3.addView(ui.icon(SkillArt.resourceIcon(Resource.DIG_COIN), SkillArt.ITEM, SkillArt.ITEM, 36f))
            val col = ui.column().apply { setPadding(ui.px(10f), 0, 0, 0) }
            col.addView(ui.text("Staré mince: ${info.coins}×", 18f))
            col.addView(ui.text("Saria je sbírá – za každou dá ${Archaeology.COIN_VALUE} 🪙.", 14f, ui.inkSoft))
            c3.addView(col, ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            c3.addView(ui.button("Vyměnit", info.coins > 0) { close(); onExchange() })
            body.addView(c3)
            // bedny na nálezy: víc míst pro čekající nálezy
            val c4 = WorkshopMenus.card(ui)
            c4.addView(ui.text("📦", 28f))
            val col4 = ui.column().apply { setPadding(ui.px(10f), 0, 0, 0) }
            col4.addView(ui.text("Místa na nálezy: ${info.pending.size} / ${info.slots}", 18f))
            col4.addView(ui.text(if (info.nextCrateCost != null)
                "Bedny ${info.crates}/${Archaeology.CRATE_COSTS.size}. Další bedna = +1 místo, za ${info.nextCrateCost} Střepů (máš ${info.shards})."
                else "Máš všechny bedny. Další místa dá strom dovedností (Trpělivost) a Žebra Prastarého.", 14f, ui.inkSoft))
            c4.addView(col4, ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            info.nextCrateCost?.let { cost -> c4.addView(ui.button("Koupit", info.shards >= cost) { close(); onCrate() }) }
            body.addView(c4)
            // restaurování
            val damaged = info.finds.filterValues { it == Quality.DAMAGED }.keys
            if (damaged.isNotEmpty()) {
                body.addView(ui.text("Restaurování (máš ${info.shards} Střepů)", 18f).apply { setPadding(0, ui.px(6f), 0, ui.px(4f)) })
                body.addView(ui.text("Poškozený nález Saria slepí na „dobrý“. Dokonalý jen z nové, pečlivé vykopávky.", 14f, ui.inkSoft))
                for (a in damaged) {
                    val r = WorkshopMenus.card(ui)
                    r.addView(ui.icon(DigArt.find(a), 24, 24, 40f))
                    val cc = ui.column().apply { setPadding(ui.px(10f), 0, 0, 0) }
                    cc.addView(ui.text(a.label, 17f))
                    cc.addView(ui.text("${a.rarity.restoreShards} Střepů", 14f, ui.inkSoft))
                    r.addView(cc, ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                    r.addView(ui.button("Slepit", info.shards >= a.rarity.restoreShards) { close(); onRestore(a) })
                    body.addView(r)
                }
            }
            body.addView(ui.spacer(6f))
            body.addView(ui.button("Sbírka nálezů") { close(); onCollection() })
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
