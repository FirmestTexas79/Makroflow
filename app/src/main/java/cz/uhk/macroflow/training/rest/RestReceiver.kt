package cz.uhk.macroflow.training.rest

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import cz.uhk.macroflow.data.AppDatabase
import cz.uhk.macroflow.training.log.WorkoutRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Budík na konec pauzy a tlačítka v notifikaci (docs/adr/0186). */
class RestReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_END = "cz.uhk.macroflow.REST_END"
        const val ACTION_PLUS = "cz.uhk.macroflow.REST_PLUS"
        const val ACTION_REPEAT = "cz.uhk.macroflow.REST_REPEAT"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val ctx = context.applicationContext
        when (intent.action) {
            ACTION_END -> {
                if (RestTimer.claimAlert(ctx)) RestNotifier.vibrate(ctx)
                cz.uhk.macroflow.widget.TrainingWidget.refresh(ctx)
            }
            ACTION_PLUS -> RestTimer.plus30(ctx)
            ACTION_REPEAT -> {
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        // stejný cvik, váha, opakování i druh série jako minule – nová pauza se spustí sama
                        val last = AppDatabase.getDatabase(ctx).workoutDao().lastSet()
                        val now = System.currentTimeMillis()
                        if (last != null && now - last.createdAt < RestCore.ACTIVE_WINDOW_MS) {
                            WorkoutRepository.log(ctx, last.copy(id = 0, createdAt = now, date = LocalDate.now().toString(), tags = ""))
                        } else RestTimer.clear(ctx)
                    } finally { pending.finish() }
                }
            }
        }
    }
}
