package cz.uhk.macroflow.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import cz.uhk.macroflow.R
import cz.uhk.macroflow.common.MainActivity

/** Widget Rychlé přidání 1×1 (docs/adr/0187): miska s plusem, klepnutí otevře rovnou Rychlé přidání jídla. */
class QuickAddWidgetProvider : AppWidgetProvider() {

    companion object {
        const val EXTRA_QUICK_ADD = "widget_quick_add"
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val open = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .putExtra(EXTRA_QUICK_ADD, true)
        val pi = PendingIntent.getActivity(context, 7330, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        ids.forEach { id ->
            val rv = RemoteViews(context.packageName, R.layout.widget_quick_add)
            rv.setOnClickPendingIntent(R.id.areaQuickAdd, pi)
            manager.updateAppWidget(id, rv)
        }
    }
}
