package com.dailyapps.wakeupalarm.presentation

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dailyapps.wakeupalarm.domain.Alarm
import com.dailyapps.wakeupalarm.domain.AlarmRepository
import com.dailyapps.wakeupalarm.util.VolumeChecker
import com.dailyapps.wakeupalarm.util.VolumeStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel for the alarm list screen.
 *
 * Exposes alarms as a Flow and provides methods to:
 * - Toggle alarm on/off
 * - Delete alarm
 * - Add new alarm (will be implemented in UI layer)
 * - Check volume and DND status
 */
@HiltViewModel
class AlarmListViewModel @Inject constructor(
    private val repository: AlarmRepository,
    application: Application
) : AndroidViewModel(application) {

    /**
     * Flow of all alarms from the database
     */
    val alarms: StateFlow<List<Alarm>> = repository.getAll()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _volumeStatus = MutableStateFlow(VolumeStatus())
    val volumeStatus: StateFlow<VolumeStatus> = _volumeStatus.asStateFlow()

    // BroadcastReceiver for volume changes
    private val volumeChangeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                "android.media.VOLUME_CHANGED_ACTION",
                AudioManager.RINGER_MODE_CHANGED_ACTION -> {
                    checkVolumeStatus()
                }
            }
        }
    }

    init {
        checkVolumeStatus()
        registerVolumeReceiver()
    }

    private fun registerVolumeReceiver() {
        val context = getApplication<Application>().applicationContext
        val filter = IntentFilter().apply {
            addAction("android.media.VOLUME_CHANGED_ACTION")
            addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
        }
        context.registerReceiver(volumeChangeReceiver, filter)
    }

    override fun onCleared() {
        super.onCleared()
        try {
            getApplication<Application>().applicationContext.unregisterReceiver(volumeChangeReceiver)
        } catch (_: Exception) {
            // Receiver was not registered or already unregistered
        }
    }

    /**
     * Check current volume and DND status
     */
    fun checkVolumeStatus() {
        val context = getApplication<Application>().applicationContext
        _volumeStatus.value = VolumeStatus(
            isVolumeLow = VolumeChecker.isAlarmVolumeLow(context),
            volumePercentage = VolumeChecker.getAlarmVolumePercentage(context),
            isDndBlocking = VolumeChecker.isDndBlockingAlarms(context),
            dndDescription = VolumeChecker.getDndStatusDescription(context)
        )
    }

    /**
     * Set alarm volume to a safe level
     */
    fun fixAlarmVolume() {
        VolumeChecker.setAlarmVolumeToSafe(getApplication<Application>().applicationContext)
        checkVolumeStatus() // Refresh status
    }

    /**
     * Toggle alarm enabled/disabled state
     * This will also schedule/cancel the alarm with AlarmManager
     */
    fun toggleAlarm(alarm: Alarm) {
        viewModelScope.launch {
            repository.toggleEnabled(alarm.id, !alarm.isEnabled)
        }
    }

    /**
     * Delete an alarm
     * This will cancel the scheduled alarm and remove from database
     */
    fun deleteAlarm(alarm: Alarm) {
        viewModelScope.launch {
            repository.delete(alarm.id)
        }
    }

    /**
     * Add or update an alarm
     */
    fun saveAlarm(alarm: Alarm) {
        viewModelScope.launch {
            if (alarm.id == 0L) {
                repository.insert(alarm)
            } else {
                repository.update(alarm)
            }
        }
    }
}
