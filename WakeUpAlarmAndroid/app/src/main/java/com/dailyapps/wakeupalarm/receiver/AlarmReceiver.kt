package com.dailyapps.wakeupalarm.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.ContextCompat
import com.dailyapps.wakeupalarm.data.AlarmDao
import com.dailyapps.wakeupalarm.data.AndroidAlarmScheduler
import com.dailyapps.wakeupalarm.data.toDomain
import com.dailyapps.wakeupalarm.data.toEntity
import com.dailyapps.wakeupalarm.service.AlarmService
import com.dailyapps.wakeupalarm.util.AlarmSchedulerUtils
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject

private const val TAG = "AlarmReceiver"
const val EXTRA_ALARM_ID = "extra_alarm_id"

/**
 * BroadcastReceiver that receives the alarm intent from AlarmManager
 * and starts the AlarmService to handle ringing.
 *
 * For recurring alarms, this receiver automatically schedules the next occurrence.
 * For one-shot alarms, it disables the alarm after firing.
 */
@AndroidEntryPoint
class AlarmReceiver : BroadcastReceiver() {

    @Inject
    lateinit var alarmDao: AlarmDao

    @Inject
    lateinit var alarmScheduler: AndroidAlarmScheduler

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onReceive(context: Context, intent: Intent?) {
        val alarmId = intent?.getLongExtra(EXTRA_ALARM_ID, -1L) ?: -1L
        Log.d(TAG, "Alarm received for ID: $alarmId")

        // Start the foreground service to play ringtone
        val serviceIntent = Intent(context, AlarmService::class.java).apply {
            putExtra(EXTRA_ALARM_ID, alarmId)
        }

        // Use ContextCompat to start foreground service (handles API differences)
        ContextCompat.startForegroundService(context, serviceIntent)

        // Handle rescheduling in a coroutine
        val pendingResult = goAsync()
        scope.launch {
            try {
                handleAlarmRescheduling(alarmId)
            } catch (e: Exception) {
                Log.e(TAG, "Error handling alarm rescheduling", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    /**
     * Handle rescheduling logic for recurring alarms
     * or disable one-shot alarms
     */
    private suspend fun handleAlarmRescheduling(alarmId: Long) {
        val alarmEntity = alarmDao.getById(alarmId) ?: run {
            Log.w(TAG, "Alarm not found in database: $alarmId")
            return
        }

        val alarm = alarmEntity.toDomain()

        // Check if this is a recurring alarm
        if (AlarmSchedulerUtils.isRecurring(alarm.daysOfWeek)) {
            Log.d(TAG, "Recurring alarm fired. Scheduling next occurrence...")

            // Extract the alarm time (hour:minute) from the current trigger time
            val alarmTime = Instant.ofEpochMilli(alarm.timeMillis)
                .atZone(ZoneId.systemDefault())
                .toLocalTime()

            // Calculate next trigger time
            val nextTriggerMillis = AlarmSchedulerUtils.calculateNextTriggerTime(
                alarmTime = alarmTime,
                days = alarm.daysOfWeek
            )

            // Update the alarm with the new trigger time
            val updatedAlarm = alarm.copy(timeMillis = nextTriggerMillis)
            val updatedEntity = updatedAlarm.toEntity()

            // Save to database
            alarmDao.update(updatedEntity)

            // Schedule the next occurrence
            alarmScheduler.schedule(updatedEntity)

            Log.d(TAG, "Next occurrence scheduled for: $nextTriggerMillis")
        } else {
            // One-shot alarm - disable it after firing
            Log.d(TAG, "One-shot alarm fired. Disabling alarm...")
            alarmDao.toggleEnabled(alarmId, false)
        }
    }
}
