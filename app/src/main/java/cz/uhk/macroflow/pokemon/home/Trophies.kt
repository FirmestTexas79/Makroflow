package cz.uhk.macroflow.pokemon.home

import cz.uhk.macroflow.training.body.Muscle
import cz.uhk.macroflow.training.log.LoggedSet
import cz.uhk.macroflow.training.log.Progression
import java.time.LocalDate
import java.util.Locale

/**
 * Trofeje za osobní rekordy v Domově (docs/adr/0195). Čistý Kotlin, pokryto testy.
 *
 * Rekord = stejná definice jako oslava po zápisu série a „Nové rekordy“ v souhrnu tréninku (docs/adr/0197):
 * nejtěžší série dne ([Progression.recordWeight] – bez rozehřívacích, bez vlastní váhy) překoná nejvyšší
 * zvednutou váhu ze všech předchozích dnů aspoň o [Progression.RECORD_STEP]. Víc opakování na stejnou váhu
 * ani lepší odhad 1RM rekord nejsou. První zápis cviku rekord není, jeden cvik má nejvýš jeden rekord za den.
 *
 * Trofej = jeden cvik, který má aspoň jeden rekord. Ukazuje poslední rekord (série a datum) a kov podle toho,
 * kolikrát už byl rekord překonán: 1–2× bronz, 3–5× stříbro, 6× a víc zlato.
 */
object Trophies {
    enum class Tier(val label: String, val drawable: String) {
        BRONZE("Bronzová", "home_trophy_bronze"), SILVER("Stříbrná", "home_trophy_silver"), GOLD("Zlatá", "home_trophy_gold")
    }

    /**
     * Partie podle hlavních svalů cviku (docs/adr/0196): rozhoduje o tvaru trofeje a o záložce v přehledu.
     * Vyhrává partie s nejvíc hlavními svaly, při shodě pořadí výčtu (bench = hrudník, mrtvý tah = nohy).
     */
    enum class BodyPart(val label: String, val shape: String) {
        CHEST("Hrudník", "cup"), BACK("Záda", "wings"), LEGS("Nohy", "pillar"), SHOULDERS("Ramena", "orb"),
        ARMS("Ruce", "dumbbell"), CORE("Střed těla", "star"), OTHER("Ostatní", "shield");

        /** Jméno obrázku: pohár hrudníku má původní jména home_trophy_<kov>. */
        fun drawable(tier: Tier): String = if (shape == "cup") tier.drawable else tier.drawable.replace("home_trophy_", "home_trophy_${shape}_")
    }

    fun bodyPart(primary: Set<Muscle>?): BodyPart {
        if (primary.isNullOrEmpty()) return BodyPart.OTHER
        fun of(m: Muscle) = when (m) {
            Muscle.CHEST -> BodyPart.CHEST
            Muscle.LATS, Muscle.TRAPS, Muscle.LOWER_BACK -> BodyPart.BACK
            Muscle.QUADS, Muscle.HAMSTRINGS, Muscle.GLUTES, Muscle.CALVES -> BodyPart.LEGS
            Muscle.FRONT_DELTS, Muscle.REAR_DELTS -> BodyPart.SHOULDERS
            Muscle.BICEPS, Muscle.TRICEPS, Muscle.FOREARMS -> BodyPart.ARMS
            Muscle.ABS, Muscle.OBLIQUES -> BodyPart.CORE
        }
        val counts = primary.groupingBy { of(it) }.eachCount()
        return counts.entries.sortedWith(compareByDescending<Map.Entry<BodyPart, Int>> { it.value }.thenBy { it.key.ordinal }).first().key
    }

    /** Trofeje po partiích v pořadí výčtu, jen neprázdné. */
    fun byPart(trophies: List<Trophy>, partOf: (String) -> BodyPart): Map<BodyPart, List<Trophy>> =
        trophies.groupBy { partOf(it.exerciseId) }.toSortedMap(compareBy { it.ordinal })

    /** [weight] = nová nejvyšší váha (kg), [previous] = dosavadní nejvyšší váha. */
    data class RecordEvent(val exerciseId: String, val day: Int, val set: LoggedSet, val weight: Double, val previous: Double) {
        val key get() = "$exerciseId@$day"
    }

