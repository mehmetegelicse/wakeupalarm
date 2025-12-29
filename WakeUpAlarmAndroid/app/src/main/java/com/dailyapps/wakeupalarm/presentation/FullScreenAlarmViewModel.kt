package com.dailyapps.wakeupalarm.presentation

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dailyapps.wakeupalarm.domain.AlarmRepository
import com.dailyapps.wakeupalarm.domain.Difficulty
import com.dailyapps.wakeupalarm.domain.TaskType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val EXTRA_ALARM_ID = "extra_alarm_id"

data class FullScreenAlarmUiState(
    val taskType: TaskType = TaskType.MATH,
    val difficulty: Difficulty = Difficulty.EASY,
    val isLoading: Boolean = true
)

@HiltViewModel
class FullScreenAlarmViewModel @Inject constructor(
    private val repository: AlarmRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val alarmId: Long = savedStateHandle.get<Long>(EXTRA_ALARM_ID) ?: -1L

    private val _uiState = MutableStateFlow(FullScreenAlarmUiState())
    val uiState: StateFlow<FullScreenAlarmUiState> = _uiState.asStateFlow()

    init {
        Log.d("FullScreenViewModel", "ViewModel created with alarmId: $alarmId")
        loadAlarmDetails()
    }

    private fun loadAlarmDetails() {
        viewModelScope.launch {
            try {
                Log.d("FullScreenViewModel", "Loading alarm with ID: $alarmId")
                val alarm = repository.getById(alarmId)
                if (alarm != null) {
                    Log.d("FullScreenViewModel", "Alarm found - TaskType: ${alarm.taskType}, Difficulty: ${alarm.difficulty}")
                    _uiState.value = FullScreenAlarmUiState(
                        taskType = alarm.taskType,
                        difficulty = alarm.difficulty,
                        isLoading = false
                    )
                } else {
                    Log.e("FullScreenViewModel", "Alarm NOT found for ID: $alarmId")
                    // Fallback if alarm not found
                    _uiState.value = FullScreenAlarmUiState(
                        taskType = TaskType.MATH,
                        difficulty = Difficulty.EASY,
                        isLoading = false
                    )
                }
            } catch (e: Exception) {
                Log.e("FullScreenViewModel", "Error loading alarm: ${e.message}", e)
                _uiState.value = FullScreenAlarmUiState(
                    taskType = TaskType.MATH,
                    difficulty = Difficulty.EASY,
                    isLoading = false
                )
            }
        }
    }
}
