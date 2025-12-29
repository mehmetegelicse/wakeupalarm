package com.dailyapps.wakeupalarm.domain

import kotlinx.coroutines.flow.Flow

/**
 * Task types for dismissing the alarm
 */
enum class TaskType {
    MATH,    // Solve math problems
    SHAKE    // Shake the device
}

/**
 * Domain model for an alarm
 */
data class Alarm(
    val id: Long = 0L,
    val timeMillis: Long,
    val isEnabled: Boolean = true,
    val difficulty: Difficulty = Difficulty.EASY,
    val label: String = "",
    val taskType: TaskType = TaskType.MATH,
    val daysOfWeek: Set<DayOfWeek> = emptySet(), // Which days to repeat
    val ringtoneName: String = "siren" // Filename of the sound in res/raw (e.g. "siren")
)

/**
 * Days of the week for alarm repetition
 */
enum class DayOfWeek {
    MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY, SATURDAY, SUNDAY
}

/**
 * Difficulty levels for the math puzzle
 */
enum class Difficulty {
    EASY,    // Simple addition/subtraction
    MEDIUM,  // Multiplication
    HARD     // Complex multi-step problems
}

/**
 * Repository interface for alarm operations
 */
interface AlarmRepository {
    suspend fun insert(alarm: Alarm): Long
    suspend fun update(alarm: Alarm)
    suspend fun delete(alarmId: Long)
    suspend fun toggleEnabled(alarmId: Long, enabled: Boolean)
    fun getAll(): Flow<List<Alarm>>
    suspend fun getById(id: Long): Alarm?
}
