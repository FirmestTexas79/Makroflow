package cz.uhk.macroflow.data

import android.content.Context
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

/**
 * Stav, který žije jen v telefonu (docs/adr/0209): Výheň, Alchymie, pouto se Spirrou, denní úkoly, taška do gymu…
 * Do cloudu jde jako jeden dokument, aby odhlášení nic nesmazalo bez zálohy. Klíč ke Garminu a nastavení telefonu
 * (WearablePrefs, SettingsPrefs) sem záměrně nepatří – nenahrávají se ani nemažou.
 */
object LocalState {

    val PREFS = listOf(
        "GamePrefs", "UserPrefs", "TrainingPrefs", "QuestPrefs", "HistoryPrefs", "RaidPrefs", "PokemonXpPrefs", "PartyPrefs",
        "Forge", "Alchemy", "SpirraBond", "DailyQuests", "DailyTally", "MakrosvetGate", "GymBagPrefs", "EquipmentPrefs",
        "WorkoutSubstitutes", "NutritionPrefs", "LearningPrefs", "LoopPrefs", "PromoPrefs", "Repairs"
    )
    private const val SEEN = "_seen"
    private const val STAMP_PREFS = "RestTimer"   // smaže se při odhlášení, nezálohuje se
    private const val STAMP = "local_state_uploaded"
    private const val DAY_MS = 24L * 60 * 60 * 1000

    // ── Převod (čistá logika, pokryto testy) ──

    /** Typ se ukládá s hodnotou – SharedPreferences při čtení jiného typu padají. */
    fun encode(all: Map<String, Any?>): JSONObject = JSONObject().apply {
        all.forEach { (k, v) ->
            when (v) {
                is Boolean -> put(k, JSONArray().put("b").put(v))
                is Int -> put(k, JSONArray().put("i").put(v))
                is Long -> put(k, JSONArray().put("l").put(v.toString()))
                is Float -> put(k, JSONArray().put("f").put(v.toString()))
                is String -> put(k, JSONArray().put("s").put(v))
                is Set<*> -> put(k, JSONArray().put("S").put(JSONArray(v.map { it.toString() })))
            }
        }
    }

    fun decode(o: JSONObject): Map<String, Any> = o.keys().asSequence().mapNotNull { k ->
        val a = o.optJSONArray(k) ?: return@mapNotNull null
        val v: Any? = when (a.optString(0)) {
            "b" -> a.getBoolean(1)
            "i" -> a.getInt(1)
            "l" -> a.getString(1).toLongOrNull()
            "f" -> a.getString(1).toFloatOrNull()
            "s" -> a.getString(1)
            "S" -> a.getJSONArray(1).let { s -> (0 until s.length()).map { s.getString(it) }.toSet() }
            else -> null
        }
        v?.let { k to it }
    }.toMap()

    // ── Telefon ──

    fun snapshot(ctx: Context): String = JSONObject().apply {
        PREFS.forEach { n -> put(n, encode(ctx.getSharedPreferences(n, Context.MODE_PRIVATE).all)) }
        put(SEEN, JSONObject().apply { AppDatabase.getDatabase(ctx).seenPokemonDao().getAllSeen().forEach { put(it.pokemonId, it.seenAt.toString()) } })
    }.toString()

    fun restore(ctx: Context, json: String) {
        val root = JSONObject(json)
        PREFS.forEach { n ->
            val values = root.optJSONObject(n)?.let { decode(it) } ?: return@forEach
            ctx.getSharedPreferences(n, Context.MODE_PRIVATE).edit().apply {
                values.forEach { (k, v) ->
                    when (v) {
                        is Boolean -> putBoolean(k, v)
                        is Int -> putInt(k, v)
                        is Long -> putLong(k, v)
                        is Float -> putFloat(k, v)
                        is String -> putString(k, v)
                        is Set<*> -> putStringSet(k, v.map { it.toString() }.toSet())
                    }
                }
            }.commit()
        }
        val dao = AppDatabase.getDatabase(ctx).seenPokemonDao()
        root.optJSONObject(SEEN)?.let { s -> s.keys().forEach { id -> dao.markSeen(cz.uhk.macroflow.pokemon.SeenPokemonEntity(id, s.getString(id).toLongOrNull() ?: 0L)) } }
    }

    /** Smaže účet z telefonu: databázi i všechny osobní preference. */
    fun wipe(ctx: Context) {
        AppDatabase.getDatabase(ctx).clearAllTables()
        (PREFS + STAMP_PREFS).forEach { ctx.getSharedPreferences(it, Context.MODE_PRIVATE).edit().clear().commit() }
    }

    // ── Cloud ──

    /** Průběžná záloha nejvýš jednou denně, ať má i ztracený telefon co obnovit. */
    suspend fun uploadDaily(ctx: Context) {
        if (!FirebaseRepository.isLoggedIn) return
        val p = ctx.getSharedPreferences(STAMP_PREFS, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        if (now - p.getLong(STAMP, 0L) in 0 until DAY_MS) return
        withTimeout(PROBE_MS) { FirebaseRepository.uploadLocalState(snapshot(ctx)) }
        p.edit().putLong(STAMP, now).apply()
    }

    private const val PROBE_MS = 20_000L
    private const val SYNC_MS = 5L * 60 * 1000

    /**
     * Odhlášení (docs/adr/0209): nahrát, teprve po potvrzení serverem odhlásit a smazat. Cokoli selže nebo se nestihne,
     * vyhodí výjimku a v telefonu zůstane všechno i s přihlášením. Firestore bez připojení čeká donekonečna, proto limity.
     */
    suspend fun signOutAndWipe(ctx: Context) {
        check(FirebaseRepository.isLoggedIn) { "nepřihlášen" }
        withTimeout(PROBE_MS) { FirebaseRepository.uploadLocalState(snapshot(ctx)) }
        withTimeout(SYNC_MS) { FirebaseRepository.syncLocalDataToCloud(ctx) }
        FirebaseRepository.signOut()
        wipe(ctx)
    }
}
