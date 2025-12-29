# Recurring Alarm Implementation

## Overview
This document describes the implementation of recurring alarm functionality in the WakeUpAlarm app.

## Implementation Details

### 1. Data Layer (Room Database)

#### TypeConverters (`Converters.kt`)
- Converts `Set<DayOfWeek>` to/from String for Room storage
- Format: Comma-separated day names (e.g., "MONDAY,WEDNESDAY,FRIDAY")
- Annotated on `AlarmDatabase` with `@TypeConverters(Converters::class)`

#### AlarmEntity
- Already has `daysOfWeek: String` field
- Mapping functions updated to properly convert between domain and entity

### 2. Domain Logic

#### AlarmSchedulerUtils (`util/AlarmSchedulerUtils.kt`)
Provides the core algorithm for calculating next alarm occurrence:

**Key Function:** `calculateNextTriggerTime(alarmTime: LocalTime, days: Set<DayOfWeek>): Long`

**Logic:**
- **One-Shot Alarms** (days empty): Schedule for today if time is in future, otherwise tomorrow
- **Recurring Alarms** (days not empty):
  1. Check if today is selected AND time hasn't passed → Schedule today
  2. Otherwise, iterate through next 7 days to find the next selected day
  3. Return exact epoch milliseconds

**Helper Function:** `isRecurring(days: Set<DayOfWeek>): Boolean`
- Returns true if alarm has selected days

### 3. Scheduling Layer

#### AndroidAlarmScheduler Updates
- Now recalculates trigger time using `AlarmSchedulerUtils` before scheduling
- Ensures recurring alarms are always scheduled for the correct next occurrence
- Logs whether alarm is recurring or one-shot

### 4. Auto-Rescheduling (AlarmReceiver)

#### Key Changes:
- Annotated with `@AndroidEntryPoint` for Hilt dependency injection
- Injects `AlarmDao` and `AndroidAlarmScheduler`
- Uses coroutine with `goAsync()` for async database operations

#### Logic Flow:
1. Alarm fires → Start AlarmService (rings alarm)
2. In background coroutine:
   - Fetch alarm from database
   - **If Recurring:**
     - Extract alarm time (hour:minute)
     - Calculate next trigger time
     - Update database with new trigger time
     - Schedule next occurrence with AlarmManager
   - **If One-Shot:**
     - Disable alarm (set isEnabled = false)

### 5. ViewModel Updates

#### AlarmEditViewModel
- Now uses `AlarmSchedulerUtils.calculateNextTriggerTime()` when saving
- Includes `selectedDays` in the saved Alarm object
- Loads `daysOfWeek` when editing existing alarm

## Usage Examples

### Example 1: Weekday Alarm
```kotlin
// User selects: Monday, Tuesday, Wednesday, Thursday, Friday at 7:00 AM
val alarm = Alarm(
    timeMillis = calculateNextTriggerTime(
        alarmTime = LocalTime.of(7, 0),
        days = setOf(MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY)
    ),
    daysOfWeek = setOf(MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY),
    // ... other fields
)
```

**Behavior:**
- If set on Friday 6:00 PM → Rings Monday 7:00 AM
- After Monday alarm → Auto-schedules for Tuesday 7:00 AM
- After Friday alarm → Auto-schedules for Monday 7:00 AM (next week)

### Example 2: One-Shot Alarm
```kotlin
// User selects: Tomorrow at 8:30 AM (no days selected)
val alarm = Alarm(
    timeMillis = calculateNextTriggerTime(
        alarmTime = LocalTime.of(8, 30),
        days = emptySet()
    ),
    daysOfWeek = emptySet(),
    // ... other fields
)
```

**Behavior:**
- Rings once tomorrow at 8:30 AM
- After ringing → Automatically disabled (isEnabled = false)

## Edge Cases Handled

1. **Today Selected, Time Already Passed**
   - Skips to next selected day

2. **Cross-Week Scheduling**
   - Example: Today is Friday, only Monday selected → Schedules next Monday

3. **All Days Selected**
   - Alarm repeats daily (next occurrence is always tomorrow)

4. **Single Day Selected**
   - Alarm repeats weekly on that day

5. **Device Reboot**
   - Note: Boot receiver would need to be implemented separately to reschedule alarms

## Testing Checklist

- [ ] Create recurring alarm (e.g., Mon/Wed/Fri)
- [ ] Verify alarm fires at correct time
- [ ] Verify alarm auto-reschedules after firing
- [ ] Create one-shot alarm
- [ ] Verify one-shot alarm disables after firing
- [ ] Edit recurring alarm days
- [ ] Delete recurring alarm (verify no ghost schedules)
- [ ] Toggle recurring alarm off/on

## Future Enhancements

1. **Boot Receiver**: Reschedule all enabled alarms after device restart
2. **Timezone Changes**: Handle DST and timezone changes
3. **Skip Next Occurrence**: Allow user to snooze one occurrence without disabling
4. **Custom Repeat Patterns**: Every 2 days, every other week, etc.

