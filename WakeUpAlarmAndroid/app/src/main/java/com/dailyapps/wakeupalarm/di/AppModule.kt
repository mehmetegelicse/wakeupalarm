package com.dailyapps.wakeupalarm.di

import android.content.Context
import androidx.room.Room
import com.dailyapps.wakeupalarm.data.AlarmDao
import com.dailyapps.wakeupalarm.data.AlarmDatabase
import com.dailyapps.wakeupalarm.data.AlarmRepositoryImpl
import com.dailyapps.wakeupalarm.data.AndroidAlarmScheduler
import com.dailyapps.wakeupalarm.data.MIGRATION_1_2
import com.dailyapps.wakeupalarm.domain.AlarmRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Hilt module that provides app-level dependencies
 */
@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    /**
     * Provides singleton Room database instance
     */
    @Provides
    @Singleton
    fun provideAlarmDatabase(
        @ApplicationContext context: Context
    ): AlarmDatabase {
        return Room.databaseBuilder(
            context,
            AlarmDatabase::class.java,
            "purewake_database"
        )
            .addMigrations(MIGRATION_1_2)
            .fallbackToDestructiveMigration()
            .build()
    }

    /**
     * Provides DAO from database
     */
    @Provides
    @Singleton
    fun provideAlarmDao(database: AlarmDatabase): AlarmDao {
        return database.alarmDao()
    }

    /**
     * Provides AndroidAlarmScheduler for scheduling alarms
     */
    @Provides
    @Singleton
    fun provideAlarmScheduler(
        @ApplicationContext context: Context
    ): AndroidAlarmScheduler {
        return AndroidAlarmScheduler(context)
    }

    /**
     * Provides AlarmRepository implementation
     * Binds AlarmRepositoryImpl to AlarmRepository interface
     */
    @Provides
    @Singleton
    fun provideAlarmRepository(
        alarmDao: AlarmDao,
        alarmScheduler: AndroidAlarmScheduler
    ): AlarmRepository {
        return AlarmRepositoryImpl(alarmDao, alarmScheduler)
    }
}
