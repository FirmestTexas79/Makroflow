package cz.uhk.macroflow.achievements

import android.content.Context
import android.util.Log
import cz.uhk.macroflow.data.AppDatabase
import cz.uhk.macroflow.dashboard.MacroCalculator
import cz.uhk.macroflow.data.BodyMetricsEntity
import cz.uhk.macroflow.data.CheckInEntity
import cz.uhk.macroflow.data.ConsumedSnackEntity
import cz.uhk.macroflow.data.WaterEntity
import java.text.SimpleDateFormat
import java.util.*
import cz.uhk.macroflow.energy.Adherence
import cz.uhk.macroflow.energy.Goal
import kotlin.math.abs
import kotlin.math.exp

/**
 * AchievementEngine — precizní kontrola podmínek achievementů.
 */
object AchievementEngine {

    private val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    // Hodnoty coinů za každý tier
    fun coinsForTier(tier: AchievementTier): Int = when (tier) {
        AchievementTier.BRONZE  -> 5
        AchievementTier.SILVER  -> 10
        AchievementTier.GOLD    -> 50
        AchievementTier.DIAMOND -> 100
    }

    // ── Veřejné API ───────────────────────────────────────────────────
    fun checkAll(context: Context): List<AchievementDef> {
        val db = AppDatabase.Companion.getDatabase(context)
        val result = mutableListOf<AchievementDef>()

        result += checkStreaks(db)
        result += checkMacros(context, db)
        result += checkWater(context, db)
        result += checkCheckIns(db)
        result += checkSymmetry(db)
        result += checkWeight(db)
        result += checkVariety(db)
        result += checkMilestones(context, db)

        // mince za nově odemčené úspěchy do denního součtu (docs/adr/0205)
        result.sumOf { coinsForTier(it.tier) }.takeIf { it > 0 }?.let { cz.uhk.macroflow.pokemon.daily.DailyTallyStore.coins(context, it) }
        return result
    }

    // ── Helpers ───────────────────────────────────────────────────────

    /**
     * Pokus o odemčení — vrátí def pouze pokud bylo nově odemčeno.
     * Při odemčení automaticky přidá coiny dle tieru achievementu.
     */
    private fun tryUnlock(db: AppDatabase, id: String): AchievementDef? {
        val rowId = db.achievementDao().unlock(AchievementEntity(id))
        if (rowId == -1L) return null  // už bylo odemčeno dříve

        val def = AchievementRegistry.findById(id) ?: return null

        // Přidej coiny za nově odemčený achievement
        val coins = coinsForTier(def.tier)
        db.coinDao().addCoins(coins)
        Log.d("AchievementEngine", "Unlocked ${def.titleCs} → +$coins coins")

        return def
    }

    /**
     * Vypočítá kalendářní streak — přísně po sobě jdoucí dny.
     */
    private fun calcStreak(dates: List<String>): Int {
        if (dates.isEmpty()) return 0

        val sorted = dates.distinct().sorted()  // unikátní dny, vzestupně
        val cal = Calendar.getInstance()

        val today = sdf.format(cal.time)
        cal.add(Calendar.DAY_OF_YEAR, -1)
        val yesterday = sdf.format(cal.time)

        val startDate = when {
            sorted.last() == today     -> today
            sorted.last() == yesterday -> yesterday
            else                       -> return 0  // poslední záznam starší než včera = streak přerušen
        }

        var streak = 0
        val checkCal = Calendar.getInstance()

        try {
            checkCal.time = sdf.parse(startDate) ?: return 0
        } catch (e: Exception) {
            return 0
        }

        while (true) {
            val expected = sdf.format(checkCal.time)
            if (expected in sorted) {
                streak++
                checkCal.add(Calendar.DAY_OF_YEAR, -1)
            } else break
        }
        return streak
    }

    // ── ZÁPISOVÝ STREAK ───────────────────────────────────────────────
    private fun checkStreaks(db: AppDatabase): List<AchievementDef> {
        val result = mutableListOf<AchievementDef>()

        val checkInDates = db.checkInDao().getAllCheckInsSync().map { it.date }
        val streak = calcStreak(checkInDates)

        if (streak >= 3)   tryUnlock(db, "streak_3")?.let   { result += it }
        if (streak >= 10)  tryUnlock(db, "streak_10")?.let  { result += it }
        if (streak >= 40)  tryUnlock(db, "streak_40")?.let  { result += it }
        if (streak >= 100) tryUnlock(db, "streak_100")?.let { result += it }

        return result
    }

