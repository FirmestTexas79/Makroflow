package cz.uhk.macroflow.pokemon.party

import android.content.Context
import cz.uhk.macroflow.dashboard.MacroCalculator
import cz.uhk.macroflow.data.AppDatabase
import cz.uhk.macroflow.data.GameEventType
import cz.uhk.macroflow.energy.StrengthKind
import cz.uhk.macroflow.wearable.ActivityGroups
import cz.uhk.macroflow.wearable.SportGroup
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Date
import java.util.Locale

/**
 * Vstupy denních bodů ze skutečných dat aplikace (docs/adr/0173). Blokující – volat z Dispatchers.IO.
 *
 * Trénink: silový je odcvičený, když jsou ten den zapsané série, hodinky mají silovou aktivitu, nebo hráč
 * potvrdil „Jdu na trénink → Hotovo“ (game_events WORKOUT_DONE). Kardio = minuty z hodinek (kardio a ostatní
 * sporty, chůze ne) + 20 min za každé potvrzené rychlé kardio (to se počítá až od 15 min).
 */
object PartyDay {

    /** Minuty, které se počítají za potvrzené rychlé kardio (QuickWorkout.CARDIO_MIN je 15). */
    const val QUICK_CARDIO_MINUTES = 20.0

    fun input(ctx: Context, day: LocalDate): PartyScore.DayInput {
        val db = AppDatabase.getDatabase(ctx)
        val key = day.toString()
        val date = Date.from(day.atStartOfDay(ZoneId.systemDefault()).toInstant())
        val target = MacroCalculator.calculateForDate(ctx, date)
        val food = db.consumedSnackDao().getConsumedByDateSync(key)
        val profile = db.userProfileDao().getProfileSync()

        val dayName = day.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.ENGLISH)
        val plannedType = ctx.getSharedPreferences("TrainingPrefs", Context.MODE_PRIVATE).getString("type_$dayName", "rest")
        val watch = db.wearableDao().getActivitiesSync(key)
        val groups = watch.map { ActivityGroups.of(it.typeKey) to it.durationSec / 60.0 }
        val events = db.gameEventDao()
        val strengthDone = db.workoutDao().betweenSync(key, key).isNotEmpty() ||
            groups.any { it.first == SportGroup.STRENGTH } ||
            events.countOnDate(GameEventType.WORKOUT_DONE.name, key) > 0
        val cardio = groups.filter { it.first == SportGroup.CARDIO || it.first == SportGroup.OTHER }.sumOf { it.second } +
            events.countOnDate(GameEventType.CARDIO_DONE.name, key) * QUICK_CARDIO_MINUTES

        val wear = db.wearableDao().getDaySync(key)
        val steps = maxOf(db.stepsDao().getStepsForDateSync(key)?.count ?: 0, wear?.steps ?: 0)

        return PartyScore.DayInput(
            eatenKcal = food.sumOf { it.calories.toDouble() }, targetKcal = target.calories,
            eatenProtein = food.sumOf { it.p.toDouble() }, targetProtein = target.protein,
            strengthPlanned = StrengthKind.from(plannedType) != null,
            strengthDone = strengthDone,
            cardioMinutes = cardio,
            steps = steps, idealSteps = PartyScore.idealSteps(profile?.age ?: 30, profile?.goal),
            waterMl = db.waterDao().getTotalMlForDateSync(key), waterGoalMl = (target.water * 1000).toInt(),
            ritualDone = db.checkInDao().getCheckInByDateSync(key) != null,
            sleepHours = wear?.sleepSec?.let { it / 3600.0 }
        )
    }

    fun points(ctx: Context, day: LocalDate): PartyScore.DayPoints = PartyScore.day(input(ctx, day))

    /** Body všech dnů týdne do dneška (dny před připojením se nepočítají, ale spočítat je nevadí). */
    fun week(ctx: Context, today: LocalDate = LocalDate.now()): Map<String, Int> =
        PartyWeek.days(today).filter { !it.isAfter(today) }.associate { it.toString() to points(ctx, it).total }
}
