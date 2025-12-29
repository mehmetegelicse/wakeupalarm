package com.dailyapps.wakeupalarm.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dailyapps.wakeupalarm.data.AppRingtone
import com.dailyapps.wakeupalarm.data.RingtoneProvider
import com.dailyapps.wakeupalarm.domain.Alarm
import com.dailyapps.wakeupalarm.domain.AlarmRepository
import com.dailyapps.wakeupalarm.domain.DayOfWeek
import com.dailyapps.wakeupalarm.domain.Difficulty
import com.dailyapps.wakeupalarm.domain.TaskType
import com.dailyapps.wakeupalarm.util.AlarmSchedulerUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.util.*
import javax.inject.Inject

data class AlarmEditUiState(
    val time: LocalTime = LocalTime.of(7, 0),
    val selectedDays: Set<DayOfWeek> = emptySet(),
    val label: String = "",
    val isEnabled: Boolean = true,
    val ringtoneName: String = "siren", // Stores the filename (e.g., "siren")
    val taskType: TaskType = TaskType.MATH,
    val difficulty: Difficulty = Difficulty.EASY,
    val isLoading: Boolean = false,
    val isSaved: Boolean = false
)

@HiltViewModel
class AlarmEditViewModel @Inject constructor(
    private val repository: AlarmRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val alarmId: Long = savedStateHandle.get<Long>("alarmId") ?: -1L

    private val _uiState = MutableStateFlow(AlarmEditUiState())
    val uiState: StateFlow<AlarmEditUiState> = _uiState.asStateFlow()

    init {
        if (alarmId != -1L) {
            loadAlarm()
        }
    }

    private fun loadAlarm() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val alarm = repository.getById(alarmId)
                if (alarm != null) {
                    val calendar = Calendar.getInstance().apply {
                        timeInMillis = alarm.timeMillis
                    }
                    _uiState.update {
                        it.copy(
                            time = LocalTime.of(
                                calendar.get(Calendar.HOUR_OF_DAY),
                                calendar.get(Calendar.MINUTE)
                            ),
                            selectedDays = alarm.daysOfWeek,
                            label = alarm.label,
                            isEnabled = alarm.isEnabled,
                            difficulty = alarm.difficulty,
                            taskType = alarm.taskType,
                            ringtoneName = alarm.ringtoneName,
                            isLoading = false
                        )
                    }
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun updateTime(hour: Int, minute: Int) {
        _uiState.update { it.copy(time = LocalTime.of(hour, minute)) }
    }

    fun toggleDay(day: DayOfWeek) {
        _uiState.update { currentState ->
            val newDays = currentState.selectedDays.toMutableSet()
            if (newDays.contains(day)) {
                newDays.remove(day)
            } else {
                newDays.add(day)
            }
            currentState.copy(selectedDays = newDays)
        }
    }

    fun updateLabel(label: String) {
        _uiState.update { it.copy(label = label) }
    }

    fun updateTaskType(taskType: TaskType) {
        _uiState.update { it.copy(taskType = taskType) }
    }

    fun updateDifficulty(difficulty: Difficulty) {
        _uiState.update { it.copy(difficulty = difficulty) }
    }

    /**
     * Updates the alarm ringtone using the custom AppRingtone
     */
    fun updateRingtone(appRingtone: AppRingtone) {
        _uiState.update {
            it.copy(ringtoneName = appRingtone.fileName)
        }
    }

    fun saveAlarm() {
        viewModelScope.launch {
            val state = _uiState.value

            // Calculate next trigger time using the smart scheduling logic
            val nextTriggerMillis = AlarmSchedulerUtils.calculateNextTriggerTime(
                alarmTime = state.time,
                days = state.selectedDays
            )

            val alarm = Alarm(
                id = if (alarmId == -1L) 0L else alarmId,
                timeMillis = nextTriggerMillis,
                isEnabled = state.isEnabled,
                difficulty = state.difficulty,
                label = state.label,
                taskType = state.taskType,
                daysOfWeek = state.selectedDays,
                ringtoneName = state.ringtoneName
            )

            if (alarmId == -1L) {
                repository.insert(alarm)
            } else {
                repository.update(alarm)
            }

            _uiState.update { it.copy(isSaved = true) }
        }
    }

    fun deleteAlarm() {
        viewModelScope.launch {
            if (alarmId != -1L) {
                repository.delete(alarmId)
                _uiState.update { it.copy(isSaved = true) }
            }
        }
    }
}
