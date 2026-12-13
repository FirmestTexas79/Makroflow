package cz.uhk.macroflow.training.rest

import android.content.Context
import android.os.Bundle
import cz.uhk.macroflow.common.AppSettings
import cz.uhk.macroflow.data.AppDatabase
import cz.uhk.macroflow.data.WorkoutSetEntity
import cz.uhk.macroflow.training.QuickWorkout
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Jediný stav pauzy v aplikaci (docs/adr/0186), uložený – přežije zabití aplikace. Okno tréninku, zápis série,
 * mapa Makrosvěta i notifikace jen čtou [status]; +30 s, přeskočit a vibrace platí všude stejně.
 * Pauzu spouští každý zápis série ([WorkoutRepository.log]), maže ji konec tréninku ([clear]).
 */
object RestTimer {

    private const val PREFS = "RestTimer"
    private val lock = Any()

    /** Mění se s každou změnou stavu – UI se podle toho překreslí hned (ne až za vteřinu). */
    private val _version = MutableStateFlow(0L)
    val version: StateFlow<Long> = _version

    private fun prefs(ctx: Context) = ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun state(ctx: Context): RestState? = prefs(ctx).run {
        val at = getLong("set_at", 0L)
        if (at <= 0L) return null
        RestState(at, getString("exercise", "") ?: "", getLong("base", 0L), getLong("extra", 0L),
            getBoolean("skipped", false), getLong("alerted", 0L), getString("label", "") ?: "")
    }

    private fun save(ctx: Context, s: RestState?) {
        prefs(ctx).edit().apply {
            if (s == null) { remove("set_at"); remove("exercise"); remove("base"); remove("extra"); remove("skipped"); remove("alerted"); remove("label") }
            else {
                putLong("set_at", s.setAt); putString("exercise", s.exerciseId); putLong("base", s.baseMs)
                putLong("extra", s.extraMs); putBoolean("skipped", s.skipped); putLong("alerted", s.alertedFor); putString("label", s.setLabel)
            }
        }.commit()
        _version.value = _version.value + 1
        RestNotifier.update(ctx.applicationContext, s, status(ctx))
        runCatching { cz.uhk.macroflow.widget.TrainingWidget.refresh(ctx) }   // docs/adr/0187
    }

    private inline fun mutate(ctx: Context, f: (RestState?) -> RestState?) = synchronized(lock) {
        val old = state(ctx)
        val new = f(old)
        if (new != old) save(ctx, new)
    }

    fun status(ctx: Context, now: Long = System.currentTimeMillis(), overShownMs: Long = RestCore.OVER_SHOWN_MS): RestStatus =
        RestCore.status(state(ctx), now, QuickWorkout.endedAt(ctx), overShownMs)

    /** Debug (adb … --ei debug_rest_left N): pauza minulé série, ze které zbývá [leftMs]. */
    fun debugSeed(ctx: Context, leftMs: Long) {
        val ex = state(ctx)?.exerciseId?.takeIf { it.isNotEmpty() } ?: "bench_press"
        val base = baseMsFor(ctx, ex)
        val now = System.currentTimeMillis()
        mutate(ctx) { RestState(now - base + leftMs, ex, base, setLabel = it?.setLabel ?: "80 kg × 8") }
    }

    fun baseMsFor(ctx: Context, exerciseId: String?) = AppSettings.restSecondsFor(ctx, exerciseId) * 1000L

    fun label(set: WorkoutSetEntity): String {
        val w = set.weightKg
        val kg = if (w <= 0.0) "" else (if (w % 1.0 == 0.0) w.toInt().toString() else String.format(Locale("cs"), "%.1f", w)) + " kg × "
        return "$kg${set.reps}"
    }

    /** Zapsaná série (i z notifikace „Zopakovat“) – nová pauza. */
    fun onSetLogged(ctx: Context, set: WorkoutSetEntity) = mutate(ctx) {
        RestCore.start(it, set.createdAt, set.exerciseId, baseMsFor(ctx, set.exerciseId), System.currentTimeMillis(), label(set))
    }

    /** Smazaná série: byla-li poslední, pauza se vrátí k nejnovější zbylé. */
    suspend fun onSetDeleted(ctx: Context, set: WorkoutSetEntity) {
        if (state(ctx)?.setAt != set.createdAt) return
        val newest = withContext(Dispatchers.IO) { AppDatabase.getDatabase(ctx).workoutDao().lastSet() }
        mutate(ctx) {
            RestCore.afterDelete(it, set.createdAt, newest?.createdAt, newest?.exerciseId, baseMsFor(ctx, newest?.exerciseId),
                System.currentTimeMillis(), newest?.let(::label) ?: "")
        }
    }

    /** Notifikace a budík podle aktuálního stavu (po změně nastavení, při návratu do aplikace). */
    fun refresh(ctx: Context) = RestNotifier.update(ctx.applicationContext, state(ctx), status(ctx), postEnd = false)

    fun plus30(ctx: Context) = mutate(ctx) { RestCore.plus(it, System.currentTimeMillis()) }
    fun skip(ctx: Context) = mutate(ctx) { RestCore.skip(it) }

    /** Konec tréninku – pauza, notifikace i budík pryč. */
    fun clear(ctx: Context) {
        prefs(ctx).edit().remove("session").apply()
        mutate(ctx) { null }
    }

    /** true = volající má vibrovat (konec pauzy ohlásí jen první, kdo ho uvidí). */
    fun claimAlert(ctx: Context): Boolean = synchronized(lock) {
        val (claimed, s) = RestCore.claimAlert(state(ctx), System.currentTimeMillis(), QuickWorkout.endedAt(ctx))
        if (claimed) save(ctx, s)
        claimed
    }

    // ── Rozdělaný trénink – kam vede „Upravit“ z notifikace ───────────────────

    fun rememberSession(ctx: Context, args: Bundle?) {
        val e = prefs(ctx).edit()
        if (args == null) { e.remove("session").apply(); return }
        val parts = listOf(
            args.getString("kind").orEmpty(), args.getString("variant").orEmpty(), args.getString("title").orEmpty(),
            args.getStringArrayList("ids")?.joinToString(",").orEmpty(), args.getString("editKey").orEmpty()
        )
        e.putString("session", parts.joinToString("\u001F")).apply()
    }

    fun sessionArgs(ctx: Context): Bundle? {
        val raw = prefs(ctx).getString("session", null) ?: return null
        val p = raw.split("\u001F")
        if (p.size < 5) return null
        return Bundle().apply {
            if (p[0].isNotEmpty()) putString("kind", p[0])
            if (p[1].isNotEmpty()) putString("variant", p[1])
            if (p[2].isNotEmpty()) putString("title", p[2])
            if (p[3].isNotEmpty()) putStringArrayList("ids", ArrayList(p[3].split(",")))
            if (p[4].isNotEmpty()) putString("editKey", p[4])
        }
    }
}
