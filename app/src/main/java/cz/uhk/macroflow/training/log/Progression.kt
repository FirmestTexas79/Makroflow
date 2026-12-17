package cz.uhk.macroflow.training.log

import cz.uhk.macroflow.training.body.Muscle
import cz.uhk.macroflow.training.exercises.Equipment
import cz.uhk.macroflow.training.exercises.Exercise
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * Jedna zapsaná série (bez Androidu). [day] = epochDay, [order] = pořadí v rámci dne,
 * [slowEccentric] = záměrně pomalé spouštění (~3 s a víc), [template] = šablona dne („PUSH_A“),
 * [rir] = opakování v rezervě do selhání (výchozí 2).
 */
data class LoggedSet(
    val id: Long = 0,
    val day: Int,
    val exerciseId: String,
    val weightKg: Double,
    val reps: Int,
    val order: Int = 0,
    val slowEccentric: Boolean = false,
    val template: String? = null,
    val rir: Int = StrengthModel.DEFAULT_RIR,
    val kind: SetKind = SetKind.WORK,
    val tags: Set<SetTag> = emptySet()
)

/**
 * Tréninkový deník – progrese a objem (čistý Kotlin, pokryto testy). Podklady v docs/adr/0023.
 *
 *  - odhad 1RM Epleyho vzorcem (Epley 1985): w · (1 + r / 30), spolehlivý hlavně do ~10 opakování,
 *  - návrh na příště: [ProgressiveOverload] (6–8 opakování, při 10 přidat váhu),
 *  - týdenní objem: tvrdé série na partii (hlavní sval 1, pomocný 0,5); pro růst se doporučuje
 *    zhruba 10–20 sérií na partii týdně (Schoenfeld, Ogborn & Krieger 2017).
 */
object Progression {

    const val WEEKLY_SETS_MIN = 10.0
    const val WEEKLY_SETS_MAX = 20.0

    data class RepRange(val min: Int, val max: Int)

    /** Epleyho odhad maxima na 1 opakování; 1 opakování = váha sama. */
    fun e1rm(weightKg: Double, reps: Int): Double = when {
        reps <= 0 || weightKg <= 0.0 -> 0.0
        reps == 1 -> weightKg
        else -> weightKg * (1.0 + reps / 30.0)
    }

    /**
     * Izolované cviky se závažím (docs/adr/0201): jeden kloub, menší svaly – rozsah 10–15 a pomalejší přidávání
     * ([ProgressiveOverload.ISOLATION]). Vícekloubové cviky zůstávají 6–8. Cviky s vlastní vahou mají vlastní cestu.
     */
    val ISOLATION_IDS = setOf(
        "cable_fly", "pec_deck", "reverse_pec_deck", "lateral_raise", "cable_lateral_raise", "front_raise",
        "face_pull", "reverse_fly", "barbell_curl", "ez_bar_curl", "incline_db_curl", "hammer_curl", "preacher_curl",
        "single_arm_supported_curl", "triceps_pushdown", "overhead_extension", "skull_crusher", "triceps_kickback",
        "wrist_curl", "reverse_wrist_curl", "cable_crunch", "woodchop", "pallof_press", "shrug", "straight_arm_pulldown",
        "hip_abduction", "leg_extension", "seated_leg_curl", "lying_leg_curl", "standing_calf_raise", "seated_calf_raise"
    )

    fun isIsolation(e: Exercise): Boolean = e.id in ISOLATION_IDS

    /**
     * Velké cviky na nohy (docs/adr/0201): od [BIG_LOWER_FROM_KG] se přidává po 5 kg – pod tím by 5 kg byl skok
     * přes 10 % váhy. Ostatní cviky po [increment].
     */
    val BIG_LOWER_IDS = setOf("back_squat", "deadlift", "leg_press", "hack_squat")
    const val BIG_LOWER_FROM_KG = 50.0
    const val BIG_LOWER_STEP = 5.0

    /** Přírůstek pro cvik [e] při pracovní váze [w] (kg). */
    fun incrementAt(e: Exercise, w: Double): Double =
        if (e.id in BIG_LOWER_IDS && w >= BIG_LOWER_FROM_KG - 1e-9) BIG_LOWER_STEP else increment(e)

    /** Cílový rozsah pracovních sérií ([ProgressiveOverload.Params]); s vlastní vahou 6–15, izolované 10–15. */
    fun repRange(e: Exercise, p: ProgressiveOverload.Params = ProgressiveOverload.paramsFor(e)): RepRange = when (e.equipment) {
        Equipment.BAR, Equipment.BODYWEIGHT -> RepRange(6, 15)
        else -> RepRange(p.repsMin, p.repsMax)
    }

    /** Nejmenší rozumný přírůstek váhy (kg); 0 = cvik s vlastní vahou, progrese přes opakování. */
    fun increment(e: Exercise): Double = when (e.equipment) {
        Equipment.BARBELL -> 2.5
        Equipment.DUMBBELL -> 2.5
        Equipment.CABLE, Equipment.MACHINE, Equipment.OTHER -> 2.5
        Equipment.BAR, Equipment.BODYWEIGHT -> 0.0
    }

