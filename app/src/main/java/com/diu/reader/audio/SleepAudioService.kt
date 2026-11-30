package com.diu.reader.audio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.diu.reader.DiuApp
import com.diu.reader.MainActivity
import com.diu.reader.R

class SleepAudioService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            val app = application as? DiuApp
            app?.stopAmbientAndTimerFromNotification()
            stopSelf()
            return START_NOT_STICKY
        }

        val trackLabel = intent?.getStringExtra(EXTRA_TRACK_LABEL) ?: "Âm thanh ru ngủ"
        val timerLabel = intent?.getStringExtra(EXTRA_TIMER_LABEL).orEmpty()

        ensureChannel()
        val notification = buildNotification(trackLabel, timerLabel)
        runCatching {
            val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            } else {
                0
            }
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, serviceType)
        }.onFailure {
            stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun ensureChannel() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val existing = manager.getNotificationChannel(CHANNEL_ID)
        if (existing != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.sleep_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.sleep_channel_desc)
            setShowBadge(false)
            setSound(null, null)
            enableVibration(false)
        }
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(trackLabel: String, timerLabel: String): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, SleepAudioService::class.java).apply {
                action = ACTION_STOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val contentText = if (timerLabel.isNotBlank()) {
            "$trackLabel · Tự tắt sau $timerLabel"
        } else {
            "$trackLabel · Đang phát nền êm dịu"
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_sleep_moon)
            .setContentTitle("Dịu")
            .setContentText(contentText)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openIntent)
            .addAction(0, "Tắt", stopIntent)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "diu_sleep_audio_channel"
        private const val NOTIFICATION_ID = 4109
        const val ACTION_UPDATE = "com.diu.reader.action.UPDATE_AUDIO"
        const val ACTION_STOP = "com.diu.reader.action.STOP_AUDIO"
        const val EXTRA_TRACK_LABEL = "extra_track_label"
        const val EXTRA_TIMER_LABEL = "extra_timer_label"

        fun sync(context: Context, active: Boolean, trackLabel: String, timerLabel: String) {
            if (!active) {
                runCatching {
                    context.stopService(Intent(context, SleepAudioService::class.java))
                }
                return
            }
            val intent = Intent(context, SleepAudioService::class.java).apply {
                action = ACTION_UPDATE
                putExtra(EXTRA_TRACK_LABEL, trackLabel)
                putExtra(EXTRA_TIMER_LABEL, timerLabel)
            }
            runCatching {
                context.startForegroundService(intent)
            }
        }
    }
}
