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

    /** Cílový rozsah pracovních sérií ([ProgressiveOverload.Params]); s vlastní vahou 6–15. */
    fun repRange(e: Exercise, p: ProgressiveOverload.Params = ProgressiveOverload.DEFAULT): RepRange = when (e.equipment) {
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

    // ── Rekordy (docs/adr/0140) ──
    // Jedna definice pro toast po zápisu, „Rekord (1RM)“ v Atlasu i „Nové rekordy“ ve výpisu tréninku:
    // odhad 1RM z modelu síly (Epley + rezerva RIR + tempo), rozehřívací série se nepočítají a nový rekord
    // musí být aspoň o [RECORD_MARGIN] nad dosavadním (šum zápisu a zaokrouhlení vah rekord nedělá).

    const val RECORD_MARGIN = 0.01

    /** Odhad 1RM série pro rekordy; null = rozehřívací, vlastní váha, přes 20 opakování. */
    fun recordEstimate(s: LoggedSet): Double? = if (s.kind == SetKind.WARMUP) null else StrengthModel.setEstimate(s)

    /** Nejlepší série a její odhad 1RM. */
    fun bestRecord(sets: List<LoggedSet>): Pair<LoggedSet, Double>? =
        sets.mapNotNull { s -> recordEstimate(s)?.let { s to it } }.maxByOrNull { it.second }

    /** Je odhad [estimate] nový rekord proti dosavadnímu [previousBest]? Bez předchozího zápisu rekord není. */
    fun isRecord(estimate: Double?, previousBest: Double?): Boolean =
        estimate != null && previousBest != null && estimate > previousBest * (1 + RECORD_MARGIN)

    /** Je [set] nový osobní rekord proti [previous]? První zápis rekord není. */
    fun isPersonalRecord(set: LoggedSet, previous: List<LoggedSet>): Boolean =
        isRecord(recordEstimate(set), bestRecord(previous.filter { it.exerciseId == set.exerciseId && it.id != set.id })?.second)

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
