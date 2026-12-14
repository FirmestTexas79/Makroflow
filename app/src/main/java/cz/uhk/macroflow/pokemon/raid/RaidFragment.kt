package cz.uhk.macroflow.pokemon.raid

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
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
import cz.uhk.macroflow.BuildConfig
import cz.uhk.macroflow.data.AppDatabase
import cz.uhk.macroflow.data.FirebaseRepository
import cz.uhk.macroflow.pokemon.Makromon
import cz.uhk.macroflow.pokemon.evolution.MoveLearning
import cz.uhk.macroflow.pokemon.party.MiniBar
import cz.uhk.macroflow.pokemon.party.PartyRepository
import cz.uhk.macroflow.pokemon.party.PartySync
import cz.uhk.macroflow.pokemon.party.PartyWeek
import cz.uhk.macroflow.pokemon.skills.SkillStore
import cz.uhk.macroflow.pokemon.skills.ui.BevelDrawable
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
 * Raid party (docs/adr/0175): předsíň vzpomínky (HP party, pokusy, kdo kolik ukousal, „?“ s pravidly) a souboj na výšku.
 * Nahoře [RaidView] (jmenovka, HP, boss, karty týmu), dole dřevěný panel: zpráva a příkazy. Do boje se vstupuje jen
 * u Oltáře vzpomínek v Kryptě pod Městem ([atAltar]); z Party jde předsíň jen prohlédnout.
 */
class RaidFragment : Fragment() {

    /** Debug: smyšlená parta a duchové z trenérů arény, nic se nezapisuje (adb … --es debug_raid demo[:BOSS]). */
    var demo = false
    var demoBoss: RaidBoss? = null
    /** Otevřeno u oltáře – jen tady jde vstoupit do vzpomínky. */
    var atAltar = false

    private lateinit var ui: WoodUi
    private lateinit var stage: RaidView
    private lateinit var panel: LinearLayout
    private lateinit var root: FrameLayout

    private class Lobby(
        val boss: RaidBoss, val pid: String?, val week: String, val partyMax: Int, val partyLeft: Int,
        val entries: List<RaidRepository.Entry>, val team: List<Makromon>, val ghosts: List<Pair<String, Makromon>>,
        val left: Int, val trained: Boolean, val myName: String, val reason: String?,
        /** Tajný boss pro hráče bez zvoleného konce: jen tma a šest očí. */
        val veiled: Boolean = false,
        /** Pokusy, které se nepovedlo zapsat do party (proč se HP nehýbe). */
        val unsent: String? = null
    )

    private var lobby: Lobby? = null
    private var fight: RaidFight? = null
    private var busy = false
    /** Vývojářský nástroj: přivolaní specialisté (jen debug build). */
    private var helpers = false
    /** Vývojářský nástroj: jiný boss než ten týdne – jen na zkoušku, nic se nezapisuje (jen debug build). */
    private var devBoss: RaidBoss? = null
    /** Postavičky hráčů do pruhu dole. */
    private val hero by lazy { cz.uhk.macroflow.pokemon.HeroSprite(requireContext()) }
    private val avatars = HashMap<String, android.graphics.Bitmap?>()

