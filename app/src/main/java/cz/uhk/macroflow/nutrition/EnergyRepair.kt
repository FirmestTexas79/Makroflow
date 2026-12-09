package cz.uhk.macroflow.nutrition

import android.content.Context
import cz.uhk.macroflow.data.AppDatabase
import cz.uhk.macroflow.data.FirebaseRepository
import cz.uhk.macroflow.energy.FoodEnergy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/**
 * Jednorázová oprava energie (docs/adr/0167): potraviny ve špajzce a zápisy, kde energie z etikety je pod polovinou
 * energie z maker (chybná hodnota z Open Food Facts – „Racio Cornies“ 20 kcal místo ~250), dostanou energii z maker.
 * Opravené řádky se nahrají i do cloudu. Běží jednou (příznak v SharedPreferences).
 */
object EnergyRepair {

    private const val PREFS = "Repairs"
    private const val KEY = "energy_label_v1"

    suspend fun run(ctx: Context) = withContext(Dispatchers.IO) {
        val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY, false)) return@withContext
        val db = AppDatabase.getDatabase(ctx)

        db.snackDao().getAllSnacks().first()
            .filter { it.energyKj > 0.1f && !FoodEnergy.labelPlausible(it.energyKj, it.p, it.s, it.t, it.fiber) }
            .forEach { s ->
                val fixed = s.copy(energyKj = FoodEnergy.kj(s.p, s.s, s.t, s.fiber))
                db.snackDao().insertSnack(fixed)
                runCatching { FirebaseRepository.uploadCustomSnack(fixed) }
            }

        val consumed = db.consumedSnackDao()
        consumed.getAllConsumedSync()
            .filter { it.energyKj > 0.1f && !FoodEnergy.labelPlausible(it.energyKj, it.p, it.s, it.t, it.fiber) }
            .forEach { e ->
                val kcal = FoodEnergy.kcal(e.p, e.s, e.t, e.fiber)
                val fixed = e.copy(calories = kcal.roundToInt(), energyKj = (kcal * FoodEnergy.KJ_PER_KCAL).toFloat())
                consumed.insertConsumed(fixed)
                runCatching { FirebaseRepository.uploadConsumedSnack(fixed) }
            }
        prefs.edit().putBoolean(KEY, true).apply()
    }
}