    data class Trophy(val exerciseId: String, val latest: RecordEvent, val breaks: Int) {
        val tier get() = tierOf(breaks)
    }

    /** Míst na polici v pokoji (dvě desky po třech). */
    const val SHELF_SLOTS = 6
    /** XP pro parťáka za jeden nový rekord; najednou se odměňují nejvýš [MAX_REWARDED] rekordy. */
    const val XP_PER_RECORD = 15
    const val MAX_REWARDED = 3
    /** Oslavují se jen rekordy z posledních dní – staré zápisy po prvním příchodu domů XP nesypou. */
    const val FRESH_DAYS = 14

    fun tierOf(breaks: Int): Tier = when {
        breaks >= 6 -> Tier.GOLD
        breaks >= 3 -> Tier.SILVER
        else -> Tier.BRONZE
    }

    /** Všechny rekordy v deníku, chronologicky. */
    fun events(sets: List<LoggedSet>): List<RecordEvent> =
        sets.groupBy { it.exerciseId }.flatMap { (id, mine) ->
            var best: Double? = null
            mine.groupBy { it.day }.toSortedMap().mapNotNull { (day, daySets) ->
                val (set, weight) = Progression.bestRecord(daySets) ?: return@mapNotNull null
                val previous = best
                best = maxOf(previous ?: weight, weight)
                if (Progression.isRecord(weight, previous)) RecordEvent(id, day, set, weight, previous!!) else null
            }
        }.sortedWith(compareBy({ it.day }, { it.exerciseId }))

    /** Trofeje: nejčerstvější rekord první, při shodě dne vyšší váha. */
    fun trophies(events: List<RecordEvent>): List<Trophy> =
        events.groupBy { it.exerciseId }.map { (id, list) -> Trophy(id, list.last(), list.size) }
            .sortedWith(compareByDescending<Trophy> { it.latest.day }.thenByDescending { it.latest.weight })

    /** Co stojí na polici: šest nejčerstvějších trofejí, sloty zleva doprava a shora dolů. */
    fun shelf(trophies: List<Trophy>): List<Trophy> = trophies.take(SHELF_SLOTS)

    /** Rekordy, které ještě nikdo neoslavil (nejsou v [seen]) a nejsou starší než [FRESH_DAYS] dní. */
    fun fresh(events: List<RecordEvent>, seen: Set<String>, today: Int): List<RecordEvent> =
        events.filter { it.key !in seen && it.day >= today - FRESH_DAYS }

    fun rewardXp(freshCount: Int): Int = minOf(freshCount, MAX_REWARDED) * XP_PER_RECORD

    // ── texty ──

    /** „80 kg × 5“ (kila bez zbytečných nul, desetinná čárka, váhy z liber na půl kila). */
    fun setLabel(s: LoggedSet): String = "${kg(displayKg(s.weightKg))} kg × ${s.reps}"

    /**
     * Váha pro oči: kotouče po čtvrt kile zůstanou (61,25), jinak se zaokrouhlí na půl kila – stroje a kladky
     * v librách dávají 72,57 kg (160 lb), to se ukáže jako 72,5.
     */
    fun displayKg(v: Double): Double {
        val q = v * 4
        return if (kotlin.math.abs(q - Math.round(q)) < 0.01) Math.round(q) / 4.0 else Math.round(v * 2) / 2.0
    }

    /** „12. 12.“, z jiného roku „12. 12. 2025“. */
    fun dateLabel(day: Int, today: Int): String {
        val d = LocalDate.ofEpochDay(day.toLong())
        val t = LocalDate.ofEpochDay(today.toLong())
        return if (d.year == t.year) "${d.dayOfMonth}. ${d.monthValue}." else "${d.dayOfMonth}. ${d.monthValue}. ${d.year}"
    }

    /** Odhad 1RM na půl kila. */
    fun rmLabel(v: Double): String = kg(Math.round(v * 2) / 2.0)

    fun kg(v: Double): String = String.format(Locale.US, "%.2f", v).trimEnd('0').trimEnd('.').replace('.', ',')

    /** „1 rekord“, „3 rekordy“, „5 rekordů“. */
    fun recordsCount(n: Int): String = "$n " + when {
        n == 1 -> "rekord"
        n in 2..4 -> "rekordy"
        else -> "rekordů"
    }
}
