package com.unimate.campus.service

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.unimate.campus.UniMateApp
import com.unimate.campus.R
import com.unimate.campus.domain.alarm.AlarmScheduler
import com.unimate.campus.ui.alarm.AlarmRingActivity

class AlarmRingService : Service() {

    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null

    private var currentLabel: String = "起床闹钟"
    private var currentDetail: String = "到点啦"
    private var currentVibrate: Boolean = true
    private var currentSnoozeMinutes: Int = 5

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_DISMISS -> {
                stopAlarmAndSelf()
                return START_NOT_STICKY
            }
            ACTION_SNOOZE -> {
                val app = applicationContext as UniMateApp
                app.container.alarmScheduler.scheduleSnooze(
                    label = currentLabel,
                    detail = currentDetail,
                    vibrate = currentVibrate,
                    minutes = currentSnoozeMinutes
                )
                stopAlarmAndSelf()
                return START_NOT_STICKY
            }
            else -> {
                currentLabel = intent?.getStringExtra(AlarmScheduler.EXTRA_LABEL) ?: "起床闹钟"
                currentDetail = intent?.getStringExtra(AlarmScheduler.EXTRA_DETAIL) ?: "到点啦"
                currentVibrate = intent?.getBooleanExtra(AlarmScheduler.EXTRA_VIBRATE, true) ?: true
                currentSnoozeMinutes = intent?.getIntExtra(AlarmScheduler.EXTRA_SNOOZE_MINUTES, 5) ?: 5

                val notification = buildNotification(currentLabel, currentDetail, currentSnoozeMinutes)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                    )
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }

                startSoundAndVibration(currentVibrate)
                launchFullScreenActivity(currentLabel, currentDetail, currentSnoozeMinutes)
                return START_STICKY
            }
        }
    }

    private fun buildNotification(label: String, detail: String, snoozeMinutes: Int): Notification {
        val fullScreenIntent = Intent(this, AlarmRingActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(AlarmScheduler.EXTRA_LABEL, label)
            putExtra(AlarmScheduler.EXTRA_DETAIL, detail)
            putExtra(AlarmScheduler.EXTRA_SNOOZE_MINUTES, snoozeMinutes)
        }
        val fullScreenPending = PendingIntent.getActivity(
            this,
            5001,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissIntent = Intent(this, AlarmRingService::class.java).apply {
            action = ACTION_DISMISS
        }
        val dismissPending = PendingIntent.getService(
            this,
            5002,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(this, AlarmRingService::class.java).apply {
            action = ACTION_SNOOZE
        }
        val snoozePending = PendingIntent.getService(
            this,
            5003,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, AlarmScheduler.CHANNEL_ALARM)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(label)
            .setContentText(detail)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setFullScreenIntent(fullScreenPending, true)
            .setContentIntent(fullScreenPending)
            .addAction(0, "关闭闹钟", dismissPending)
            .addAction(0, "贪睡${snoozeMinutes}分钟", snoozePending)
            .build()
    }

    private fun launchFullScreenActivity(label: String, detail: String, snoozeMinutes: Int) {
        val intent = Intent(this, AlarmRingActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(AlarmScheduler.EXTRA_LABEL, label)
            putExtra(AlarmScheduler.EXTRA_DETAIL, detail)
            putExtra(AlarmScheduler.EXTRA_SNOOZE_MINUTES, snoozeMinutes)
        }
        runCatching { startActivity(intent) }
    }

    private fun startSoundAndVibration(vibrate: Boolean) {
        stopSoundAndVibration()
        val ringtoneUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        if (ringtoneUri != null) {
            runCatching {
                mediaPlayer = MediaPlayer().apply {
                    setDataSource(this@AlarmRingService, ringtoneUri)
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    isLooping = true
                    prepare()
                    start()
                }
            }
        }

        if (vibrate) {
            val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            vibrator = vib
            val pattern = longArrayOf(0, 600, 400, 600, 800)
            vib.vibrate(VibrationEffect.createWaveform(pattern, 0))
        }
    }

    private fun stopSoundAndVibration() {
        runCatching {
            mediaPlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        }
        mediaPlayer = null
        runCatching { vibrator?.cancel() }
        vibrator = null
    }

    private fun stopAlarmAndSelf() {
        stopSoundAndVibration()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        stopSoundAndVibration()
        super.onDestroy()
    }

    companion object {
        const val NOTIFICATION_ID = 9001
        const val ACTION_START_RING = "com.unimate.campus.ACTION_START_RING"
        const val ACTION_DISMISS = "com.unimate.campus.ACTION_DISMISS"
        const val ACTION_SNOOZE = "com.unimate.campus.ACTION_SNOOZE"
    }
}
