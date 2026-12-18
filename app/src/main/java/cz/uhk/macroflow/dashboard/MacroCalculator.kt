package cz.uhk.macroflow.dashboard

import android.content.Context
import cz.uhk.macroflow.data.AppDatabase
import cz.uhk.macroflow.data.UserProfileEntity
import cz.uhk.macroflow.energy.AdaptiveExpenditure
import cz.uhk.macroflow.energy.Diet
import cz.uhk.macroflow.energy.ActualTraining
import cz.uhk.macroflow.energy.EnergyModel
import cz.uhk.macroflow.energy.Exercise
import cz.uhk.macroflow.energy.Goal
import cz.uhk.macroflow.energy.Lifestyle
import cz.uhk.macroflow.energy.MacroPlanner
import cz.uhk.macroflow.energy.Person
import cz.uhk.macroflow.energy.Sex
import cz.uhk.macroflow.energy.StrengthKind
import java.text.SimpleDateFormat
import java.util.*

/**
 * Android adaptér nad čistým modelem [cz.uhk.macroflow.energy.MacroPlanner]:
 * načte profil, tréninkový plán a kroky pro daný den a vrátí cíle.
 *
 * Všechny obrazovky (dashboard, historie, achievementy, spawny, report) berou cíle
 * odsud, takže ukazují stejná čísla. Kroky jsou už započtené – nic dalšího nepřičítat.
 */
object    MacroCalculator {

    fun calculate(context: Context): MacroResult = calculateForDate(context, Date())

    /**
     * @param applyAdaptive false = čistý model bez korekce (vstup pro samotný adaptivní odhad)
     */
    fun calculateForDate(context: Context, date: Date, applyAdaptive: Boolean = true): MacroResult {
        val db = AppDatabase.getDatabase(context)
        val profile: UserProfileEntity? = db.userProfileDao().getProfileSync()
        val dateKey = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(date)
        val isToday = dateKey == SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val recordedSteps = db.stepsDao().getStepsForDateSync(dateKey)?.count

        // Adaptivní odhad platný k tomuto dni (max. 14 dní starý)
        val adaptive = db.adaptiveTdeeDao().getLatestOnOrBeforeSync(dateKey)
            ?.takeIf { daysBetween(it.date, dateKey) <= 14 }
        val factor = if (!applyAdaptive) 1.0
            else adaptive?.takeIf { it.status == AdaptiveExpenditure.Status.OK.name }?.factor ?: 1.0

        return cz.uhk.macroflow.loop.LoopData.applyTo(context, if (applyAdaptive) dateKey else "-", calculateFor(
            profile = profile,
            exercises = actualExercises(context, db, date, dateKey, isToday),
            strengthLabel = strengthLabel(context, date),
            steps = if (isToday) EnergyModel.stepsForDay(recordedSteps, true, baselineSteps(db, dateKey), minuteNow())
                else EnergyModel.stepsForDay(recordedSteps, false),
            adaptiveFactor = factor,
            trendWeightKg = adaptive?.trendWeightKg,
            stepsRecorded = recordedSteps,
            isToday = isToday
        ))
    }

    /** Medián kroků posledních 14 uzavřených dní – „obvyklý den“ pro predikci dneška. */
    private fun baselineSteps(db: AppDatabase, todayKey: String): Int {
        val from = java.time.LocalDate.parse(todayKey).minusDays(14).toString()
        return EnergyModel.baselineSteps(db.stepsDao().getStepsBetweenSync(from, todayKey).filter { it.date != todayKey }.map { it.count })
    }

    private fun minuteNow(): Int = java.time.LocalTime.now().let { it.hour * 60 + it.minute }

    private fun daysBetween(from: String, to: String): Long =
        java.time.temporal.ChronoUnit.DAYS.between(java.time.LocalDate.parse(from), java.time.LocalDate.parse(to))

    /** Náhled pro jiný typ diety (výběr diety v Elite módu) – bez ukládání. */
    fun previewForDiet(context: Context, dietLabel: String): MacroResult {
        val profile = AppDatabase.getDatabase(context).userProfileDao().getProfileSync()
        return calculateFor(
            profile = profile?.copy(dietType = dietLabel) ?: UserProfileEntity(dietType = dietLabel),
            exercises = plannedExercises(context, Date()),
            strengthLabel = strengthLabel(context, Date()),
            steps = EnergyModel.ASSUMED_DAILY_STEPS
        )
    }

    /** Čistý výdej z kroků pro zobrazení (např. v Plánu). */
    fun walkingKcal(profile: UserProfileEntity?, steps: Int): Double =
        EnergyModel.walkingNetKcal(steps, personOf(profile))

    /**
     * @param trendWeightKg vyhlazená hmotnost z trendu (bez denních výkyvů vody) – má přednost
     *                      před posledním vážením uloženým v profilu
     */
    fun personOf(profile: UserProfileEntity?, trendWeightKg: Double? = null): Person = Person(
        weightKg = trendWeightKg ?: profile?.weight ?: 75.0,
        heightCm = profile?.height ?: 175.0,
        ageYears = profile?.age ?: 22,
        sex = Sex.from(profile?.gender),
        // Změřené % tuku používáme jen v Elite módu (tam ho uživatel skutečně zadává)
        measuredBodyFatPct = profile?.takeIf { it.isEliteMode }?.bodyFatPercentage?.takeIf { it > 0.0 }
    )

