package com.sleepeasy.app.tile

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.sleepeasy.app.MainActivity
import com.sleepeasy.app.audio.Session
import com.sleepeasy.app.audio.SleepService
import com.sleepeasy.app.data.Store

/** Quick-settings "Sleep" tile: one tap starts or stops the saved mix. */
class SleepTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refresh()
    }

    override fun onClick() {
        super.onClick()
        if (Session.state.value.isActive) {
            Session.stopAll()
        } else {
            val store = Store(this)
            Session.startSleep(store.mix, store.timerMinutes)
            try {
                SleepService.ensureRunning(this)
            } catch (_: Exception) {
                // Some OEMs block background starts; fall back to opening the app.
                Session.stopAll()
                openApp()
            }
        }
        refresh()
    }

    private fun openApp() {
        val intent = Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= 34) {
            startActivityAndCollapse(
                PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE)
            )
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }

    private fun refresh() {
        val tile = qsTile ?: return
        val on = Session.state.value.isActive
        tile.state = if (on) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        if (Build.VERSION.SDK_INT >= 29) tile.subtitle = if (on) "Playing" else "Start sounds"
        tile.updateTile()
    }
}
