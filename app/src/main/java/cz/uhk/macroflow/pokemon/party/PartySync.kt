package cz.uhk.macroflow.pokemon.party

import android.content.Context
import cz.uhk.macroflow.data.AppDatabase
import cz.uhk.macroflow.pokemon.cosmetic.Hat
import cz.uhk.macroflow.pokemon.cosmetic.Hats
import cz.uhk.macroflow.pokemon.skills.SkillStore
import cz.uhk.macroflow.pokemon.trainer.Arena
import cz.uhk.macroflow.data.FirebaseRepository
import java.time.LocalDate
import kotlin.random.Random

/**
 * Místní stav party a synchronizace týdne (docs/adr/0173). Hráč je nejvýš v jedné partě.
 *
 *  - Každé otevření aplikace / obrazovky party nahraje body svého týdne (počítají se znovu z místních dat,
 *    takže se dny dopočítají, i když hráč appku pár dní neotevřel).
 *  - Po přelomu týdne se nejdřív dohraje minulý týden (nahrají se celé body), vyhodnotí se truhla a uloží se
 *    k otevření. Náhodná parta se po vyhodnocení opustí – další týden si hráč najde novou.
 */
object PartySync {
    private const val PREFS = "PartyPrefs"
    private const val K_ID = "party_id"
    private const val K_JOINED = "party_joined"
    private const val K_WEEK = "party_week"          // týden posledního nahrání
    private const val K_PAUSE = "party_pause"        // dny pauzy (yyyy-MM-dd)
    private const val K_PENDING = "party_pending"    // truhly k otevření „partyId|týden|RANK“
    private const val K_CLAIMED = "party_claimed"    // otevřené truhly „partyId|týden“
    private const val K_SYNCED_AT = "party_synced_at"
    private const val THROTTLE_MS = 20L * 60 * 1000

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun partyId(ctx: Context): String? = prefs(ctx).getString(K_ID, null)
    fun joined(ctx: Context): LocalDate? = prefs(ctx).getString(K_JOINED, null)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

    fun setParty(ctx: Context, id: String?, today: LocalDate = LocalDate.now()) {
        prefs(ctx).edit().apply {
            if (id == null) { remove(K_ID); remove(K_JOINED); remove(K_WEEK) }
            else { putString(K_ID, id); putString(K_JOINED, today.toString()); putString(K_WEEK, PartyWeek.key(today)) }
        }.apply()
    }

    fun paused(ctx: Context): Set<String> = prefs(ctx).getStringSet(K_PAUSE, emptySet()).orEmpty()
    fun togglePause(ctx: Context, day: LocalDate) {
        val s = paused(ctx).toMutableSet(); if (!s.remove(day.toString())) s += day.toString()
        prefs(ctx).edit().putStringSet(K_PAUSE, s).apply()
    }

    /** Raidová truhla (docs/adr/0175) má týden s příponou, např. „2026-W50R“. */
    const val RAID_SUFFIX = "R"

    data class Pending(val partyId: String, val week: String, val rank: PartyRank) {
        val isRaid get() = week.endsWith(RAID_SUFFIX)
        /** Číslo týdne pro zobrazení. */
        val weekNo get() = week.substringAfter("-W").removeSuffix(RAID_SUFFIX)
    }

    /** Přidá truhlu k otevření, pokud už není čekající ani otevřená. */
    fun addPending(ctx: Context, partyId: String, week: String, rank: PartyRank) {
        val key = "$partyId|$week"
        if (key in claimed(ctx)) return
        val s = prefs(ctx).getStringSet(K_PENDING, emptySet()).orEmpty()
        if (s.any { it.startsWith("$key|") }) return
        prefs(ctx).edit().putStringSet(K_PENDING, s + "$key|${rank.name}").apply()
    }
    fun pending(ctx: Context): List<Pending> = prefs(ctx).getStringSet(K_PENDING, emptySet()).orEmpty().mapNotNull { s ->
        val p = s.split('|'); if (p.size != 3) null else runCatching { Pending(p[0], p[1], PartyRank.valueOf(p[2])) }.getOrNull()
    }.sortedBy { it.week }

    private fun claimed(ctx: Context) = prefs(ctx).getStringSet(K_CLAIMED, emptySet()).orEmpty()

    fun myName(ctx: Context) = Arena.arenaName(ctx, FirebaseRepository.currentUser?.displayName)