    // ── MAKRA ─────────────────────────────────────────────────────────
    private fun checkMacros(context: Context, db: AppDatabase): List<AchievementDef> {
        val result = mutableListOf<AchievementDef>()

        val allConsumed = db.consumedSnackDao().getAllConsumedSync()
        if (allConsumed.isEmpty()) return result

        val byDate = allConsumed.groupBy { it.date }
        val todayKey = sdf.format(Date())

        data class DayResult(
            val date: String,
            val proteinOk: Boolean,
            val carbsOk: Boolean,
            val fatOk: Boolean
        )

        val dayResults = byDate.map { (dateStr, items) ->
            // Jen uzavřené dny – dnešek se ještě může přehoupnout přes pásmo
            if (dateStr == todayKey) return@map null
            try {
                val date = sdf.parse(dateStr) ?: return@map null
                val target = MacroCalculator.calculateForDate(context, date)

                if (target.protein <= 0 || target.carbs <= 0 || target.fat <= 0)
                    return@map null

                val eaten = eatenOf(items)
                val targets = targetsOf(target)
                // Trefení osobního cíle v pásmu (Adherence), ne „aspoň 90 % bez stropu“
                DayResult(
                    date      = dateStr,
                    proteinOk = Adherence.isHit(Adherence.Nutrient.PROTEIN, eaten, targets),
                    carbsOk   = Adherence.isHit(Adherence.Nutrient.CARBS, eaten, targets),
                    fatOk     = Adherence.isHit(Adherence.Nutrient.FAT, eaten, targets)
                )
            } catch (e: Exception) {
                null
            }
        }.filterNotNull()

        val proteinTotal = dayResults.count { it.proteinOk }
        val carbsTotal   = dayResults.count { it.carbsOk }
        val fatTotal     = dayResults.count { it.fatOk }

        val proteinStreak = calcStreak(dayResults.filter { it.proteinOk }.map { it.date })
        val carbsStreak   = calcStreak(dayResults.filter { it.carbsOk }.map { it.date })
        val fatStreak     = calcStreak(dayResults.filter { it.fatOk }.map { it.date })

        if (proteinStreak >= 3)   tryUnlock(db, "protein_bronze")?.let  { result += it }
        if (proteinStreak >= 10)  tryUnlock(db, "protein_silver")?.let  { result += it }
        if (proteinTotal  >= 40)  tryUnlock(db, "protein_gold")?.let    { result += it }
        if (proteinTotal  >= 100) tryUnlock(db, "protein_diamond")?.let { result += it }

        if (carbsStreak >= 3)   tryUnlock(db, "carbs_bronze")?.let  { result += it }
        if (carbsStreak >= 10)  tryUnlock(db, "carbs_silver")?.let  { result += it }
        if (carbsTotal  >= 40)  tryUnlock(db, "carbs_gold")?.let    { result += it }
        if (carbsTotal  >= 100) tryUnlock(db, "carbs_diamond")?.let { result += it }

        if (fatStreak >= 3)   tryUnlock(db, "fat_bronze")?.let  { result += it }
        if (fatStreak >= 10)  tryUnlock(db, "fat_silver")?.let  { result += it }
        if (fatTotal  >= 40)  tryUnlock(db, "fat_gold")?.let    { result += it }
        if (fatTotal  >= 100) tryUnlock(db, "fat_diamond")?.let { result += it }

        return result
    }

