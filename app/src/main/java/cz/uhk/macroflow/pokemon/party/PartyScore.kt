package cz.uhk.macroflow.pokemon.party

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.IsoFields
import kotlin.math.abs
import kotlin.math.floor

/**
 * Týdenní výzva party (docs/adr/0173) – čistá logika bez Androidu, pokrytá testy.
 *
 * Denní body se počítají vždy vůči **osobním** cílům hráče (energie, bílkoviny, voda, kroky), takže hubnoucí
 * i nabírající, začátečník i sportovec přispívají stejně, když plní své. Za extrémy (hladovění, objem navíc)
 * se nic nedostává. Strop 20 bodů za den, spánek je bonus, který jen dorovná chybějící body.
 */
object PartyScore {

    const val MAX_ENERGY = 5
    const val MAX_PROTEIN = 4
    const val MAX_STRENGTH = 3
    const val MAX_CARDIO = 2
    const val MAX_STEPS = 3
    const val MAX_WATER = 2
    const val MAX_RITUAL = 1
    const val MAX_SLEEP_BONUS = 2
    /** Základ dne = součet maxim bez spánku. */
    const val DAY_MAX = MAX_ENERGY + MAX_PROTEIN + MAX_STRENGTH + MAX_CARDIO + MAX_STEPS + MAX_WATER + MAX_RITUAL

    /** Vstupy dne (vše už přepočtené na čísla; null = data nejsou). */
    data class DayInput(
        val eatenKcal: Double, val targetKcal: Double,
        val eatenProtein: Double, val targetProtein: Double,
        /** V plánu je na dnešek silový trénink. */
        val strengthPlanned: Boolean,
        /** Silový trénink je opravdu odcvičený (hodinky, deník sérií, rychlý zápis). */
        val strengthDone: Boolean,
        /** Minuty kardia / jiného sportu (hodinky + rychlý zápis), chůze ne – ta je v krocích. */
        val cardioMinutes: Double,
        val steps: Int, val idealSteps: Int,
        val waterMl: Int, val waterGoalMl: Int,
        val ritualDone: Boolean,
        /** Délka spánku z hodinek (null = bez hodinek). */
        val sleepHours: Double?
    )

    data class DayPoints(
        val energy: Int, val protein: Int, val strength: Int, val cardio: Int,
        val steps: Int, val water: Int, val ritual: Int, val sleepBonus: Int
    ) {
        val base get() = energy + protein + strength + cardio + steps + water + ritual
        /** Body, které se počítají do výzvy: základ + bonus za spánek, nejvýš [DAY_MAX]. */
        val total get() = (base + sleepBonus).coerceAtMost(DAY_MAX)
    }

    /** Energie: plné body v pásmu ±10 % cíle, k ±30 % lineárně na 0. Nic nezapsáno = 0. */
    fun energy(eaten: Double, target: Double): Int {
        if (target <= 0 || eaten <= 0) return 0
        val dev = abs(eaten / target - 1)
        return when {
            dev <= 0.10 -> MAX_ENERGY
            dev >= 0.30 -> 0
            else -> floor(MAX_ENERGY * (0.30 - dev) / 0.20 + 1e-9).toInt()
        }
    }

    /** Bílkoviny: od 50 % cíle lineárně, plné body od 95 % (víc už nic nepřidá). */
    fun protein(eaten: Double, target: Double): Int {
        if (target <= 0) return 0
        val r = eaten / target
        return when {
            r >= 0.95 -> MAX_PROTEIN
            r <= 0.50 -> 0
            else -> floor(MAX_PROTEIN * (r - 0.50) / 0.45 + 1e-9).toInt()
        }
    }

    /** Silový trénink: odcvičený, nebo plánovaný den volna (regenerace je taky trénink). */
    fun strength(planned: Boolean, done: Boolean): Int = if (done || !planned) MAX_STRENGTH else 0

    /** Kardio / jiný sport: 10 min = 1 bod, 20 min = 2. */
    fun cardio(minutes: Double): Int = when { minutes >= 20 -> 2; minutes >= 10 -> 1; else -> 0 }

    /** Kroky po třetinách ideálního cíle z profilu. */
    fun steps(steps: Int, ideal: Int): Int {
        if (ideal <= 0) return 0
        val r = steps.toDouble() / ideal
        return when { r >= 1.0 -> 3; r >= 2.0 / 3 -> 2; r >= 1.0 / 3 -> 1; else -> 0 }
    }

    fun water(ml: Int, goalMl: Int): Int {
        if (goalMl <= 0) return 0
        val r = ml.toDouble() / goalMl
        return when { r >= 1.0 -> 2; r >= 0.6 -> 1; else -> 0 }
    }

    /** Spánek z hodinek: 6–7 h = 1, 7 h a víc = 2. */
    fun sleep(hours: Double?): Int = when { hours == null -> 0; hours >= 7.0 -> 2; hours >= 6.0 -> 1; else -> 0 }

    fun day(i: DayInput) = DayPoints(
        energy = energy(i.eatenKcal, i.targetKcal),
        protein = protein(i.eatenProtein, i.targetProtein),
        strength = strength(i.strengthPlanned, i.strengthDone),
        cardio = cardio(i.cardioMinutes),
        steps = steps(i.steps, i.idealSteps),
        water = water(i.waterMl, i.waterGoalMl),
        ritual = if (i.ritualDone) MAX_RITUAL else 0,
        sleepBonus = sleep(i.sleepHours)
    )

