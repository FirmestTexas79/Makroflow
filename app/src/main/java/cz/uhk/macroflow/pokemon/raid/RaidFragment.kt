package cz.uhk.macroflow.pokemon.raid

import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import cz.uhk.macroflow.data.AppDatabase
import cz.uhk.macroflow.data.FirebaseRepository
import cz.uhk.macroflow.pokemon.Makromon
import cz.uhk.macroflow.pokemon.party.MiniBar
import cz.uhk.macroflow.pokemon.party.PartyRepository
import cz.uhk.macroflow.pokemon.party.PartySync
import cz.uhk.macroflow.pokemon.party.PartyWeek
import cz.uhk.macroflow.pokemon.skills.SkillStore
import cz.uhk.macroflow.pokemon.skills.ui.WoodPanelDrawable
import cz.uhk.macroflow.pokemon.skills.ui.WoodUi
import cz.uhk.macroflow.pokemon.skills.ui.WorkshopMenus
import cz.uhk.macroflow.pokemon.status.EffectKind
import cz.uhk.macroflow.pokemon.status.MedItem
import cz.uhk.macroflow.pokemon.status.StatusKind
import cz.uhk.macroflow.pokemon.trainer.Arena
import cz.uhk.macroflow.pokemon.trainer.ArenaUi
import cz.uhk.macroflow.pokemon.trainer.Trainers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

/**
 * Raid party (docs/adr/0175): předsíň s HP party, pokusy a vstupem do boje, pak souboj na výšku. Nahoře [RaidView],
 * dole dřevěný panel s útoky, léky a výměnou. Události z [RaidFight] se přehrávají jedna po druhé.
 */
class RaidFragment : Fragment() {

    /** Debug: smyšlená parta a duchové z trenérů arény, nic se nezapisuje (adb … --es debug_raid demo[:BOSS]). */
    var demo = false
    var demoBoss: RaidBoss? = null

    private lateinit var ui: WoodUi
    private lateinit var stage: RaidView
    private lateinit var panel: LinearLayout
    private lateinit var root: FrameLayout

    private class Lobby(
        val boss: RaidBoss, val pid: String?, val week: String, val partyMax: Int, val partyLeft: Int,
        val entries: List<RaidRepository.Entry>, val team: List<Makromon>, val ghosts: List<Pair<String, Makromon>>,
        val left: Int, val trained: Boolean, val myName: String, val reason: String?
    )

    private var lobby: Lobby? = null
    private var fight: RaidFight? = null
    private var busy = false
    private val meds = HashMap<MedItem, Int>()

