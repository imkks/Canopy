package com.krish.canopy.audio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import com.krish.canopy.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Media-playback foreground service for [CanopyAudioPlayer].
 *
 * The player itself is a singleton; this service only provides the
 * notification (with pause/stop actions) and the foreground-service
 * lifetime Android requires for reliable background audio. It observes
 * player state and stops itself as soon as playback pauses or ends, so it
 * never lingers. Started from the UI while the app is in the foreground.
 *
 * Manifest (coordinator): FOREGROUND_SERVICE +
 * FOREGROUND_SERVICE_MEDIA_PLAYBACK permissions; this service with
 * android:foregroundServiceType="mediaPlayback", exported=false.
 */
class AudioPlaybackService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
        scope.launch {
            CanopyAudioPlayer.state.collect { state ->
                if (state.isPlaying && state.track != null) {
                    startForegroundWith(buildNotification(state))
                } else {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PAUSE -> CanopyAudioPlayer.pause()
            ACTION_STOP -> CanopyAudioPlayer.stop()
            else -> {
                // Must call startForeground promptly after
                // startForegroundService, even if state has not updated yet.
                val state = CanopyAudioPlayer.state.value
                startForegroundWith(buildNotification(state))
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun startForegroundWith(notification: Notification) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID, notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        }
    }

    private fun buildNotification(state: PlayerState): Notification {
        val openApp = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val pauseIntent = PendingIntent.getService(
            this, 1,
            Intent(this, AudioPlaybackService::class.java).setAction(ACTION_PAUSE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val stopIntent = PendingIntent.getService(
            this, 2,
            Intent(this, AudioPlaybackService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val track = state.track
        return Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle(track?.title ?: "Canopy audio")
            .setContentText(
                track?.subtitle ?: "Playing",
            )
            .setContentIntent(openApp)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(
                Notification.Action.Builder(
                    android.R.drawable.ic_media_pause, "Pause", pauseIntent,
                ).build(),
            )
            .addAction(
                Notification.Action.Builder(
                    android.R.drawable.ic_menu_close_clear_cancel, "Stop", stopIntent,
                ).build(),
            )
            .build()
    }

    private fun ensureChannel() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID, "Audio playback",
                    NotificationManager.IMPORTANCE_LOW,
                ).apply { description = "Shows while Canopy audio is playing" },
            )
        }
    }

    companion object {
        private const val CHANNEL_ID = "canopy_audio"
        private const val NOTIFICATION_ID = 4101
        const val ACTION_PAUSE = "com.krish.canopy.audio.PAUSE"
        const val ACTION_STOP = "com.krish.canopy.audio.STOP"
    }
}
