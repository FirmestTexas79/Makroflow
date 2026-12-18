package cz.uhk.macroflow.pokemon.skills

import android.content.Context
import cz.uhk.macroflow.data.AppDatabase
import cz.uhk.macroflow.data.FirebaseRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Úložiště Archeologie (docs/adr/0123) v user_items (záloha do Firebase jako vše ostatní). Volat mimo hlavní vlákno.
 * `arch_art_<kód>` = kvalita nálezu (0 = nemáš), `arch_pend_<i>` = kód nálezu čekajícího na vykopání,
 * `arch_site_<kód místa>` = naleziště odkryté, `arch_clue_<kód>` = stopa k nalezišti nalezena,
 * `arch_dug_<kód>` = kolik nálezů tu bylo vykopáno, `arch_revived` = Prastarý vzkříšen.
 */
object ArchStore {
    private const val PEND = "arch_pend_"
    /** Počet koupených beden na nálezy (Saria). */
    const val CRATES = "arch_crates"
    private fun artId(a: Artifact) = "arch_art_${a.code}"
    private fun siteId(s: GatherSpot) = "arch_site_${s.code}"
    private fun clueId(s: GatherSpot) = "arch_clue_${s.code}"
    private fun dugId(s: GatherSpot) = "arch_dug_${s.code}"
    const val REVIVED = "arch_revived"
    const val MET = "arch_met"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Vykopané nálezy a jejich kvalita (z mapy všech předmětů). */
    fun finds(all: Map<String, Int>): Map<Artifact, Quality> =
        Artifact.entries.mapNotNull { a -> Quality.fromCode(all[artId(a)] ?: 0)?.let { a to it } }.toMap()

    fun finds(ctx: Context): Map<Artifact, Quality> = finds(SkillStore.counts(ctx))

    /** Čekající nálezy v pořadí slotů. */
    fun pending(ctx: Context): List<Artifact> {
        val all = SkillStore.counts(ctx)
        return (0 until Archaeology.MAX_SLOTS).mapNotNull { Artifact.fromCode(all["$PEND$it"] ?: 0) }
    }

    /** Uloží nové čekající nálezy do volných slotů. */
    fun addPending(ctx: Context, list: List<Artifact>) {
        if (list.isEmpty()) return
        val all = SkillStore.counts(ctx)
        val queue = list.toMutableList()
        for (i in 0 until Archaeology.MAX_SLOTS) {
            if (queue.isEmpty()) break
            if (Artifact.fromCode(all["$PEND$i"] ?: 0) == null) SkillStore.set(ctx, "$PEND$i", queue.removeAt(0).code)
        }
    }

    /** Odebere jeden čekající nález (po vykopání). */
    fun removePending(ctx: Context, a: Artifact): Boolean {
        val all = SkillStore.counts(ctx)
        for (i in 0 until Archaeology.MAX_SLOTS) if ((all["$PEND$i"] ?: 0) == a.code) { SkillStore.set(ctx, "$PEND$i", 0); return true }
        return false
    }

    fun isRevealed(ctx: Context, s: GatherSpot): Boolean = DigSites.index(s) == 0 || SkillStore.count(ctx, siteId(s)) > 0
    fun revealed(ctx: Context): List<GatherSpot> = DigSites.ALL.filter { isRevealed(ctx, it) }
    fun reveal(ctx: Context, s: GatherSpot) = SkillStore.set(ctx, siteId(s), 1)

    fun hasClue(ctx: Context, s: GatherSpot): Boolean = SkillStore.count(ctx, clueId(s)) > 0
    fun dug(ctx: Context, s: GatherSpot): Int = SkillStore.count(ctx, dugId(s))

    /** Naleziště, ke kterému je stopa, ale ještě není odkryté (oblast pro prospektorování). */
    fun prospectTarget(ctx: Context): GatherSpot? {
        backfillClues(ctx)
        return DigSites.ALL.firstOrNull { !isRevealed(ctx, it) && hasClue(ctx, it) }
    }

    /**
     * Stopa do Pralese Prastarého (docs/adr/0153) se dá až od Archeologie lv [AncientJungle.UNLOCK_LEVEL] – dřív by vedla
     * k portálu, který ještě neexistuje. Kdo už má na předchozím nalezišti dost vykopávek (i z doby před aktualizací),
     * dostane stopu dodatečně, jakmile level má.
     */
    fun clueAllowed(ctx: Context, s: GatherSpot): Boolean = s.biome != "ANCIENT_JUNGLE" ||
        SkillStore.state(ctx).level(Skill.ARCHAEOLOGY) >= cz.uhk.macroflow.pokemon.cave.AncientJungle.UNLOCK_LEVEL

    private fun backfillClues(ctx: Context) {
        for ((a, b) in DigSites.ALL.zipWithNext())
            if (!hasClue(ctx, b) && dug(ctx, a) >= Archaeology.CLUE_AFTER && clueAllowed(ctx, b)) SkillStore.set(ctx, clueId(b), 1)
    }

    /**
     * Po vykopání: zapíše kvalitu (nová / lepší), nebo duplikát rozloží na Střepy; započítá vykopávku na nalezišti
     * a po [Archaeology.CLUE_AFTER] vykopávkách odhalí stopu k dalšímu nalezišti. Vrací výsledek a jestli přibyla stopa.
     */
    data class Saved(val outcome: Archaeology.Outcome, val newClue: GatherSpot?, val xp: SkillStore.XpResult)