    private val back = object : OnBackPressedCallback(false) {
        override fun handleOnBackPressed() {
            if (WorkshopMenus.isOpen(root)) WorkshopMenus.close(root) else askLeave()
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val ctx = requireContext()
        ui = WoodUi(ctx)
        root = FrameLayout(ctx).apply { isClickable = true; setBackgroundColor(0xFF0E0A10.toInt()) }
        val col = ui.column()
        root.addView(col, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        stage = RaidView(ctx).apply { setPadding(0, ui.px(30f), 0, 0) }
        col.addView(stage, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        panel = ui.column().apply {
            background = WoodPanelDrawable(3f * ui.dp)
            isClickable = true
            setPadding(ui.px(14f), ui.px(12f), ui.px(14f), ui.px(10f))
        }
        col.addView(panel, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            leftMargin = ui.px(6f); rightMargin = ui.px(6f); bottomMargin = ui.px(6f); topMargin = -ui.px(10f)
        })
        root.addView(ImageView(ctx).apply {
            background = WoodPanelDrawable(1.5f * ui.dp, parchment = false)
            setImageResource(android.R.drawable.ic_menu_close_clear_cancel); setColorFilter(ui.cream)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            setPadding(ui.px(10f), ui.px(10f), ui.px(10f), ui.px(10f))
            contentDescription = "Zavřít"
            setOnClickListener { if (fight != null) askLeave() else parentFragmentManager.popBackStack() }
        }, FrameLayout.LayoutParams(ui.px(44f), ui.px(44f), Gravity.TOP or Gravity.END).apply { topMargin = ui.px(34f); rightMargin = ui.px(10f) })
        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner, back)
        return root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) { loadLobby() }

    // ── předsíň ──

    private fun loadLobby() {
        val ctx = requireContext().applicationContext
        panel.removeAllViews(); panel.addView(ui.text("Hledám bosse týdne…", 18f, ui.inkSoft))
        viewLifecycleOwner.lifecycleScope.launch {
            val today = LocalDate.now()
            val l = withContext(Dispatchers.IO) { runCatching { buildLobby(ctx, today) }.getOrElse {
                Lobby(demoBoss ?: Raid.bossFor(today), null, PartyWeek.key(today), 1, 1, emptyList(), emptyList(), emptyList(), 0, false, "Ty",
                    "Nepodařilo se načíst raid – zkontroluj připojení.")
            } }
            if (!isAdded) return@launch
            lobby = l
            stage.setup(l.boss, l.team.firstOrNull(), l.ghosts)
            stage.partyMax = l.partyMax; stage.partyLeft = l.partyLeft
            stage.phase = Raid.phase(l.partyLeft, l.partyMax)
            renderLobby(l)
        }
    }

    private suspend fun buildLobby(ctx: android.content.Context, today: LocalDate): Lobby {
        val boss = demoBoss ?: Raid.bossFor(today)
        val week = PartyWeek.key(today)
        val name = Arena.arenaName(ctx, FirebaseRepository.currentUser?.displayName)
        val db = AppDatabase.getDatabase(ctx)
        val ids = (listOfNotNull(SkillStore.activeId(ctx)) + SkillStore.team(ctx)).distinct()
        val mons = ids.mapNotNull { db.capturedMakromonDao().getMakromonById(it) }.take(Trainers.MAX_TEAM)
        var team = Arena.snapshot("me", name, mons, 0).team.map(Trainers::toBattle)
        MedItem.entries.forEach { meds[it] = db.userItemDao().getItemCount(it.id) ?: 0 }
        val trained = runCatching { RaidLocal.trainedToday(ctx, today) }.getOrDefault(false)

        if (demo) {
            val ai = Arena.aiTrainers(Arena.snapshot("me", name, mons, 0).team, today.toEpochDay())
            if (team.isEmpty()) team = ai.last().team.map(Trainers::toBattle)        // emulátor bez týmu
            val names = listOf("Kuba", "Terka", "Ondra", "Míša")
            val ghosts = ai.take(3).mapIndexedNotNull { i, t -> t.team.firstOrNull()?.let { names[i] to Trainers.toBattle(it) } }
            val entries = listOf(RaidRepository.Entry("a", "Kuba", 3400, 7), RaidRepository.Entry("b", "Terka", 2100, 5),
                RaidRepository.Entry("me", name, 900, 2), RaidRepository.Entry("c", "Ondra", 600, 1))
            val max = Raid.maxHp(4)
            return Lobby(boss, "demo", week, max, max - entries.sumOf { it.dmg }, entries, team, ghosts, 3, trained, name, null)
        }
        if (PartyRepository.uid == null) return Lobby(boss, null, week, 1, 1, emptyList(), team, emptyList(), 0, trained, name,
            "Raid je pro partu. Přihlas se (Nastavení → účet) a přidej se k partě v Týdenní výzvě.")
        val pid = PartySync.partyId(ctx) ?: return Lobby(boss, null, week, 1, 1, emptyList(), team, emptyList(), 0, trained, name,
            "Raid je pro partu. Najdi si partu v Týdenní výzvě – boss pak čeká na vás všechny.")
        flushUnsent(ctx)
        val party = PartyRepository.get(pid) ?: return Lobby(boss, null, week, 1, 1, emptyList(), team, emptyList(), 0, trained, name,
            "Parta už neexistuje.")
        val entries = RaidRepository.entries(pid, week)
        val max = Raid.maxHp(party.members.size)
        val left = (max - entries.sumOf { it.dmg }).coerceAtLeast(0)
        val others = party.members.filter { it != PartyRepository.uid }
        val ghosts = RaidRepository.ghosts(others).mapNotNull { t ->
            t.team.firstOrNull()?.let { (party.names[t.id] ?: t.name) to Trainers.toBattle(it) }
        }
        val mine = entries.firstOrNull { it.uid == PartyRepository.uid }
        RaidLocal.grantIfDefeated(ctx, pid, week, left, mine?.attempts ?: 0)
        return Lobby(boss, pid, week, max, left, entries, team, ghosts, RaidLocal.left(ctx, trained, today), trained, name, null)
    }

    private fun renderLobby(l: Lobby) {
        panel.removeAllViews(); back.isEnabled = false
        panel.addView(ui.text("${l.boss.label.uppercase()} · ${l.boss.place}", 24f, ui.ink))
        l.reason?.let { panel.addView(ui.text(it, 16f, ui.inkSoft).apply { setPadding(0, ui.px(6f), 0, ui.px(6f)) }); return }
        val down = l.partyLeft <= 0
        val pct = 100 - l.partyLeft * 100 / l.partyMax.coerceAtLeast(1)
        panel.addView(ui.text(if (down) "Poražen! Raidová truhla čeká v Týdenní výzvě." else "Parta ho zatím ukousala z $pct %. Pokračujte, ubrané HP zůstává.",
            16f, if (down) ui.olive else ui.inkSoft).apply { setPadding(0, ui.px(2f), 0, ui.px(6f)) })
        // kdo kolik ukousal
        if (l.entries.isNotEmpty()) panel.addView(ui.text(l.entries.sortedByDescending { it.dmg }.take(4).joinToString("  ·  ") { "${it.name} ${it.dmg}" },
            15f, ui.inkSoft).apply { setPadding(0, 0, 0, ui.px(6f)) })
        panel.addView(ui.row().apply {
            addView(ui.text("Pokusy dnes: ${l.left}", 20f, ui.ink), ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            addView(ui.text(if (l.trained) "✓ trénink +1" else "trénink = +1 pokus", 15f, if (l.trained) ui.olive else ui.inkSoft))
        })
        val ghostNames = l.ghosts.joinToString(", ") { it.first }
        panel.addView(ui.text(if (l.ghosts.isEmpty()) "Bojuješ sám – duchové party se ukážou, až si členové zahrají Arénu."
            else "S tebou: $ghostNames (duchové party).", 14f, ui.inkSoft).apply { setPadding(0, ui.px(4f), 0, ui.px(8f)) })
        val can = !down && l.left > 0 && l.team.isNotEmpty() && (l.pid != null)
        panel.addView(ui.button(when {
            down -> "Boss je poražen"
            l.team.isEmpty() -> "Nemáš tým"
            l.left <= 0 -> "Dnes už žádný pokus"
            else -> "⚔  VSTOUPIT DO BOJE"
        }, can) { startFight(l) })
        ArenaUi.cascade(panel, ui.dp)
    }

    // ── souboj ──

    private fun startFight(l: Lobby) {
        val ctx = requireContext().applicationContext
        if (!demo) RaidLocal.markUsed(ctx)
        // čerstvý tým (HP na plno) i duchové
        val team = l.team.map { it.copy(currentHp = it.maxHp, moves = it.moves.map { m -> m.copy(pp = m.maxPp) }) }
        val ghosts = l.ghosts.map { (n, m) -> n to m.copy(currentHp = m.maxHp, moves = m.moves.map { mv -> mv.copy(pp = mv.maxPp) }) }
        val f = RaidFight(l.boss, team, l.myName, ghosts, Raid.phase(l.partyLeft, l.partyMax))
        fight = f
        shownHp = IntArray(f.fighters.size) { f.fighters[it].mon.currentHp }; shownDmg = 0; shownRound = 1
        back.isEnabled = true
        stage.setup(l.boss, team.first(), ghosts)
        stage.phase = f.phase
        renderFight()
        say("${l.boss.label} stojí před vámi. Kolo 1 / ${Raid.ROUNDS}.")
    }

    // co ukazují ukazatele: mění se postupně s animacemi, ne hned po spočítání kola
    private var shownHp = IntArray(0)
    private var shownDmg = 0
    private var shownRound = 1

    private lateinit var msg: TextView
    private lateinit var hpBox: LinearLayout
    private lateinit var actions: LinearLayout

    private fun renderFight() {
        panel.removeAllViews()
        hpBox = ui.column(); panel.addView(hpBox)
        msg = ui.text("", 17f, ui.ink).apply { minLines = 2; setPadding(0, ui.px(4f), 0, ui.px(6f)) }
        panel.addView(msg)
        actions = ui.column(); panel.addView(actions)
        refreshHud(); renderActions()
    }

    private fun refreshHud() {
        val f = fight ?: return
        val m = f.me.mon
        val hp = shownHp.getOrElse(0) { m.currentHp }.coerceAtLeast(0)
        val units = Raid.units(shownDmg, f.body.maxHp)
        hpBox.removeAllViews()
        hpBox.addView(ui.row().apply {
            addView(ui.text("${m.name}  Lv ${m.level}" + (f.me.cond.major?.let { "  ${it.tag}" } ?: ""), 19f, ui.ink), ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            addView(ui.text("$hp / ${m.maxHp}", 17f, ui.inkSoft))
        })
        val share = hp / m.maxHp.toFloat()
        hpBox.addView(MiniBar(requireContext(), ui.dp, share, if (share > 0.5f) 0xFF6EC25A.toInt() else if (share > 0.2f) 0xFFF2C94A.toInt() else 0xFFE0503A.toInt()),
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ui.px(7f)).apply { topMargin = ui.px(3f) })
        hpBox.addView(ui.text("Kolo ${shownRound.coerceAtMost(Raid.ROUNDS)} / ${Raid.ROUNDS}  ·  ukousnuto $units / ${Raid.UNITS_PER_BODY}", 14f, ui.inkSoft)
            .apply { setPadding(0, ui.px(3f), 0, 0) })
        // ukazatele nahoře
        stage.partyLeft = ((lobby?.partyLeft ?: 0) - units).coerceAtLeast(0)
        f.fighters.forEachIndexed { i, fi -> stage.allies.getOrNull(i)?.hp = shownHp.getOrElse(i) { fi.mon.currentHp }.coerceAtLeast(0) / fi.mon.maxHp.toFloat() }
    }

    private fun renderActions() {
        val f = fight ?: return
        actions.removeAllViews()
        f.me.mon.moves.chunked(2).forEachIndexed { r, pair ->
            actions.addView(ui.row().apply {
                pair.forEachIndexed { c, mv ->
                    if (c > 0) addView(View(requireContext()), LinearLayout.LayoutParams(ui.px(6f), 1))
                    val idx = r * 2 + c
                    val col = RaidView.typeColor(mv.type)
                    addView(ui.column().apply {
                        background = ArenaUi.tile(ArenaUi.darker(col, 0.62f), ArenaUi.darker(col, 0.38f), ui.dp, 6f)
                        setPadding(ui.px(10f), ui.px(6f), ui.px(10f), ui.px(6f))
                        addView(ui.text(mv.name, 18f, ui.cream))
                        addView(ui.text(if (mv.power > 0) "síla ${mv.power} · PP ${mv.pp}" else "efekt · PP ${mv.pp}", 13f, 0xD0FEFAE0.toInt()))
                        alpha = if (mv.pp > 0) 1f else 0.45f
                        setOnClickListener { if (!busy && mv.pp > 0) act { f.attack(idx) } }
                    }, ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                }
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = ui.px(6f) })
        }
        actions.addView(ui.row().apply {
            addView(ui.button("Léky") { if (!busy) showMeds() }, ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            addView(View(requireContext()), LinearLayout.LayoutParams(ui.px(6f), 1))
            addView(ui.button("Výměna") { if (!busy) showSwitch(false) }, ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            addView(View(requireContext()), LinearLayout.LayoutParams(ui.px(6f), 1))
            addView(ui.button("Odejít") { if (!busy) askLeave() }, ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        })
        actions.alpha = if (busy) 0.5f else 1f
    }

    private fun act(step: () -> List<RaidFight.Ev>) {
        val f = fight ?: return
        if (f.mustSwitch) { showSwitch(true); return }
        busy = true; actions.alpha = 0.5f
        play(step(), 0)
    }

    private fun say(s: String) { if (::msg.isInitialized) msg.text = s }

    private fun nameOf(i: Int): String {
        val f = fight ?: return ""
        if (i == RaidFight.BOSS) return f.boss.label.uppercase()
        val fi = f.fighters[i]
        return if (fi.ghost) "${fi.mon.name} (${fi.owner})" else fi.mon.name
    }

    private fun play(evs: List<RaidFight.Ev>, i: Int) {
        if (!isAdded) return
        refreshHud()
        if (i >= evs.size) { afterTurn(); return }
        val e = evs[i]
        val next = { shown(e); play(evs, i + 1) }
        when (e) {
            is RaidFight.Ev.Text -> { say(e.line); stage.postDelayed(next, 900) }
            is RaidFight.Ev.Hit -> {
                say(if (e.from == RaidFight.BOSS) "${nameOf(e.from)} útočí na ${nameOf(e.to)}: ${e.move.name}!" else "${nameOf(e.from)}: ${e.move.name}!")
                if (e.move.power == 0 && !e.miss) stage.postDelayed(next, 500)
                else stage.hit(e.from, e.to, e.move.type, e.dmg, e.crit, e.miss, e.eff, next)
            }
            is RaidFight.Ev.Aoe -> { say("${fight?.boss?.label?.uppercase()}: ${e.move.name}! Zasáhne celý tým!"); stage.aoe(e.move.type, e.hits, next) }
            is RaidFight.Ev.Charge -> { say(e.line); stage.chargeUp(next) }
            is RaidFight.Ev.Status -> {
                val who = nameOf(e.target)
                say(when {
                    !e.applied -> "$who odolal!"
                    e.kind == EffectKind.BURN -> "$who hoří!"
                    e.kind == EffectKind.POISON -> "$who je otráven!"
                    else -> "$who je zasažen."
                })
                stage.postDelayed(next, 750)
            }
            is RaidFight.Ev.Stat -> {
                val what = if (e.kind == EffectKind.LOWER_ATK || e.kind == EffectKind.RAISE_ATK) "Útok" else "Obrana"
                say(if (e.change == 0) "${nameOf(e.target)}: $what už se nezmění." else "$what ${nameOf(e.target)} ${if (e.change > 0) "stoupá" else "klesá"}!")
                stage.buff(e.target, e.change > 0, next)
            }
            is RaidFight.Ev.Tick -> {
                say("${nameOf(e.target)}: ${if (e.kind == StatusKind.BURN) "popálení" else "jed"} −${e.dmg}")
                stage.tickDamage(e.target, e.dmg, if (e.kind == StatusKind.BURN) 0xFFFF8A2A.toInt() else 0xFFB45AD8.toInt(), next)
            }
            is RaidFight.Ev.Faint -> { say("${nameOf(e.target)} padl!"); stage.faint(e.target, next) }
            is RaidFight.Ev.Switch -> { say("Do boje jde ${e.name}!"); fight?.let { stage.setMe(it.me.mon) }; stage.postDelayed(next, 700) }
            is RaidFight.Ev.Healed -> { say("Použil jsi ${e.item.label}."); stage.buff(0, true, next) }
            is RaidFight.Ev.End -> next()
        }
    }

    /** Po přehrání události posune ukazatele. */
    private fun shown(e: RaidFight.Ev) {
        val f = fight ?: return
        when (e) {
            is RaidFight.Ev.Hit -> if (e.to == RaidFight.BOSS) shownDmg += e.dmg else shownHp[e.to] = e.hpAfter
            is RaidFight.Ev.Aoe -> e.hits.forEach { (t, _, hp) -> shownHp[t] = hp }
            is RaidFight.Ev.Tick -> if (e.target == RaidFight.BOSS) shownDmg += e.dmg else shownHp[e.target] = e.hpAfter
            is RaidFight.Ev.Switch -> shownHp[0] = f.me.mon.currentHp
            else -> Unit
        }
    }

    private fun afterTurn() {
        val f = fight ?: return
        shownHp = IntArray(f.fighters.size) { f.fighters[it].mon.currentHp }; shownDmg = f.damage; shownRound = f.round
        refreshHud()
        stage.charging = f.charging
        f.ended?.let { finish(it); return }
        busy = false
        renderActions()
        if (f.mustSwitch) showSwitch(true) else say("Kolo ${f.round} / ${Raid.ROUNDS}. Co uděláš?")
    }

    private fun showMeds() {
        val f = fight ?: return
        WorkshopMenus.show(root, "Léky", "Léčí stavy aktivního Makromona. Stojí tah.") { u, b, close ->
            val list = MedItem.entries.filter { (meds[it] ?: 0) > 0 }
            if (list.isEmpty()) b.addView(u.text("Nemáš žádné léky.", 17f, u.inkSoft))
            list.forEach { m ->
                val ok = m.helps(f.me.cond)
                b.addView(u.row().apply {
                    addView(u.text("${m.label} ×${meds[m]}", 18f, if (ok) u.ink else u.inkSoft), u.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                    addView(u.button("Použít", ok) {
                        close()
                        meds[m] = (meds[m] ?: 1) - 1
                        if (!demo) { val ctx = requireContext().applicationContext; Thread { AppDatabase.getDatabase(ctx).userItemDao().consumeItem(m.id, 1) }.start() }
                        act { f.useMed(m) }
                    })
                }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = u.px(6f) })
            }
        }
    }

    private fun showSwitch(forced: Boolean) {
        val f = fight ?: return
        WorkshopMenus.show(root, if (forced) "Kdo nastoupí?" else "Výměna", if (forced) "${f.me.mon.name} padl." else "Výměna stojí tah.") { u, b, close ->
            f.team.forEachIndexed { i, m ->
                if (i == f.activeIdx) return@forEachIndexed
                b.addView(u.row().apply {
                    addView(u.text("${m.name}  Lv ${m.level}", 18f, if (m.currentHp > 0) u.ink else u.inkSoft), u.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                    addView(u.text("${m.currentHp.coerceAtLeast(0)}/${m.maxHp}  ", 15f, u.inkSoft))
                    addView(u.button("Do boje", m.currentHp > 0) { close(); busy = true; actions.alpha = 0.5f; play(f.switchTo(i), 0) })
                }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = u.px(6f) })
            }
            if (forced) b.addView(u.button("Odejít z boje") { close(); leaveNow() })
        }
        // vynucená výměna: zavření menu mimo panel ho znovu otevře
        if (forced) root.findViewWithTag<View>(WorkshopMenus.TAG)?.setOnClickListener { }
    }

    private fun askLeave() {
        if (fight == null) { parentFragmentManager.popBackStack(); return }
        WorkshopMenus.show(root, "Odejít z boje?", "Započítá se, co jste zatím ukousli. Pokus se nevrací.") { u, b, close ->
            b.addView(u.button("Odejít") { close(); leaveNow() })
            b.addView(u.spacer(6f))
            b.addView(u.button("Bojovat dál") { close() })
        }
    }

    private fun leaveNow() { val f = fight ?: return; if (!busy) { busy = true; play(f.leave(), 0) } }

    private fun finish(reason: RaidFight.EndReason) {
        val f = fight ?: return
        val l = lobby ?: return
        busy = true; back.isEnabled = false
        val units = f.units
        val ctx = requireContext().applicationContext
        viewLifecycleOwner.lifecycleScope.launch {
            // nejdřív zapsat, ať předsíň po pokusu ukáže nové HP party
            if (!demo && l.pid != null) withContext(Dispatchers.IO) {
                runCatching { RaidRepository.record(l.pid, l.week, l.myName, units) }.onFailure { saveUnsent(ctx, l.pid, l.week, units) }
            }
            if (!isAdded) return@launch
            if (reason == RaidFight.EndReason.BODY_DOWN) { say("${f.boss.label} ustupuje!"); stage.bossDown { result(reason, units) } }
            else result(reason, units)
        }
    }

    private fun result(reason: RaidFight.EndReason, units: Int) {
        if (!isAdded) return
        val l = lobby ?: return
        val pct = units * 100.0 / l.partyMax.coerceAtLeast(1)
        // předsíň se načte hned pod oknem výsledku – zavřít ho jde jakkoli
        fight = null; busy = false
        loadLobby()
        WorkshopMenus.show(root, "Konec pokusu", when (reason) {
            RaidFight.EndReason.BODY_DOWN -> "Zahnali jste ho! Celé tělo bosse."
            RaidFight.EndReason.TEAM_DOWN -> "Tvůj tým padl."
            RaidFight.EndReason.ROUNDS -> "Boss vás po ${Raid.ROUNDS} kolech odhodil."
            RaidFight.EndReason.LEFT -> "Odešel jsi z boje."
        }) { u, b, close ->
            b.addView(u.text("Ukousli jste $units jednotek", 22f, u.ink))
            b.addView(u.text("= %.1f %% HP bosse vaší party".format(pct), 17f, u.inkSoft))
            b.addView(u.spacer(8f))
            b.addView(u.button("Zpět do předsíně") { close() })
        }
    }

    // výsledek, který se nepodařilo zapsat, se zkusí znovu při příští předsíni
    private fun saveUnsent(ctx: android.content.Context, pid: String, week: String, units: Int) =
        ctx.getSharedPreferences("RaidPrefs", android.content.Context.MODE_PRIVATE).edit().putString("unsent", "$pid|$week|$units").apply()

    private suspend fun flushUnsent(ctx: android.content.Context) {
        val p = ctx.getSharedPreferences("RaidPrefs", android.content.Context.MODE_PRIVATE)
        val s = p.getString("unsent", null)?.split('|') ?: return
        if (s.size != 3) { p.edit().remove("unsent").apply(); return }
        val name = Arena.arenaName(ctx, FirebaseRepository.currentUser?.displayName)
        runCatching { RaidRepository.record(s[0], s[1], name, s[2].toInt()) }.onSuccess { p.edit().remove("unsent").apply() }
    }
}
