package cz.uhk.macroflow.training

import android.content.Context
import cz.uhk.macroflow.data.AppDatabase
import cz.uhk.macroflow.data.GameEventType
import cz.uhk.macroflow.data.GameEvents
import cz.uhk.macroflow.training.body.Muscle
import cz.uhk.macroflow.training.exercises.ExerciseLibrary
import cz.uhk.macroflow.training.body.TrainingMuscles
import cz.uhk.macroflow.training.log.WorkoutTemplates
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Rychlý zápis „Jdu na trénink“ a běžící trénink (docs/adr/0065, body 5 a 6).
 *
 * Jednorázová aktivita na dnešek, mimo týdenní plán. Čas se propisuje do
 * [TrainingTimeManager.getTrainingTimeForToday], takže kontext jídel a notifikace ji berou jako trénink.
 * Potvrzení „Hotovo“ zapíše [GameEventType.WORKOUT_DONE] / [GameEventType.CARDIO_DONE] do `game_events`,
 * odkud si to Makrosvět přečte jako odměnu.
 */
object QuickWorkout {
    const val CARDIO = "CARDIO"
    const val OTHER = "OTHER"
    /** Kardio kratší než tohle se do odměny nepočítá. */
    const val CARDIO_MIN = 15
    /** Zapomenutý trénink po této době přestane běžet. */
    private const val MAX_ACTIVE_MS = 4L * 60 * 60 * 1000

    private const val PREFS = "TrainingPrefs"
    private const val K_DAY = "quick_day"
    private const val K_KIND = "quick_kind"
    private const val K_VARIANT = "quick_variant"
    private const val K_TIME = "quick_time"
    private const val K_STARTED = "quick_started"
    private const val K_FINISHED = "quick_finished"
    private const val K_MUSCLES = "quick_muscles"
    /** Kdy byl trénink naposledy ukončen (Hotovo i Zrušit) – po něm už pauza v Makrosvětu neběží. */
    private const val K_ENDED = "quick_ended"

    /** [kind] = název [WorkoutTemplates.Kind], [CARDIO] nebo [OTHER]. [startedAt] 0 = zatím jen naplánováno. */
    data class Entry(
        val kind: String, val variant: Char?, val time: String, val startedAt: Long, val finishedAt: Long,
        /** Vybrané partie u „Jiného“ tréninku – podle nich se skládají cviky. */
        val muscles: Set<Muscle> = emptySet()
    ) {
        val strength: WorkoutTemplates.Kind? get() = WorkoutTemplates.Kind.entries.firstOrNull { it.name == kind }
        val label: String get() = when {
            kind == CARDIO -> CardioType.of(variant)?.let { "Kardio · ${it.label}" } ?: "Kardio"
            strength != null && variant != null -> WorkoutTemplates.label(WorkoutTemplates.key(strength!!, variant))
            else -> "Jiný trénink"
        }
        fun running(now: Long = System.currentTimeMillis()) = startedAt > 0 && finishedAt == 0L && now - startedAt < MAX_ACTIVE_MS
        fun minutes(now: Long = System.currentTimeMillis()) = ((now - startedAt) / 60_000).toInt().coerceAtLeast(0)
    }

    /** Partie, které trénink [kind] hlavně zatěžuje (pro rozsvícení postavy). */
    fun musclesOf(kind: String): Set<Muscle> = when (kind) {
        CARDIO -> TrainingMuscles.of("run").filterValues { it >= TrainingMuscles.PRIMARY }.keys
        OTHER -> emptySet()
        else -> TrainingMuscles.of(kind.lowercase()).filterValues { it >= TrainingMuscles.PRIMARY }.keys
    }

    /**
     * Šablona, do které se vybrané partie celé vejdou (hlavní 1, vedlejší 0,5 – vyhraje nejlepší pokrytí).
     * Když se nevejdou do žádné (třeba prsa + záda + stehna), je to [OTHER] s cviky podle [exercisesFor].
     * null = nic vybráno.
     */
    fun suggest(selected: Set<Muscle>): String? {
        if (selected.isEmpty()) return null
        val split = WorkoutTemplates.Kind.entries.filter { it != WorkoutTemplates.Kind.FULL }
            .map { k -> k to TrainingMuscles.of(k.planType) }
            .filter { (_, m) -> selected.all { it in m } }
            .maxByOrNull { (_, m) -> selected.sumOf { m.getValue(it) } }
            ?.first?.name
        if (split != null) return split
        // celé tělo (docs/adr/0134): jen když výběr míchá horní a dolní polovinu a celý se do něj vejde
        val full = TrainingMuscles.of(WorkoutTemplates.Kind.FULL.planType)
        val legs = TrainingMuscles.of("legs").filterValues { it >= TrainingMuscles.PRIMARY }.keys
        val mixes = selected.any { it in legs } && selected.any { it !in legs }
        return if (mixes && selected.all { it in full }) WorkoutTemplates.Kind.FULL.name else OTHER
    }

