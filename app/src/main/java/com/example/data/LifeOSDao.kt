package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LifeOSDao {
    // Profile
    @Query("SELECT * FROM profile WHERE id = 'primary' LIMIT 1")
    fun observeProfile(): Flow<ProfileEntity?>

    @Query("SELECT * FROM profile WHERE id = 'primary' LIMIT 1")
    suspend fun getProfile(): ProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: ProfileEntity)

    // Settings
    @Query("SELECT * FROM settings WHERE id = 'primary' LIMIT 1")
    fun observeSettings(): Flow<SettingsEntity?>

    @Query("SELECT * FROM settings WHERE id = 'primary' LIMIT 1")
    suspend fun getSettings(): SettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: SettingsEntity)

    // Goals & Milestones
    @Query("SELECT * FROM goals ORDER BY createdAt ASC")
    fun observeGoals(): Flow<List<GoalEntity>>

    @Query("SELECT * FROM goals ORDER BY createdAt ASC")
    suspend fun getAllGoals(): List<GoalEntity>

    @Query("SELECT * FROM goals WHERE id = :id LIMIT 1")
    suspend fun getGoal(id: String): GoalEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGoal(goal: GoalEntity)

    @Query("DELETE FROM goals WHERE id = :id")
    suspend fun deleteGoal(id: String)

    @Query("SELECT * FROM milestones ORDER BY sortOrder ASC")
    fun observeMilestones(): Flow<List<MilestoneEntity>>

    @Query("SELECT * FROM milestones")
    suspend fun getAllMilestones(): List<MilestoneEntity>

    @Query("SELECT * FROM milestones WHERE goalId = :goalId ORDER BY sortOrder ASC")
    suspend fun getMilestonesForGoal(goalId: String): List<MilestoneEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMilestone(milestone: MilestoneEntity)

    @Query("DELETE FROM milestones WHERE id = :id")
    suspend fun deleteMilestone(id: String)

    @Query("DELETE FROM milestones WHERE goalId = :goalId")
    suspend fun deleteMilestonesForGoal(goalId: String)

    // Habits & Habit Logs
    @Query("SELECT * FROM habits ORDER BY createdAt ASC")
    fun observeHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits ORDER BY createdAt ASC")
    suspend fun getAllHabits(): List<HabitEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHabit(habit: HabitEntity)

    @Query("DELETE FROM habits WHERE id = :id")
    suspend fun deleteHabit(id: String)

    @Query("SELECT * FROM habitLogs")
    fun observeHabitLogs(): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habitLogs")
    suspend fun getAllHabitLogs(): List<HabitLogEntity>

    @Query("SELECT * FROM habitLogs WHERE date = :date")
    suspend fun getHabitLogsByDate(date: String): List<HabitLogEntity>

    @Query("SELECT * FROM habitLogs WHERE habitId = :habitId")
    suspend fun getHabitLogsByHabit(habitId: String): List<HabitLogEntity>

    @Query("SELECT * FROM habitLogs WHERE habitId = :habitId AND date = :date LIMIT 1")
    suspend fun getHabitLog(habitId: String, date: String): HabitLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHabitLog(log: HabitLogEntity)

    @Query("DELETE FROM habitLogs WHERE habitId = :habitId")
    suspend fun deleteHabitLogsForHabit(habitId: String)

    // Tasks
    @Query("SELECT * FROM tasks ORDER BY sortOrder ASC, createdAt ASC")
    fun observeTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks ORDER BY sortOrder ASC, createdAt ASC")
    suspend fun getAllTasks(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE date = :date ORDER BY sortOrder ASC, createdAt ASC")
    suspend fun getTasksByDate(date: String): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE id = :id LIMIT 1")
    suspend fun getTask(id: String): TaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTask(task: TaskEntity)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteTask(id: String)

    // Workouts & Logs
    @Query("SELECT * FROM workouts ORDER BY isCustom ASC, name ASC")
    fun observeExercises(): Flow<List<WorkoutExerciseEntity>>

    @Query("SELECT * FROM workouts")
    suspend fun getAllExercises(): List<WorkoutExerciseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExercise(exercise: WorkoutExerciseEntity)

    @Query("DELETE FROM workouts WHERE id = :id")
    suspend fun deleteExercise(id: String)

    @Query("SELECT * FROM workoutLogs ORDER BY createdAt DESC")
    fun observeWorkoutLogs(): Flow<List<WorkoutLogEntity>>

    @Query("SELECT * FROM workoutLogs")
    suspend fun getAllWorkoutLogs(): List<WorkoutLogEntity>

    @Query("SELECT * FROM workoutLogs WHERE date = :date")
    suspend fun getWorkoutLogsByDate(date: String): List<WorkoutLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWorkoutLog(log: WorkoutLogEntity)

    @Query("DELETE FROM workoutLogs WHERE id = :id")
    suspend fun deleteWorkoutLog(id: String)

    // Hydration, Sleep, Activity, Mood
    @Query("SELECT * FROM hydrationLogs")
    fun observeHydrationLogs(): Flow<List<HydrationLogEntity>>

    @Query("SELECT * FROM hydrationLogs")
    suspend fun getAllHydrationLogs(): List<HydrationLogEntity>

    @Query("SELECT * FROM hydrationLogs WHERE date = :date LIMIT 1")
    suspend fun getHydrationByDate(date: String): HydrationLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHydration(log: HydrationLogEntity)

    @Query("SELECT * FROM sleepLogs")
    fun observeSleepLogs(): Flow<List<SleepLogEntity>>

    @Query("SELECT * FROM sleepLogs")
    suspend fun getAllSleepLogs(): List<SleepLogEntity>

    @Query("SELECT * FROM sleepLogs WHERE date = :date LIMIT 1")
    suspend fun getSleepByDate(date: String): SleepLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSleep(log: SleepLogEntity)

    @Query("SELECT * FROM activityLogs")
    fun observeActivityLogs(): Flow<List<ActivityLogEntity>>

    @Query("SELECT * FROM activityLogs")
    suspend fun getAllActivityLogs(): List<ActivityLogEntity>

    @Query("SELECT * FROM activityLogs WHERE date = :date LIMIT 1")
    suspend fun getActivityByDate(date: String): ActivityLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertActivity(log: ActivityLogEntity)

    @Query("SELECT * FROM moodLogs")
    fun observeMoodLogs(): Flow<List<MoodLogEntity>>

    @Query("SELECT * FROM moodLogs")
    suspend fun getAllMoodLogs(): List<MoodLogEntity>

    @Query("SELECT * FROM moodLogs WHERE date = :date LIMIT 1")
    suspend fun getMoodByDate(date: String): MoodLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMood(log: MoodLogEntity)

    // Journal
    @Query("SELECT * FROM journalEntries ORDER BY date DESC, updatedAt DESC")
    fun observeJournalEntries(): Flow<List<JournalEntryEntity>>

    @Query("SELECT * FROM journalEntries ORDER BY date DESC, updatedAt DESC")
    suspend fun getAllJournalEntries(): List<JournalEntryEntity>

    @Query("SELECT * FROM journalEntries WHERE date = :date")
    suspend fun getJournalByDate(date: String): List<JournalEntryEntity>

    @Query("SELECT * FROM journalEntries WHERE id = :id LIMIT 1")
    suspend fun getJournalEntry(id: String): JournalEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertJournalEntry(entry: JournalEntryEntity)

    @Query("DELETE FROM journalEntries WHERE id = :id")
    suspend fun deleteJournalEntry(id: String)

    // Calendar Events
    @Query("SELECT * FROM calendarEvents ORDER BY date ASC, time ASC")
    fun observeCalendarEvents(): Flow<List<CalendarEventEntity>>

    @Query("SELECT * FROM calendarEvents")
    suspend fun getAllCalendarEvents(): List<CalendarEventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCalendarEvent(event: CalendarEventEntity)

    @Query("DELETE FROM calendarEvents WHERE id = :id")
    suspend fun deleteCalendarEvent(id: String)

    // Daily Scores
    @Query("SELECT * FROM dailyScores ORDER BY date ASC")
    fun observeDailyScores(): Flow<List<DailyScoreEntity>>

    @Query("SELECT * FROM dailyScores")
    suspend fun getAllDailyScores(): List<DailyScoreEntity>

    @Query("SELECT * FROM dailyScores WHERE date = :date LIMIT 1")
    suspend fun getDailyScore(date: String): DailyScoreEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyScore(score: DailyScoreEntity)

    // Focus Sessions
    @Query("SELECT * FROM focusSessions ORDER BY completedAt DESC")
    fun observeFocusSessions(): Flow<List<FocusSessionEntity>>

    @Query("SELECT * FROM focusSessions")
    suspend fun getAllFocusSessions(): List<FocusSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFocusSession(session: FocusSessionEntity)

    @Query("DELETE FROM focusSessions WHERE id = :id")
    suspend fun deleteFocusSession(id: String)

    // Audio Assets
    @Query("SELECT * FROM audioAssets ORDER BY createdAt DESC")
    fun observeAudioAssets(): Flow<List<AudioAssetEntity>>

    @Query("SELECT * FROM audioAssets")
    suspend fun getAllAudioAssets(): List<AudioAssetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAudioAsset(asset: AudioAssetEntity)

    @Query("DELETE FROM audioAssets WHERE id = :id")
    suspend fun deleteAudioAsset(id: String)

    // Clear All
    @Query("DELETE FROM profile") suspend fun clearProfile()
    @Query("DELETE FROM settings") suspend fun clearSettings()
    @Query("DELETE FROM goals") suspend fun clearGoals()
    @Query("DELETE FROM milestones") suspend fun clearMilestones()
    @Query("DELETE FROM habits") suspend fun clearHabits()
    @Query("DELETE FROM habitLogs") suspend fun clearHabitLogs()
    @Query("DELETE FROM tasks") suspend fun clearTasks()
    @Query("DELETE FROM workouts") suspend fun clearWorkouts()
    @Query("DELETE FROM workoutLogs") suspend fun clearWorkoutLogs()
    @Query("DELETE FROM hydrationLogs") suspend fun clearHydrationLogs()
    @Query("DELETE FROM sleepLogs") suspend fun clearSleepLogs()
    @Query("DELETE FROM activityLogs") suspend fun clearActivityLogs()
    @Query("DELETE FROM moodLogs") suspend fun clearMoodLogs()
    @Query("DELETE FROM journalEntries") suspend fun clearJournalEntries()
    @Query("DELETE FROM calendarEvents") suspend fun clearCalendarEvents()
    @Query("DELETE FROM dailyScores") suspend fun clearDailyScores()
    @Query("DELETE FROM focusSessions") suspend fun clearFocusSessions()
    @Query("DELETE FROM audioAssets") suspend fun clearAudioAssets()
}