    /** Tvoje postavička (s kloboukem), ostatním hráčům a trenérům přidělí klobouk podle jména – ať se dají rozlišit. */
    private fun avatar(owner: String, me: Boolean): android.graphics.Bitmap? = avatars.getOrPut(if (me) "\u0000me" else owner) {
        if (me) hero.portrait() else hero.portrait(listOf(null, *cz.uhk.macroflow.pokemon.cosmetic.Hat.entries.toTypedArray())
            .let { it[(owner.hashCode() and 0x7fffffff) % it.size] })
    }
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
            setPadding(ui.px(20f), ui.px(16f), ui.px(20f), ui.px(16f))
        }
        col.addView(panel, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            leftMargin = ui.px(10f); rightMargin = ui.px(10f); bottomMargin = ui.px(10f); topMargin = -ui.px(4f)
        })
        root.addView(squareButton(android.R.drawable.ic_menu_close_clear_cancel, "Zavřít", 0) { if (fight != null) askLeave() else parentFragmentManager.popBackStack() },
            FrameLayout.LayoutParams(ui.px(44f), ui.px(44f), Gravity.TOP or Gravity.END).apply { topMargin = ui.px(36f); rightMargin = ui.px(10f) })
        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner, back)
        return root
    }

    private fun squareButton(icon: Int, desc: String, @Suppress("SameParameterValue") pad: Int, go: () -> Unit) = ImageView(requireContext()).apply {
        background = WoodPanelDrawable(1.5f * ui.dp, parchment = false)
        setImageResource(icon); setColorFilter(ui.cream)
        scaleType = ImageView.ScaleType.CENTER_INSIDE
        setPadding(ui.px(10f + pad), ui.px(10f + pad), ui.px(10f + pad), ui.px(10f + pad))
        contentDescription = desc
        setOnClickListener { go() }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) { loadLobby() }

    // ── předsíň ──

    private fun loadLobby() {
        val ctx = requireContext().applicationContext
        if (lobby == null) { panel.removeAllViews(); panel.addView(ui.text("Vzpomínka se vynořuje…", 18f, ui.inkSoft)) }
        viewLifecycleOwner.lifecycleScope.launch {
            val today = LocalDate.now()
            val l = withContext(Dispatchers.IO) { runCatching { buildLobby(ctx, today) }.getOrElse {
                Lobby(devBoss ?: demoBoss ?: Raid.bossFor(today), null, PartyWeek.key(today), 1, 1, emptyList(), emptyList(), emptyList(), 0, false, "Ty",
                    "Vzpomínku se nepodařilo načíst – zkontroluj připojení.")
            } }
            if (!isAdded) return@launch
            lobby = l
            showLobbyStage(l)
            renderLobby(l)
        }
    }

    private fun lobbyGhosts(l: Lobby): List<Pair<String, Makromon>> =
        (l.ghosts + if (helpers) Specialists.forBoss(l.boss, (l.team.firstOrNull()?.level ?: 10) + 2) else emptyList()).take(5)

    private fun showLobbyStage(l: Lobby) {
        stage.chips = null
        stage.veiled = l.veiled
        stage.setup(l.boss, listOfNotNull(l.team.firstOrNull()?.let { stage.ally(it, "Ty", true, avatar("Ty", true)) }) +
            lobbyGhosts(l).map { (n, m) -> stage.ally(m, n, false, avatar(n, false)) })
        stage.partyMax = l.partyMax; stage.partyLeft = l.partyLeft
        stage.phase = Raid.phase(l.partyLeft, l.partyMax)
    }

    private suspend fun buildLobby(ctx: Context, today: LocalDate): Lobby {
        val boss = devBoss ?: demoBoss ?: Raid.bossFor(today)
        val week = PartyWeek.key(today)
        val name = Arena.arenaName(ctx, FirebaseRepository.currentUser?.displayName)
        val db = AppDatabase.getDatabase(ctx)
        val ids = (listOfNotNull(SkillStore.activeId(ctx)) + SkillStore.team(ctx)).distinct()
        val mons = ids.mapNotNull { db.capturedMakromonDao().getMakromonById(it) }.take(Trainers.MAX_TEAM)
        var team = Arena.snapshot("me", name, mons, 0).team.map(Trainers::toBattle)
        MedItem.entries.forEach { meds[it] = db.userItemDao().getItemCount(it.id) ?: 0 }
        val trained = runCatching { RaidLocal.trainedToday(ctx, today) }.getOrDefault(false)
        val ending = cz.uhk.macroflow.pokemon.story.Trpitel.ending { cz.uhk.macroflow.pokemon.story.StoryFlags.isSet(ctx, it) } != null
        if (!Raid.canEnter(boss, ending) && devBoss == null && !demo) return Lobby(boss, null, week, 1, 1, emptyList(), team, emptyList(), 0, trained, name,
            Raid.DARKNESS + " Tuhle vzpomínku uneseš, až u Trpitele zvolíš konec.", veiled = true)

        if (demo) {
            val ai = Arena.aiTrainers(Arena.snapshot("me", name, mons, 0).team, today.toEpochDay())
            if (team.isEmpty()) team = ai.last().team.map(Trainers::toBattle)        // emulátor bez týmu
            val names = listOf("Kuba", "Terka", "Ondra", "Míša")
            val ghosts = ai.take(3).mapIndexedNotNull { i, t -> t.team.firstOrNull()?.let { names[i] to Trainers.toBattle(it) } }
            val entries = listOf(RaidRepository.Entry("a", "Kuba", 3400, 7), RaidRepository.Entry("b", "Terka", 2100, 5),
                RaidRepository.Entry("me", name, 900, 2), RaidRepository.Entry("c", "Ondra", 600, 1))
            val max = Raid.maxHp(4)
            return Lobby(boss, "demo", week, max, max - entries.sumOf { it.dmg }, entries, team, ghosts, Raid.attemptsToday(trained), trained, name, null)
        }
        val solo = { why: String -> Lobby(boss, null, week, Raid.maxHp(1), Raid.maxHp(1), emptyList(), team, emptyList(),
            RaidLocal.left(ctx, trained, today), trained, name, why) }
        if (PartyRepository.uid == null) return solo("Vzpomínku sdílí parta. Přihlas se (Nastavení → účet) a přidej se k partě (tlačítko Parta v HUD).")
        val pid = PartySync.partyId(ctx) ?: return solo("Vzpomínku sdílí parta. Najdi si partu (tlačítko Parta v HUD) – boss pak čeká na vás všechny.")
        val (stuck, stuckErr) = flushUnsent(ctx)
        val party = PartyRepository.get(pid) ?: return solo("Parta už neexistuje.")
        val entries = RaidRepository.entries(pid, week)
        val max = Raid.maxHp(party.members.size)
        val left = (max - entries.sumOf { it.dmg }).coerceAtLeast(0)
        val others = party.members.filter { it != PartyRepository.uid }
        val ghosts = RaidRepository.ghosts(others).mapNotNull { t ->
            t.team.firstOrNull()?.let { (party.names[t.id] ?: t.name) to Trainers.toBattle(it) }
        }
        val mine = entries.firstOrNull { it.uid == PartyRepository.uid }
        RaidLocal.grantIfDefeated(ctx, pid, week, left, mine?.attempts ?: 0)
        return Lobby(boss, pid, week, max, left, entries, team, ghosts, RaidLocal.left(ctx, trained, today), trained, name, null,
            unsent = if (stuck > 0) "⚠ $stuck ${if (stuck == 1) "pokus čeká" else "pokusy čekají"} na zápis do party: ${stuckErr?.take(90) ?: "?"}" else null)
    }

    private fun section(title: String) = ui.text(title.uppercase(), 13f, ui.inkSoft).apply {
        letterSpacing = 0.08f; setPadding(0, ui.px(10f), 0, ui.px(4f))
    }

    private fun card() = ui.column().apply {
        background = BevelDrawable.slot(1.5f * ui.dp)
        setPadding(ui.px(14f), ui.px(10f), ui.px(14f), ui.px(10f))
    }

    private fun renderLobby(l: Lobby) {
        panel.removeAllViews(); back.isEnabled = false
        val down = l.partyLeft <= 0 && l.reason == null

        // hlavička: titulek + černé „?“
        panel.addView(ui.row().apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(ui.column().apply {
                addView(ui.text("VZPOMÍNKA TÝDNE", 13f, ui.inkSoft).apply { letterSpacing = 0.08f })
                addView(ui.text(if (l.veiled) "???" else l.boss.place, 24f, ui.ink))
            }, ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            addView(helpButton(), LinearLayout.LayoutParams(ui.px(42f), ui.px(42f)))
        })

        l.unsent?.let { panel.addView(card().apply { addView(ui.text(it, 15f, ui.ink)) }, matchWrap(top = 10f)) }
        l.reason?.let { why ->
            panel.addView(card().apply { addView(ui.text(why, 16f, ui.ink)) }, matchWrap(top = 10f))
        }

        if (l.reason == null) {
            // stav bosse
            val pct = 100 - l.partyLeft * 100 / l.partyMax.coerceAtLeast(1)
            panel.addView(card().apply {
                addView(ui.row().apply {
                    gravity = Gravity.CENTER_VERTICAL
                    addView(ui.text(if (down) "Poražen!" else "Ukousnuto $pct %", 20f, if (down) ui.olive else ui.ink), ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                    addView(ui.text(if (down) "truhla čeká v Partě" else "fáze ${Raid.phase(l.partyLeft, l.partyMax)} / 3", 14f, ui.inkSoft))
                })
                // kdo kolik ukousal
                val best = l.entries.maxOfOrNull { it.dmg }?.coerceAtLeast(1) ?: 1
                if (l.entries.isEmpty()) addView(ui.text("Zatím nikdo nezaútočil. Buď první!", 15f, ui.inkSoft).apply { setPadding(0, ui.px(4f), 0, 0) })
                l.entries.sortedByDescending { it.dmg }.take(4).forEach { e ->
                    addView(ui.row().apply {
                        gravity = Gravity.CENTER_VERTICAL
                        setPadding(0, ui.px(5f), 0, 0)
                        addView(ui.text(e.name, 16f, ui.ink).apply { maxLines = 1 }, LinearLayout.LayoutParams(ui.px(96f), ViewGroup.LayoutParams.WRAP_CONTENT))
                        addView(MiniBar(requireContext(), ui.dp, e.dmg / best.toFloat(), l.boss.light), ui.lp(0, ui.px(7f), 1f).apply { rightMargin = ui.px(10f) })
                        addView(ui.text("${e.dmg}", 16f, ui.ink))
                    })
                }
            }, matchWrap(top = 10f))
        }

        // pokusy
        panel.addView(card().apply {
            addView(ui.row().apply {
                gravity = Gravity.CENTER_VERTICAL
                addView(ui.text("Pokusy dnes", 18f, ui.ink), ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                addView(Pips(requireContext(), l.left, Raid.attemptsToday(l.trained), l.trained, ui.dp), LinearLayout.LayoutParams(ui.px(96f), ui.px(22f)))
            })
            addView(ui.text(if (l.trained) "✓ Dnes jsi trénoval – máš pokus navíc." else "Odcvič trénink (nebo 20 min kardia) a dostaneš pokus navíc.",
                14f, if (l.trained) ui.olive else ui.inkSoft).apply { setPadding(0, ui.px(4f), 0, 0) })
        }, matchWrap(top = 8f))

        // vstup
        val noTeam = l.team.isEmpty()
        val canFight = atAltar || demo
        val partyOk = (l.pid != null && l.reason == null) || helpers
        val can = canFight && partyOk && !down && l.left > 0 && !noTeam
        panel.addView(ui.button(when {
            !canFight -> "Vstup je u Oltáře vzpomínek"
            down -> "Boss je poražen"
            noTeam -> "Nemáš tým"
            l.left <= 0 -> "Dnes už žádný pokus"
            !partyOk -> "Nejdřív parta"
            else -> "⚔  VSTOUPIT DO VZPOMÍNKY"
        }, can) { startFight(l) }, matchWrap(top = 12f))
        if (!canFight) panel.addView(ui.text("Krypta vzpomínek je pod Městem – schody u plotu za domem.", 14f, ui.inkSoft, Gravity.CENTER)
            .apply { setPadding(0, ui.px(6f), 0, 0) })

        // vývojářský nástroj
        if (BuildConfig.DEBUG) panel.addView(ui.text("🧪 Boss na zkoušku: ${(devBoss ?: l.boss).label} ▸ (dev, nic se nezapisuje)", 14f, 0xFF6B4A8A.toInt(), Gravity.CENTER).apply {
            setPadding(0, ui.px(8f), 0, 0)
            setOnClickListener {
                val all = RaidBoss.entries
                devBoss = all[(all.indexOf(devBoss ?: l.boss) + 1) % all.size]
                lobby = null; loadLobby()
            }
        })
        if (BuildConfig.DEBUG) panel.addView(ui.text(if (helpers) "🧪 Trenéři přivoláni – klepni pro odvolání (dev)" else "🧪 Vyvolat trenéry (dev)",
            14f, 0xFF6B4A8A.toInt(), Gravity.CENTER).apply {
            setPadding(0, ui.px(10f), 0, 0)
            setOnClickListener { helpers = !helpers; showLobbyStage(l); renderLobby(l) }
        })
        ArenaUi.cascade(panel, ui.dp)
    }

    private fun matchWrap(top: Float = 0f) = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = ui.px(top) }

    private fun helpButton() = TextView(requireContext()).apply {
        text = "?"; typeface = ui.font; textSize = 24f; setTextColor(ui.cream); gravity = Gravity.CENTER
        background = ArenaUi.tile(0xFF2A2230.toInt(), 0xFF0E0A10.toInt(), ui.dp, 21f)
        contentDescription = "Jak funguje vzpomínka"
        setOnClickListener { showRules() }
    }

    private fun showRules() {
        val b = lobby?.boss ?: Raid.bossFor(LocalDate.now())
        WorkshopMenus.show(root, "Vzpomínky", "Raid party – jak to funguje") { u, box, close ->
            fun item(icon: String, title: String, body: String) {
                box.addView(u.row().apply {
                    gravity = Gravity.TOP
                    addView(u.text(icon, 22f, u.ink).apply { setPadding(0, 0, u.px(10f), 0) }, LinearLayout.LayoutParams(u.px(36f), ViewGroup.LayoutParams.WRAP_CONTENT))
                    addView(u.column().apply {
                        addView(u.text(title, 19f, u.ink))
                        addView(u.text(body, 15f, u.inkSoft))
                    }, u.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = u.px(10f) })
            }
            item("🕯", "Co to je", "Oltář v Kryptě pod Městem tě pošle do vzpomínky Makromona. Každý týden jiné: " +
                "Ignileo v srdci vulkánu, Aquavulp na ledovém vrcholu, Vessan ve staré hospodě. Tento týden ${b.label}.")
            item("❤", "Společné HP", "Každá parta má svou vzpomínku. Co ukousnete, zůstává až do neděle. " +
                "Na 75, 50 a 25 % se boss rozzuří a bije silněji.")
            item("⚔", "Souboj", "Útočíš ty a s tebou duchové party. Když se boss nadechne, příští kolo zasáhne celý tým – " +
                "vyměň Makromona, nebo vydrž. Pokus trvá nejvýš ${Raid.ROUNDS} kol.")
            item("🎯", "Pokusy", "${Raid.DAILY_ATTEMPTS} denně a +${Raid.TRAINING_BONUS}, když ten den trénuješ.")
            item("🎁", "Odměna", "Když boss padne, každý, kdo zaútočil, dostane raidovou truhlu. Když nepadne, nikdo nic. " +
                "Ignileo v ní občas nechá sombrero, Vessan kovbojský klobouk.")
            box.addView(u.button("Rozumím") { close() })
        }
    }

    // ── souboj ──

    private fun startFight(l: Lobby) {
        val ctx = requireContext().applicationContext
        if (!demo) RaidLocal.markUsed(ctx)
        // čerstvý tým (HP na plno) i duchové
        val team = l.team.map { it.copy(currentHp = it.maxHp, moves = it.moves.map { m -> m.copy(pp = m.maxPp) }) }
        val ghosts = lobbyGhosts(l).map { (n, m) -> n to m.copy(currentHp = m.maxHp, moves = m.moves.map { mv -> mv.copy(pp = mv.maxPp) }) }
        val f = RaidFight(l.boss, team, l.myName, ghosts, Raid.phase(l.partyLeft, l.partyMax))
        fight = f
        shownHp = IntArray(f.fighters.size) { f.fighters[it].mon.currentHp }; shownDmg = 0; shownRound = 1
        back.isEnabled = true
        stage.veiled = false
        stage.setup(l.boss, listOf(stage.ally(team.first(), "Ty", true, avatar("Ty", true))) + ghosts.map { (n, m) -> stage.ally(m, n, false, avatar(n, false)) })
        stage.phase = f.phase
        renderFight()
        say("${l.boss.label} stojí před vámi. Co uděláš?")
    }

    // co ukazují ukazatele: mění se postupně s animacemi, ne hned po spočítání kola
    private var shownHp = IntArray(0)
    private var shownDmg = 0
    private var shownRound = 1

    private lateinit var msg: TextView
    private lateinit var actions: LinearLayout

    private fun renderFight() {
        panel.removeAllViews()
        msg = ui.text("", 17f, ui.ink).apply { minLines = 2; maxLines = 3 }
        panel.addView(card().apply { addView(msg) }, matchWrap())
        actions = ui.column()
        panel.addView(actions, matchWrap(top = 12f))
        refreshHud(); renderActions()
    }

    private fun refreshHud() {
        val f = fight ?: return
        val units = Raid.units(shownDmg, f.body.maxHp)
        stage.chips = "KOLO ${shownRound.coerceAtMost(Raid.ROUNDS)} / ${Raid.ROUNDS}" to "UKOUSNUTO $units"
        stage.partyLeft = ((lobby?.partyLeft ?: 0) - units).coerceAtLeast(0)
        f.fighters.forEachIndexed { i, fi ->
            stage.allies.getOrNull(i)?.let { a ->
                a.hp = shownHp.getOrElse(i) { fi.mon.currentHp }.coerceAtLeast(0); a.maxHp = fi.mon.maxHp
                a.status = when (fi.cond.major) { StatusKind.BURN -> "HOŘÍ"; StatusKind.POISON -> "JED"; else -> null }
            }
        }
    }

    private fun renderActions() {
        val f = fight ?: return
        actions.removeAllViews()
        f.me.mon.moves.chunked(2).forEachIndexed { r, pair ->
            actions.addView(ui.row().apply {
                pair.forEachIndexed { c, mv ->
                    if (c > 0) addView(View(requireContext()), LinearLayout.LayoutParams(ui.px(8f), 1))
                    val idx = r * 2 + c
                    val col = RaidView.typeColor(mv.type)
                    addView(ui.column().apply {
                        background = ArenaUi.tile(ArenaUi.darker(col, 0.58f), ArenaUi.darker(col, 0.34f), ui.dp, 6f)
                        setPadding(ui.px(12f), ui.px(7f), ui.px(12f), ui.px(8f))
                        addView(ui.row().apply {
                            gravity = Gravity.CENTER_VERTICAL
                            addView(ui.text(MoveLearning.typeLabel(mv.type), 11f, ui.cream).apply {
                                letterSpacing = 0.06f
                                background = ArenaUi.tile(ArenaUi.darker(col, 0.32f), ArenaUi.darker(col, 0.2f), ui.dp, 3f)
                                setPadding(ui.px(6f), ui.px(1f), ui.px(6f), ui.px(1f))
                            })
                            addView(View(requireContext()), ui.lp(0, 1, 1f))
                            addView(ui.text("PP ${mv.pp}/${mv.maxPp}", 12f, 0xD0FEFAE0.toInt()))
                        })
                        addView(ui.text(mv.label, 19f, ui.cream).apply { maxLines = 1; setPadding(0, ui.px(3f), 0, 0) })
                        alpha = if (mv.pp > 0) 1f else 0.45f
                        contentDescription = "${mv.label}, ${MoveLearning.typeLabel(mv.type)}, PP ${mv.pp}"
                        setOnClickListener { if (!busy && mv.pp > 0) act { f.attack(idx) } }
                    }, ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                }
                if (pair.size == 1) { addView(View(requireContext()), LinearLayout.LayoutParams(ui.px(8f), 1)); addView(View(requireContext()), ui.lp(0, 1, 1f)) }
            }, matchWrap().apply { bottomMargin = ui.px(8f) })
        }
        actions.addView(ui.row().apply {
            addView(ui.button("💊 Léky") { if (!busy) showMeds() }, ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            addView(View(requireContext()), LinearLayout.LayoutParams(ui.px(8f), 1))
            addView(ui.button("⇄ Výměna") { if (!busy) showSwitch(false) }, ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            addView(View(requireContext()), LinearLayout.LayoutParams(ui.px(8f), 1))
            addView(ui.button("Odejít") { if (!busy) askLeave() }, ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        }, matchWrap(top = 2f))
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
        if (i == RaidFight.BOSS) return f.boss.label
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
                say(if (e.from == RaidFight.BOSS) "${nameOf(e.from)} útočí na ${nameOf(e.to)}: ${e.move.label}!" else "${nameOf(e.from)} používá ${e.move.label}!")
                if (e.move.power == 0 && !e.miss) stage.postDelayed(next, 500)
                else stage.hit(e.from, e.to, e.move.type, e.dmg, e.crit, e.miss, e.eff, next)
            }
            is RaidFight.Ev.Aoe -> { say("${fight?.boss?.label}: ${e.move.label}! Zasáhne celý tým!"); stage.aoe(e.move.type, e.hits, next) }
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
                val what = when (e.kind) {
                    EffectKind.LOWER_ATK, EffectKind.RAISE_ATK -> "Útok"
                    EffectKind.LOWER_SPD, EffectKind.RAISE_SPD -> "Rychlost"
                    else -> "Obrana"
                }
                say(if (e.change == 0) "${nameOf(e.target)}: $what už se nezmění." else "$what – ${nameOf(e.target)} ${if (e.change > 0) "stoupá" else "klesá"}!")
                stage.buff(e.target, e.change > 0, next)
            }
            is RaidFight.Ev.Tick -> {
                say("${nameOf(e.target)}: ${if (e.kind == StatusKind.BURN) "popálení" else "jed"} −${e.dmg}")
                stage.tickDamage(e.target, e.dmg, if (e.kind == StatusKind.BURN) 0xFFFF8A2A.toInt() else 0xFFB45AD8.toInt(), next)
            }
            is RaidFight.Ev.Faint -> { say("${nameOf(e.target)} padl!"); stage.faint(e.target, next) }
            is RaidFight.Ev.Switch -> { say("Do boje jde ${e.name}!"); fight?.let { stage.setMe(it.me.mon) }; stage.postDelayed(next, 700) }
            is RaidFight.Ev.Healed -> { say("Použil jsi ${e.item.label}."); stage.buff(0, true, next) }
            is RaidFight.Ev.HealHp -> { say("${nameOf(e.target)} si doplnil ${e.amount} HP."); stage.buff(e.target, true, next) }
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
            is RaidFight.Ev.HealHp -> shownHp[e.target] = e.hpAfter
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
        if (f.mustSwitch) showSwitch(true)
        else say(if (f.charging) "${f.boss.label} se nadechuje! Příští kolo zasáhne celý tým." else "Co uděláš?")
    }

    private fun showMeds() {
        val f = fight ?: return
        WorkshopMenus.show(root, "Léky", "Léčí stavy aktivního Makromona. Stojí tah.") { u, b, close ->
            val list = MedItem.entries.filter { (meds[it] ?: 0) > 0 }
            if (list.isEmpty()) b.addView(u.text("Nemáš žádné léky.", 17f, u.inkSoft))
            list.forEach { m ->
                val ok = m.helps(f.me.cond)
                b.addView(u.row().apply {
                    gravity = Gravity.CENTER_VERTICAL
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
                    gravity = Gravity.CENTER_VERTICAL
                    addView(u.text("${m.name}  Lv ${m.level}", 18f, if (m.currentHp > 0) u.ink else u.inkSoft), u.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                    addView(u.text("${m.currentHp.coerceAtLeast(0)}/${m.maxHp}  ", 15f, u.inkSoft))
                    addView(u.button("Do boje", m.currentHp > 0) { close(); busy = true; actions.alpha = 0.5f; play(f.switchTo(i), 0) })
                }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = u.px(6f) })
            }
            if (forced) b.addView(u.button("Odejít z boje") { close(); leaveNow() })
        }
        // vynucená výměna: klepnutí mimo okno ho nezavře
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
            val note = when {
                demo || devBoss != null -> "🧪 Zkušební boss – do party se nic nezapisuje."
                l.pid == null || l.reason != null -> "Bez party se nic nezapisuje."
                else -> withContext(Dispatchers.IO) {
                    runCatching { RaidRepository.record(l.pid, l.week, l.myName, units) }.fold({ null }, { e ->
                        android.util.Log.w("Raid", "zápis pokusu selhal", e)
                        saveUnsent(ctx, l.pid, l.week, units)
                        "⚠ Zápis do party se nepovedl (${e.message?.take(90) ?: e.javaClass.simpleName}). Zkusím ho znovu při příštím otevření předsíně."
                    })
                }
            }
            if (!isAdded) return@launch
            if (reason == RaidFight.EndReason.BODY_DOWN) { say("${f.boss.label} ustupuje!"); stage.bossDown { result(reason, units, note) } }
            else result(reason, units, note)
        }
    }

    private fun result(reason: RaidFight.EndReason, units: Int, note: String? = null) {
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
            b.addView(u.text("$units", 44f, u.ink, Gravity.CENTER))
            b.addView(u.text("ukousnutých jednotek · %.1f %% HP vzpomínky".format(pct), 16f, u.inkSoft, Gravity.CENTER))
            note?.let { b.addView(u.text(it, 15f, u.ink, Gravity.CENTER).apply { setPadding(0, u.px(8f), 0, 0) }) }
            b.addView(u.spacer(10f))
            b.addView(u.button("Zpět do předsíně") { close() })
        }
    }

    // výsledky, které se nepodařilo zapsat, se zkusí znovu při příští předsíni (každý řádek = jeden pokus; dřív se přepisovaly)
    private fun saveUnsent(ctx: Context, pid: String, week: String, units: Int) {
        val p = ctx.getSharedPreferences("RaidPrefs", Context.MODE_PRIVATE)
        val old = p.getString("unsent", null)?.takeIf { it.isNotBlank() }
        p.edit().putString("unsent", listOfNotNull(old, "$pid|$week|$units").joinToString("\n")).apply()
    }

    /** Pošle čekající pokusy; vrátí, kolik jich pořád čeká (a poslední chybu). */
    private suspend fun flushUnsent(ctx: Context): Pair<Int, String?> {
        val p = ctx.getSharedPreferences("RaidPrefs", Context.MODE_PRIVATE)
        val lines = p.getString("unsent", null)?.lines()?.filter { it.isNotBlank() } ?: return 0 to null
        val name = Arena.arenaName(ctx, FirebaseRepository.currentUser?.displayName)
        var err: String? = null
        val left = lines.filter { line ->
            val s = line.split('|')
            if (s.size != 3 || s[2].toIntOrNull() == null) return@filter false
            runCatching { RaidRepository.record(s[0], s[1], name, s[2].toInt()) }
                .onFailure { e -> android.util.Log.w("Raid", "opakovaný zápis selhal", e); err = e.message ?: e.javaClass.simpleName }
                .isFailure
        }
        p.edit().putString("unsent", left.joinToString("\n")).apply()
        return left.size to err
    }
}

/** Pokusy jako pixelové kosočtverce: plné = zbývá, prázdné = použité, zelený = bonus za trénink. */
private class Pips(ctx: Context, private val left: Int, private val total: Int, private val bonus: Boolean, private val dp: Float) : View(ctx) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    init { contentDescription = "Zbývá $left z $total pokusů" }
    override fun onDraw(c: Canvas) {
        val r = height / 2f - 2 * dp
        val step = r * 2 + 8 * dp
        val used = total - left
        for (i in 0 until total) {
            val x = width - r - 2 * dp - (total - 1 - i) * step; val y = height / 2f
            val path = Path().apply { moveTo(x, y - r); lineTo(x + r, y); lineTo(x, y + r); lineTo(x - r, y); close() }
            p.style = Paint.Style.FILL
            p.color = when { i < used -> 0x22000000; bonus && i == total - 1 -> 0xFF5E9E2A.toInt(); else -> 0xFFE89A2A.toInt() }
            c.drawPath(path, p)
            if (i >= used) { p.color = 0x88FFFFFF.toInt(); c.drawCircle(x - r * 0.3f, y - r * 0.3f, r * 0.22f, p) }
            p.style = Paint.Style.STROKE; p.strokeWidth = 2 * dp; p.color = 0xFF2E1B0E.toInt()
            c.drawPath(path, p)
        }
    }
}
