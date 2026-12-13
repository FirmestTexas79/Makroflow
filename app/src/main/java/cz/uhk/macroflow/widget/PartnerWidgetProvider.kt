package cz.uhk.macroflow.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import android.util.TypedValue
import android.widget.RemoteViews
import androidx.core.graphics.drawable.toBitmap
import cz.uhk.macroflow.R
import cz.uhk.macroflow.common.MakrosvetGate
import cz.uhk.macroflow.data.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Widget Parťák 2×2 (docs/adr/0187): aktivní Makromon, level a XP do dalšího levelu. Jen se zapnutou
 * Herní částí (docs/adr/0183), jinak tichá karta. Klepnutí otevře aplikaci (vstup do Makrosvěta zůstává přes portál).
 */
class PartnerWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = PartnerWidget.update(context, ids, goAsync())
    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, newOptions: Bundle) =
        PartnerWidget.update(context, intArrayOf(id), goAsync())
}

object PartnerWidget {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun ids(ctx: Context): IntArray =
        AppWidgetManager.getInstance(ctx).getAppWidgetIds(ComponentName(ctx, PartnerWidgetProvider::class.java))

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
                val gameOn = MakrosvetGate.gameEnabled(app)
                val prefs = app.getSharedPreferences("GamePrefs", Context.MODE_PRIVATE)
                val caughtDate = prefs.getLong("currentOnBarCaughtDate", -1L)
                val mon = if (gameOn && prefs.getBoolean("pokemonAcquired", false) && caughtDate != -1L)
                    runCatching { AppDatabase.getDatabase(app).capturedMakromonDao().getMakromonByCaughtDate(caughtDate) }.getOrNull() else null
                val state = PartnerWidgetModel.build(gameOn, mon?.name, mon?.level ?: 1, mon?.xp ?: 0)
                val sprite = mon?.let { sprite(app, it.makromonId, it.name, it.isShiny) }
                val logo = if (sprite == null) runCatching { app.getDrawable(R.drawable.ic_logo_black)?.toBitmap(96, 96) }.getOrNull() else null
                val manager = AppWidgetManager.getInstance(app)
                val open = app.packageManager.getLaunchIntentForPackage(app.packageName)
                ids.forEach { id ->
                    val rv = RemoteViews(app.packageName, R.layout.widget_partner)
                    rv.setImageViewBitmap(R.id.imgWidgetPartner,
                        PartnerWidgetRenderer.render(state, sprite, logo, sizePx(app, manager, id), MacroWidgetRenderer.isNight(app)))
                    rv.setContentDescription(R.id.imgWidgetPartner, state.description)
                    if (open != null) rv.setOnClickPendingIntent(R.id.imgWidgetPartner,
                        PendingIntent.getActivity(app, 7350, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
                    manager.updateAppWidget(id, rv)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                pending?.finish()
            }
        }
    }

    /** Stejná konvence jako lišta parťáka: makromon_<poslední 2 číslice id>_<jméno>. */
    private fun sprite(ctx: Context, makromonId: String, name: String, shiny: Boolean): Bitmap? {
        val shortId = if (makromonId.length >= 3) makromonId.takeLast(2) else makromonId
        val resId = ctx.resources.getIdentifier("makromon_${shortId}_${name.lowercase().trim().replace(" ", "_")}", "drawable", ctx.packageName)
        if (resId == 0) return null
        if (shiny) cz.uhk.macroflow.pokemon.shiny.ShinySprites.bitmap(ctx, resId, makromonId)?.let { return it }
        return runCatching { BitmapFactory.decodeResource(ctx.resources, resId, BitmapFactory.Options().apply { inScaled = false }) }.getOrNull()
    }

    private fun sizePx(ctx: Context, manager: AppWidgetManager, id: Int): Int {
        val o = manager.getAppWidgetOptions(id)
        val wDp = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
        val hDp = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0).takeIf { it > 0 }
            ?: o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
        val dp = listOf(wDp, hDp).filter { it > 0 }.minOrNull() ?: 150
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp.toFloat(), ctx.resources.displayMetrics).toInt()
    }
}
