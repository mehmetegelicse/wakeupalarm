package com.dailyapps.wakeupalarm.service

import android.app.*
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.util.Log
import androidx.core.app.NotificationCompat
import com.dailyapps.wakeupalarm.FullScreenAlarmActivity
import com.dailyapps.wakeupalarm.domain.AlarmRepository
import com.dailyapps.wakeupalarm.receiver.EXTRA_ALARM_ID
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val TAG = "AlarmService"
private const val CHANNEL_ID = "purewake_alarm_channel"
private const val CHANNEL_NAME = "Alarms"
private const val NOTIFICATION_ID = 1001
const val ACTION_STOP_ALARM = "com.dailyapps.wakeupalarm.action.STOP_ALARM"

/**
 * Foreground service that:
 * 1. Plays the alarm ringtone continuously using MediaPlayer
 * 2. Shows a high-priority notification with full-screen intent
 * 3. Launches the FullScreenAlarmActivity to show puzzle over lock screen
 * 4. Keeps the device awake using WakeLock
 */
@AndroidEntryPoint
class AlarmService : Service() {

    @Inject
    lateinit var alarmRepository: AlarmRepository

    private var mediaPlayer: MediaPlayer? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var vibrator: Vibrator? = null
    private var alarmId: Long = -1L
    private var previousAlarmVolume: Int = -1

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "AlarmService created")
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d(TAG, "onStartCommand: action=${intent?.action}")

        when (intent?.action) {
            ACTION_STOP_ALARM -> {
                Log.d(TAG, "Stop action received")
                stopAlarm()
                return START_NOT_STICKY
            }
            else -> {
                alarmId = intent?.getLongExtra(EXTRA_ALARM_ID, -1L) ?: -1L
                startAlarm()
                return START_STICKY
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        Log.d(TAG, "AlarmService destroyed")
        serviceScope.cancel()
        releaseResources()
        super.onDestroy()
    }

    private fun startAlarm() {
        // Acquire wake lock to keep CPU running
        acquireWakeLock()

        // CRITICAL: Force max alarm volume
        forceMaxAlarmVolume()

        // Start as foreground service with notification
        val notification = createNotification()
        startForeground(NOTIFICATION_ID, notification)

        // Start ringtone
        startRingtone()

        // Start vibration
        startVibration()

        // Launch full-screen activity
        launchFullScreenActivity()
    }

    private fun stopAlarm() {
        releaseResources()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun acquireWakeLock() {
        try {
            val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = powerManager.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "PureWake::AlarmWakeLock"
            ).apply {
                acquire(10 * 60 * 1000L) // 10 minutes max
            }
            Log.d(TAG, "WakeLock acquired")
        } catch (e: Exception) {
            Log.e(TAG, "Error acquiring wake lock", e)
        }
    }

    private fun startRingtone() {
        serviceScope.launch {
            try {
                val alarm = if (alarmId != -1L) alarmRepository.getById(alarmId) else null
                val ringtoneName = alarm?.ringtoneName ?: "siren"

                Log.d(TAG, "Starting ringtone: $ringtoneName")

                // Robust filename-based identification
                val soundId = resources.getIdentifier(ringtoneName, "raw", packageName)

                mediaPlayer = if (soundId != 0) {
                    MediaPlayer.create(this@AlarmService, soundId)
                } else {
                    Log.w(TAG, "Sound resource $ringtoneName not found, falling back to default")
                    val fallbackUri = RingtoneManager.getActualDefaultRingtoneUri(
                        this@AlarmService,
                        RingtoneManager.TYPE_ALARM
                    )
                    MediaPlayer().apply {
                        setDataSource(applicationContext, fallbackUri)
                    }
                }

                mediaPlayer?.apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    isLooping = true
                    if (soundId == 0) prepare() // Only if manually created without resource ID
                    start()
                }

                Log.d(TAG, "Ringtone started successfully")
            } catch (e: Exception) {
                Log.e(TAG, "Critical error starting ringtone", e)
                mediaPlayer?.release()
                mediaPlayer = null
            }
        }
    }

    private fun startVibration() {
        try {
            vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as android.os.VibratorManager
                vibratorManager.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }

            val pattern = longArrayOf(0, 1000, 1000) // vibrate for 1s, pause 1s, repeat

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(
                    VibrationEffect.createWaveform(pattern, 0)
                )
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(pattern, 0)
            }
            Log.d(TAG, "Vibration started")
        } catch (e: Exception) {
            Log.e(TAG, "Error starting vibration", e)
        }
    }

    private fun launchFullScreenActivity() {
        val fullScreenIntent = Intent(this, FullScreenAlarmActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_NO_USER_ACTION or
                    Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_ALARM_ID, alarmId)
        }

        try {
            startActivity(fullScreenIntent)
            Log.d(TAG, "Full-screen activity launched with alarmId: $alarmId")
        } catch (e: Exception) {
            Log.e(TAG, "Error launching full-screen activity", e)
        }
    }

    private fun createNotification(): Notification {
        // Full-screen intent to launch activity
        val fullScreenIntent = Intent(this, FullScreenAlarmActivity::class.java).apply {
            putExtra(EXTRA_ALARM_ID, alarmId)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        val fullScreenPendingIntent = PendingIntent.getActivity(
            this,
            alarmId.toInt(),  // Unique request code per alarm
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0
        )

        // Stop action
        val stopIntent = Intent(this, AlarmService::class.java).apply {
            action = ACTION_STOP_ALARM
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            0,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("PureWake Alarm")
            .setContentText("Alarm is ringing")
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setOngoing(true)
            .setAutoCancel(false)
            .addAction(
                android.R.drawable.ic_media_pause,
                "Dismiss",
                stopPendingIntent
            )
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alarm notifications"
                setSound(null, null) // No sound - we use MediaPlayer
                enableVibration(false) // We handle vibration manually
            }

            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun forceMaxAlarmVolume() {
        try {
            val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager

            // Save current volume to restore later
            previousAlarmVolume = audioManager.getStreamVolume(AudioManager.STREAM_ALARM)

            // Get max volume and set it
            val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM)
            audioManager.setStreamVolume(
                AudioManager.STREAM_ALARM,
                maxVolume,
                0 // No flags - don't show UI
            )

            Log.d(TAG, "Alarm volume forced to MAX: $maxVolume (was: $previousAlarmVolume)")
        } catch (e: Exception) {
            Log.e(TAG, "Error forcing max alarm volume", e)
        }
    }

    /**
     * Restores the previous alarm volume when alarm is dismissed
     */
    private fun restoreAlarmVolume() {
        if (previousAlarmVolume >= 0) {
            try {
                val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
                audioManager.setStreamVolume(
                    AudioManager.STREAM_ALARM,
                    previousAlarmVolume,
                    0
                )
                Log.d(TAG, "Alarm volume restored to: $previousAlarmVolume")
            } catch (e: Exception) {
                Log.e(TAG, "Error restoring alarm volume", e)
            }
        }
    }

    private fun releaseResources() {
        // Restore alarm volume first
        restoreAlarmVolume()

        // Stop ringtone
        try {
            mediaPlayer?.stop()
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping media player", e)
        }
        mediaPlayer?.release()
        mediaPlayer = null

        // Stop vibration
        vibrator?.cancel()
        vibrator = null

        // Release wake lock
        try {
            wakeLock?.release()
        } catch (e: Exception) {
            Log.e(TAG, "Error releasing wake lock", e)
        }
        wakeLock = null

        Log.d(TAG, "Resources released")
    }
}
