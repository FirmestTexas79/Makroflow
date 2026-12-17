package cz.uhk.macroflow.pokemon.bag

import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import cz.uhk.macroflow.data.AppDatabase
import cz.uhk.macroflow.pokemon.CapturedMakromonEntity
import cz.uhk.macroflow.pokemon.EvolutionDialog
import cz.uhk.macroflow.pokemon.MakromonGrowthManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Kapsa a Batoh se stejným chováním v deníku i v samostatné obrazovce Kapsy (docs/adr/0060, 0196):
 * načtení dat, akce s Makromony (tým, parťák, zámek, puštění), použití předmětů, nakopávače s evolucí.
 * Kreslí [cz.uhk.macroflow.pokemon.skills.ui.CollectionPages].
 */
class CollectionHost(
    private val fragment: Fragment,
    private val menuRoot: () -> FrameLayout?,
    private val pocketContainer: () -> LinearLayout?,
    private val bagContainer: () -> LinearLayout?,
    /** Po změně týmu nebo parťáka (hlavní aplikace obnoví lištu s parťákem). */
    private val onTeamChanged: () -> Unit = {},
    /** V deníku je vpravo nahoře křížek knihy – cedule mu uhne. */
    private val closeGap: Boolean = true,
    /** Stránka Makrodexu (deník i samostatná obrazovka, docs/adr/0199). */
    private val dexContainer: () -> LinearLayout? = { null }
) {
    private fun toast(msg: String) = fragment.context?.let { cz.uhk.macroflow.pokemon.skills.ui.GameToast.say(it, msg) }

    fun renderPocket() {
        val ctx = fragment.context?.applicationContext ?: return
        val PA = cz.uhk.macroflow.pokemon.bag.PocketActions
        val SS = cz.uhk.macroflow.pokemon.skills.SkillStore
        fragment.viewLifecycleOwner.lifecycleScope.launch {
            data class P(val mons: List<CapturedMakromonEntity>, val team: List<Int>, val slots: Int, val active: Long)
            val d = withContext(Dispatchers.IO) {
                P(AppDatabase.getDatabase(ctx).capturedMakromonDao().getAllCaught(), SS.team(ctx), SS.state(ctx).teamSlots, PA.activeCaughtDate(ctx))
            }
            if (!fragment.isAdded) return@launch
            // akce běží mimo hlavní vlákno, pak se stránka překreslí
            fun act(block: () -> String?) = fragment.viewLifecycleOwner.lifecycleScope.launch {
                val msg = withContext(Dispatchers.IO) { block() }
                if (!fragment.isAdded) return@launch
                msg?.let { toast(it) }
                onTeamChanged()
                renderPocket()
            }
            cz.uhk.macroflow.pokemon.skills.ui.CollectionPages.pocket(pocketContainer() ?: return@launch, menuRoot() ?: return@launch,
                d.mons, d.team, d.slots, d.active, object : cz.uhk.macroflow.pokemon.skills.ui.CollectionPages.PocketCallbacks {
                    override fun toggleTeam(m: CapturedMakromonEntity) = act {
                        when (val r = PA.toggleTeam(ctx, m, d.mons)) {
                            is cz.uhk.macroflow.pokemon.bag.PocketActions.TeamResult.Added -> "${m.name} je v týmu (${r.size}/${r.slots})."
                            cz.uhk.macroflow.pokemon.bag.PocketActions.TeamResult.Removed -> "${m.name} odešel z týmu."
                            is cz.uhk.macroflow.pokemon.bag.PocketActions.TeamResult.Full ->
                                "Tým je plný (${r.slots}/${r.slots}). Další místo odemkneš ve stromu Chytání."
                        }
                    }.let { }
                    override fun makeActive(m: CapturedMakromonEntity) = act { PA.makeActive(ctx, m); "★ ${m.name} je parťák na liště." }.let { }
                    override fun toggleLock(m: CapturedMakromonEntity) = act { PA.toggleLock(ctx, m); if (m.isLocked) "🔒 ${m.name} zamčen." else "${m.name} odemčen." }.let { }
                    override fun release(m: CapturedMakromonEntity) = act { if (PA.release(ctx, m)) "${m.name} se vrátil do divočiny." else "Zamčeného Makromona pustit nejde." }.let { }
                }, closeGap)
        }
    }

    fun renderBag() {
        val ctx = fragment.context?.applicationContext ?: return
        fragment.viewLifecycleOwner.lifecycleScope.launch {
            val counts = withContext(Dispatchers.IO) { cz.uhk.macroflow.pokemon.skills.SkillStore.counts(ctx) } +
                (if (cz.uhk.macroflow.pokemon.story.MemoryBookStore.hasBook(ctx)) mapOf(cz.uhk.macroflow.pokemon.story.MemoryBook.ITEM_ID to 1) else emptyMap()) +
                (if (cz.uhk.macroflow.pokemon.story.StoryFlags.isSet(ctx, cz.uhk.macroflow.pokemon.story.Masters.INVITE_KEY)) mapOf(cz.uhk.macroflow.pokemon.story.Masters.INVITE_ID to 1) else emptyMap())
            if (!fragment.isAdded) return@launch
            cz.uhk.macroflow.pokemon.skills.ui.CollectionPages.bag(bagContainer() ?: return@launch, menuRoot() ?: return@launch, counts,
                readText = { item -> bagReadText(item.id) },
                onUse = { item ->
                    if (item.id == cz.uhk.macroflow.pokemon.story.MemoryBook.ITEM_ID) menuRoot()?.let { cz.uhk.macroflow.pokemon.story.MemoryBookStore.showBook(it, fragment.viewLifecycleOwner) }
                    if (item.id == cz.uhk.macroflow.pokemon.bag.BagItems.LURE_LAMP) fragment.viewLifecycleOwner.lifecycleScope.launch {
                        val ok = withContext(Dispatchers.IO) { cz.uhk.macroflow.pokemon.bag.PocketActions.useLureLamp(ctx) }
                        if (!fragment.isAdded) return@launch
                        toast(if (ok) "👻 Spooky Plate aktivován!" else "Spooky Plate už je aktivní.")
                        renderBag()
                    }
                    cz.uhk.macroflow.pokemon.boost.RareBoost.from(item.id)?.let { feedBoost(it) }
                }, closeGap = closeGap)
        }
    }

    var dexMode = cz.uhk.macroflow.pokemon.skills.ui.CollectionPages.DexMode.DEX

    fun renderDex() {
        val ctx = fragment.context?.applicationContext ?: return
        fragment.viewLifecycleOwner.lifecycleScope.launch {
            val data = withContext(Dispatchers.IO) {
                val db = AppDatabase.getDatabase(ctx)
                val caught = db.capturedMakromonDao().getAllCaught()
                val defined = cz.uhk.macroflow.pokemon.dex.DexText.dexIds(cz.uhk.macroflow.pokemon.SpawnManager.allEntries.map { it.id })
                val guardians = cz.uhk.macroflow.pokemon.dex.DexText.defeatedGuardians(cz.uhk.macroflow.pokemon.story.StoryFlags.all(ctx))
                val entries = db.makrodexEntryDao().getAllEntries().filter { it.makrodexId in defined }.sortedBy { it.makrodexId }
                val inv = caught.map { it.makromonId }.toSet()
                val shinyCaught = caught.filter { it.isShiny }.map { it.makromonId }.toSet()
                val seen = ctx.getSharedPreferences("GamePrefs", android.content.Context.MODE_PRIVATE)
                    .getStringSet(cz.uhk.macroflow.pokemon.shiny.ShinyDex.SEEN_KEY, emptySet()).orEmpty() + shinyCaught
                cz.uhk.macroflow.pokemon.skills.ui.CollectionPages.DexData(entries,
                    (db.makrodexStatusDao().getUnlockedIds() + inv + guardians).toSet(),
                    caught.groupBy { it.makromonId }.mapValues { it.value.size }, seen, shinyCaught)
            }
            if (!fragment.isAdded) return@launch
            cz.uhk.macroflow.pokemon.skills.ui.CollectionPages.dex(dexContainer() ?: return@launch, menuRoot() ?: return@launch, data, dexMode,
                onMode = { dexMode = it; renderDex() },
                cb = object : cz.uhk.macroflow.pokemon.skills.ui.CollectionPages.DexCallbacks {
                    override fun dossier(e: cz.uhk.macroflow.pokemon.MakrodexEntryEntity, caught: Int): String? {
                        val flags = cz.uhk.macroflow.pokemon.story.StoryFlags.all(fragment.requireContext())
                        val insight = cz.uhk.macroflow.pokemon.story.Insight.level(flags)
                        if (!cz.uhk.macroflow.pokemon.story.Dossiers.visible(insight)) return null
                        return cz.uhk.macroflow.pokemon.story.Insight.render(
                            cz.uhk.macroflow.pokemon.story.Dossiers.text(e.makrodexId, e.displayName, caught), insight)
                    }
                    override fun spirraPaths(show: (String) -> Unit) {
                        fragment.viewLifecycleOwner.lifecycleScope.launch {
                            val text = withContext(Dispatchers.IO) {
                                val sp = cz.uhk.macroflow.pokemon.evolution.SpirraBond.activeSpirra(ctx)
                                cz.uhk.macroflow.pokemon.dex.DexText.spirraPaths(sp, sp?.let { cz.uhk.macroflow.pokemon.evolution.SpirraBond.days(ctx, it.id) })
                            }
                            if (fragment.isAdded) show(text)
                        }
                    }
                    override fun evoTest(e: cz.uhk.macroflow.pokemon.MakrodexEntryEntity): (() -> Unit)? {
                        if (!cz.uhk.macroflow.BuildConfig.DEBUG) return null
                        val profile = MakromonGrowthManager.getProfile(e.makrodexId) ?: return null
                        if (profile.evolutionToId.isEmpty() || e.makrodexId == cz.uhk.macroflow.pokemon.evolution.SpirraEvolution.SPIRRA_ID) return null
                        return {
                            fragment.viewLifecycleOwner.lifecycleScope.launch {
                                val last = withContext(Dispatchers.IO) {
                                    AppDatabase.getDatabase(ctx).capturedMakromonDao().getAllCaught().filter { it.makromonId == e.makrodexId }.maxByOrNull { it.level }
                                } ?: return@launch
                                if (!fragment.isAdded) return@launch
                                val move = MakromonGrowthManager.getNewMoveForLevel(profile.evolutionToId, profile.evolutionLevel)
                                    ?: MakromonGrowthManager.getNewMoveForLevel(profile.evolutionToId, 1)
                                EvolutionDialog(fragment.requireContext(), last.id, e.makrodexId, profile.evolutionToId, move) { renderDex() }.show()
                            }
                        }
                    }
                }, closeGap)
        }
    }

    /** Rare nakopávač (docs/adr/0086): výběr Makromona z Kapsy, použití, případně evoluce. */
    private fun feedBoost(boost: cz.uhk.macroflow.pokemon.boost.RareBoost) {
        val ctx = fragment.context?.applicationContext ?: return
        fragment.viewLifecycleOwner.lifecycleScope.launch {
            val (mons, team) = withContext(Dispatchers.IO) {
                AppDatabase.getDatabase(ctx).capturedMakromonDao().getAllCaught() to cz.uhk.macroflow.pokemon.skills.SkillStore.team(ctx)
            }
            if (!fragment.isAdded) return@launch
            cz.uhk.macroflow.pokemon.skills.ui.CollectionPages.pickMakromon(menuRoot() ?: return@launch, boost, mons, team) { m ->
                fragment.viewLifecycleOwner.lifecycleScope.launch {
                    val result = withContext(Dispatchers.IO) { cz.uhk.macroflow.pokemon.bag.PocketActions.feedBoost(ctx, boost, m) }
                    if (!fragment.isAdded) return@launch
                    when (result) {
                        cz.uhk.macroflow.pokemon.bag.PocketActions.FeedResult.AtMaxLevel -> toast("${m.name} je na maximálním levelu.")
                        cz.uhk.macroflow.pokemon.bag.PocketActions.FeedResult.NoItem -> toast("${boost.label} už nemáš.")
                        is cz.uhk.macroflow.pokemon.bag.PocketActions.FeedResult.Fed -> {
                            toast(if (result.newLevel > result.oldLevel) "⚡ ${m.name} má level ${result.newLevel}!"
                                else "⚡ ${m.name} získal zkušenosti.")
                            renderBag()
                            if (m.makromonId == cz.uhk.macroflow.pokemon.evolution.SpirraEvolution.SPIRRA_ID) {
                                (fragment.activity as? androidx.appcompat.app.AppCompatActivity)?.let { cz.uhk.macroflow.pokemon.evolution.SpirraEvolutionFlow.check(it) }
                            } else if (cz.uhk.macroflow.pokemon.boost.RareBoost.evolutionDue(result.oldLevel, result.newLevel, result.evolveLevel)) {
                                val target = MakromonGrowthManager.getProfile(m.makromonId)?.evolutionToId.orEmpty()
                                if (target.isNotEmpty()) {
                                    val move = MakromonGrowthManager.getNewMoveForLevel(target, result.evolveLevel)
                                        ?: MakromonGrowthManager.getNewMoveForLevel(target, 1)
                                    EvolutionDialog(fragment.requireContext(), m.id, m.makromonId, target, move) { renderBag() }.show()
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    /** Text čitelných předmětů (stejný jako v inventáři). */
    private fun bagReadText(id: String): String {
        return when (id) {
            cz.uhk.macroflow.pokemon.story.SecretGrove.DIARY_ID ->
                cz.uhk.macroflow.pokemon.story.SecretGrove.DIARY_PAGES.joinToString("\n\n") { (title, body) -> "$title\n$body" }
            cz.uhk.macroflow.pokemon.story.Insight.PAGES_ITEM -> {
                val flags = cz.uhk.macroflow.pokemon.story.StoryFlags.all(fragment.requireContext())
                val insight = cz.uhk.macroflow.pokemon.story.Insight.level(flags)
                cz.uhk.macroflow.pokemon.story.Insight.foundPages(flags)
                    .joinToString("\n\n────────\n\n") { cz.uhk.macroflow.pokemon.story.Insight.render(it.text, insight) }
                    .ifEmpty { "Listy jsou prázdné." }
            }
            else -> ""
        }
    }
}
