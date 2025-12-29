package com.dailyapps.wakeupalarm.util

import android.app.NotificationManager
import android.content.Context
import android.media.AudioManager
import android.os.Build

/**
 * Utility to check volume and Do Not Disturb settings
 */
object VolumeChecker {

    /**
     * Checks if alarm volume is too low (0 or below 30% of max)
     */
    fun isAlarmVolumeLow(context: Context): Boolean {
        return try {
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val currentVolume = audioManager.getStreamVolume(AudioManager.STREAM_ALARM)
            val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM)

            // Consider low if muted or below 30% of max
            currentVolume == 0 || currentVolume < (maxVolume * 0.3f)
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Gets the current alarm volume percentage (0-100)
     */
    fun getAlarmVolumePercentage(context: Context): Int {
        return try {
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val currentVolume = audioManager.getStreamVolume(AudioManager.STREAM_ALARM)
            val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM)

            if (maxVolume > 0) {
                ((currentVolume.toFloat() / maxVolume) * 100).toInt()
            } else {
                0
            }
        } catch (e: Exception) {
            0
        }
    }

    /**
     * Checks if Do Not Disturb might block alarms
     * Returns true if DND is on and might suppress alarms
     */
    fun isDndBlockingAlarms(context: Context): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                val filter = notificationManager.currentInterruptionFilter

                // INTERRUPTION_FILTER_NONE = Total silence (blocks everything including alarms)
                // INTERRUPTION_FILTER_PRIORITY = Priority only (might block alarms depending on settings)
                filter == NotificationManager.INTERRUPTION_FILTER_NONE ||
                        filter == NotificationManager.INTERRUPTION_FILTER_ALARMS // This actually allows alarms

                // Only warn for NONE mode which truly blocks alarms
                filter == NotificationManager.INTERRUPTION_FILTER_NONE
            } else {
                false
            }
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Gets a user-friendly description of current DND state
     */
    fun getDndStatusDescription(context: Context): String {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                when (notificationManager.currentInterruptionFilter) {
                    NotificationManager.INTERRUPTION_FILTER_NONE -> "Total Silence (blocks alarms)"
                    NotificationManager.INTERRUPTION_FILTER_PRIORITY -> "Priority Only"
                    NotificationManager.INTERRUPTION_FILTER_ALARMS -> "Alarms Only (safe)"
                    else -> "Off"
                }
            } else {
                "N/A"
            }
        } catch (e: Exception) {
            "Unknown"
        }
    }

    /**
     * Sets alarm volume to a safe level (70% of max)
     */
    fun setAlarmVolumeToSafe(context: Context) {
        try {
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM)
            val safeVolume = (maxVolume * 0.7f).toInt() // 70% of max

            audioManager.setStreamVolume(
                AudioManager.STREAM_ALARM,
                safeVolume,
                AudioManager.FLAG_SHOW_UI // Show volume UI to user
            )
        } catch (e: Exception) {
            // Ignore errors
        }
    }
}

data class VolumeStatus(
    val isVolumeLow: Boolean = false,
    val volumePercentage: Int = 100,
    val isDndBlocking: Boolean = false,
    val dndDescription: String = "Off"
)