    /** Pondělí týdne, v němž je [day], a dny pauzy v něm jako indexy 1–7. */
    private fun pauseIdx(ctx: Context, monday: LocalDate): Set<Int> =
        paused(ctx).mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }
            .map { java.time.temporal.ChronoUnit.DAYS.between(monday, it).toInt() + 1 }.filter { it in 1..7 }.toSet()

    /** Nahraje týden obsahující [day] (body dnů do [day]). Blokující – volat z IO. */
    private suspend fun uploadWeek(ctx: Context, id: String, day: LocalDate) {
        val monday = PartyWeek.monday(day)
        val joined = joined(ctx)?.takeIf { it.isAfter(monday) } ?: monday
        PartyRepository.upload(id, PartyWeek.key(day), myName(ctx), PartyDay.week(ctx, day), monday, joined, pauseIdx(ctx, monday))
    }

    /** Hlavní synchronizace (IO). [force] = bez omezení četnosti. */
    suspend fun sync(ctx: Context, today: LocalDate = LocalDate.now(), force: Boolean = false) {
        val id = partyId(ctx) ?: return
        if (PartyRepository.uid == null) return
        val p = prefs(ctx)
        if (!force && System.currentTimeMillis() - p.getLong(K_SYNCED_AT, 0) < THROTTLE_MS) return
        val week = PartyWeek.key(today)
        val last = p.getString(K_WEEK, week) ?: week
        if (last != week) finishWeek(ctx, id, last)
        if (partyId(ctx) != null) {
            uploadWeek(ctx, id, today)
            p.edit().putString(K_WEEK, week).putLong(K_SYNCED_AT, System.currentTimeMillis()).apply()
        }
    }

    /** Dohraje minulý týden [weekKey], uloží truhlu k otevření a náhodnou partu opustí. */
    private suspend fun finishWeek(ctx: Context, id: String, weekKey: String) {
        val party = runCatching { PartyRepository.get(id) }.getOrNull()
        val monday = mondayOf(weekKey) ?: return
        val sunday = monday.plusDays(6)
        runCatching { uploadWeek(ctx, id, sunday) }
        val uid = PartyRepository.uid ?: return
        val members = runCatching { PartyRepository.members(id, weekKey, monday) }.getOrDefault(emptyList())
        val rank = PartyEval.chestFor(uid, members, monday)
        if (rank != PartyRank.NONE && "$id|$weekKey" !in claimed(ctx)) {
            val s = prefs(ctx).getStringSet(K_PENDING, emptySet()).orEmpty().toMutableSet().apply { add("$id|$weekKey|${rank.name}") }
            prefs(ctx).edit().putStringSet(K_PENDING, s).apply()
        }
        // pauzy se týkají jen dohraného týdne
        prefs(ctx).edit().putStringSet(K_PAUSE, paused(ctx).filter { it > sunday.toString() }.toSet()).apply()
        if (party == null || party.isRandom) {
            runCatching { PartyRepository.leave(id) }
            setParty(ctx, null)
        }
    }

    /** Pondělí z klíče „2026-W50“. */
    fun mondayOf(weekKey: String): LocalDate? = runCatching {
        val (y, w) = weekKey.split("-W").map { it.toInt() }
        LocalDate.of(y, 1, 4).with(java.time.temporal.IsoFields.WEEK_OF_WEEK_BASED_YEAR, w.toLong()).with(java.time.DayOfWeek.MONDAY)
    }.getOrNull()

    /** Otevře truhlu: připíše předměty, mince a případně klobouk. Vrací obsah, nebo null (už otevřená). Blokující. */
    fun openChest(ctx: Context, pending: Pending, rng: Random = Random.Default): Chest.Loot? {
        val key = "${pending.partyId}|${pending.week}"
        if (key in claimed(ctx)) return null
        // v truhle jen cylindr a baret; ostatní klobouky mají vlastní zdroj (docs/adr/0177–0179)
        val unowned = Hat.entries.filter { it.inChests && SkillStore.count(ctx, it.id) <= 0 }.map { it.id }
        val base = Chest.open(pending.rank, unowned, rng) ?: return null
        // raidová truhla: klobouk bosse toho týdne (docs/adr/0179)
        val bossHat = if (!pending.isRaid) null else mondayOf(pending.week.removeSuffix(RAID_SUFFIX))
            ?.let { cz.uhk.macroflow.pokemon.cosmetic.HatDrops.raidHat(cz.uhk.macroflow.pokemon.raid.Raid.bossFor(it)) }
            ?.takeIf { SkillStore.count(ctx, it.id) <= 0 && rng.nextDouble() < cz.uhk.macroflow.pokemon.cosmetic.HatDrops.RAID_CHANCE }
        val loot = base.copy(bonus = bossHat?.let { Chest.Line(it.id, 1) })
        val coins = AppDatabase.getDatabase(ctx).coinDao()
        (loot.guaranteed + loot.roll + listOfNotNull(loot.bonus)).forEach { l ->
            when {
                l.itemId == Chest.COINS -> { coins.addCoins(l.amount); cz.uhk.macroflow.pokemon.daily.DailyTallyStore.coins(ctx, l.amount) }
                Hat.from(l.itemId) != null -> Hats.grant(ctx, Hat.from(l.itemId)!!)
                else -> SkillStore.add(ctx, l.itemId, l.amount)
            }
        }
        prefs(ctx).edit()
            .putStringSet(K_CLAIMED, claimed(ctx) + key)
            .putStringSet(K_PENDING, prefs(ctx).getStringSet(K_PENDING, emptySet()).orEmpty().filterNot { it.startsWith("$key|") }.toSet())
            .apply()
        return loot
    }
}
