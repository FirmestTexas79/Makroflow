package cz.uhk.macroflow.pokemon.party

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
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
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import cz.uhk.macroflow.R
import cz.uhk.macroflow.pokemon.balls.Makroball
import cz.uhk.macroflow.pokemon.boost.RareBoost
import cz.uhk.macroflow.pokemon.cosmetic.Hat
import cz.uhk.macroflow.pokemon.skills.ui.BevelDrawable
import cz.uhk.macroflow.pokemon.skills.ui.WoodPanelDrawable
import cz.uhk.macroflow.pokemon.skills.ui.WoodUi
import cz.uhk.macroflow.pokemon.skills.ui.WorkshopMenus
import cz.uhk.macroflow.pokemon.status.MedItem
import cz.uhk.macroflow.pokemon.trainer.ArenaUi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.random.Random

/**
 * Týdenní výzva party (docs/adr/0173). Nahoře klenotnice s velkou truhlou (materiál podle tempa party, neotevřená
 * truhla z minulého týdne svítí a otevírá se klepnutím), pod ní ukazatel nabíjený body celého týdne a odpočet do
 * konce týdne. Dole přepínač: moje kategorie bodů (dnes a za týden) ↔ rozpis party po členech.
 */
class PartyFragment : Fragment() {

    /** Debug: smyšlená parta a truhla k otevření (adb … --es debug_party demo), nic se nezapisuje. */
    var demo = false

    private enum class Tab { ME, TEAM }

    private lateinit var ui: WoodUi
    private lateinit var stage: PartyStage
    private lateinit var subtitle: TextView
    private lateinit var body: LinearLayout
    private var timer: TextView? = null
    private var tab = Tab.ME
    private var data: Data? = null
    private val tick = Handler(Looper.getMainLooper())
    private val tickRun = object : Runnable {
        override fun run() { timer?.text = PartyWeek.countdown(LocalDateTime.now()); tick.postDelayed(this, 1000) }
    }

