package cz.uhk.macroflow.common

import android.content.Context
import kotlinx.coroutines.launch

/**
 * Uživatelská nastavení aplikace (SharedPreferences „SettingsPrefs“) – docs/adr/0022.
 * Výchozí hodnoty = chování před zavedením obrazovky Nastavení.
 */
object AppSettings {

    private const val PREFS = "SettingsPrefs"
    private const val K_NOTIFICATIONS = "notifications_enabled"
    private const val K_MUSIC = "music_enabled"
    private const val K_SFX = "sfx_enabled"
    private const val K_COMPANION = "companion_on_screen"
    private const val K_CAMERA_DIARY = "camera_sets_to_diary"

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** Dřívější jediný vypínač zvuku v Makrosvětě – slouží jako výchozí hodnota hudby i efektů. */
    private fun legacySound(ctx: Context) =
        ctx.getSharedPreferences("GamePrefs", Context.MODE_PRIVATE).getBoolean("soundEnabled", true)

    // ── Upozornění ──────────────────────────────────────────────────────────

    fun notificationsEnabled(ctx: Context) = prefs(ctx).getBoolean(K_NOTIFICATIONS, true)
    fun setNotificationsEnabled(ctx: Context, on: Boolean) = prefs(ctx).edit().putBoolean(K_NOTIFICATIONS, on).apply()

    fun isOn(ctx: Context, r: Reminder) = notificationsEnabled(ctx) && prefs(ctx).getBoolean(r.key, true)
    fun reminderSwitch(ctx: Context, r: Reminder) = prefs(ctx).getBoolean(r.key, true)
    fun setReminder(ctx: Context, r: Reminder, on: Boolean) = prefs(ctx).edit().putBoolean(r.key, on).apply()

    fun minutes(ctx: Context, r: Reminder): Int? =
        r.defaultMinutes?.let { prefs(ctx).getInt("${r.key}_minutes", it) }
    fun setMinutes(ctx: Context, r: Reminder, minutes: Int) =
        prefs(ctx).edit().putInt("${r.key}_minutes", minutes).apply()

    // ── Zvuk ────────────────────────────────────────────────────────────────

    fun musicEnabled(ctx: Context) = prefs(ctx).getBoolean(K_MUSIC, legacySound(ctx))
    fun setMusicEnabled(ctx: Context, on: Boolean) = prefs(ctx).edit().putBoolean(K_MUSIC, on).apply()
    fun sfxEnabled(ctx: Context) = prefs(ctx).getBoolean(K_SFX, legacySound(ctx))
    fun setSfxEnabled(ctx: Context, on: Boolean) = prefs(ctx).edit().putBoolean(K_SFX, on).apply()

    // ── Zobrazení ───────────────────────────────────────────────────────────

    /** Parťák (aktivní Makromon) procházející se po spodní liště. */
    fun companionOnScreen(ctx: Context) = prefs(ctx).getBoolean(K_COMPANION, true)
    fun setCompanionOnScreen(ctx: Context, on: Boolean) = prefs(ctx).edit().putBoolean(K_COMPANION, on).apply()

    // ── Trénink ─────────────────────────────────────────────────────────────

    /** Série naměřené kamerou se samy zapíšou do tréninkového deníku (docs/adr/0027). */
    fun cameraToDiary(ctx: Context) = prefs(ctx).getBoolean(K_CAMERA_DIARY, true)
    fun setCameraToDiary(ctx: Context, on: Boolean) = prefs(ctx).edit().putBoolean(K_CAMERA_DIARY, on).apply()

    // ── Posilovna ↔ Makrosvět (docs/adr/0065, bod 5) ─────────────────────────

    /** Osa a kotouče tvé posilovny (docs/adr/0184) – načte se do [GymSetup] při startu a po změně. */
    fun loadGymSetup(ctx: Context) {
        val p = prefs(ctx)
        cz.uhk.macroflow.training.equipment.GymSetup.barKg = p.getFloat("gym_bar_kg", 20f).toDouble()
        p.getString("gym_plates", null)?.split(',')?.mapNotNull { it.toDoubleOrNull() }?.takeIf { it.isNotEmpty() }
            ?.let { cz.uhk.macroflow.training.equipment.GymSetup.plates = it }
    }
    fun saveGymSetup(ctx: Context, barKg: Double, plates: List<Double>) {
        prefs(ctx).edit().putFloat("gym_bar_kg", barKg.toFloat()).putString("gym_plates", plates.joinToString(",")).apply()
        loadGymSetup(ctx)
    }

