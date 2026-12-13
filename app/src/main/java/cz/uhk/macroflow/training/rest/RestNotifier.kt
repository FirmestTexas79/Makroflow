package cz.uhk.macroflow.training.rest

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import cz.uhk.macroflow.R
import cz.uhk.macroflow.common.MainActivity
import cz.uhk.macroflow.training.exercises.ExerciseLibrary

/**
 * Notifikace pauzy (docs/adr/0186): během pauzy odpočet (systémový chronometr – nic neběží na pozadí) a tlačítka
 * „Zopakovat předešlou sérii“, „+30 s“, „Upravit“; na konci přesný budík → vibrace a „Konec pauzy – další série“.
 * Přesný budík jen s oprávněním (Android 12+), jinak nepřesný – konec pak může přijít o pár desítek vteřin později.
 */
object RestNotifier {

    /** Běžná důležitost bez zvuku: tichý kanál by systém schoval mezi „Tiché“ a na zamčeném displeji často vůbec. */
    const val CH_REST = "rest_timer_v2"
    const val CH_REST_END = "rest_timer_end"
    private const val ID_RUNNING = 4701
    private const val ID_END = 4702
    const val EXTRA_OPEN_SESSION = "rest_open_session"
    const val EXTRA_EDIT_LAST = "rest_edit_last"

    private fun channels(ctx: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = ctx.getSystemService(NotificationManager::class.java) ?: return
        if (nm.getNotificationChannel("rest_timer") != null) nm.deleteNotificationChannel("rest_timer")
        if (nm.getNotificationChannel(CH_REST) == null) nm.createNotificationChannel(
            NotificationChannel(CH_REST, "Pauza mezi sériemi", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Odpočet pauzy s tlačítky Zopakovat sérii a +30 s"; setShowBadge(false)
                setSound(null, null); enableVibration(false)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            })
        if (nm.getNotificationChannel(CH_REST_END) == null) nm.createNotificationChannel(
            NotificationChannel(CH_REST_END, "Konec pauzy", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Konec pauzy – další série (vibrace obstará aplikace)"; setSound(null, null); enableVibration(false); setShowBadge(false)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            })
    }

    /** Podle stavu: běží → notifikace s odpočtem + budík na konec; skončila → „Konec pauzy“; nic → vše pryč. */
    fun update(ctx: Context, s: RestState?, status: RestStatus, postEnd: Boolean = true) {
        val nm = NotificationManagerCompat.from(ctx)
        // vypnuto v Nastavení → pauza jen v aplikaci, bez notifikace a budíku
        val st = if (cz.uhk.macroflow.common.AppSettings.restReminder(ctx)) status else RestStatus.None
        when (st) {
            is RestStatus.Running -> {
                schedule(ctx, st.endAt)
                runCatching { nm.cancel(ID_END) }
                post(ctx, ID_RUNNING, build(ctx, s ?: return, running = true, endAt = st.endAt))
            }
            is RestStatus.Over -> {
                cancelAlarm(ctx)
                runCatching { nm.cancel(ID_RUNNING) }
                if (postEnd) post(ctx, ID_END, build(ctx, s ?: return, running = false, endAt = st.endAt))
            }
            RestStatus.None -> {
                cancelAlarm(ctx)
                runCatching { nm.cancel(ID_RUNNING); nm.cancel(ID_END) }
            }
        }
    }

    private fun post(ctx: Context, id: Int, n: android.app.Notification) {
        channels(ctx)
        runCatching { if (NotificationManagerCompat.from(ctx).areNotificationsEnabled()) NotificationManagerCompat.from(ctx).notify(id, n) }
    }

    private fun build(ctx: Context, s: RestState, running: Boolean, endAt: Long): android.app.Notification {
        val name = ExerciseLibrary.byId(s.exerciseId)?.name ?: "Série"
        val b = NotificationCompat.Builder(ctx, if (running) CH_REST else CH_REST_END)
            .setSmallIcon(R.drawable.ic_logo_white)
            .setContentIntent(activity(ctx, 1, edit = false))
            .setOnlyAlertOnce(true)
            .setCategory(if (running) NotificationCompat.CATEGORY_STOPWATCH else NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(0, "Zopakovat předešlou sérii", broadcast(ctx, RestReceiver.ACTION_REPEAT))
            .addAction(0, "+30 s", broadcast(ctx, RestReceiver.ACTION_PLUS))
            .addAction(0, "Upravit", activity(ctx, 2, edit = true))
        val last = if (s.setLabel.isNotEmpty()) "minule ${s.setLabel}" else ""
        if (running) {
            b.setContentTitle("Pauza · $name")
                .setContentText(listOf(last, "pak další série").filter { it.isNotEmpty() }.joinToString(" · "))
                .setOngoing(true).setUsesChronometer(true).setWhen(endAt).setShowWhen(true)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) b.setChronometerCountDown(true)
        } else {
            b.setContentTitle("Konec pauzy – další série")
                .setContentText(listOf(name, last).filter { it.isNotEmpty() }.joinToString(" · "))
                .setAutoCancel(true).setTimeoutAfter(10 * 60_000L)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
        }
        return b.build()
    }

    /** Tlačítko notifikace / widgetu Trénink (+30 s, Zopakovat). */
    fun action(ctx: Context, action: String): PendingIntent = broadcast(ctx, action)

    /** Otevře rozdělaný trénink (s [edit] rovnou zápis další série). */
    fun openSession(ctx: Context, edit: Boolean): PendingIntent = activity(ctx, if (edit) 2 else 1, edit)

    private fun broadcast(ctx: Context, action: String) = PendingIntent.getBroadcast(ctx, action.hashCode(),
        Intent(ctx, RestReceiver::class.java).setAction(action), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    private fun activity(ctx: Context, req: Int, edit: Boolean) = PendingIntent.getActivity(ctx, 4700 + req,
        Intent(ctx, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .putExtra(EXTRA_OPEN_SESSION, true).putExtra(EXTRA_EDIT_LAST, edit),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    // ── Budík na konec pauzy ──────────────────────────────────────────────────

    private fun alarmIntent(ctx: Context) = PendingIntent.getBroadcast(ctx, 4710,
        Intent(ctx, RestReceiver::class.java).setAction(RestReceiver.ACTION_END), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    /** Přesně, když to Android dovolí (varianta A), jinak nepřesně (varianta C). */
    private fun schedule(ctx: Context, at: Long) {
        val am = ctx.getSystemService(AlarmManager::class.java) ?: return
        val pi = alarmIntent(ctx)
        runCatching {
            if (canExact(ctx)) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        }
    }

    fun canExact(ctx: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || ctx.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() == true

    private fun cancelAlarm(ctx: Context) {
        runCatching { ctx.getSystemService(AlarmManager::class.java)?.cancel(alarmIntent(ctx)) }
    }

    fun vibrate(ctx: Context) {
        @Suppress("DEPRECATION")
        val vib = if (Build.VERSION.SDK_INT >= 31)
            (ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? android.os.VibratorManager)?.defaultVibrator
        else ctx.getSystemService(Context.VIBRATOR_SERVICE) as? android.os.Vibrator
        runCatching { vib?.vibrate(android.os.VibrationEffect.createWaveform(longArrayOf(0, 180, 120, 260), -1)) }
    }
}