    fun saveFind(ctx: Context, a: Artifact, q: Quality): Saved {
        val owned = Quality.fromCode(SkillStore.count(ctx, artId(a)))
        val out = Archaeology.outcome(a, q, owned)
        when (out) {
            is Archaeology.Outcome.New -> SkillStore.set(ctx, artId(a), q.code)
            is Archaeology.Outcome.Upgraded -> SkillStore.set(ctx, artId(a), q.code)
            is Archaeology.Outcome.Duplicate -> SkillStore.add(ctx, Resource.DIG_SHARD.itemId, out.shards)
        }
        removePending(ctx, a)
        SkillStore.add(ctx, dugId(a.site), 1)
        var clue: GatherSpot? = null
        DigSites.next(a.site)?.let { n ->
            if (dug(ctx, a.site) >= Archaeology.CLUE_AFTER && !hasClue(ctx, n) && clueAllowed(ctx, n)) { SkillStore.set(ctx, clueId(n), 1); clue = n }
        }
        val st = SkillStore.state(ctx)
        val xp = SkillStore.addXp(ctx, Skill.ARCHAEOLOGY, st.gain(Skill.ARCHAEOLOGY, excavationXp(a, q).toDouble()))
        return Saved(out, clue, xp)
    }

    /** XP za vykopávku: podle vzácnosti a kvality. */
    fun excavationXp(a: Artifact, q: Quality): Int =
        (listOf(40, 80, 160, 320, 700)[a.rarity.ordinal] * when (q) { Quality.PERFECT -> 1.5; Quality.GOOD -> 1.0; Quality.DAMAGED -> 0.6 }).toInt()

    /** Restaurování poškozeného nálezu na „dobrý“ za Střepy. */
    /** Restaurování poškozeného nálezu; platí se Střepy, nebo 🪙 ([withCoins], SariaTrade.coinPrice). */
    fun restore(ctx: Context, a: Artifact, withCoins: Boolean = false): Boolean {
        if (Quality.fromCode(SkillStore.count(ctx, artId(a))) != Quality.DAMAGED) return false
        if (!pay(ctx, a.rarity.restoreShards, withCoins)) return false
        SkillStore.set(ctx, artId(a), Quality.GOOD.code)
        return true
    }

    fun crates(ctx: Context): Int = SkillStore.count(ctx, CRATES).coerceIn(0, Archaeology.CRATE_COSTS.size)

    /** Cena další bedny, nebo null, když jsou všechny koupené. */
    fun nextCrateCost(ctx: Context): Int? = Archaeology.CRATE_COSTS.getOrNull(crates(ctx))

    /** Koupí další bednu (+1 místo pro nález) za Střepy, nebo 🪙. False = všechny koupené nebo chybí na zaplacení. */
    fun buyCrate(ctx: Context, withCoins: Boolean = false): Boolean {
        val cost = nextCrateCost(ctx) ?: return false
        if (!pay(ctx, cost, withCoins)) return false
        SkillStore.set(ctx, CRATES, crates(ctx) + 1)
        return true
    }

    /** Prospektorování: zaplatí Střepy (vrací false, když chybí). */
    fun payProspect(ctx: Context, s: GatherSpot): Boolean {
        val cost = Archaeology.prospectCost(DigSites.index(s))
        return cost <= 0 || SkillStore.consume(ctx, Resource.DIG_SHARD.itemId, cost)
    }

    /** Výměna všech Starých mincí za 🪙. Vrací počet připsaných 🪙. */
    fun exchangeCoins(ctx: Context): Int = sell(ctx, Resource.DIG_COIN, SkillStore.count(ctx, Resource.DIG_COIN.itemId))

    /** Prodej [n] kusů suroviny Sarii (SariaTrade.BUYBACK). Vrací připsané 🪙 (0 = nic se neprodalo). */
    fun sell(ctx: Context, r: Resource, n: Int): Int {
        val each = SariaTrade.price(r)
        if (n <= 0 || each <= 0 || !SkillStore.consume(ctx, r.itemId, n)) return 0
        val coins = AppDatabase.getDatabase(ctx).coinDao()
        // Zlatý závin z hostince (docs/adr/0145): víc mincí z prodeje
        val got = Math.round(n * each * (1.0 + SkillStore.state(ctx).cook.of(cz.uhk.macroflow.pokemon.cooking.Boost.SALE_COINS))).toInt()
        coins.addCoins(got)
        cz.uhk.macroflow.pokemon.daily.DailyTallyStore.coins(ctx, got)
        syncCoins(ctx)
        return got
    }

    fun coinBalance(ctx: Context): Int = AppDatabase.getDatabase(ctx).coinDao().getBalance()?.balance ?: 0

    /** Zaplatí [shards] Střepů, nebo jejich cenu v 🪙. */
    private fun pay(ctx: Context, shards: Int, withCoins: Boolean): Boolean {
        if (!withCoins) return SkillStore.consume(ctx, Resource.DIG_SHARD.itemId, shards)
        if (!AppDatabase.getDatabase(ctx).coinDao().spendCoins(SariaTrade.coinPrice(shards))) return false
        syncCoins(ctx)
        return true
    }

    fun syncCoins(ctx: Context) {
        val coins = AppDatabase.getDatabase(ctx).coinDao()
        if (FirebaseRepository.isLoggedIn) coins.getBalance()?.let { b -> scope.launch { runCatching { FirebaseRepository.uploadCoins(b) } } }
    }

    fun isRevived(ctx: Context) = SkillStore.count(ctx, REVIVED) > 0
}