    /** Jednoručky do 10 kg se dělají po 1 kg a k tomu 2,5 a 7,5; nad 10 kg po 2,5 kg. */
    private val DB_LOW = listOf(1.0, 2.0, 2.5, 3.0, 4.0, 5.0, 6.0, 7.0, 7.5, 8.0, 9.0, 10.0)

    /** Další váha nahoru / dolů od [w] (kg) pro cvik [e]; jednoručky podle žebříčku výše, jinak o [increment]. */
    fun stepUp(e: Exercise, w: Double, inc: Double = increment(e)): Double =
        if (e.equipment == Equipment.DUMBBELL && w < 10.0 - 1e-9) DB_LOW.first { it > w + 1e-9 } else w + inc

    fun stepDown(e: Exercise, w: Double, inc: Double = increment(e)): Double =
        if (e.equipment == Equipment.DUMBBELL && w <= 10.0 + 1e-9) DB_LOW.lastOrNull { it < w - 1e-9 } ?: 0.0 else (w - inc).coerceAtLeast(0.0)

    data class Session(val day: Int, val sets: List<LoggedSet>) {
        /** Pracovní série ([ProgressiveOverload.workingSets]): rozehřívací a dojížděcí se nepočítají. */
        val workingSets: List<LoggedSet>
            get() = ProgressiveOverload.workingSets(sets)
    }

    /** Poslední den s cvikem před [beforeDay] (dnešek se nepočítá – ten se právě cvičí). */
    fun lastSession(sets: List<LoggedSet>, exerciseId: String, beforeDay: Int): Session? {
        val mine = sets.filter { it.exerciseId == exerciseId && it.day < beforeDay }
        val day = mine.maxOfOrNull { it.day } ?: return null
        return Session(day, mine.filter { it.day == day }.sortedBy { it.order })
    }

    /** Nejlepší série podle odhadu 1RM. */
    fun best(sets: List<LoggedSet>): LoggedSet? = sets.maxByOrNull { e1rm(it.weightKg, it.reps) }

    // ── Rekordy (docs/adr/0140, od 0197 podle váhy) ──
    // Jedna definice pro oslavu po zápisu, „Rekord“ v Atlasu, „Nové rekordy“ ve výpisu tréninku i trofeje v Domově:
    // rekord = NOVÁ NEJVYŠŠÍ ZVEDNUTÁ VÁHA u cviku. Odhad 1RM je jen předpověď, rekord z něj nebývá (Samuel 17. 12.).
    // Rozehřívací série a vlastní váha se nepočítají; nová váha musí být aspoň o [RECORD_STEP] výš (převody z liber
    // 72,5 ↔ 72,57 kg rekord nedělají).

    const val RECORD_STEP = 0.2

    /** Váha série pro rekordy (kg); null = rozehřívací nebo vlastní váha. */
    fun recordWeight(s: LoggedSet): Double? = if (s.kind == SetKind.WARMUP || s.weightKg <= 0.0) null else s.weightKg

    /** Nejtěžší série (při stejné váze víc opakování) a její váha. */
    fun bestRecord(sets: List<LoggedSet>): Pair<LoggedSet, Double>? =
        sets.mapNotNull { s -> recordWeight(s)?.let { s to it } }
            .maxWithOrNull(compareBy<Pair<LoggedSet, Double>>({ it.second }, { it.first.reps }))

    /** Je váha [weight] nový rekord proti dosavadní nejvyšší [previousBest]? Bez předchozího zápisu rekord není. */
    fun isRecord(weight: Double?, previousBest: Double?): Boolean =
        weight != null && previousBest != null && weight >= previousBest + RECORD_STEP

    /** Je [set] nový osobní rekord proti [previous]? První zápis rekord není. */
    fun isPersonalRecord(set: LoggedSet, previous: List<LoggedSet>): Boolean =
        isRecord(recordWeight(set), bestRecord(previous.filter { it.exerciseId == set.exerciseId && it.id != set.id })?.second)

    /** Tvrdé série na partii: hlavní sval 1, pomocný 0,5; rozehřívací se nepočítají. */
    fun weeklySets(sets: List<LoggedSet>, exercises: (String) -> Exercise?): Map<Muscle, Double> {
        val out = Muscle.entries.associateWith { 0.0 }.toMutableMap()
        sets.filter { it.kind != SetKind.WARMUP }.forEach { s ->
            val e = exercises(s.exerciseId) ?: return@forEach
            e.primary.forEach { out[it] = out.getValue(it) + 1.0 }
            e.secondary.forEach { out[it] = out.getValue(it) + 0.5 }
        }
        return out
    }

    enum class Volume { NONE, LOW, OK, HIGH }

    fun volume(setsPerWeek: Double): Volume = when {
        setsPerWeek <= 0.0 -> Volume.NONE
        setsPerWeek < WEEKLY_SETS_MIN -> Volume.LOW
        setsPerWeek > WEEKLY_SETS_MAX -> Volume.HIGH
        else -> Volume.OK
    }

    /** Zaokrouhlení na násobek kroku (kotouče) – 61,3 → 62,5 při kroku 2,5. */
    fun roundTo(value: Double, step: Double): Double =
        if (step <= 0.0) value else (floor(value / step + 0.5) * step * 100).roundToInt() / 100.0
}
