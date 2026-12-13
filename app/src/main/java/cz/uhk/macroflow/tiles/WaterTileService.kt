package cz.uhk.macroflow.tiles

import android.content.ComponentName
import android.content.Context
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import cz.uhk.macroflow.R
import cz.uhk.macroflow.common.AppSettings
import cz.uhk.macroflow.water.WaterLog
import cz.uhk.macroflow.widget.WaterWidgetModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Dlaždice „+1 voda“ v rychlém nastavení (docs/adr/0187): klepnutí přidá sklenici, podtitulek ukáže dnešek. */
class WaterTileService : TileService() {

    companion object {
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        /** Po zápisu vody odjinud ať dlaždice při příštím otevření panelu ukáže aktuální stav. */
        fun requestUpdate(ctx: Context) {
            runCatching { requestListeningState(ctx, ComponentName(ctx, WaterTileService::class.java)) }
        }
    }

    override fun onStartListening() {
        super.onStartListening()
        render()
    }

    override fun onClick() {
        super.onClick()
        val app = applicationContext
        scope.launch {
            WaterLog.addGlass(app)
            withContext(Dispatchers.Main) { render() }
        }
    }

    private fun render() {
        val app = applicationContext
        scope.launch {
            val drank = WaterLog.todayMl(app)
            val goal = WaterLog.goalMl(app)
            val glass = AppSettings.glassMl(app)
            withContext(Dispatchers.Main) {
                val t = qsTile ?: return@withContext
                t.label = "+$glass ml vody"
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
                    t.subtitle = "${WaterWidgetModel.liters(drank)} z ${WaterWidgetModel.liters(goal)}"
                t.icon = Icon.createWithResource(app, R.drawable.ic_line_drop)
                t.state = if (drank >= goal) Tile.STATE_INACTIVE else Tile.STATE_ACTIVE
                t.contentDescription = "Přidat $glass mililitrů vody, dnes ${WaterWidgetModel.liters(drank)} z ${WaterWidgetModel.liters(goal)}"
                t.updateTile()
            }
        }
    }
}