    // ── VODA ──────────────────────────────────────────────────────────
    private fun checkWater(context: Context, db: AppDatabase): List<AchievementDef> {
        val result = mutableListOf<AchievementDef>()

        val allWater = db.waterDao().getAllWaterSync()
        if (allWater.isEmpty()) return result

        val byDate = allWater.groupBy { it.date }
        val splneneDny = mutableListOf<String>()
        var totalSplneno = 0

        // Definuj si formát pro výpočty v rámci cyklu (např. yyyy-MM-dd)
        val standardDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

        for ((dateStr, items) in byDate) {
            try {
                // --- OPRAVA PARSOVÁNÍ ---
                val date: Date = if (dateStr.all { it.isDigit() }) {
                    // Pokud jsou v řetězci jen číslice, je to timestamp (Long)
                    Date(dateStr.toLong())
                } else {
                    // Jinak je to klasický textový formát (např. "2026-03-27")
                    sdf.parse(dateStr) ?: continue
                }
                // ------------------------

                val target = MacroCalculator.calculateForDate(context, date)
                val goalMl = (target.water * 1000).toInt()
                if (goalMl <= 0) continue

                val actualMl = items.sumOf { it.amountMl }

                if (actualMl >= goalMl) {
                    // Pro výpočet streaku potřebujeme jednotný formát klíče
                    splneneDny.add(standardDateFormat.format(date))
                    totalSplneno++
                }
            } catch (e: Exception) {
                // Pokud je záznam totálně poškozený, prostě ho přeskočíme a nepadáme
                android.util.Log.e("AchievementEngine", "Chyba u data: $dateStr - ${e.message}")
            }
        }

        // Seřadíme dny, aby streak fungoval správně
        val sortedSplneneDny = splneneDny.distinct().sorted()
        val streak = calcStreak(sortedSplneneDny)

        // Logika odemykání
        if (streak >= 3)         tryUnlock(db, "water_bronze")?.let  { result += it }
        if (streak >= 10)        tryUnlock(db, "water_silver")?.let  { result += it }
        if (totalSplneno >= 40)  tryUnlock(db, "water_gold")?.let    { result += it }
        if (totalSplneno >= 100) tryUnlock(db, "water_diamond")?.let { result += it }

        return result
    }

    // ── CHECK-INY ────────────────────────────────────────────────────
    private fun checkCheckIns(db: AppDatabase): List<AchievementDef> {
        val result = mutableListOf<AchievementDef>()
        val all = db.checkInDao().getAllCheckInsSync()
        val total = all.size

        if (total >= 1)   tryUnlock(db, "checkin_bronze")?.let  { result += it }
        if (total >= 10)  tryUnlock(db, "checkin_silver")?.let  { result += it }
        if (total >= 40)  tryUnlock(db, "checkin_gold")?.let    { result += it }
        if (total >= 100) tryUnlock(db, "checkin_diamond")?.let { result += it }

        return result
    }

    // ── SYMETRIE ─────────────────────────────────────────────────────
    private fun checkSymmetry(db: AppDatabase): List<AchievementDef> {
        val result = mutableListOf<AchievementDef>()
        val allMetrics = db.bodyMetricsDao().getAllSync()

        if (allMetrics.isEmpty()) return result
        tryUnlock(db, "symmetry_bronze")?.let { result += it }

        if (allMetrics.size < 2) return result

        val first  = allMetrics.minByOrNull { it.date }!!
        val latest = allMetrics.maxByOrNull { it.date }!!

        val firstScore  = calcSymmetryScore(first)
        val latestScore = calcSymmetryScore(latest)

        if (latestScore > 0f && (latestScore - firstScore) >= 0.05f)
            tryUnlock(db, "symmetry_silver")?.let { result += it }
        if (latestScore >= 0.80f)
            tryUnlock(db, "symmetry_gold")?.let { result += it }
        if (latestScore >= 0.90f)
            tryUnlock(db, "symmetry_diamond")?.let { result += it }

        return result
    }

    private fun calcSymmetryScore(m: BodyMetricsEntity): Float {
        if (m.neck <= 0f) return 0f
        val neck = m.neck
        val w = neck * 0.406f
        val scores = listOfNotNull(
            if (m.chest  > 0f) asymScore(m.chest,  neck * 2.87f, 0.09f, 0.15f) else null,
            if (m.bicep  > 0f) asymScore(m.bicep,  w * 2.50f,    0.10f, 0.18f) else null,
            if (m.thigh  > 0f) asymScore(m.thigh,  neck * 1.70f, 0.10f, 0.16f) else null,
            if (m.calf   > 0f) asymScore(m.calf,   w * 2.50f,    0.10f, 0.16f) else null
        )
        return if (scores.isEmpty()) 0f else scores.average().toFloat()
    }

    private fun asymScore(actual: Float, ideal: Float, tL: Float, tH: Float): Float {
        if (ideal <= 0f) return 0.5f
        val r = actual / ideal
        val t = if (r < 1f) tL else tH
        return exp(-((r - 1.0) * (r - 1.0)) / (2.0 * t * t)).toFloat().coerceIn(0.1f, 1f)
    }

