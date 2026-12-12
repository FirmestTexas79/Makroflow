package cz.uhk.macroflow.pokemon.party

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.os.Bundle
import android.text.InputFilter
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import cz.uhk.macroflow.pokemon.balls.Makroball
import cz.uhk.macroflow.pokemon.boost.RareBoost
import cz.uhk.macroflow.pokemon.cosmetic.Hat
import cz.uhk.macroflow.pokemon.skills.ui.WoodPanelDrawable
import cz.uhk.macroflow.pokemon.skills.ui.WoodUi
import cz.uhk.macroflow.pokemon.skills.ui.WorkshopMenus
import cz.uhk.macroflow.pokemon.status.MedItem
import cz.uhk.macroflow.pokemon.trainer.ArenaUi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

/**
 * Parta a týdenní výzva (docs/adr/0173). Dřevěný panel jako Aréna: truhly k otevření, parta s postupem týdne
 * k bronzové / stříbrné / zlaté truhle, členové a jejich body (jen body!), tvoje dnešní body po kategoriích.
 */
class PartyFragment : Fragment() {

    private lateinit var ui: WoodUi
    private lateinit var body: LinearLayout

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val ctx = requireContext()
        ui = WoodUi(ctx)
        val root = FrameLayout(ctx).apply { isClickable = true; setBackgroundColor(0xFF1E2A16.toInt()) }
        val head = ui.column().apply { gravity = Gravity.CENTER_HORIZONTAL }
        head.addView(ui.text("PARTA", 54f, ui.cream, Gravity.CENTER).apply { setShadowLayer(0.01f, 3 * ui.dp, 3 * ui.dp, 0xFF0E140A.toInt()) })
        head.addView(ui.text("Týdenní výzva", 18f, 0xFFFFF2C8.toInt(), Gravity.CENTER))
        root.addView(head, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP)
            .apply { topMargin = ui.px(36f) })
        root.addView(ImageView(ctx).apply {
            background = WoodPanelDrawable(1.5f * ui.dp, parchment = false)
            setImageResource(android.R.drawable.ic_menu_close_clear_cancel)
            setColorFilter(ui.cream)
            setPadding(ui.px(11f), ui.px(11f), ui.px(11f), ui.px(11f))
            contentDescription = "Zavřít"
            setOnClickListener { parentFragmentManager.popBackStack() }
        }, FrameLayout.LayoutParams(ui.px(48f), ui.px(48f), Gravity.TOP or Gravity.END).apply { topMargin = ui.px(36f); rightMargin = ui.px(16f) })
        val panel = ui.column().apply {
            background = WoodPanelDrawable(3f * ui.dp)
            isClickable = true
            setPadding(ui.px(16f), ui.px(14f), ui.px(16f), ui.px(8f))
        }
        body = ui.column()
        panel.addView(ScrollView(ctx).apply { isVerticalScrollBarEnabled = false; addView(body) },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        root.addView(panel, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT).apply {
            leftMargin = ui.px(10f); rightMargin = ui.px(10f); bottomMargin = ui.px(10f); topMargin = ui.px(130f)
        })
        return root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) { load() }

    private fun load() {
        if (!isAdded || view == null) return
        val ctx = requireContext().applicationContext
        body.removeAllViews()
        body.addView(note("Načítám partu…"))
        viewLifecycleOwner.lifecycleScope.launch {
            val today = LocalDate.now()
            val data = withContext(Dispatchers.IO) {
                runCatching { PartySync.sync(ctx, today, force = true) }
                val id = PartySync.partyId(ctx)
                val party = id?.let { runCatching { PartyRepository.get(it) }.getOrNull() }
                val members = if (party != null) runCatching { PartyRepository.members(party.id, PartyWeek.key(today), PartyWeek.monday(today)) }.getOrDefault(emptyList()) else emptyList()
                Triple(party, members, PartyDay.points(ctx, today))
            }
            if (!isAdded) return@launch
            val (party, members, mine) = data
            body.removeAllViews()
            renderChests()
            if (PartyRepository.uid == null) {
                body.addView(note("Parta je jen s přihlášeným účtem (Nastavení → účet). Body se ale počítají už teď:"))
                renderToday(mine)
                return@launch
            }
            if (party == null) {
                if (PartySync.partyId(ctx) != null) PartySync.setParty(ctx, null)   // parta mezitím zanikla
                renderJoin()
            } else renderParty(party, members, today)
            renderToday(mine)
            renderRules()
            ArenaUi.cascade(body, ui.dp)
        }
    }

    // ── truhly ──

    private fun renderChests() {
        val ctx = requireContext().applicationContext
        val list = PartySync.pending(ctx)
        if (list.isEmpty()) return
        section("Truhly k otevření", null)
        list.forEach { p ->
            body.addView(ui.row().apply {
                background = ArenaUi.tile(p.rank.color, ArenaUi.darker(p.rank.color, 0.5f), ui.dp)
                setPadding(ui.px(12f), ui.px(10f), ui.px(12f), ui.px(10f))
                addView(ImageView(requireContext()).apply {
                    setImageBitmap(ChestArt.bitmap(p.rank, ui.px(44f)))
                }, LinearLayout.LayoutParams(ui.px(48f), ui.px(44f)))
                addView(ui.column().apply {
                    setPadding(ui.px(10f), 0, 0, 0)
                    addView(ui.text(p.rank.label.uppercase(), 22f, ui.cream))
                    addView(ui.text("Týden ${p.week.substringAfter("-W")} · klepni a otevři", 14f, 0xE6FEFAE0.toInt()))
                }, ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                setOnClickListener { open(p) }
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = ui.px(8f) })
        }
    }

    private fun open(p: PartySync.Pending) {
        val ctx = requireContext().applicationContext
        viewLifecycleOwner.lifecycleScope.launch {
            val loot = withContext(Dispatchers.IO) { PartySync.openChest(ctx, p) } ?: return@launch
            if (!isAdded) return@launch
            val root = requireView() as FrameLayout
            WorkshopMenus.show(root, p.rank.label, "Týden ${p.week.substringAfter("-W")}") { u, b, close ->
                b.addView(u.text("Jistá odměna", 18f, u.inkSoft))
                loot.guaranteed.forEach { b.addView(u.text("• ${lineLabel(it)}", 18f, u.ink)) }
                b.addView(u.spacer(8f))
                b.addView(u.text("Hod na vzácnost: ${loot.tier.label}", 18f, loot.tier.color).apply {
                    setShadowLayer(0.01f, u.dp, u.dp, 0x66000000)
                })
                b.addView(u.text("✦ ${lineLabel(loot.roll)}", 22f, loot.tier.color).apply { setShadowLayer(0.01f, u.dp, u.dp, 0x66000000) })
                b.addView(u.spacer(8f))
                b.addView(u.button("Super!") { close(); load() })
            }
            root.performHapticFeedback(cz.uhk.macroflow.common.Haptics.CONFIRM)
        }
    }

    private fun lineLabel(l: Chest.Line): String {
        val name = when {
            l.itemId == Chest.COINS -> "makro mincí"
            Hat.from(l.itemId) != null -> "${Hat.from(l.itemId)!!.label} (klobouk)"
            else -> Makroball.from(l.itemId)?.label ?: MedItem.from(l.itemId)?.label ?: RareBoost.from(l.itemId)?.label ?: l.itemId
        }
        return if (l.amount > 1 || l.itemId == Chest.COINS) "${l.amount}× $name" else name
    }

    // ── bez party ──

    private fun renderJoin() {
        section("Najdi partu", "Plňte své denní cíle a společně dosáhněte bronzové, stříbrné nebo zlaté truhly.")
        body.addView(choice("🎲", "NÁHODNÁ PARTA", "Přidáš se k náhodným hráčům na tento týden. Po vyhodnocení se parta rozpustí.",
            0xFF6E9E3A.toInt()) { joinRandom() })
        body.addView(choice("👥", "PARTA KAMARÁDŮ", "Založ stálou partu a pozvi až 5 kamarádů kódem.", 0xFF6B4A8A.toInt()) { createFriends() })
        body.addView(choice("🔑", "PŘIPOJIT SE KÓDEM", "Kamarád ti dal kód party.", 0xFF8A6A2E.toInt()) { joinByCode() })
    }

    private fun choice(icon: String, title: String, sub: String, color: Int, go: () -> Unit) = ui.row().apply {
        background = ArenaUi.tile(color, ArenaUi.darker(color, 0.55f), ui.dp)
        setPadding(ui.px(12f), ui.px(10f), ui.px(12f), ui.px(10f))
        addView(ui.text(icon, 30f, ui.cream).apply { setPadding(0, 0, ui.px(10f), 0) })
        addView(ui.column().apply {
            addView(ui.text(title, 21f, ui.cream))
            addView(ui.text(sub, 14f, 0xE6FEFAE0.toInt()))
        }, ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        setOnClickListener { go() }
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = ui.px(8f) }
    }

    private fun busy(action: suspend (Context) -> String?) {
        val ctx = requireContext().applicationContext
        viewLifecycleOwner.lifecycleScope.launch {
            val msg = withContext(Dispatchers.IO) { runCatching { action(ctx) }.getOrElse { "Nepodařilo se – zkontroluj připojení." } }
            if (!isAdded) return@launch
            msg?.let { Toast.makeText(requireContext(), it, Toast.LENGTH_LONG).show() }
            load()
        }
    }

    private fun joinRandom() = busy { ctx ->
        val p = PartyRepository.joinRandom(PartyWeek.key(LocalDate.now()), PartySync.myName(ctx))
        PartySync.setParty(ctx, p.id); PartySync.sync(ctx, force = true)
        "Vítej v partě ${p.name}!"
    }

    private fun createFriends() = ask("Jméno party", "Např. Ranní smečka", 20) { name ->
        busy { ctx ->
            val p = PartyRepository.createFriends(name.ifBlank { "Parta" }, PartySync.myName(ctx))
            PartySync.setParty(ctx, p.id); PartySync.sync(ctx, force = true)
            "Parta založena. Kód pro kamarády: ${p.code}"
        }
    }

    private fun joinByCode() = ask("Kód party", "6 znaků", 6) { code ->
        busy { ctx ->
            val found = PartyRepository.findByCode(code) ?: return@busy "Partu s tímhle kódem jsme nenašli."
            val p = PartyRepository.join(found.id, PartySync.myName(ctx)) ?: return@busy "Parta je plná (max ${PartyRepository.MAX_MEMBERS})."
            PartySync.setParty(ctx, p.id); PartySync.sync(ctx, force = true)
            "Vítej v partě ${p.name}!"
        }
    }

    private fun ask(title: String, hint: String, max: Int, ok: (String) -> Unit) {
        val root = requireView() as FrameLayout
        WorkshopMenus.show(root, title, null) { u, b, close ->
            val input = EditText(requireContext()).apply {
                this.hint = hint; filters = arrayOf(InputFilter.LengthFilter(max)); setSingleLine()
                typeface = u.font; textSize = 22f; setTextColor(u.ink)
            }
            b.addView(input)
            b.addView(u.button("Potvrdit") { close(); ok(input.text.toString().trim()) })
        }
    }

    // ── parta ──

    private fun renderParty(p: PartyRepository.Party, members: List<PartyEval.Member>, today: LocalDate) {
        val ctx = requireContext().applicationContext
        val result = PartyEval.party(members, today, today)
        val weekMax = members.sumOf { PartyEval.memberMax(it, PartyWeek.days(today), PartyWeek.days(today).last()) }
        section(p.name, if (p.isRandom) "Náhodná parta · rozpustí se po neděli" else "Parta kamarádů · ${p.members.size}/${PartyRepository.MAX_MEMBERS}")
        if (!p.isRandom && p.code != null) body.addView(ui.row().apply {
            background = ArenaUi.plaque(ui.dp)
            setPadding(ui.px(14f), ui.px(8f), ui.px(14f), ui.px(8f))
            addView(ui.text("🔑 KÓD: ${p.code}", 22f, ui.cream), ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            addView(ui.text("kopírovat", 15f, 0xFFC9A26B.toInt()))
            setOnClickListener {
                (requireContext().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("kód party", p.code))
                Toast.makeText(requireContext(), "Kód zkopírován", Toast.LENGTH_SHORT).show()
            }
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = ui.px(6f) })

        // postup týdne
        body.addView(ui.text("Týden: ${result.points} / ${result.max} bodů zatím (${(result.share * 100).toInt()} %) · max týdne $weekMax", 16f, ui.ink)
            .apply { setPadding(0, ui.px(10f), 0, ui.px(4f)) })
        body.addView(RankBar(requireContext(), result.share, ui.dp), LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ui.px(34f)))
        body.addView(ui.text(when (result.rank) {
            PartyRank.GOLD -> "Míříte na ZLATOU truhlu. Udržte tempo do neděle!"
            PartyRank.SILVER -> "Stříbro máte. Ke zlatu chybí ${missing(result, 0.85)} bodů."
            PartyRank.BRONZE -> "Bronz máte. Ke stříbru chybí ${missing(result, 0.70)} bodů."
            PartyRank.NONE -> "K bronzu chybí ${missing(result, 0.50)} bodů."
        }, 15f, ui.inkSoft).apply { setPadding(0, ui.px(4f), 0, ui.px(6f)) })

        // členové – jen jména a body
        val uid = PartyRepository.uid
        p.members.forEach { m ->
            val mem = members.firstOrNull { it.uid == m }
            val pts = mem?.let { PartyEval.memberPoints(it, PartyWeek.days(today), today) } ?: 0
            val max = mem?.let { PartyEval.memberMax(it, PartyWeek.days(today), today) } ?: 0
            val name = p.names[m] ?: mem?.name ?: "?"
            body.addView(ui.row().apply {
                background = WorkshopMenus.card(ui).background
                setPadding(ui.px(10f), ui.px(6f), ui.px(10f), ui.px(6f))
                addView(ui.text((if (m == uid) "★ " else "") + name, 19f, ui.ink), ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                addView(DayDots(requireContext(), PartyWeek.days(today).map { d -> if (d.isAfter(today)) -1 else mem?.days?.get(d.toString()) ?: 0 }, ui.dp),
                    LinearLayout.LayoutParams(ui.px(100f), ui.px(18f)))
                addView(ui.text(if (max > 0) " $pts/$max" else " –", 17f, ui.inkSoft))
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = ui.px(4f) })
        }

        // pauza a odchod
        val pausedToday = today.toString() in PartySync.paused(ctx)
        body.addView(ui.row().apply {
            setPadding(0, ui.px(10f), 0, 0)
            addView(ui.button(if (pausedToday) "Zrušit dnešní pauzu" else "Dnes pauza (nemoc)") {
                PartySync.togglePause(ctx, today); busy { c -> PartySync.sync(c, force = true); null }
            }, ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            addView(View(requireContext()), LinearLayout.LayoutParams(ui.px(8f), 1))
            addView(ui.button("Opustit partu") { leave(p) }, ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        })
        body.addView(note("Den pauzy se ti nepočítá do maxima – parta kvůli tobě nepřijde o truhlu."))
    }

    private fun missing(r: PartyEval.Result, share: Double) = (Math.ceil(r.max * share) - r.points).toInt().coerceAtLeast(0)

    private fun leave(p: PartyRepository.Party) {
        val root = requireView() as FrameLayout
        WorkshopMenus.show(root, "Opustit partu?", if (p.isRandom) "Za tento týden pak truhlu nedostaneš." else "Kamarádi tě můžou pozvat znovu kódem.") { u, b, close ->
            b.addView(u.button("Opustit") {
                close()
                busy { ctx -> PartyRepository.leave(p.id); PartySync.setParty(ctx, null); "Partu jsi opustil." }
            })
            b.addView(u.spacer(6f))
            b.addView(u.button("Zůstat") { close() })
        }
    }

    // ── dnešní body ──

    private fun renderToday(d: PartyScore.DayPoints) {
        section("Tvoje body dnes: ${d.total} / ${PartyScore.DAY_MAX}", "Vždy podle tvých vlastních cílů. Nikdo nevidí, co jíš – jen body.")
        fun line(label: String, v: Int, max: Int, hint: String) = body.addView(ui.row().apply {
            setPadding(ui.px(2f), ui.px(2f), ui.px(2f), ui.px(2f))
            addView(ui.column().apply {
                addView(ui.text(label, 18f, ui.ink))
                addView(ui.text(hint, 13f, ui.inkSoft))
            }, ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            addView(ui.text("$v / $max", 20f, if (v >= max) ui.olive else if (v > 0) ui.rust else ui.inkSoft))
        })
        line("🍽 Energie", d.energy, PartyScore.MAX_ENERGY, "plné body v pásmu ±10 % cíle")
        line("🥩 Bílkoviny", d.protein, PartyScore.MAX_PROTEIN, "od poloviny cíle, plné od 95 %")
        line("🏋 Silový trénink", d.strength, PartyScore.MAX_STRENGTH, "odcvičený, nebo den volna v plánu")
        line("🏃 Kardio / sport", d.cardio, PartyScore.MAX_CARDIO, "10 min = 1, 20 min = 2")
        line("👟 Kroky", d.steps, PartyScore.MAX_STEPS, "po třetinách ideálu podle profilu")
        line("💧 Voda", d.water, PartyScore.MAX_WATER, "60 % = 1, cíl = 2")
        line("🌅 Ranní rituál", d.ritual, PartyScore.MAX_RITUAL, "vyplněný")
        line("😴 Spánek (bonus)", d.sleepBonus, PartyScore.MAX_SLEEP_BONUS, "z hodinek: 6 h = 1, 7 h = 2 – doplní chybějící body")
    }

    private fun renderRules() {
        section("Jak to funguje", null)
        body.addView(note("Každý den můžeš získat až ${PartyScore.DAY_MAX} bodů. Na konci týdne (neděle) se sečtou body celé party proti jejímu maximu: " +
            "50 % = bronzová, 70 % = stříbrná, 85 % = zlatá truhla. Kdo sám nedá ani ${(PartyEval.MIN_PERSONAL * 100).toInt()} % svého maxima, truhlu nedostane."))
        body.addView(note("V truhle je jistá odměna (Makrobally, léčení, nakopávače) a jeden hod na vzácnost. Šance na legendární kosmetiku: " +
            "bronz ${pct(PartyRank.BRONZE)}, stříbro ${pct(PartyRank.SILVER)}, zlato ${pct(PartyRank.GOLD)}."))
    }

    private fun pct(r: PartyRank) = "%.0f %%".format(Chest.probability(r, Chest.Tier.LEGENDARY) * 100)

    private fun section(title: String, sub: String?) {
        body.addView(ui.text(title.uppercase(), 20f, ui.cream).apply {
            background = ArenaUi.ribbon(ui.rust, ui.dp)
            setPadding(ui.px(12f), ui.px(4f), ui.px(22f), ui.px(5f))
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = ui.px(16f) })
        if (sub != null) body.addView(ui.text(sub, 14f, ui.inkSoft).apply { setPadding(ui.px(2f), ui.px(4f), 0, ui.px(4f)) })
        else body.addView(ui.spacer(6f))
    }

    private fun note(s: String) = ui.text(s, 15f, ui.inkSoft).apply { setPadding(0, ui.px(2f), 0, ui.px(8f)) }
}

/** Ukazatel postupu týdne se značkami bronz / stříbro / zlato. */
private class RankBar(ctx: Context, private val share: Double, private val dp: Float) : View(ctx) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    init { contentDescription = "Postup týdne ${(share * 100).toInt()} procent" }
    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat(); val r = 8 * dp
        val bar = RectF(0f, h * 0.3f, w, h * 0.9f)
        p.color = 0xFF2A1D12.toInt(); c.drawRoundRect(bar, r, r, p)
        val fill = RectF(bar.left + 2 * dp, bar.top + 2 * dp, bar.left + 2 * dp + (w - 4 * dp) * share.toFloat().coerceIn(0f, 1f), bar.bottom - 2 * dp)
        p.color = PartyRank.of(share).let { if (it == PartyRank.NONE) 0xFF6E9E3A.toInt() else it.color }
        c.drawRoundRect(fill, r, r, p)
        for (rank in listOf(PartyRank.BRONZE, PartyRank.SILVER, PartyRank.GOLD)) {
            val x = (w * rank.share).toFloat()
            p.color = rank.color; c.drawRect(x - 1.5f * dp, 0f, x + 1.5f * dp, h, p)
            c.drawCircle(x, h * 0.18f, 5 * dp, p)
        }
    }
}

/** Sedm teček týdne: barva podle bodů dne, budoucí dny prázdné. */
private class DayDots(ctx: Context, private val days: List<Int>, private val dp: Float) : View(ctx) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    override fun onDraw(c: Canvas) {
        val step = width / 7f; val r = minOf(step, height.toFloat()) * 0.36f
        days.forEachIndexed { i, v ->
            p.color = when {
                v < 0 -> 0x33000000
                v >= PartyScore.DAY_MAX * 0.85 -> PartyRank.GOLD.color
                v >= PartyScore.DAY_MAX * 0.7 -> PartyRank.SILVER.color
                v >= PartyScore.DAY_MAX * 0.5 -> PartyRank.BRONZE.color
                v > 0 -> 0xFF8A7A66.toInt()
                else -> 0x55000000
            }
            c.drawCircle(step * i + step / 2, height / 2f, r, p)
        }
    }
}

/** Pixelová truhla v barvě ranku (12 × 10). */
object ChestArt {
    private val ROWS = listOf(
        "..OOOOOOOO..",
        ".OLLLLLLLLO.",
        "OLMMMMMMMMDO",
        "OBBBBYYBBBBO",
        "OOOOOYYOOOOO",
        "OLMMMYYMMMDO",
        "OLMMMMMMMMDO",
        "OLMMMMMMMMDO",
        "ODDDDDDDDDDO",
        ".OOOOOOOOOO.",
    )

    fun bitmap(rank: PartyRank, sizePx: Int): android.graphics.Bitmap {
        val base = rank.color
        fun shade(k: Float) = Color.rgb((Color.red(base) * k).toInt().coerceIn(0, 255), (Color.green(base) * k).toInt().coerceIn(0, 255), (Color.blue(base) * k).toInt().coerceIn(0, 255))
        val pal = mapOf('O' to 0xFF2A1D12.toInt(), 'L' to shade(1.25f), 'M' to base, 'D' to shade(0.6f), 'B' to 0xFF5A3A1E.toInt(), 'Y' to 0xFFF2C94A.toInt())
        val w = ROWS[0].length; val h = ROWS.size
        val small = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
        ROWS.forEachIndexed { y, r -> r.forEachIndexed { x, ch -> pal[ch]?.let { small.setPixel(x, y, it) } } }
        val k = maxOf(1, sizePx / w)
        return android.graphics.Bitmap.createScaledBitmap(small, w * k, h * k, false)
    }
}
