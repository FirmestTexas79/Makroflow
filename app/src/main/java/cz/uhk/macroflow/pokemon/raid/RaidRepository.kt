package cz.uhk.macroflow.pokemon.raid

import android.content.Context
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import cz.uhk.macroflow.pokemon.party.PartyDay
import cz.uhk.macroflow.pokemon.party.PartyRepository
import cz.uhk.macroflow.pokemon.party.PartyRank
import cz.uhk.macroflow.pokemon.party.PartySync
import cz.uhk.macroflow.pokemon.trainer.Trainer
import cz.uhk.macroflow.pokemon.trainer.Trainers
import kotlinx.coroutines.tasks.await
import java.time.LocalDate

/**
 * Raid party ve Firestore (docs/adr/0175): `parties/{pid}/raids/{týden}/m/{uid}` {name, dmg, attempts, updatedAt}.
 * Každý píše jen svůj dokument (pravidla: pokus přesně +1, zranění nejvýš +1000). HP party = max − součet dmg.
 */
object RaidRepository {
    private val db get() = FirebaseFirestore.getInstance()

    data class Entry(val uid: String, val name: String, val dmg: Int, val attempts: Int)

    private fun col(pid: String, week: String) =
        db.collection("parties").document(pid).collection("raids").document(week).collection("m")

    suspend fun entries(pid: String, week: String): List<Entry> = col(pid, week).get().await().documents.map {
        Entry(it.id, it.getString("name") ?: "?", (it.getLong("dmg") ?: 0L).toInt(), (it.getLong("attempts") ?: 0L).toInt())
    }

    /** Zapíše výsledek pokusu (transakce: přičte jednotky a pokus). */
    suspend fun record(pid: String, week: String, name: String, units: Int) {
        val me = PartyRepository.uid ?: return
        val ref = col(pid, week).document(me)
        db.runTransaction { tr ->
            val old = tr.get(ref)
            val dmg = (old.getLong("dmg") ?: 0L).toInt() + units.coerceIn(0, Raid.UNITS_PER_BODY)
            val attempts = (old.getLong("attempts") ?: 0L).toInt() + 1
            tr.set(ref, mapOf("name" to name.take(16), "dmg" to dmg, "attempts" to attempts, "updatedAt" to FieldValue.serverTimestamp()))
        }.await()
    }

    /** Duchové členů party (vedoucí Makromon z jejich ducha v Aréně). */
    suspend fun ghosts(uids: List<String>): List<Trainer> = uids.mapNotNull { uid ->
        runCatching { Trainers.fromMap(uid, db.collection("arena").document(uid).get().await().data)?.let(Trainers::sanitize) }.getOrNull()
    }
}

/** Místní stav raidu: použité pokusy po dnech, vyzvednuté truhly. */
object RaidLocal {
    private fun prefs(ctx: Context) = ctx.getSharedPreferences("RaidPrefs", Context.MODE_PRIVATE)

    fun usedToday(ctx: Context, day: LocalDate = LocalDate.now()) = prefs(ctx).getInt("used_$day", 0)
    fun markUsed(ctx: Context, day: LocalDate = LocalDate.now()) = prefs(ctx).edit().putInt("used_$day", usedToday(ctx, day) + 1).apply()

    /** Trénink dnes: silový odcvičený, nebo aspoň 20 min kardia. Blokující (IO). */
    fun trainedToday(ctx: Context, day: LocalDate = LocalDate.now()): Boolean {
        val i = PartyDay.input(ctx, day)
        return i.strengthDone || i.cardioMinutes >= 20.0
    }

    fun left(ctx: Context, trained: Boolean, day: LocalDate = LocalDate.now()) =
        (Raid.attemptsToday(trained) - usedToday(ctx, day)).coerceAtLeast(0)

    /** Poražený boss → raidová truhla k otevření (jednou za týden a partu). */
    fun grantIfDefeated(ctx: Context, pid: String, week: String, remaining: Int, myAttempts: Int) {
        if (remaining > 0 || myAttempts <= 0) return
        PartySync.addPending(ctx, pid, week + PartySync.RAID_SUFFIX, PartyRank.GOLD)
    }
}