    /**
     * „Ideální“ denní kroky z profilu (nastavený cíl se nebere – nejde si ho snížit a brát body zadarmo).
     * Paluch et al., Lancet Public Health 2022: přínos pro úmrtnost se zplošťuje u 8–10 tisíc kroků
     * do 60 let a u 6–8 tisíc nad 60. Při hubnutí +2000 (větší výdej bez dalšího tréninku).
     */
    fun idealSteps(age: Int, goal: String?): Int {
        var s = if (age >= 60) 7000 else 8000
        if (goal.equals("CUT", ignoreCase = true)) s += 2000
        return s.coerceIn(6000, 12000)
    }
}

/** Týden výzvy: pondělí až neděle (ISO), klíč „2026-W51“. */
object PartyWeek {
    fun key(day: LocalDate): String =
        "%d-W%02d".format(day.get(IsoFields.WEEK_BASED_YEAR), day.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR))

    fun monday(day: LocalDate): LocalDate = day.with(DayOfWeek.MONDAY)
    fun days(day: LocalDate): List<LocalDate> = (0L until 7L).map { monday(day).plusDays(it) }
    fun previousKey(day: LocalDate) = key(day.minusWeeks(1))

    /** Odpočet do konce týdne (pondělní půlnoc): „2 d 11:09:42“, poslední den jen „11:09:42“. */
    fun countdown(now: java.time.LocalDateTime): String {
        val end = monday(now.toLocalDate()).plusWeeks(1).atStartOfDay()
        val s = java.time.Duration.between(now, end).seconds.coerceAtLeast(0)
        val d = s / 86400; val h = (s % 86400) / 3600; val m = (s % 3600) / 60; val sec = s % 60
        val hms = "%02d:%02d:%02d".format(h, m, sec)
        return if (d > 0) "$d d $hms" else hms
    }
}

enum class PartyRank(val label: String, val share: Double, val color: Int) {
    NONE("Bez truhly", 0.0, 0xFF7A6A58.toInt()),
    BRONZE("Bronzová truhla", 0.50, 0xFFB8733A.toInt()),
    SILVER("Stříbrná truhla", 0.70, 0xFFB9C3CC.toInt()),
    GOLD("Zlatá truhla", 0.85, 0xFFF2C94A.toInt());

    companion object {
        fun of(share: Double): PartyRank = entries.last { share + 1e-9 >= it.share }
    }
}

/** Vyhodnocení týdne party. */
object PartyEval {
    /** Kdo přispěl méně než tolik ze svého maxima, truhlu nedostane (černý pasažér v náhodné partě). */
    const val MIN_PERSONAL = 0.30

    data class Member(
        val uid: String, val name: String,
        /** Body po dnech („2026-12-14“ → 0..20). */
        val days: Map<String, Int>,
        /** První den, kdy byl v partě (přidal se v půlce týdne). */
        val joined: LocalDate,
        /** Dny pauzy (nemoc, dovolená) – nepočítají se do maxima. */
        val paused: Set<String> = emptySet()
    )

    data class Result(val points: Int, val max: Int, val share: Double, val rank: PartyRank)

    /** Dny, které se členovi počítají do maxima: od připojení do [until] (včetně), bez pauz. */
    fun countedDays(m: Member, week: List<LocalDate>, until: LocalDate): List<LocalDate> =
        week.filter { !it.isBefore(m.joined) && !it.isAfter(until) && it.toString() !in m.paused }

    fun memberMax(m: Member, week: List<LocalDate>, until: LocalDate) = countedDays(m, week, until).size * PartyScore.DAY_MAX

    fun memberPoints(m: Member, week: List<LocalDate>, until: LocalDate) =
        countedDays(m, week, until).sumOf { (m.days[it.toString()] ?: 0).coerceIn(0, PartyScore.DAY_MAX) }

    /** Stav party k dni [until] (pro konečné vyhodnocení neděle týdne). */
    fun party(members: List<Member>, anyDayOfWeek: LocalDate, until: LocalDate): Result {
        val week = PartyWeek.days(anyDayOfWeek)
        val pts = members.sumOf { memberPoints(it, week, until) }
        val max = members.sumOf { memberMax(it, week, until) }
        val share = if (max == 0) 0.0 else pts.toDouble() / max
        return Result(pts, max, share, PartyRank.of(share))
    }

    /** Truhla pro konkrétního člena: rank party, pokud sám přispěl aspoň [MIN_PERSONAL]. */
    fun chestFor(uid: String, members: List<Member>, anyDayOfWeek: LocalDate): PartyRank {
        val week = PartyWeek.days(anyDayOfWeek); val sunday = week.last()
        val me = members.firstOrNull { it.uid == uid } ?: return PartyRank.NONE
        val myMax = memberMax(me, week, sunday)
        if (myMax == 0 || memberPoints(me, week, sunday).toDouble() / myMax < MIN_PERSONAL) return PartyRank.NONE
        return party(members, anyDayOfWeek, sunday).rank
    }
}
