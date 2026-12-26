package com.krish.canopy.tile

import android.app.PendingIntent
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.krish.canopy.MainActivity

/**
 * Quick Settings tile: one swipe + one tap from anywhere to the SOS flow.
 * Opens MainActivity with intent extra "route" = "sos".
 *
 * API notes:
 * - On a locked device we [unlockAndRun] first, so the urge flow never
 *   dead-ends on the lock screen.
 * - `startActivityAndCollapse(Intent)` was deprecated in API 34 in favour
 *   of the PendingIntent overload (which only exists on API 34+), so we
 *   branch on SDK level and suppress the deprecation on the legacy path.
 */
class SosTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        qsTile?.apply {
            label = "SOS — ride the urge"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                subtitle = "Canopy · no PIN needed"
            }
            icon = Icon.createWithResource(
                this@SosTileService,
                com.krish.canopy.R.drawable.ic_tile_sos
            )
            // Always available, never "on": SOS is an action, not a toggle.
            state = Tile.STATE_INACTIVE
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        if (isLocked) {
            unlockAndRun { launchSos() }
        } else {
            launchSos()
        }
    }

    private fun launchSos() {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("route", "sos")
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            // API 34+: PendingIntent overload (Intent overload deprecated).
            val pendingIntent = PendingIntent.getActivity(
                this,
                REQUEST_SOS_TILE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            startActivityAndCollapse(pendingIntent)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }

    private companion object {
        const val REQUEST_SOS_TILE = 4201
    }
}
