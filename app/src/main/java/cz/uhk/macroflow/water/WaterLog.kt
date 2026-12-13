package cz.uhk.macroflow.water

import android.content.Context
import cz.uhk.macroflow.common.AppSettings
import cz.uhk.macroflow.dashboard.MacroCalculator
import cz.uhk.macroflow.data.AppDatabase
import cz.uhk.macroflow.data.FirebaseRepository
import cz.uhk.macroflow.data.WaterEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

/**
 * Jediné místo zápisu vody (docs/adr/0187): okno Vody, widget i dlaždice „+1 voda“.
 * Lokálně, do cloudu se stejným časem (dřív Dashboard nahrával kopii s jiným časem) a obnoví widgety.
 */
object WaterLog {

    suspend fun add(ctx: Context, ml: Int): Int = withContext(Dispatchers.IO) {
        val app = ctx.applicationContext
        val entity = WaterEntity(date = LocalDate.now().toString(), amountMl = ml)
        AppDatabase.getDatabase(app).waterDao().insertWater(entity)
        runCatching { if (FirebaseRepository.isLoggedIn) FirebaseRepository.uploadWater(entity) }
        cz.uhk.macroflow.widget.WaterWidget.refresh(app)
        cz.uhk.macroflow.tiles.WaterTileService.requestUpdate(app)
        todayMl(app)
    }

    /** Jedna sklenice podle Nastavení. */
    suspend fun addGlass(ctx: Context): Int = add(ctx, AppSettings.glassMl(ctx))

    fun todayMl(ctx: Context): Int =
        runCatching { AppDatabase.getDatabase(ctx).waterDao().getTotalMlForDateSync(LocalDate.now().toString()) }.getOrNull() ?: 0

    /** Denní cíl v ml (z makrokalkulačky); bez profilu 2,5 l. */
    fun goalMl(ctx: Context): Int =
        runCatching { (MacroCalculator.calculate(ctx).water * 1000).toInt() }.getOrNull()?.takeIf { it > 0 } ?: 2500
}
