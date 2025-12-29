package com.dailyapps.wakeupalarm.data

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.dailyapps.wakeupalarm.receiver.AlarmReceiver
import com.dailyapps.wakeupalarm.util.AlarmSchedulerUtils
import java.time.Instant
import java.time.ZoneId

private const val TAG = "AndroidAlarmScheduler"
private const val EXTRA_ALARM_ID = "extra_alarm_id"

/**
 * Schedules and cancels alarms using Android's AlarmManager.
 * Uses setExactAndAllowWhileIdle to fire during Doze mode.
 * Handles Android 12+ (API 31) SCHEDULE_EXACT_ALARM permission requirements.
 * Supports both one-shot and recurring alarms.
 */
class AndroidAlarmScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    /**
     * Schedule an exact alarm for the given entity
     * For recurring alarms, recalculates the next trigger time to ensure accuracy
     */
    fun schedule(alarmEntity: AlarmEntity) {
        // Check if we can schedule exact alarms on Android 12+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (!alarmManager.canScheduleExactAlarms()) {
                Log.w(TAG, "Cannot schedule exact alarms. Permission not granted.")
                // In a real app, you'd prompt the user to grant permission
                return
            }
        }

        // Recalculate trigger time to ensure it's correct
        val alarm = alarmEntity.toDomain()
        val alarmTime = Instant.ofEpochMilli(alarm.timeMillis)
            .atZone(ZoneId.systemDefault())
            .toLocalTime()

        val triggerAtMillis = AlarmSchedulerUtils.calculateNextTriggerTime(
            alarmTime = alarmTime,
            days = alarm.daysOfWeek
        )

        val pendingIntent = createPendingIntent(alarmEntity.id)

        try {
            // Use setExactAndAllowWhileIdle for precise timing even in Doze mode
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
            Log.d(TAG, "Alarm scheduled for ID: ${alarmEntity.id} at $triggerAtMillis (recurring: ${AlarmSchedulerUtils.isRecurring(alarm.daysOfWeek)})")
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException scheduling alarm", e)
        }
    }

    /**
     * Cancel a scheduled alarm
     */
    fun cancel(alarmId: Long) {
        val pendingIntent = createPendingIntent(alarmId)
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
        Log.d(TAG, "Alarm cancelled for ID: $alarmId")
    }

    /**
     * Create a PendingIntent for the alarm
     */
    private fun createPendingIntent(alarmId: Long): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra(EXTRA_ALARM_ID, alarmId)
        }

        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }

        return PendingIntent.getBroadcast(
            context,
            alarmId.toInt(), // Using alarmId as request code to keep intents unique
            intent,
            flags
        )
    }
}