    /**
     * Cviky na vybrané partie: ke každé 2 cviky, kde je hlavní. Přednost mají cviky ze šablon
     * (to, co uživatel v posilovně opravdu dělá), pak jednodušší. Nejvýš [max] cviků.
     */
    fun exercisesFor(selected: Collection<Muscle>, max: Int = 8): List<String> {
        val known = WorkoutTemplates.DEFAULTS.values.flatten().toSet()
        val out = linkedSetOf<String>()
        selected.forEach { m ->
            ExerciseLibrary.ALL.filter { m in it.primary && it.id !in out }
                .sortedWith(compareBy({ it.id !in known }, { it.level }, { it.primary.size }))
                .take(2).forEach { out += it.id }
        }
        return out.take(max)
    }

    /** Výchozí pauza mezi sériemi; skutečnou určuje [cz.uhk.macroflow.common.AppSettings.restSecondsFor] (nastavení, cvik, Atlas). */
    const val REST_MS = 3L * 60 * 1000

    /** Po poslední sérii se do tréninku počítá nejvýš tolik (protažení, sprcha už ne). */
    const val AFTER_LAST_SET_MS = 10L * 60 * 1000

    /** Konec tréninku: teď, ale nejpozději [AFTER_LAST_SET_MS] po poslední sérii. Bez sérií = teď. */
    fun endOf(now: Long, lastSetAt: Long?): Long =
        if (lastSetAt == null || lastSetAt <= 0L || lastSetAt > now) now else minOf(now, lastSetAt + AFTER_LAST_SET_MS)
    /** Aktivní trénink = série za posledních 45 min (docs/adr/0065, bod 5). */
    const val ACTIVE_WINDOW_MS = 45L * 60 * 1000

    /**
     * Kolik zbývá z pauzy po sérii zapsané v [lastSetAt] (ms, ≤ 0 = pauza skončila).
     * null = žádný aktivní trénink: žádná série za posledních 45 min, nebo byl trénink po poslední
     * sérii ukončen ([endedAt], Hotovo / Zrušit).
     */
    fun restLeft(lastSetAt: Long, now: Long, extraMs: Long = 0, endedAt: Long = 0, restMs: Long = REST_MS): Long? {
        if (lastSetAt <= 0 || now < lastSetAt || now - lastSetAt > ACTIVE_WINDOW_MS) return null
        if (endedAt >= lastSetAt) return null
        return lastSetAt + restMs + extraMs - now
    }

    fun endedAt(ctx: Context): Long = prefs(ctx).getLong(K_ENDED, 0)

    /** Označí konec tréninku (zastaví pauzu v Makrosvětu), aniž by existoval záznam rychlého tréninku. */
    fun markEnded(ctx: Context) {
        prefs(ctx).edit().putLong(K_ENDED, System.currentTimeMillis()).commit()
        cz.uhk.macroflow.training.rest.RestTimer.clear(ctx)
    }

    private fun prefs(ctx: Context) = ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private fun today() = LocalDate.now().toString()

    fun today(ctx: Context): Entry? = prefs(ctx).run {
        if (getString(K_DAY, null) != today()) return null
        Entry(
            kind = getString(K_KIND, OTHER) ?: OTHER,
            variant = getString(K_VARIANT, null)?.singleOrNull(),
            time = getString(K_TIME, null) ?: return null,
            startedAt = getLong(K_STARTED, 0),
            finishedAt = getLong(K_FINISHED, 0),
            muscles = getString(K_MUSCLES, "").orEmpty().split(',').mapNotNull { n -> Muscle.entries.firstOrNull { it.name == n } }.toSet()
        )
    }

    fun active(ctx: Context): Entry? = today(ctx)?.takeIf { it.running() }

    /** Druh kardia v rychlém zápisu (kód se ukládá místo varianty A/B); MET z Compendia of Physical Activities. */
    enum class CardioType(val code: Char, val label: String, val met: Double) {
        RUN('R', "Běh", 8.0), BIKE('B', "Kolo", 7.5), ROPE('J', "Švihadlo", 11.8), STAIRS('S', "Schody", 9.0),
        SWIM('P', "Plavání", 6.0), OTHER('O', "Jiné", 6.0);
        companion object { fun of(code: Char?) = entries.firstOrNull { it.code == code } }
    }

    /** Délka pro energetický model: hotový trénink skutečnou délkou (10–180 min), naplánovaný / běžící [planned] min. */
    private fun modelMinutes(e: Entry, planned: Double) =
        if (e.finishedAt > 0 && e.startedAt > 0) ((e.finishedAt - e.startedAt) / 60_000.0).coerceIn(10.0, 180.0) else planned

