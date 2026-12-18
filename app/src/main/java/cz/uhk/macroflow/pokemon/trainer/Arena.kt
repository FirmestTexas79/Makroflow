package cz.uhk.macroflow.pokemon.trainer

import android.content.Context
import cz.uhk.macroflow.pokemon.CapturedMakromonEntity
import cz.uhk.macroflow.pokemon.PokemonLevelCalc
import cz.uhk.macroflow.pokemon.Rarity
import cz.uhk.macroflow.pokemon.species.SpeciesRegistry
import cz.uhk.macroflow.pokemon.wild.MovePool
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Pravidla arény (docs/adr/0076): tvůj tým jako duch, AI trenéři, výběr soupeřů a odměny.
 */
object Arena {

    const val GHOSTS_SHOWN = 6

    /** Tým hráče jako trenér (to, co se nahraje do cloudu jako jeho duch). */
    fun snapshot(id: String, name: String, mons: List<CapturedMakromonEntity>, now: Long): Trainer =
        Trainer(id, name, Trainer.Kind.GHOST, mons.take(Trainers.MAX_TEAM).map {
            TrainerMon(it.makromonId, it.level, it.moveListStr.split(',').map(String::trim).filter(String::isNotEmpty), it.isShiny)
        }, now)

    /** Duchové nejbližší síle hráče (bez jeho vlastního). */
    fun pickGhosts(ghosts: List<Trainer>, myId: String?, myPower: Int, n: Int = GHOSTS_SHOWN): List<Trainer> =
        ghosts.filter { it.id != myId }.sortedBy { abs(it.power - myPower) }.take(n)

    // ── AI trenéři: tři obtížnosti, týmy se mění každý den a rostou s hráčem ──

    private class Template(val key: String, val name: String, val sizeDelta: Int, val levelDelta: Int, val rarities: Set<Rarity>)

    private val TEMPLATES = listOf(
        Template("kardio", "Kája Kardio", -1, -2, setOf(Rarity.COMMON)),
        Template("bencpres", "Béďa Benčpres", 0, 0, setOf(Rarity.COMMON, Rarity.RARE)),
        Template("mrtvytah", "Mistr Mrtvý tah", 1, 2, setOf(Rarity.COMMON, Rarity.RARE, Rarity.EPIC))
    )

    fun aiTrainers(my: List<TrainerMon>, day: Long): List<Trainer> {
        val avg = if (my.isEmpty()) 3 else my.map { it.level }.average().roundToInt()
        val size = my.size.coerceAtLeast(1)
        return TEMPLATES.map { t ->
            val rnd = Random(t.key.hashCode() * 31L + day)
            val level = (avg + t.levelDelta).coerceIn(1, PokemonLevelCalc.MAX_LEVEL)
            val pool = SpeciesRegistry.PLAYABLE.filter { sp -> sp.spawns.any { it.rarity in t.rarities } }.shuffled(rnd)
            val team = pool.take((size + t.sizeDelta).coerceIn(1, Trainers.MAX_TEAM)).map { sp ->
                TrainerMon(sp.id, level, MovePool.wildMoveset(sp.id, level, rnd).map { it.name })
            }
            Trainer("ai:${t.key}", t.name, Trainer.Kind.AI, team)
        }
    }

    // ── Odměny: penízky jen za první výhru nad daným trenérem v daný den ──

    fun coinsForWin(t: Trainer): Int = (5 + t.power / 2).coerceAtMost(40)

    /**
     * Za duchy (a kamarády) se platí nejvýš za tolik výher denně (docs/adr/0200). Aréna nestojí energii,
     * takže bez stropu by mince z duchů převážily všechno, co hráči dá pohyb a jídlo.
     */
    const val GHOST_PAID_MAX = 3
    private const val GHOST_PAID = "arena_ghost_paid"

    /** Kolik penízků by teď dala výhra nad [t] (0 = dnes už vyplaceno nebo strop duchů). Pro kartu soupeře. */
    fun coinsIfWonToday(ctx: Context, t: Trainer, today: LocalDate = LocalDate.now()): Int {
        val p = prefs(ctx)
        if ("$today|${t.id}" in p.getStringSet(PAID, emptySet()).orEmpty()) return 0
        if (t.kind == Trainer.Kind.GHOST && DailyCounter.count(p.getString(GHOST_PAID, null), today) >= GHOST_PAID_MAX) return 0
        return coinsForWin(t)
    }

    /** Kolik vyplacených výher nad duchy dnes už padlo (karta Další dnešní odměny, docs/adr/0205). */
    fun ghostPaidToday(ctx: Context, today: LocalDate = LocalDate.now()): Int = DailyCounter.count(prefs(ctx).getString(GHOST_PAID, null), today)

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("GamePrefs", Context.MODE_PRIVATE)
    private const val WINS = "arena_wins"
    private const val LOSSES = "arena_losses"
    private const val PAID = "arena_paid"
    private const val NAME = "arena_name"

    data class Record(val wins: Int, val losses: Int)