    private fun calculateFor(
        profile: UserProfileEntity?,
        exercises: List<Exercise>,
        strengthLabel: String,
        steps: Int,
        adaptiveFactor: Double = 1.0,
        trendWeightKg: Double? = null,
        stepsRecorded: Int? = null,
        isToday: Boolean = false
    ): MacroResult {
        val person = personOf(profile, trendWeightKg)
        val goal = Goal.from(profile?.goal)
        val lifestyle = Lifestyle.fromStored(profile?.activityMultiplier ?: 1.2f)
        val t = MacroPlanner.plan(
            p = person,
            goal = goal,
            diet = Diet.from(profile?.dietType),
            lifestyle = lifestyle,
            steps = steps,
            exercises = exercises,
            adaptiveFactor = adaptiveFactor
        )
        return MacroResult(
            calories = t.kcal,
            protein = t.proteinG,
            carbs = t.carbsG,
            fat = t.fatG,
            fiber = t.fiberG,
            water = t.waterL,
            trainingType = strengthLabel,
            weight = person.weightKg,
            isEliteMode = profile?.isEliteMode ?: false,
            expenditure = t.expenditure,
            basis = MacroResult.Basis(person, goal, lifestyle, exercises, stepsRecorded, isToday, trendWeight = trendWeightKg != null)
        )
    }

    private fun dayName(date: Date) = SimpleDateFormat("EEEE", Locale.ENGLISH).format(date)

    private fun strengthLabel(context: Context, date: Date): String =
        (context.getSharedPreferences("TrainingPrefs", Context.MODE_PRIVATE)
            .getString("type_${dayName(date)}", "rest") ?: "rest").uppercase()

    /**
     * Trénink dne pro model: plán, který přebije skutečnost – hodinky, deník sérií, rychlý zápis
     * (energy/ActualTraining, docs/adr/0117).
     */
    private fun actualExercises(context: Context, db: AppDatabase, date: Date, dateKey: String, isToday: Boolean): List<Exercise> {
        val quick = if (isToday) cz.uhk.macroflow.training.QuickWorkout.today(context) else null
        val day = db.wearableDao().getDaySync(dateKey)
        val sets = db.workoutDao().betweenSync(dateKey, dateKey)
        val from14 = java.time.LocalDate.parse(dateKey).minusDays(14).toString()
        val yesterday = java.time.LocalDate.parse(dateKey).minusDays(1).toString()
        val ev = ActualTraining.Evidence(
            watchSynced = day != null && (day.steps != null || day.totalKcal != null),
            watch = db.wearableDao().getActivitiesSync(dateKey).map {
                ActualTraining.WatchActivity(groupOf(it.typeKey), it.durationSec / 60.0, it.kcal)
            },
            loggedStrengthMinutes = ActualTraining.minutesFromSets(sets.map { it.createdAt }),
            logsSets = db.workoutDao().betweenSync(from14, yesterday).map { it.date }.toSet().size >= 2,
            quickStrength = cz.uhk.macroflow.training.QuickWorkout.strengthForModel(quick),
            quickCardio = cz.uhk.macroflow.training.QuickWorkout.cardioForModel(quick)
        )
        return ActualTraining.resolve(plannedExercises(context, date), ev, dayOver = dateKey < java.time.LocalDate.now().toString())
    }

    private fun groupOf(typeKey: String) = when (cz.uhk.macroflow.wearable.ActivityGroups.of(typeKey)) {
        cz.uhk.macroflow.wearable.SportGroup.STRENGTH -> ActualTraining.Group.STRENGTH
        cz.uhk.macroflow.wearable.SportGroup.CARDIO -> ActualTraining.Group.CARDIO
        cz.uhk.macroflow.wearable.SportGroup.WALK -> ActualTraining.Group.WALK
        cz.uhk.macroflow.wearable.SportGroup.OTHER -> ActualTraining.Group.OTHER
    }

    /** Převod týdenního plánu (TrainingPrefs) na seznam aktivit pro model. */
    private fun plannedExercises(context: Context, date: Date): List<Exercise> {
        val prefs = context.getSharedPreferences("TrainingPrefs", Context.MODE_PRIVATE)
        val day = dayName(date)
        fun num(key: String, def: Double) = prefs.getString(key, null)?.replace(",", ".")?.toDoubleOrNull() ?: def

        val list = mutableListOf<Exercise>()

        StrengthKind.from(prefs.getString("type_$day", "rest"))?.let { kind ->
            // Délka silového tréninku zatím v UI není → výchozí 60 min
            list += Exercise.Strength(kind, num("strength_duration_$day", EnergyModel.DEFAULT_STRENGTH_MINUTES))
        }

        val minutes = num("kardio_duration_$day", 0.0)
        when (prefs.getString("kardio_type_$day", "rest")?.lowercase()) {
            "run" -> if (minutes > 0) list += Exercise.Run(num("kardio_speed_$day", 8.0), minutes)
            "rope" -> {
                val jumps = num("kardio_jumps_$day", 0.0).toInt()
                if (jumps > 0 || minutes > 0) list += Exercise.JumpRope(jumps, minutes)
            }
            "stairs" -> if (minutes > 0) list += Exercise.Stairs(minutes)
        }
        return list
    }
}
