package cz.uhk.macroflow.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import cz.uhk.macroflow.R
import cz.uhk.macroflow.common.MainActivity
import cz.uhk.macroflow.data.AppDatabase
import cz.uhk.macroflow.tiles.WorkoutTileService
import cz.uhk.macroflow.training.QuickWorkout
import cz.uhk.macroflow.training.exercises.ExerciseLibrary
import cz.uhk.macroflow.training.log.WorkoutTemplates
import cz.uhk.macroflow.training.rest.RestNotifier
import cz.uhk.macroflow.training.rest.RestReceiver
import cz.uhk.macroflow.training.rest.RestTimer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

/**
 * Widget Trénink 2×1 (docs/adr/0187): čte společnou pauzu (0186). Odpočet je systémový Chronometer –
 * widget se překresluje jen při změně pauzy, na jejím konci, po konci okna tréninku a po půlnoci.
 */
class TrainingWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) =
        TrainingWidget.update(context, ids, goAsync())

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == TrainingWidget.ACTION_REFRESH) TrainingWidget.update(context, TrainingWidget.ids(context), goAsync())
        else super.onReceive(context, intent)
    }

    override fun onDisabled(context: Context) = TrainingWidget.cancelAlarm(context)
}

object TrainingWidget {
    const val ACTION_REFRESH = "cz.uhk.macroflow.widget.TRAINING_REFRESH"
    private const val RC_ALARM = 7341

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun ids(ctx: Context): IntArray =
        AppWidgetManager.getInstance(ctx).getAppWidgetIds(ComponentName(ctx, TrainingWidgetProvider::class.java))

    /** Po změně pauzy (RestTimer) – bez widgetů nic nedělá. */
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
                val ui = load(app)
                val manager = AppWidgetManager.getInstance(app)
                ids.forEach { manager.updateAppWidget(it, views(app, ui)) }
                scheduleNext(app, ui.nextRefreshAt)
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                pending?.finish()
            }
        }
    }

    private fun load(ctx: Context): TrainingWidgetModel.Ui {
        val rest = RestTimer.state(ctx)
        val today = LocalDate.now()
        val days = runCatching { AppDatabase.getDatabase(ctx).workoutDao().templateDaysSync() }.getOrDefault(emptyList())
        val todayDay = today.toEpochDay().toInt()
        val doneToday = days.filter { it.day == todayDay }.sumOf { it.sets }
        val dayName = today.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.ENGLISH)
        val kind = WorkoutTemplates.Kind.fromPlanType(
            ctx.getSharedPreferences("TrainingPrefs", Context.MODE_PRIVATE).getString("type_$dayName", "rest"))
        // co se dnes opravdu cvičilo má přednost před plánem (jako karta v Plánu) – jinak „Dnes volno · dnes 2 série“
        val trained = days.filter { it.day == todayDay }.maxByOrNull { it.sets }?.template?.let { WorkoutTemplates.label(it) }
        val plan = trained ?: kind?.let { WorkoutTemplates.label(WorkoutTemplates.key(it, WorkoutTemplates.variantForDays(it, days, todayDay))) }
        return TrainingWidgetModel.build(rest, System.currentTimeMillis(), QuickWorkout.endedAt(ctx),
            rest?.exerciseId?.let { ExerciseLibrary.byId(it)?.name }, plan, doneToday)
    }

    private fun views(ctx: Context, ui: TrainingWidgetModel.Ui): RemoteViews {
        val rv = RemoteViews(ctx.packageName, R.layout.widget_training)
        rv.setTextViewText(R.id.tvWtLabel, ui.label)
        rv.setTextViewText(R.id.tvWtSub, ui.sub)
        rv.setContentDescription(R.id.areaTraining, ui.description)
        val resting = ui.mode == TrainingWidgetModel.Mode.RESTING
        if (resting) {
            val base = SystemClock.elapsedRealtime() + (ui.endAt - System.currentTimeMillis())
            rv.setChronometer(R.id.chWtTimer, base, null, true)
            rv.setChronometerCountDown(R.id.chWtTimer, true)
        } else {
            rv.setChronometer(R.id.chWtTimer, SystemClock.elapsedRealtime(), null, false)
        }
        rv.setViewVisibility(R.id.chWtTimer, if (resting) View.VISIBLE else View.GONE)
        rv.setViewVisibility(R.id.tvWtTitle, if (resting) View.GONE else View.VISIBLE)
        rv.setTextViewText(R.id.tvWtTitle, ui.title)
        rv.setViewVisibility(R.id.colWtButtons, if (ui.mode == TrainingWidgetModel.Mode.IDLE) View.GONE else View.VISIBLE)

        val open = if (ui.mode == TrainingWidgetModel.Mode.IDLE) {
            PendingIntent.getActivity(ctx, 7342, Intent(ctx, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                .putExtra(WorkoutTileService.EXTRA_START_TRAINING, true),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        } else RestNotifier.openSession(ctx, edit = false)
        rv.setOnClickPendingIntent(R.id.areaTraining, open)
        rv.setOnClickPendingIntent(R.id.btnWtPlus, RestNotifier.action(ctx, RestReceiver.ACTION_PLUS))
        rv.setOnClickPendingIntent(R.id.btnWtRepeat, RestNotifier.action(ctx, RestReceiver.ACTION_REPEAT))
        return rv
    }

    private fun alarmIntent(ctx: Context) = PendingIntent.getBroadcast(
        ctx, RC_ALARM, Intent(ctx, TrainingWidgetProvider::class.java).setAction(ACTION_REFRESH),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    /** Nepřesný budík (bez buzení): na konci pauzy / okna tréninku, jinak chvíli po půlnoci. */
    private fun scheduleNext(ctx: Context, at: Long) {
        val midnight = LocalDate.now().plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() + 60_000
        val next = if (at > System.currentTimeMillis()) minOf(at + 1_000, midnight) else midnight
        (ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager).set(AlarmManager.RTC, next, alarmIntent(ctx))
    }

    fun cancelAlarm(ctx: Context) {
        (ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(alarmIntent(ctx))
    }
}