    /** Během rozdělaného tréninku nezhasínat obrazovku (docs/adr/0184). */
    fun keepAwakeInWorkout(ctx: Context) = prefs(ctx).getBoolean("keep_awake_workout", true)
    fun setKeepAwakeInWorkout(ctx: Context, on: Boolean) = prefs(ctx).edit().putBoolean("keep_awake_workout", on).apply()

    /** Bublina „+2 ⚡ · Skok do Makrosvěta“ po zápisu série. */
    fun gymBubble(ctx: Context) = prefs(ctx).getBoolean("gym_bubble", true)
    fun setGymBubble(ctx: Context, on: Boolean) = prefs(ctx).edit().putBoolean("gym_bubble", on).apply()

    /** Sklenice vody pro widget Voda a dlaždici „+1 voda“ (docs/adr/0187). */
    val GLASS_OPTIONS = listOf(150, 200, 250, 300, 330, 400, 500)
    fun glassMl(ctx: Context) = prefs(ctx).getInt("glass_ml", 250)
    fun setGlassMl(ctx: Context, ml: Int) = prefs(ctx).edit().putInt("glass_ml", ml).apply()

    /** Odpočet pauzy a výzva „Zpět na trénink“ v Makrosvětu. */
    fun restReminder(ctx: Context) = prefs(ctx).getBoolean("rest_reminder", true)
    fun setRestReminder(ctx: Context, on: Boolean) = prefs(ctx).edit().putBoolean("rest_reminder", on).apply()

    /** Délka pauzy mezi sériemi v sekundách; [REST_AUTO] = podle cviku (training/exercises/RestTimes). */
    const val REST_AUTO = 0
    val REST_OPTIONS = listOf(REST_AUTO, 60, 90, 120, 150, 180, 240, 300)
    fun restSeconds(ctx: Context) = prefs(ctx).getInt("rest_seconds", REST_AUTO)
    /** Pauza po sérii cviku [exerciseId]: vlastní u cviku (Atlas), jinak pevná z nastavení, jinak podle cviku. */
    fun restSecondsFor(ctx: Context, exerciseId: String?) =
        cz.uhk.macroflow.training.exercises.RestTimes.resolve(customRest(ctx, exerciseId), restSeconds(ctx), exerciseId)
    fun setRestSeconds(ctx: Context, s: Int) = prefs(ctx).edit().putInt("rest_seconds", s).apply()

    /** Vlastní pauza cviku nastavená v Atlasu (docs/adr/0134); null = žádná. */
    fun customRest(ctx: Context, exerciseId: String?): Int? =
        exerciseId?.let { prefs(ctx).getInt(REST_PREFIX + it, 0).takeIf { s -> s > 0 } }
    fun setCustomRest(ctx: Context, exerciseId: String, seconds: Int?) {
        prefs(ctx).edit().apply {
            if (seconds == null) remove(REST_PREFIX + exerciseId) else putInt(REST_PREFIX + exerciseId, seconds)
        }.apply()
        // do cloudu celý seznam, ať se projeví i smazání (docs/adr/0139)
        val all = customRests(ctx)
        cloud.launch { runCatching { cz.uhk.macroflow.data.FirebaseRepository.uploadRestTimes(all) } }
    }

    private const val REST_PREFIX = "rest_ex_"
    private val cloud = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.IO)

    /** Všechny vlastní pauzy cviků (id cviku → s). */
    fun customRests(ctx: Context): Map<String, Int> =
        prefs(ctx).all.mapNotNull { (k, v) -> if (k.startsWith(REST_PREFIX) && v is Int && v > 0) k.removePrefix(REST_PREFIX) to v else null }.toMap()

    /** Nahradí vlastní pauzy stavem z cloudu (po přihlášení / obnově). */
    fun replaceCustomRests(ctx: Context, rests: Map<String, Int>) {
        val e = prefs(ctx).edit()
        prefs(ctx).all.keys.filter { it.startsWith(REST_PREFIX) }.forEach { e.remove(it) }
        rests.filterValues { it > 0 }.forEach { (id, s) -> e.putInt(REST_PREFIX + id, s) }
        e.apply()
    }

    // ── Hlášení pádů (Firebase Crashlytics) ─────────────────────────────────

    /** Při pádu se odešle anonymní chybový záznam (zásobník volání, model telefonu, verze). Bez osobních údajů, jde vypnout. */
    fun crashReports(ctx: Context) = prefs(ctx).getBoolean("crash_reports", true)
    fun setCrashReports(ctx: Context, on: Boolean) {
        prefs(ctx).edit().putBoolean("crash_reports", on).apply()
        runCatching { com.google.firebase.crashlytics.FirebaseCrashlytics.getInstance().setCrashlyticsCollectionEnabled(on) }
    }
}
