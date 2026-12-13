package cz.uhk.macroflow.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.TypedValue
import android.widget.RemoteViews
import cz.uhk.macroflow.R
import cz.uhk.macroflow.common.AppSettings
import cz.uhk.macroflow.water.WaterLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

/**
 * Widget Voda 1×1 (docs/adr/0187): sklenice s dnešní hladinou; klepnutí přidá sklenici (velikost v Nastavení)
 * bez otevření aplikace. Obnova po každém zápisu vody ([WaterLog]), po půlnoci a systémově jednou za 30 min.
 */
class WaterWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) =
        WaterWidget.update(context, ids, goAsync())

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, newOptions: Bundle) =
        WaterWidget.update(context, intArrayOf(id), goAsync())

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            WaterWidget.ACTION_ADD -> {
                val pending = goAsync()
                WaterWidget.scope.launch {
                    try {
                        WaterLog.addGlass(context)   // obnoví widgety i dlaždici sám
                    } finally { pending.finish() }
                }
            }
            WaterWidget.ACTION_REFRESH -> WaterWidget.update(context, WaterWidget.ids(context), goAsync())
            else -> super.onReceive(context, intent)
        }
    }

    override fun onDisabled(context: Context) = WaterWidget.cancelMidnight(context)
}

object WaterWidget {
    const val ACTION_ADD = "cz.uhk.macroflow.widget.WATER_ADD"
    const val ACTION_REFRESH = "cz.uhk.macroflow.widget.WATER_REFRESH"
    private const val RC_MIDNIGHT = 7311

    internal val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun ids(ctx: Context): IntArray =
        AppWidgetManager.getInstance(ctx).getAppWidgetIds(ComponentName(ctx, WaterWidgetProvider::class.java))

    /** Obnoví widgety na ploše (po zápisu vody); bez widgetů nic nedělá. */
    fun refresh(ctx: Context) {
        val app = ctx.applicationContext
        val ids = runCatching { ids(app) }.getOrDefault(IntArray(0))
        if (ids.isNotEmpty()) update(app, ids, null)
    }

    fun update(ctx: Context, ids: IntArray, pending: android.content.BroadcastReceiver.PendingResult?) {
        val app = ctx.applicationContext
        scope.launch {
            try {
                if (ids.isEmpty()) return@launch
                val glass = AppSettings.glassMl(app)
                val state = WaterWidgetModel.build(WaterLog.todayMl(app), WaterLog.goalMl(app), glass)
                val manager = AppWidgetManager.getInstance(app)
                ids.forEach { id ->
                    val rv = RemoteViews(app.packageName, R.layout.widget_water)
                    rv.setImageViewBitmap(R.id.imgWidgetWater,
                        WaterWidgetRenderer.render(state, glass, sizePx(app, manager, id), MacroWidgetRenderer.isNight(app)))
                    rv.setContentDescription(R.id.imgWidgetWater, state.description)
                    val add = Intent(app, WaterWidgetProvider::class.java).setAction(ACTION_ADD)
                    rv.setOnClickPendingIntent(R.id.imgWidgetWater,
                        PendingIntent.getBroadcast(app, 7310, add, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
                    manager.updateAppWidget(id, rv)
                }
                scheduleMidnight(app)
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                pending?.finish()
            }
        }
    }

    private fun sizePx(ctx: Context, manager: AppWidgetManager, id: Int): Int {
        val o = manager.getAppWidgetOptions(id)
        val wDp = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
        val hDp = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0).takeIf { it > 0 }
            ?: o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
        val dp = listOf(wDp, hDp).filter { it > 0 }.minOrNull() ?: 72
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp.toFloat(), ctx.resources.displayMetrics).toInt()
    }

    private fun midnightIntent(ctx: Context) = PendingIntent.getBroadcast(
        ctx, RC_MIDNIGHT, Intent(ctx, WaterWidgetProvider::class.java).setAction(ACTION_REFRESH),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private fun scheduleMidnight(ctx: Context) {
        val at = LocalDate.now().plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() + 60_000
        (ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager).set(AlarmManager.RTC, at, midnightIntent(ctx))
    }

    fun cancelMidnight(ctx: Context) {
        (ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(midnightIntent(ctx))
    }
}
