package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ProfileEntity::class,
        SettingsEntity::class,
        GoalEntity::class,
        MilestoneEntity::class,
        HabitEntity::class,
        HabitLogEntity::class,
        TaskEntity::class,
        WorkoutExerciseEntity::class,
        WorkoutLogEntity::class,
        HydrationLogEntity::class,
        SleepLogEntity::class,
        ActivityLogEntity::class,
        MoodLogEntity::class,
        JournalEntryEntity::class,
        CalendarEventEntity::class,
        DailyScoreEntity::class,
        FocusSessionEntity::class,
        AudioAssetEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class LifeOSDatabase : RoomDatabase() {
    abstract fun dao(): LifeOSDao

    companion object {
        @Volatile
        private var INSTANCE: LifeOSDatabase? = null

        fun getInstance(context: Context): LifeOSDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LifeOSDatabase::class.java,
                    "SubinLifeOS.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