    private val REPORTS = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.IO)

    /** Kód trenéra: 6 znaků odvozených z uid (stejná abeceda jako u výměn), aby šlo vyzvat konkrétního hráče. */
    fun trainerCode(uid: String): String {
        val a = cz.uhk.macroflow.pokemon.trade.Trading.ALPHABET
        var h = uid.fold(1125899906842597L) { acc, c -> 31 * acc + c.code }
        return (1..6).map { val i = ((h ushr 1) % a.length).toInt(); h = h / a.length xor (h shl 7); a[i] }.joinToString("")
    }

    /** Zpráva o souboji proti tvému duchovi. [attackerWon] = vyzyvatel vyhrál. */
    data class Report(val id: String, val attacker: String, val attackerName: String, val attackerWon: Boolean, val at: Long)

    private const val SEEN = "arena_reports_seen"
    fun reportsSeen(ctx: Context) = prefs(ctx).getLong(SEEN, 0L)
    fun markReportsSeen(ctx: Context, at: Long) { if (at > reportsSeen(ctx)) prefs(ctx).edit().putLong(SEEN, at).apply() }

    // ── Kamarádi: hráči vyzvaní kódem, uložení v telefonu (docs/adr/0081) ──

    data class Friend(val uid: String, val name: String)
    private const val FRIENDS = "arena_friends"
    const val FRIENDS_MAX = 20

    fun friends(ctx: Context): List<Friend> = prefs(ctx).getString(FRIENDS, null).orEmpty().lines()
        .mapNotNull { l -> l.split('\t').takeIf { it.size == 2 }?.let { Friend(it[0], it[1]) } }

    private fun saveFriends(ctx: Context, l: List<Friend>) =
        prefs(ctx).edit().putString(FRIENDS, l.joinToString("\n") { "${it.uid}\t${it.name.replace('\t', ' ').replace('\n', ' ')}" }).apply()

    /** Přidá nebo aktualizuje jméno; nejnovější první. */
    fun addFriend(ctx: Context, f: Friend) = saveFriends(ctx, (listOf(f) + friends(ctx).filter { it.uid != f.uid }).take(FRIENDS_MAX))
    fun removeFriend(ctx: Context, uid: String) = saveFriends(ctx, friends(ctx).filter { it.uid != uid })

    // ── Obranný tým: kdo hájí tvého ducha (docs/adr/0082); prázdné = aktuální tým ──

    private const val DEFENSE = "arena_defense"
    fun defense(ctx: Context): List<Int> = prefs(ctx).getString(DEFENSE, null).orEmpty().split(',').mapNotNull { it.trim().toIntOrNull() }
    fun setDefense(ctx: Context, ids: List<Int>) = prefs(ctx).edit().putString(DEFENSE, ids.take(Trainers.MAX_TEAM).joinToString(",")).apply()

    private var latestReport = 0L
    private var latestCheckedAt = 0L

    /** Odznak na tlačítku Arény: jsou zprávy, které jsi ještě neviděl? Dotaz nejvýš jednou za 10 min. */
    suspend fun hasNewReports(ctx: Context): Boolean {
        if (!cz.uhk.macroflow.data.FirebaseRepository.isLoggedIn) return false
        val now = System.currentTimeMillis()
        if (now - latestCheckedAt > 10 * 60_000L) {
            latestCheckedAt = now
            latestReport = runCatching { cz.uhk.macroflow.data.FirebaseRepository.arenaReports().maxOfOrNull { it.at } }.getOrNull() ?: latestReport
        }
        return latestReport > reportsSeen(ctx)
    }

    fun record(ctx: Context): Record = prefs(ctx).let { Record(it.getInt(WINS, 0), it.getInt(LOSSES, 0)) }

    /** Zapíše výsledek; vrátí penízky za výhru (0, pokud už dnes nad tímhle trenérem vyhrál). */
    fun recordResult(ctx: Context, t: Trainer, won: Boolean, today: LocalDate = LocalDate.now(), pay: Boolean = true): Int {
        // zpráva pro majitele ducha (docs/adr/0081): „X porazil tvého ducha“ / „tvůj duch porazil X“
        if (t.kind == Trainer.Kind.GHOST && cz.uhk.macroflow.data.FirebaseRepository.isLoggedIn) REPORTS.launch {
            runCatching { cz.uhk.macroflow.data.FirebaseRepository.reportArenaResult(t.id, arenaName(ctx, cz.uhk.macroflow.data.FirebaseRepository.currentUser?.displayName), won) }
        }
        // Pět Mistrů (docs/adr/0102): výhra nad Mistrem je příznak příběhu
        if (won) cz.uhk.macroflow.pokemon.story.Masters.keyOfTrainer(t.id)?.let { cz.uhk.macroflow.pokemon.story.StoryFlags.set(ctx, cz.uhk.macroflow.pokemon.story.Masters.flag(it)) }
        val p = prefs(ctx)
        if (!won) { p.edit().putInt(LOSSES, p.getInt(LOSSES, 0) + 1).apply(); return 0 }
        val tag = "$today|${t.id}"
        val paid = p.getStringSet(PAID, emptySet()).orEmpty().filter { it.startsWith("$today|") }.toSet()
        val ghostCount = p.getString(GHOST_PAID, null)
        val ghostCapped = t.kind == Trainer.Kind.GHOST && DailyCounter.count(ghostCount, today) >= GHOST_PAID_MAX
        val coins = if (!pay || tag in paid || ghostCapped) 0 else coinsForWin(t)
        val e = p.edit().putInt(WINS, p.getInt(WINS, 0) + 1).putStringSet(PAID, paid + tag)
        if (coins > 0 && t.kind == Trainer.Kind.GHOST) e.putString(GHOST_PAID, DailyCounter.next(ghostCount, today))
        e.apply()
        return coins
    }

    /** Jméno v aréně (vidí ho ostatní hráči) – nikdy ne e-mail. */
    fun arenaName(ctx: Context, fallback: String?): String =
        prefs(ctx).getString(NAME, null) ?: fallback?.substringBefore(' ')?.takeIf { it.isNotBlank() }?.take(Trainers.NAME_MAX) ?: "Trenér"

    fun setArenaName(ctx: Context, name: String) { prefs(ctx).edit().putString(NAME, name.trim().take(Trainers.NAME_MAX)).apply() }
}