    private class Data(
        val loggedIn: Boolean,
        val party: PartyRepository.Party?,
        val members: List<PartyEval.Member>,
        val myDays: List<Pair<LocalDate, PartyScore.DayPoints>>,
        val pending: List<PartySync.Pending>,
        val today: LocalDate
    )

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val ctx = requireContext()
        ui = WoodUi(ctx)
        val root = FrameLayout(ctx).apply { isClickable = true; setBackgroundColor(0xFF120E14.toInt()) }
        val col = ui.column()
        root.addView(col, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        // klenotnice s truhlou, nadpis, zavřít a pravidla
        val top = FrameLayout(ctx)
        stage = PartyStage(ctx).apply { setOnClickListener { openPending() } }
        top.addView(stage, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        val head = ui.column().apply { gravity = Gravity.CENTER_HORIZONTAL }
        head.addView(ui.text("PARTA", 40f, ui.cream, Gravity.CENTER).apply { setShadowLayer(0.01f, 3 * ui.dp, 3 * ui.dp, 0xFF0E0A10.toInt()) })
        subtitle = ui.text("", 17f, 0xFFFFF2C8.toInt(), Gravity.CENTER).apply { setShadowLayer(0.01f, 2 * ui.dp, 2 * ui.dp, 0xFF0E0A10.toInt()) }
        head.addView(subtitle)
        top.addView(head, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP)
            .apply { topMargin = ui.px(34f); leftMargin = ui.px(60f); rightMargin = ui.px(60f) })
        top.addView(squareButton(android.R.drawable.ic_menu_close_clear_cancel, "Zavřít") { parentFragmentManager.popBackStack() },
            FrameLayout.LayoutParams(ui.px(44f), ui.px(44f), Gravity.TOP or Gravity.END).apply { topMargin = ui.px(34f); rightMargin = ui.px(12f) })
        top.addView(squareButton(R.drawable.ic_px_help, "Jak to funguje") { showRules() },
            FrameLayout.LayoutParams(ui.px(44f), ui.px(44f), Gravity.TOP or Gravity.START).apply { topMargin = ui.px(34f); leftMargin = ui.px(12f) })
        col.addView(top, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        // dřevěný panel: ukazatel, odpočet, záložky
        val panel = ui.column().apply {
            background = WoodPanelDrawable(3f * ui.dp)
            isClickable = true
            setPadding(ui.px(14f), ui.px(12f), ui.px(14f), ui.px(6f))
        }
        body = ui.column()
        panel.addView(ScrollView(ctx).apply { isVerticalScrollBarEnabled = false; addView(body) },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        col.addView(panel, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f).apply {
            leftMargin = ui.px(6f); rightMargin = ui.px(6f); bottomMargin = ui.px(6f); topMargin = -ui.px(8f)
        })
        return root
    }

    private fun squareButton(icon: Int, desc: String, go: () -> Unit) = ImageView(requireContext()).apply {
        background = WoodPanelDrawable(1.5f * ui.dp, parchment = false)
        setImageResource(icon); setColorFilter(ui.cream)
        scaleType = ImageView.ScaleType.CENTER_INSIDE
        setPadding(ui.px(10f), ui.px(10f), ui.px(10f), ui.px(10f))
        contentDescription = desc
        setOnClickListener { go() }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) { load() }

    override fun onResume() { super.onResume(); tick.post(tickRun) }
    override fun onPause() { super.onPause(); tick.removeCallbacks(tickRun) }

    // ── data ──

    private fun load() {
        if (!isAdded || view == null) return
        val ctx = requireContext().applicationContext
        if (data == null) { body.removeAllViews(); body.addView(note("Počítám body týdne…")) }
        viewLifecycleOwner.lifecycleScope.launch {
            val today = LocalDate.now()
            val d = withContext(Dispatchers.IO) {
                val myDays = PartyWeek.days(today).filter { !it.isAfter(today) }.map { it to PartyDay.points(ctx, it) }
                if (demo) return@withContext demoData(today, myDays)
                runCatching { PartySync.sync(ctx, today, force = true) }
                val id = PartySync.partyId(ctx)
                val party = id?.let { runCatching { PartyRepository.get(it) }.getOrNull() }
                if (id != null && party == null && PartyRepository.uid != null) PartySync.setParty(ctx, null)   // parta mezitím zanikla
                val members = if (party != null) runCatching { PartyRepository.members(party.id, PartyWeek.key(today), PartyWeek.monday(today)) }
                    .getOrDefault(emptyList()) else emptyList()
                Data(PartyRepository.uid != null, party, members, myDays, PartySync.pending(ctx), today)
            }
            if (!isAdded) return@launch
            data = d
            render()
        }
    }

    /** Já jako člen – bez party se ukazatel počítá jen z mých bodů. */
    private fun soloMember(d: Data) = PartyEval.Member("me", "Ty", d.myDays.associate { it.first.toString() to it.second.total },
        PartyWeek.monday(d.today), PartySync.paused(requireContext()))

    private fun render() {
        val d = data ?: return
        val members = if (d.party != null && d.members.isNotEmpty()) d.members else listOf(soloMember(d))
        val week = PartyWeek.days(d.today)
        val sofar = PartyEval.party(members, d.today, d.today)
        val full = members.sumOf { PartyEval.memberMax(it, week, week.last()) }
        val fullShare = if (full == 0) 0.0 else sofar.points.toDouble() / full

        // truhla: neotevřená z minula, jinak materiál podle tempa
        val pend = d.pending.firstOrNull()
        val shown = pend?.rank ?: sofar.rank
        stage.tier = shown.chestTier()
        stage.glowColor = if (shown == PartyRank.NONE) 0xFF8A6A3A.toInt() else shown.color
        stage.pending = pend != null
        stage.contentDescription = if (pend != null) "${pend.rank.label} k otevření" else "Truhla týdne: ${shown.label}"
        subtitle.text = when {
            d.party != null -> d.party.name
            !d.loggedIn -> "Jen tvoje body · bez účtu"
            else -> "Zatím bez party"
        }

        body.removeAllViews()
        val inParty = d.party != null
        if (pend != null) body.addView(ui.text(if (pend.isRaid) "✦ RAIDOVÁ TRUHLA ČEKÁ – KLEPNI NA NI ✦" else "✦ ${pend.rank.label.uppercase()} Z TÝDNE ${pend.weekNo} ČEKÁ – KLEPNI NA NI ✦", 16f, pend.rank.color, Gravity.CENTER)
            .apply { setShadowLayer(0.01f, ui.dp, ui.dp, 0xFF1A120C.toInt()); setPadding(0, 0, 0, ui.px(6f)); ArenaUi.pulse(this) })

        // bez party: návod krok za krokem a hned volba party (docs/adr/0180)
        if (!inParty) {
            body.addView(guide(d))
            body.addView(section("Začni tady", if (d.loggedIn || demo) "Vyber si, s kým budeš tento týden sbírat body." else null))
            if (!d.loggedIn && !demo) body.addView(hint("Parta je jen s přihlášeným účtem: Nastavení → účet. Body se ti počítají už teď.", ui.ink))
            else renderJoin(body)
        }

        // body týdne + nabíjený ukazatel
        body.addView(section("Truhla týdne", "Body celé party ji nabíjejí. V pondělí ji otevřete – čím víc, tím vzácnější."))
        body.addView(ui.row().apply {
            addView(ImageView(requireContext()).apply { setImageBitmap(PartyIcon.bitmap(resources, if (d.party != null) PartyIcon.TEAM else PartyIcon.ME, ui.px(24f))) },
                LinearLayout.LayoutParams(ui.px(26f), ui.px(26f)))
            addView(ui.text(if (d.party != null) "BODY PARTY" else "TVOJE BODY", 18f, ui.inkSoft).apply { setPadding(ui.px(6f), 0, 0, 0) },
                ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            addView(ui.text("${sofar.points}", 34f, ui.ink).apply { textSize = 36f })
            addView(ui.text(" / $full", 20f, ui.inkSoft))
        })
        body.addView(PartyBar(requireContext(), ui.dp).apply { set(fullShare) },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ui.px(42f)).apply { topMargin = ui.px(2f) })
        body.addView(hint(paceText(sofar), ui.ink).apply { gravity = Gravity.CENTER; setPadding(0, ui.px(4f), 0, ui.px(8f)) })

        // odpočet do konce týdne
        body.addView(ui.row().apply {
            background = ArenaUi.plaque(ui.dp)
            setPadding(ui.px(10f), ui.px(6f), ui.px(12f), ui.px(6f))
            addView(ImageView(requireContext()).apply { setImageBitmap(PartyIcon.bitmap(resources, PartyIcon.TIME, ui.px(24f))) },
                LinearLayout.LayoutParams(ui.px(26f), ui.px(26f)))
            addView(ui.text("Do konce týdne", 18f, 0xFFE8D8B8.toInt()).apply { setPadding(ui.px(8f), 0, 0, 0) }, ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            timer = ui.text(PartyWeek.countdown(LocalDateTime.now()), 24f, ui.cream)
            addView(timer)
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        // raid týdne (docs/adr/0175)
        val boss = cz.uhk.macroflow.pokemon.raid.Raid.bossFor(d.today)
        body.addView(section("Raid boss týdne", "Bojuje se u Oltáře vzpomínek v Kryptě pod Městem (schody u plotu za domem). " +
            "Porazte ho spolu do neděle a každý dostane raidovou truhlu."))
        body.addView(ui.row().apply {
            background = ArenaUi.tile(ArenaUi.darker(boss.light, 0.55f), ArenaUi.darker(boss.light, 0.3f), ui.dp)
            setPadding(ui.px(10f), ui.px(6f), ui.px(12f), ui.px(6f))
            cz.uhk.macroflow.pokemon.raid.RaidView.art(requireContext(), boss.sprite)?.let { a ->
                addView(ImageView(requireContext()).apply {
                    setImageBitmap(android.graphics.Bitmap.createScaledBitmap(a, a.width * 2, a.height * 2, false)); scaleType = ImageView.ScaleType.FIT_CENTER
                }, LinearLayout.LayoutParams(ui.px(52f), ui.px(52f)))
            }
            addView(ui.column().apply {
                setPadding(ui.px(8f), 0, 0, 0)
                val veiled = !cz.uhk.macroflow.pokemon.raid.Raid.canEnter(boss,
                    cz.uhk.macroflow.pokemon.story.Trpitel.ending { cz.uhk.macroflow.pokemon.story.StoryFlags.isSet(requireContext(), it) } != null)
                addView(ui.text("⚔ RAID TÝDNE: ${if (veiled) "???" else boss.label.uppercase()}", 20f, ui.cream))
                addView(ui.text(if (veiled) cz.uhk.macroflow.pokemon.raid.Raid.DARKNESS else "Vzpomínka: ${boss.place} · Oltář v Kryptě pod Městem", 14f, 0xE6FEFAE0.toInt()))
            }, ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            addView(ui.text("›", 30f, ui.cream))
            contentDescription = "Raid týdne: ${boss.label}"
            setOnClickListener {
                parentFragmentManager.beginTransaction()
                    .replace(this@PartyFragment.id, cz.uhk.macroflow.pokemon.raid.RaidFragment().apply { demo = this@PartyFragment.demo })
                    .addToBackStack(null).commit()
            }
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = ui.px(8f) })

        // záložky (bez party jen moje body – parta je nahoře v „Začni tady“)
        body.addView(section(if (inParty) "Body" else "Tvoje body", null))
        if (!inParty) tab = Tab.ME
        if (inParty) body.addView(ui.row().apply {
            setPadding(0, 0, 0, ui.px(8f))
            addView(tabButton("MOJE BODY", PartyIcon.ME, tab == Tab.ME) { tab = Tab.ME; render() }, ui.lp(0, ui.px(44f), 1f))
            addView(View(requireContext()), LinearLayout.LayoutParams(ui.px(8f), 1))
            addView(tabButton(if (d.party != null) "PARTA · ${d.party.members.size}" else "PARTA", PartyIcon.TEAM, tab == Tab.TEAM) { tab = Tab.TEAM; render() },
                ui.lp(0, ui.px(44f), 1f))
        })
        val content = ui.column()
        body.addView(content)
        if (tab == Tab.ME) renderMine(content, d) else renderTeam(content, d)
        ArenaUi.cascade(content, ui.dp)
    }

    // ── písmo: pixelové na nadpisy a čísla, obyčejné na vysvětlení (docs/adr/0180) ──

    private val sans = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.NORMAL)
    private val sansBold = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)

    /** Vysvětlující text – obyčejné bezpatkové písmo, ať se liší od nadpisů a čísel. */
    private fun hint(s: String, color: Int = ui.inkSoft, size: Float = 14f, bold: Boolean = false) = TextView(requireContext()).apply {
        text = s; textSize = size; setTextColor(color); typeface = if (bold) sansBold else sans
        setLineSpacing(0f, 1.15f)
    }

    /** Nadpis oddílu: rezavé verzálky mezi linkami a pod ním jedna věta, k čemu oddíl je. */
    private fun section(title: String, about: String?) = ui.column().apply {
        setPadding(0, ui.px(16f), 0, ui.px(6f))
        addView(ui.row().apply {
            gravity = Gravity.CENTER_VERTICAL
            fun line() = View(requireContext()).apply { setBackgroundColor(0x66BC6C25) }
            addView(line(), ui.lp(ui.px(14f), ui.px(2f)))
            addView(ui.text(title.uppercase(), 24f, ui.rust).apply { textSize = 24f; letterSpacing = 0.06f; setPadding(ui.px(8f), 0, ui.px(8f), 0) })
            addView(line(), ui.lp(0, ui.px(2f), 1f))
        })
        about?.let { addView(hint(it).apply { setPadding(ui.px(2f), ui.px(4f), 0, 0) }) }
    }

    /** Návod pro nováčka: čtyři kroky, splněné odškrtnuté. */
    private fun guide(d: Data) = ui.column().apply {
        background = BevelDrawable.slot(1.5f * ui.dp).apply { selected = true }
        setPadding(ui.px(12f), ui.px(10f), ui.px(12f), ui.px(10f))
        addView(ui.text("JAK NA TO", 26f, ui.ink).apply { textSize = 26f })
        addView(hint("Parta je tvoje týdenní skupina. Společně plníte denní cíle a bojujete s bossem.", ui.inkSoft).apply { setPadding(0, ui.px(2f), 0, ui.px(6f)) })
        val pct = { r: PartyRank -> "${(r.share * 100).toInt()} %" }
        listOf(
            Triple(d.party != null, "Přidej se k partě", if (d.loggedIn || demo) "Náhodná parta na tento týden, nebo stálá s kamarády přes kód – hned níž."
                else "Nejdřív se přihlas: Nastavení → účet."),
            Triple(false, "Sbírej body každý den", "Jídlo, bílkoviny, trénink, kardio, kroky, voda a ranní rituál – až ${PartyScore.DAY_MAX} bodů denně, vždy podle tvých cílů."),
            Triple(false, "V pondělí otevři truhlu", "Rozhoduje, kolik procent maxima parta nabila: ${pct(PartyRank.BRONZE)} bronzová, ${pct(PartyRank.SILVER)} stříbrná, ${pct(PartyRank.GOLD)} zlatá."),
            Triple(false, "Porazte raid bosse", "Každý týden jiný, u Oltáře vzpomínek v Kryptě pod Městem. 2 pokusy denně, +1 za trénink.")
        ).forEachIndexed { i, (done, title, sub) ->
            addView(ui.row().apply {
                gravity = Gravity.TOP
                setPadding(0, ui.px(6f), 0, 0)
                addView(ui.text(if (done) "✓" else "${i + 1}", 26f, if (done) ui.olive else ui.rust, Gravity.CENTER).apply { textSize = 26f },
                    LinearLayout.LayoutParams(ui.px(30f), ViewGroup.LayoutParams.WRAP_CONTENT))
                addView(ui.column().apply {
                    addView(ui.text(title, 21f, if (done) ui.olive else ui.ink).apply { textSize = 21f })
                    addView(hint(sub, size = 13.5f))
                }, ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            })
        }
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = ui.px(4f) }
    }

    private fun paceText(r: PartyEval.Result): String = when (r.rank) {
        PartyRank.GOLD -> "Tempo na ZLATOU truhlu – udržte ho do neděle!"
        PartyRank.SILVER -> "Tempo: stříbrná · ke zlaté chybí ${missing(r, PartyRank.GOLD)} b"
        PartyRank.BRONZE -> "Tempo: bronzová · ke stříbrné chybí ${missing(r, PartyRank.SILVER)} b"
        PartyRank.NONE -> if (r.max == 0) "Body se začnou počítat dnes." else "K bronzové truhle chybí ${missing(r, PartyRank.BRONZE)} b"
    }

    private fun missing(r: PartyEval.Result, rank: PartyRank) = (Math.ceil(r.max * rank.share - 1e-9) - r.points).toInt().coerceAtLeast(0)

    private fun tabButton(label: String, icon: PartyIcon, active: Boolean, go: () -> Unit) = ui.row().apply {
        gravity = Gravity.CENTER
        background = if (active) BevelDrawable.slot(1.5f * ui.dp).apply { selected = true } else WoodPanelDrawable(1.5f * ui.dp, parchment = false)
        addView(ImageView(requireContext()).apply { setImageBitmap(PartyIcon.bitmap(resources, icon, ui.px(20f))) }, LinearLayout.LayoutParams(ui.px(22f), ui.px(22f)))
        addView(ui.text(label, 19f, if (active) ui.ink else ui.cream).apply { setPadding(ui.px(6f), 0, 0, 0) })
        contentDescription = label
        isSelected = active
        setOnClickListener { if (!active) go() }
    }

    // ── moje body ──

    private class Cat(val icon: PartyIcon, val label: String, val max: Int, val pick: (PartyScore.DayPoints) -> Int, val bonus: Boolean = false)

    private val cats = listOf(
        Cat(PartyIcon.ENERGY, "Energie", PartyScore.MAX_ENERGY, { it.energy }),
        Cat(PartyIcon.PROTEIN, "Bílkoviny", PartyScore.MAX_PROTEIN, { it.protein }),
        Cat(PartyIcon.STRENGTH, "Trénink", PartyScore.MAX_STRENGTH, { it.strength }),
        Cat(PartyIcon.CARDIO, "Kardio", PartyScore.MAX_CARDIO, { it.cardio }),
        Cat(PartyIcon.STEPS, "Kroky", PartyScore.MAX_STEPS, { it.steps }),
        Cat(PartyIcon.WATER, "Voda", PartyScore.MAX_WATER, { it.water }),
        Cat(PartyIcon.RITUAL, "Rituál", PartyScore.MAX_RITUAL, { it.ritual }),
        Cat(PartyIcon.SLEEP, "Spánek", PartyScore.MAX_SLEEP_BONUS, { it.sleepBonus }, bonus = true),
    )

    private fun renderMine(box: LinearLayout, d: Data) {
        val today = d.myDays.lastOrNull()?.second
        val weekTotal = d.myDays.sumOf { it.second.total }
        box.addView(ui.row().apply {
            setPadding(ui.px(2f), 0, ui.px(2f), ui.px(6f))
            addView(ui.text("Dnes ${today?.total ?: 0} / ${PartyScore.DAY_MAX}", 20f, ui.ink), ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            addView(ui.text("Týden $weekTotal / ${PartyScore.DAY_MAX * 7}", 20f, ui.inkSoft))
        })
        cats.chunked(2).forEach { pair ->
            box.addView(ui.row().apply {
                pair.forEachIndexed { i, c ->
                    if (i > 0) addView(View(requireContext()), LinearLayout.LayoutParams(ui.px(8f), 1))
                    addView(catCard(c, today?.let(c.pick) ?: 0, d.myDays.sumOf { c.pick(it.second) }), ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                }
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = ui.px(8f) })
        }
        box.addView(note("Body jsou vždy podle tvých vlastních cílů. Ostatní v partě vidí jen součet bodů, nic o jídle ani spánku. " +
            "Spánek je bonus – doplní body, které ti jinde chyběly."))
    }

    private fun catCard(c: Cat, todayVal: Int, weekVal: Int) = ui.column().apply {
        background = BevelDrawable.slot(1.5f * ui.dp)
        setPadding(ui.px(8f), ui.px(6f), ui.px(8f), ui.px(7f))
        val weekMax = c.max * 7
        addView(ui.row().apply {
            addView(ImageView(requireContext()).apply { setImageBitmap(PartyIcon.bitmap(resources, c.icon, ui.px(30f))) }, LinearLayout.LayoutParams(ui.px(32f), ui.px(32f)))
            addView(ui.column().apply {
                setPadding(ui.px(6f), 0, 0, 0)
                addView(ui.text(c.label + if (c.bonus) " +" else "", 17f, ui.ink))
                addView(hint("dnes $todayVal/${c.max}", if (todayVal >= c.max) ui.olive else ui.inkSoft, 12f))
            }, ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            addView(ui.column().apply {
                gravity = Gravity.END
                addView(ui.text("$weekVal", 24f, if (weekVal > 0) ui.ink else ui.inkSoft, Gravity.END))
                addView(ui.text("/ $weekMax", 13f, ui.inkSoft, Gravity.END))
            })
        })
        addView(MiniBar(requireContext(), ui.dp, weekVal / weekMax.toFloat(), if (c.bonus) 0xFF6C74C8.toInt() else ui.olive),
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ui.px(5f)).apply { topMargin = ui.px(4f) })
        contentDescription = "${c.label}: dnes $todayVal z ${c.max}, týden $weekVal z $weekMax"
    }

    // ── parta ──

    private fun renderTeam(box: LinearLayout, d: Data) {
        if (!d.loggedIn && !demo) {
            box.addView(note("Parta je jen s přihlášeným účtem (Nastavení → účet). Body se ti ale počítají už teď – v záložce Moje body."))
            return
        }
        val p = d.party
        if (p == null) { renderJoin(box); return }
        box.addView(ui.text(if (p.isRandom) "Náhodná parta · po neděli se rozpustí" else "Parta kamarádů · ${p.members.size}/${PartyRepository.MAX_MEMBERS}",
            15f, ui.inkSoft).apply { setPadding(ui.px(2f), 0, 0, ui.px(6f)) })

        val week = PartyWeek.days(d.today)
        val todayIdx = week.indexOf(d.today)
        val uid = if (demo) "demo_me" else PartyRepository.uid
        val rows = p.members.map { m ->
            val mem = d.members.firstOrNull { it.uid == m }
            val pts = mem?.let { PartyEval.memberPoints(it, week, d.today) } ?: 0
            val max = mem?.let { PartyEval.memberMax(it, week, d.today) } ?: 0
            Triple(m, mem, pts to max)
        }.sortedByDescending { it.third.first }
        rows.forEachIndexed { place, (m, mem, pm) ->
            val (pts, max) = pm
            val me = m == uid
            val share = if (max == 0) 0f else pts / max.toFloat()
            box.addView(ui.column().apply {
                background = if (me) BevelDrawable.slot(1.5f * ui.dp).apply { selected = true } else BevelDrawable.slot(1.5f * ui.dp)
                setPadding(ui.px(10f), ui.px(6f), ui.px(10f), ui.px(7f))
                addView(ui.row().apply {
                    addView(ui.text("${place + 1}.", 20f, ui.inkSoft), LinearLayout.LayoutParams(ui.px(28f), ViewGroup.LayoutParams.WRAP_CONTENT))
                    addView(ui.text((p.names[m] ?: mem?.name ?: "?") + if (me) "  (ty)" else "", 20f, ui.ink).apply { maxLines = 1 },
                        ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                    addView(ui.text(if (max > 0) "$pts" else "–", 22f, ui.ink))
                    addView(ui.text(if (max > 0) " / $max" else "", 14f, ui.inkSoft))
                })
                addView(ui.row().apply {
                    setPadding(ui.px(28f), ui.px(3f), 0, 0)
                    addView(DayDots(requireContext(), week.map { day -> if (day.isAfter(d.today)) -1 else mem?.days?.get(day.toString()) ?: 0 }, todayIdx, ui.dp),
                        LinearLayout.LayoutParams(ui.px(126f), ui.px(16f)))
                    addView(MiniBar(requireContext(), ui.dp, share, PartyRank.of(share.toDouble()).takeIf { it != PartyRank.NONE }?.color ?: 0xFF8A7A66.toInt()),
                        ui.lp(0, ui.px(6f), 1f).apply { leftMargin = ui.px(8f) })
                })
                contentDescription = "${p.names[m] ?: "?"}: $pts z $max bodů"
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = ui.px(6f) })
        }

        if (!p.isRandom && p.code != null) box.addView(ui.row().apply {
            background = ArenaUi.plaque(ui.dp)
            setPadding(ui.px(14f), ui.px(8f), ui.px(14f), ui.px(8f))
            addView(ui.text("🔑 KÓD PARTY: ${p.code}", 20f, ui.cream), ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            addView(ui.text("kopírovat", 15f, 0xFFC9A26B.toInt()))
            setOnClickListener {
                (requireContext().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("kód party", p.code))
                Toast.makeText(requireContext(), "Kód zkopírován", Toast.LENGTH_SHORT).show()
            }
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = ui.px(4f) })

        val ctx = requireContext().applicationContext
        val pausedToday = d.today.toString() in PartySync.paused(ctx)
        box.addView(ui.row().apply {
            setPadding(0, ui.px(10f), 0, 0)
            addView(ui.button(if (pausedToday) "Zrušit pauzu" else "Dnes pauza") {
                if (demo) return@button
                PartySync.togglePause(ctx, d.today); busy { c -> PartySync.sync(c, force = true); null }
            }, ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            addView(View(requireContext()), LinearLayout.LayoutParams(ui.px(8f), 1))
            addView(ui.button("Opustit partu") { if (!demo) leave(p) }, ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        })
        box.addView(note("Den pauzy (nemoc) se ti nepočítá do maxima – parta kvůli tobě nepřijde o truhlu."))
    }

    private fun renderJoin(box: LinearLayout) {
        box.addView(choice("🎲", "NÁHODNÁ PARTA", "Na tento týden s náhodnými hráči. Po vyhodnocení se rozpustí.", 0xFF6E9E3A.toInt()) { joinRandom() })
        box.addView(choice("👥", "PARTA KAMARÁDŮ", "Stálá parta, pozveš až 5 kamarádů kódem.", 0xFF6B4A8A.toInt()) { createFriends() })
        box.addView(choice("🔑", "PŘIPOJIT SE KÓDEM", "Kamarád ti dal kód party.", 0xFF8A6A2E.toInt()) { joinByCode() })
    }

    private fun choice(icon: String, title: String, sub: String, color: Int, go: () -> Unit) = ui.row().apply {
        background = ArenaUi.tile(color, ArenaUi.darker(color, 0.55f), ui.dp)
        setPadding(ui.px(12f), ui.px(10f), ui.px(12f), ui.px(10f))
        addView(ui.text(icon, 28f, ui.cream).apply { setPadding(0, 0, ui.px(10f), 0) })
        addView(ui.column().apply {
            addView(ui.text(title, 20f, ui.cream))
            addView(hint(sub, 0xF2FEFAE0.toInt(), 13.5f))
        }, ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        setOnClickListener { go() }
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = ui.px(8f) }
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

    // ── truhla ──

    private fun openPending() {
        val p = data?.pending?.firstOrNull() ?: return
        val ctx = requireContext().applicationContext
        stage.isClickable = false
        viewLifecycleOwner.lifecycleScope.launch {
            val loot = if (demo) Chest.open(p.rank, Hat.entries.filter { it.inChests }.map { it.id }, Random.Default)
                else withContext(Dispatchers.IO) { PartySync.openChest(ctx, p) }
            if (!isAdded) return@launch
            if (loot == null) { stage.isClickable = true; load(); return@launch }
            stage.performHapticFeedback(cz.uhk.macroflow.common.Haptics.CONFIRM)
            stage.open {
                if (!isAdded) return@open
                val root = requireView() as FrameLayout
                WorkshopMenus.show(root, if (p.isRaid) "Raidová truhla" else p.rank.label, "Týden ${p.weekNo}") { u, b, close ->
                    b.addView(u.text("Jistá odměna", 18f, u.inkSoft))
                    loot.guaranteed.forEach { b.addView(u.text("• ${lineLabel(it)}", 18f, u.ink)) }
                    b.addView(u.spacer(8f))
                    b.addView(u.text("Hod na vzácnost: ${loot.tier.label}", 18f, loot.tier.color).apply { setShadowLayer(0.01f, u.dp, u.dp, 0x66000000) })
                    b.addView(u.text("✦ ${lineLabel(loot.roll)}", 24f, loot.tier.color).apply { setShadowLayer(0.01f, u.dp, u.dp, 0x66000000) })
                    loot.bonus?.let { bl ->
                        b.addView(u.spacer(8f))
                        b.addView(u.text("🎩 Boss ti nechal: ${lineLabel(bl)}", 22f, Chest.Tier.LEGENDARY.color).apply { setShadowLayer(0.01f, u.dp, u.dp, 0x66000000) })
                    }
                    b.addView(u.spacer(8f))
                    b.addView(u.button("Super!") {
                        close(); stage.close(); stage.isClickable = true
                        if (demo) { data = data?.let { Data(it.loggedIn, it.party, it.members, it.myDays, it.pending.drop(1), it.today) }; render() }
                        else load()
                    })
                }
            }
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

    // ── pravidla ──

    private fun showRules() {
        WorkshopMenus.show(requireView() as FrameLayout, "Jak to funguje", "Týden od pondělí do neděle") { u, b, close ->
            fun p(s: String) = b.addView(hint(s, u.ink, 15f).apply { setPadding(0, 0, 0, u.px(8f)) })
            p("Každý den můžeš získat až ${PartyScore.DAY_MAX} bodů – za jídlo, trénink, kroky, vodu a ranní rituál. Spánek je bonus.")
            p("Ukazatel se nabíjí body celé party. Na konci týdne rozhodne, kolik procent maxima jste nabili: " +
                "50 % bronzová, 70 % stříbrná, 85 % zlatá truhla.")
            p("Kdo sám nedá ani ${(PartyEval.MIN_PERSONAL * 100).toInt()} % svého maxima, truhlu nedostane. Den pauzy (nemoc) se do maxima nepočítá.")
            p("V truhle je jistá odměna (Makrobally, léčení, nakopávače) a jeden hod na vzácnost. Šance na legendární klobouk: " +
                "bronz ${pct(PartyRank.BRONZE)}, stříbro ${pct(PartyRank.SILVER)}, zlato ${pct(PartyRank.GOLD)}.")
            p("Raid boss: každý týden jiný, bojuje se u Oltáře vzpomínek v Kryptě pod Městem. Co ukousnete, platí pro celou partu do neděle. " +
                "Když padne, každý, kdo zaútočil, dostane raidovou truhlu.")
            b.addView(u.button("Rozumím") { close() })
        }
    }

    private fun pct(r: PartyRank) = "%.0f %%".format(Chest.probability(r, Chest.Tier.LEGENDARY) * 100)

    private fun note(s: String) = hint(s).apply { setPadding(ui.px(2f), ui.px(4f), 0, ui.px(8f)) }

    // ── debug ──

    private fun demoData(today: LocalDate, myDays: List<Pair<LocalDate, PartyScore.DayPoints>>): Data {
        val week = PartyWeek.days(today)
        val rng = Random(7)
        val names = listOf("demo_me" to "Ty", "a" to "Kuba", "b" to "Terka", "c" to "Ondra", "d" to "Míša")
        val members = names.mapIndexed { i, (id, n) ->
            val days = week.filter { !it.isAfter(today) }.associate { it.toString() to if (id == "demo_me") (myDays.firstOrNull { p -> p.first == it }?.second?.total ?: 0) else rng.nextInt(6, 21) }
            PartyEval.Member(id, n, days, if (i == 4) week[2] else week[0])
        }
        val party = PartyRepository.Party("demo", PartyRepository.FRIENDS, "Ranní smečka", "K7QX2M", PartyWeek.key(today),
            names.map { it.first }, names.toMap(), "demo_me", true)
        return Data(true, party, members, myDays, listOf(PartySync.Pending("demo", PartyWeek.previousKey(today), PartyRank.GOLD)), today)
    }
}
