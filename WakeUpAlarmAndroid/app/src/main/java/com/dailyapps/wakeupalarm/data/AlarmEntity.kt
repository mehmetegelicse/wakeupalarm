package com.dailyapps.wakeupalarm.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.dailyapps.wakeupalarm.domain.Alarm
import com.dailyapps.wakeupalarm.domain.DayOfWeek
import com.dailyapps.wakeupalarm.domain.Difficulty
import com.dailyapps.wakeupalarm.domain.TaskType

/**
 * Room entity for storing alarms
 */
@Entity(tableName = "alarms")
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val timeMillis: Long,
    val isEnabled: Boolean = true,
    val difficulty: String = Difficulty.EASY.name,
    val label: String = "",
    val taskType: String = TaskType.MATH.name,
    val daysOfWeek: String = "", // Comma-separated day names
    val ringtoneName: String = "siren" // Filename of the sound in res/raw
)

/**
 * Extension functions for mapping between domain and data layer
 */
fun AlarmEntity.toDomain(): Alarm = Alarm(
    id = id,
    timeMillis = timeMillis,
    isEnabled = isEnabled,
    difficulty = try {
        Difficulty.valueOf(difficulty)
    } catch (_: IllegalArgumentException) {
        Difficulty.EASY
    },
    label = label,
    taskType = try {
        TaskType.valueOf(taskType)
    } catch (_: IllegalArgumentException) {
        TaskType.MATH
    },
    daysOfWeek = if (daysOfWeek.isNotEmpty()) {
        daysOfWeek.split(",").mapNotNull { dayName ->
            try {
                DayOfWeek.valueOf(dayName.trim())
            } catch (_: IllegalArgumentException) {
                null
            }
        }.toSet()
    } else {
        emptySet()
    },
    ringtoneName = ringtoneName
)

fun Alarm.toEntity(): AlarmEntity = AlarmEntity(
    id = id,
    timeMillis = timeMillis,
    isEnabled = isEnabled,
    difficulty = difficulty.name,
    label = label,
    taskType = taskType.name,
    daysOfWeek = daysOfWeek.joinToString(",") { it.name },
    ringtoneName = ringtoneName
)
