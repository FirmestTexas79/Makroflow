package cz.uhk.macroflow.tiles

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import cz.uhk.macroflow.R
import cz.uhk.macroflow.common.MainActivity
import cz.uhk.macroflow.training.rest.RestStatus
import cz.uhk.macroflow.training.rest.RestTimer

/**
 * Dlaždice „Začít trénink“ (docs/adr/0187): otevře aplikaci rovnou v dnešním tréninku; běží-li pauza
 * (rozdělaný trénink), vrátí se do něj. Podtitulek ukáže „Pauza“, když běží.
 */
class WorkoutTileService : TileService() {

    companion object {
        const val EXTRA_START_TRAINING = "tile_start_training"
    }

    override fun onStartListening() {
        super.onStartListening()
        val t = qsTile ?: return
        val resting = RestTimer.status(applicationContext) != RestStatus.None
        t.label = if (resting) "Zpět na trénink" else "Začít trénink"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) t.subtitle = if (resting) "Pauza běží" else "Makroflow"
        t.icon = Icon.createWithResource(this, R.drawable.ic_ls_lift)
        t.state = if (resting) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        t.updateTile()
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    override fun onClick() {
        super.onClick()
        val intent = Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .putExtra(EXTRA_START_TRAINING, true)
        val go = {
            if (Build.VERSION.SDK_INT >= 34) {
                startActivityAndCollapse(PendingIntent.getActivity(this, 7320, intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
            } else {
                @Suppress("DEPRECATION") startActivityAndCollapse(intent)
            }
        }
        if (isLocked) unlockAndRun { go() } else go()
    }
}
