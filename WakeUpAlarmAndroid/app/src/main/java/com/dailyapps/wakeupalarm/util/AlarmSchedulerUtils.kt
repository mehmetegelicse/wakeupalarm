package com.dailyapps.wakeupalarm.util

import com.dailyapps.wakeupalarm.domain.DayOfWeek
import java.time.DayOfWeek as JavaDayOfWeek
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * Utility object for calculating alarm trigger times
 * Handles both one-shot and recurring alarms
 */
object AlarmSchedulerUtils {

    /**
     * Calculate the next trigger time for an alarm
     *
     * @param alarmTime The time of day the alarm should fire (hour:minute)
     * @param days Selected days of the week (empty for one-shot alarms)
     * @return Epoch milliseconds for the next occurrence
     */
    fun calculateNextTriggerTime(alarmTime: LocalTime, days: Set<DayOfWeek>): Long {
        val now = LocalDateTime.now()
        val today = now.toLocalDate()

        // Case 1: One-shot alarm (no days selected)
        if (days.isEmpty()) {
            var nextAlarm = LocalDateTime.of(today, alarmTime)

            // If the time has passed today, schedule for tomorrow
            if (nextAlarm.isBefore(now) || nextAlarm.isEqual(now)) {
                nextAlarm = nextAlarm.plusDays(1)
            }

            return nextAlarm.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        }

        // Case 2: Recurring alarm
        val currentJavaDayOfWeek = now.dayOfWeek
        val currentCustomDay = javaDayToCustomDay(currentJavaDayOfWeek)

        // Check if today is selected and time hasn't passed yet
        if (days.contains(currentCustomDay)) {
            val todayAlarm = LocalDateTime.of(today, alarmTime)
            if (todayAlarm.isAfter(now)) {
                // Alarm is today in the future
                return todayAlarm.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            }
        }

        // Find the next selected day
        // Start from tomorrow and check up to 7 days ahead
        for (daysAhead in 1..7) {
            val checkDate = today.plusDays(daysAhead.toLong())
            val checkDayOfWeek = checkDate.dayOfWeek
            val checkCustomDay = javaDayToCustomDay(checkDayOfWeek)

            if (days.contains(checkCustomDay)) {
                val nextAlarm = LocalDateTime.of(checkDate, alarmTime)
                return nextAlarm.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            }
        }

        // Fallback (should never reach here if days is not empty)
        return LocalDateTime.of(today.plusDays(1), alarmTime)
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
    }

    /**
     * Convert java.time.DayOfWeek to our custom DayOfWeek enum
     */
    private fun javaDayToCustomDay(javaDayOfWeek: JavaDayOfWeek): DayOfWeek {
        return when (javaDayOfWeek) {
            JavaDayOfWeek.MONDAY -> DayOfWeek.MONDAY
            JavaDayOfWeek.TUESDAY -> DayOfWeek.TUESDAY
            JavaDayOfWeek.WEDNESDAY -> DayOfWeek.WEDNESDAY
            JavaDayOfWeek.THURSDAY -> DayOfWeek.THURSDAY
            JavaDayOfWeek.FRIDAY -> DayOfWeek.FRIDAY
            JavaDayOfWeek.SATURDAY -> DayOfWeek.SATURDAY
            JavaDayOfWeek.SUNDAY -> DayOfWeek.SUNDAY
        }
    }

    /**
     * Check if an alarm is recurring (has selected days)
     */
    fun isRecurring(days: Set<DayOfWeek>): Boolean {
        return days.isNotEmpty()
    }
}

