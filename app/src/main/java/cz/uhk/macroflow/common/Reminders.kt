package cz.uhk.macroflow.common

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Upozornění aplikace a jejich plánování (čistý Kotlin, pokryto testy) – docs/adr/0022.
 * Výchozí stav odpovídá chování před zavedením nastavení (vše zapnuto, stejné časy).
 */
enum class Reminder(
    val key: String,
    val title: String,
    val description: String,
    /** Čas v minutách od půlnoci; null = čas se nenastavuje (trénink podle plánu, voda ve slotech). */
    val defaultMinutes: Int?
) {
    MORNING("n_morning", "Ranní rituál", "Připomene check-in, pokud ho ještě nemáš", 8 * 60),
    WORKOUT("n_workout", "Trénink", "30 minut před tréninkem a po něm – podle času v Plánu", null),
    WATER("n_water", "Pitný režim", "Každé 2 hodiny mezi 9 a 21, jen když dlouho nepiješ", null),
    EVENING("n_evening", "Večerní přehled", "Shrnutí dne, nebo připomínka zapsat jídlo", 20 * 60),
    STREAK("n_streak", "Série v ohrožení", "Když ti chybí dnešní check-in a máš rozjetou sérii", 21 * 60),
    WEEKLY("n_weekly", "Týdenní report", "V neděli večer: jak se ti tenhle týden dařilo", 19 * 60),
    REST("n_rest", "Upozornění na odpočinek", "Když hodinky a rituál ukážou slabou regeneraci, navrhne klidnější den", 9 * 60),
    NOT_TRAINED("n_not_trained", "Ještě jsi necvičil", "Večer v tréninkový den „během dne“, když ještě nemáš nic odcvičeno", 19 * 60)
}

object ReminderSchedule {

    const val WATER_FIRST_HOUR = 9
    const val WATER_LAST_HOUR = 21
    const val WATER_EVERY_HOURS = 2

    /** Nejbližší výskyt času [minutesOfDay] po [now] (dnes, jinak zítra). */
    fun nextDaily(now: LocalDateTime, minutesOfDay: Int): LocalDateTime {
        val t = now.toLocalDate().atTime(LocalTime.of(minutesOfDay / 60, minutesOfDay % 60))
        return if (t.isAfter(now)) t else t.plusDays(1)
    }

    /**
     * Nejbližší slot připomínky vody (9, 11, …, 21 h). Dřív se při spuštění po 9:00 bral
     * „9:00 + 2 h“, což mohl být čas v minulosti → upozornění vyskočilo hned.
     */
    fun nextWaterSlot(now: LocalDateTime): LocalDateTime {
        var h = WATER_FIRST_HOUR
        while (h <= WATER_LAST_HOUR) {
            val t = now.toLocalDate().atTime(h, 0)
            if (t.isAfter(now)) return t
            h += WATER_EVERY_HOURS
        }
        return now.toLocalDate().plusDays(1).atTime(WATER_FIRST_HOUR, 0)
    }

    /**
     * Délka série check-inů, o kterou uživatel dnes přijde: počet po sobě jdoucích dnů končících
     * včerejškem. Dřív se bral počet všech check-inů celkem (i s mezerami).
     */
    fun streakAtRisk(checkInDays: Set<LocalDate>, today: LocalDate): Int {
        var d = today.minusDays(1)
        var n = 0
        while (d in checkInDays) { n++; d = d.minusDays(1) }
        return n
    }

    /**
     * Večerní „Ještě jsi necvičil“: jen v silový den bez pevné hodiny („někdy během dne“), bez dnešního rychlého
     * tréninku a bez odcvičené série. Den s pevným časem má vlastní připomínky před a po tréninku.
     */
    fun notTrainedNudge(type: String?, fixedTime: String?, quickToday: Boolean, setsToday: Int): Boolean =
        !type.isNullOrBlank() && !type.equals("rest", ignoreCase = true) && fixedTime == null && !quickToday && setsToday == 0

    /** „8:05“ */
    fun format(minutesOfDay: Int): String = "%d:%02d".format(minutesOfDay / 60, minutesOfDay % 60)

    /**
     * Ranní připomínky ráno, večerní večer – jinak by „večerní přehled“ v 7:00 hlásil prázdný den
     * (docs/adr/0022; kontrola zmizela s přesunem Nastavení do common). Chybová hláška, nebo null.
     */
    fun validate(reminder: Reminder, minutesOfDay: Int): String? = when (reminder) {
        Reminder.MORNING, Reminder.REST ->
            if (minutesOfDay !in 4 * 60..12 * 60) "${reminder.title} nastav mezi 4:00 a 12:00." else null
        Reminder.EVENING, Reminder.STREAK, Reminder.WEEKLY, Reminder.NOT_TRAINED ->
            if (minutesOfDay !in 16 * 60..23 * 60 + 30) "${reminder.title} nastav mezi 16:00 a 23:30." else null
        else -> null
    }
}
