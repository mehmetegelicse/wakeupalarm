package com.dailyapps.wakeupalarm.data

import androidx.room.TypeConverter
import com.dailyapps.wakeupalarm.domain.DayOfWeek

/**
 * Type converters for Room database
 * Converts complex types to primitive types that Room can store
 */
class Converters {

    /**
     * Convert Set<DayOfWeek> to String for storage
     * Format: Comma-separated day names (e.g., "MONDAY,WEDNESDAY,FRIDAY")
     */
    @TypeConverter
    fun fromDayOfWeekSet(days: Set<DayOfWeek>?): String {
        return days?.joinToString(",") { it.name } ?: ""
    }

    /**
     * Convert String back to Set<DayOfWeek>
     */
    @TypeConverter
    fun toDayOfWeekSet(daysString: String?): Set<DayOfWeek> {
        if (daysString.isNullOrEmpty()) return emptySet()

        return daysString.split(",").mapNotNull { dayName ->
            try {
                DayOfWeek.valueOf(dayName.trim())
            } catch (_: IllegalArgumentException) {
                null
            }
        }.toSet()
    }
}