    // ── VÁHA ──────────────────────────────────────────────────────────
    private fun checkWeight(db: AppDatabase): List<AchievementDef> {
        val result = mutableListOf<AchievementDef>()
        val all = db.checkInDao().getAllCheckInsSync().sortedBy { it.date }
        if (all.isEmpty()) return result

        tryUnlock(db, "weight_bronze")?.let { result += it }

        if (all.size >= 10) tryUnlock(db, "weight_silver")?.let { result += it }

        // Pokrok podle vyhlazeného trendu (ne raw vážení) a jen ve směru cíle zdravým tempem
        val trend = cz.uhk.macroflow.analytics.BioLogicEngine.trendPoints(all)
        val startKg = trend.first().level
        val nowKg   = trend.last().level
        val days    = trend.last().day - trend.first().day
        val goal    = Goal.from(db.userProfileDao().getProfileSync()?.goal)

        if (goal == Goal.MAINTAIN) {
            if (Adherence.isStableMaintenance(startKg, nowKg, days))      tryUnlock(db, "weight_gold")?.let    { result += it }
            if (Adherence.isStableMaintenance(startKg, nowKg, days) && days >= 90)
                                                                           tryUnlock(db, "weight_diamond")?.let { result += it }
        } else {
            val progress = Adherence.goalProgressKg(goal, startKg, nowKg, days)
            if (progress >= 2.0) tryUnlock(db, "weight_gold")?.let    { result += it }
            if (progress >= 5.0) tryUnlock(db, "weight_diamond")?.let { result += it }
        }

        return result
    }

    // ── ROZMANITOST ───────────────────────────────────────────────────
    private fun checkVariety(db: AppDatabase): List<AchievementDef> {
        val result = mutableListOf<AchievementDef>()
        val uniqueFoods = db.consumedSnackDao().getAllConsumedSync()
            .map { it.name.trim().lowercase() }
            .toSet().size

        if (uniqueFoods >= 5)   tryUnlock(db, "variety_bronze")?.let  { result += it }
        if (uniqueFoods >= 15)  tryUnlock(db, "variety_silver")?.let  { result += it }
        if (uniqueFoods >= 40)  tryUnlock(db, "variety_gold")?.let    { result += it }
        if (uniqueFoods >= 100) tryUnlock(db, "variety_diamond")?.let { result += it }

        return result
    }

    // ── MILNÍKY ───────────────────────────────────────────────────────
    private fun checkMilestones(context: Context, db: AppDatabase): List<AchievementDef> {
        val result = mutableListOf<AchievementDef>()

        tryUnlock(db, "milestone_first")?.let { result += it }

        val checkInDates = db.checkInDao().getAllCheckInsSync().map { it.date }.toSet()
        val daysWithData = checkInDates.size

        if (daysWithData >= 7)  tryUnlock(db, "milestone_week")?.let  { result += it }
        if (daysWithData >= 30) tryUnlock(db, "milestone_month")?.let { result += it }

        checkPerfectWeek(context, db)?.let { result += it }

        return result
    }

    private fun eatenOf(items: List<ConsumedSnackEntity>) = Adherence.Eaten(
        kcal    = items.sumOf { it.calories.toDouble() },
        protein = items.sumOf { it.p.toDouble() },
        carbs   = items.sumOf { it.s.toDouble() },
        fat     = items.sumOf { it.t.toDouble() }
    )

    private fun targetsOf(t: cz.uhk.macroflow.dashboard.MacroResult) =
        Adherence.Targets(t.calories, t.protein, t.carbs, t.fat)

    private fun checkPerfectWeek(context: Context, db: AppDatabase): AchievementDef? {
        val cal = Calendar.getInstance()
        val allConsumed = db.consumedSnackDao().getAllConsumedSync().groupBy { it.date }
        val allWater    = db.waterDao().getAllWaterSync().groupBy { it.date }
        cal.add(Calendar.DAY_OF_YEAR, -1) // posledních 7 UZAVŘENÝCH dní

        for (i in 0..6) {
            val dateStr = sdf.format(cal.time)
            val date    = cal.time

            val checkIn = db.checkInDao().getCheckInByDateSync(dateStr)
                ?: return null

            try {
                val target = MacroCalculator.calculateForDate(context, date)
                val items  = allConsumed[dateStr]
                if (items == null || target.protein <= 0) return null

                // Kalorie i všechna makra v pásmu osobního cíle
                if (!Adherence.isPerfectDay(eatenOf(items), targetsOf(target))) return null

                val goalMl   = (target.water * 1000).toInt()
                val actualMl = allWater[dateStr]?.sumOf { it.amountMl } ?: 0
                if (actualMl < goalMl) return null
            } catch (e: Exception) {
                return null
            }

            cal.add(Calendar.DAY_OF_YEAR, -1)
        }

        return tryUnlock(db, "milestone_perfect")
    }
}