    /** Silový rychlý trénink pro energetický model („Jiný“ = MET 3,5, spodní odhad posilování); co přebíjí plán řeší ActualTraining. */
    fun strengthForModel(e: Entry?): cz.uhk.macroflow.energy.Exercise.Strength? {
        if (e == null || e.kind == CARDIO) return null
        val kind = e.strength?.let { cz.uhk.macroflow.energy.StrengthKind.from(it.planType) } ?: cz.uhk.macroflow.energy.StrengthKind.PUSH
        return cz.uhk.macroflow.energy.Exercise.Strength(kind, modelMinutes(e, cz.uhk.macroflow.energy.EnergyModel.DEFAULT_STRENGTH_MINUTES))
    }

    const val CARDIO_PLANNED_MIN = 30.0

    /** Rychlé kardio pro energetický model podle druhu (bez druhu = „Jiné“). */
    fun cardioForModel(e: Entry?): cz.uhk.macroflow.energy.Exercise? {
        if (e == null || e.kind != CARDIO) return null
        val type = CardioType.of(e.variant) ?: CardioType.OTHER
        return cz.uhk.macroflow.energy.Exercise.Met(type.met, modelMinutes(e, CARDIO_PLANNED_MIN))
    }

    private fun save(ctx: Context, kind: String, variant: Char?, time: String, startedAt: Long, muscles: Set<Muscle>) =
        prefs(ctx).edit()
            .putString(K_MUSCLES, muscles.joinToString(",") { it.name })
            .putString(K_DAY, today()).putString(K_KIND, kind).putString(K_VARIANT, variant?.toString())
            .putString(K_TIME, time).putLong(K_STARTED, startedAt).putLong(K_FINISHED, 0)
            .apply()

    /** „Za 15 min“ / „Vlastní čas“: jen naplánuje na dnešek. */
    fun plan(ctx: Context, kind: String, variant: Char?, time: String, muscles: Set<Muscle> = emptySet()) =
        save(ctx, kind, variant, time, 0, muscles)

    /** „Teď“: trénink rovnou běží. */
    fun start(ctx: Context, kind: String, variant: Char?, muscles: Set<Muscle> = emptySet()) {
        val now = System.currentTimeMillis()
        save(ctx, kind, variant, SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(now)), now, muscles)
    }

    /**
     * Trénink podle šablony z Plánu ukončený „Dokončit trénink“ bez rychlého zápisu (docs/adr/0140): zapíše
     * [GameEventType.WORKOUT_DONE], aby o něm věděl Makrosvět (bonus k útoku a chytání, výdrž, Mistři). Nejvýš
     * jednou za den – druhý trénink téhož dne už odměnu nepřidá. Vrací true, když se událost zapsala.
     */
    suspend fun recordTemplateWorkout(ctx: Context, kind: String): Boolean = withContext(Dispatchers.IO) {
        val db = AppDatabase.getDatabase(ctx)
        if (db.gameEventDao().countOnDate(GameEventType.WORKOUT_DONE.name, today()) > 0) return@withContext false
        GameEvents.record(db, GameEventType.WORKOUT_DONE, payload = kind)
        true
    }

    /**
     * Ukončí běžící trénink. [done] = potvrzené „Hotovo“, zapíše odměnu (kardio až od [CARDIO_MIN] minut).
     * Vrací délku v minutách. Zrušení ([done] = false) zápis na dnešek smaže.
     */
    suspend fun finish(ctx: Context, done: Boolean): Int {
        val e = today(ctx) ?: return 0
        val now = System.currentTimeMillis()
        if (!done) { prefs(ctx).edit().remove(K_DAY).putLong(K_ENDED, now).commit(); cz.uhk.macroflow.training.rest.RestTimer.clear(ctx); return e.minutes() }
        val db = AppDatabase.getDatabase(ctx)
        // posilování skončilo poslední sérií (+ chvíle) – pozdní „Hotovo“ nesmí natáhnout délku ani výdej v modelu
        val lastSet = if (e.kind == CARDIO) null
            else withContext(Dispatchers.IO) { db.workoutDao().lastSetAt(today()) }?.takeIf { it >= e.startedAt }
        val end = endOf(now, lastSet)
        val minutes = e.minutes(end)
        prefs(ctx).edit().putLong(K_FINISHED, end).putLong(K_ENDED, now).commit()
        cz.uhk.macroflow.training.rest.RestTimer.clear(ctx)
        when {
            e.kind != CARDIO -> GameEvents.record(db, GameEventType.WORKOUT_DONE, payload = e.kind)
            minutes >= CARDIO_MIN -> GameEvents.record(db, GameEventType.CARDIO_DONE, payload = minutes.toString())
        }
        return minutes
    }
}
