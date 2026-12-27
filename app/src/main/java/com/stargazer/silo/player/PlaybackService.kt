package com.stargazer.silo.player

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.stargazer.silo.AppGraph
import com.stargazer.silo.MainActivity
import com.stargazer.silo.R
import com.stargazer.silo.data.MediaItem

/**
 * Minimal foreground service that keeps audio alive while the app is in the
 * background and mirrors the current track in a notification.
 */
class PlaybackService : Service() {

    companion object {
        const val CHANNEL_ID = "silo_playback"
        const val NOTIFICATION_ID = 4202

        @Volatile private var title: String? = null
        @Volatile private var playing: Boolean = false

        fun update(context: Context, item: MediaItem?, isPlaying: Boolean) {
            title = item?.title ?: item?.uploader
            playing = isPlaying
            if (item == null) {
                runCatching { context.stopService(Intent(context, PlaybackService::class.java)) }
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
        startForeground(NOTIFICATION_ID, buildNotification())
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, buildNotification())
        val player = AppGraph.playback.player
        if (!player.isPlaying && player.playbackState == androidx.media3.common.Player.STATE_IDLE) {
            stopForegroundCompat()
            stopSelf()
        }
        return START_STICKY
    }

    override fun onDestroy() {
        stopForegroundCompat()
        super.onDestroy()
    }

    private fun stopForegroundCompat() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Playback",
                NotificationManager.IMPORTANCE_LOW,
            ).apply { description = "Now playing" }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val open = PendingIntent.getActivity(
            this,
            1,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(title ?: "Silo")
            .setContentText(if (playing) "Playing" else "Paused")
            .setSmallIcon(R.drawable.ic_stat_play)
            .setContentIntent(open)
            .setOngoing(playing)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }
}
