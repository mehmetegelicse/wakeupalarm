package com.dailyapps.wakeupalarm.data

import com.dailyapps.wakeupalarm.domain.Alarm
import com.dailyapps.wakeupalarm.domain.AlarmRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * Concrete implementation of AlarmRepository.
 *
 * Crucial Logic:
 * - When saving/updating an alarm -> Save to Room DB AND schedule with AlarmManager
 * - When deleting an alarm -> Delete from DB AND cancel the scheduled alarm
 * - When toggling enabled state -> Update DB AND schedule/cancel accordingly
 */
class AlarmRepositoryImpl @Inject constructor(
    private val alarmDao: AlarmDao,
    private val alarmScheduler: AndroidAlarmScheduler
) : AlarmRepository {

    override suspend fun insert(alarm: Alarm): Long {
        val entity = alarm.toEntity()
        val id = alarmDao.insert(entity)

        // If alarm is enabled, schedule it
        if (alarm.isEnabled) {
            val scheduledEntity = entity.copy(id = id)
            alarmScheduler.schedule(scheduledEntity)
        }

        return id
    }

    override suspend fun update(alarm: Alarm) {
        val entity = alarm.toEntity()
        alarmDao.update(entity)

        // Reschedule if enabled, cancel if disabled
        if (alarm.isEnabled) {
            alarmScheduler.schedule(entity)
        } else {
            alarmScheduler.cancel(alarm.id)
        }
    }

    override suspend fun delete(alarmId: Long) {
        // Cancel the scheduled alarm first
        alarmScheduler.cancel(alarmId)

        // Then delete from database
        alarmDao.delete(alarmId)
    }

    override suspend fun toggleEnabled(alarmId: Long, enabled: Boolean) {
        alarmDao.toggleEnabled(alarmId, enabled)

        // Schedule or cancel based on new state
        if (enabled) {
            val entity = alarmDao.getById(alarmId)
            entity?.let { alarmScheduler.schedule(it) }
        } else {
            alarmScheduler.cancel(alarmId)
        }
    }

    override fun getAll(): Flow<List<Alarm>> {
        return alarmDao.getAllFlow().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun getById(id: Long): Alarm? {
        return alarmDao.getById(id)?.toDomain()
    }
}

