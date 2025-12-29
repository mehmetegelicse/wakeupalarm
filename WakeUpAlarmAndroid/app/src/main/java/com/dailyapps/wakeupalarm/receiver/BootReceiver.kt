package com.dailyapps.wakeupalarm.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.dailyapps.wakeupalarm.data.AlarmDao
import com.dailyapps.wakeupalarm.data.AndroidAlarmScheduler
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val TAG = "BootReceiver"

/**
 * BroadcastReceiver to reschedule all enabled alarms when device reboots.
 * This is critical because AlarmManager alarms don't persist across reboots.
 */
@AndroidEntryPoint
class BootReceiver : BroadcastReceiver() {

    @Inject
    lateinit var alarmDao: AlarmDao

    @Inject
    lateinit var scheduler: AndroidAlarmScheduler

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED ||
            intent?.action == "android.intent.action.QUICKBOOT_POWERON") {

            Log.d(TAG, "Device booted. Rescheduling alarms...")

            // Use goAsync to allow coroutine to complete
            val pendingResult = goAsync()

            scope.launch {
                try {
                    // Get all enabled alarms from database
                    val enabledAlarms = alarmDao.getEnabledAlarms()

                    // Reschedule each enabled alarm
                    enabledAlarms.forEach { alarm ->
                        scheduler.schedule(alarm)
                        Log.d(TAG, "Rescheduled alarm ID: ${alarm.id}")
                    }

                    Log.d(TAG, "Rescheduled ${enabledAlarms.size} alarms")
                } catch (e: Exception) {
                    Log.e(TAG, "Error rescheduling alarms", e)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
