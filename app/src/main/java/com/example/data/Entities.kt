package com.example.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "profile")
data class ProfileEntity(
    @PrimaryKey val id: String = "primary",
    val displayName: String = "Explorer",
    val motto: String = "Design Your Days. Master Your Life.",
    val dob: String = "",
    val timeZone: String = "UTC",
    val language: String = "en",
    val wakeTime: String = "06:30",
    val planTime: String = "08:00",
    val weekStart: Int = 1, // 1=Mon, 0=Sun
    val focusScope: String = "complete", // year, health, complete
    val workoutDaysCsv: String = "1,3,5", // Calendar/JS convention: 0=Sun, 1=Mon..6=Sat
    val exercisePreference: String = "Strength & Conditioning",
    val photoPath: String? = null,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "settings")
data class SettingsEntity(
    @PrimaryKey val id: String = "primary",
    val onboardingCompleted: Boolean = false,
    val theme: String = "midnight-obsidian",
    val atmosphere: String = "minimalist-dark",
    val customBgHex: String = "#080B12",
    val customSurfaceHex: String = "#151A25",
    val customAccentHex: String = "#00D4FF",
    val customTextHex: String = "#FFFFFF",
    val customBackgroundPath: String? = null,
    val reducedMotion: Boolean = false,
    val waterTarget: Int = 8,
    val habitsEnabled: Boolean = true,
    val habitsWeight: Int = 30,
    val prioritiesEnabled: Boolean = true,
    val prioritiesWeight: Int = 25,
    val healthEnabled: Boolean = true,
    val healthWeight: Int = 20,
    val goalsEnabled: Boolean = true,
    val goalsWeight: Int = 15,
    val reflectionEnabled: Boolean = true,
    val reflectionWeight: Int = 10,
    val lifeAreasJson: String = "[\"Health\",\"Career\",\"Family\",\"Finance\",\"Learning\",\"Personal Growth\",\"Creativity\",\"Relationships\"]",
    val masterVolume: Float = 0.7f,
    val musicVolume: Float = 0.6f,
    val sfxVolume: Float = 0.8f,
    val audioMuted: Boolean = false,
    val sfxEnabled: Boolean = true,
    val ambientType: String = "none",
    val audioLoop: Boolean = true,
    val remindPlanning: Boolean = true,
    val remindHabits: Boolean = true,
    val remindWorkout: Boolean = true,
    val remindWater: Boolean = true,
    val remindFocus: Boolean = false,
    val remindReflection: Boolean = true,
    val dashboardModulesJson: String = "",
    val lastActiveDate: String? = null
)

@Entity(tableName = "goals")
data class GoalEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String = "",
    val category: String = "Personal Growth",
    val year: String = "2027",
    val targetDate: String = "2027-12-31",
    val priority: String = "high",
    val progress: Int = 0,
    val nextAction: String = "",
    val notes: String = "",
    val completed: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "milestones",
    indices = [Index("goalId")]
)
data class MilestoneEntity(
    @PrimaryKey val id: String,
    val goalId: String,
    val title: String,
    val completed: Boolean = false,
    val sortOrder: Int = 0
)

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey val id: String,
    val title: String,
    val frequency: String = "daily", // daily, weekdays, custom
    val daysCsv: String = "0,1,2,3,4,5,6",
    val colorHex: String = "#00D4FF",
    val reminderTime: String = "",
    val archived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "habitLogs",
    indices = [Index("date"), Index("habitId"), Index(value = ["habitId", "date"], unique = true)]
)
data class HabitLogEntity(
    @PrimaryKey val id: String,
    val habitId: String,
    val date: String,
    val completed: Boolean = true,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "tasks",
    indices = [Index("date"), Index("isMit"), Index("completed")]
)
data class TaskEntity(
    @PrimaryKey val id: String,
    val title: String,
    val date: String,
    val dueTime: String = "",
    val category: String = "Personal Growth",
    val priority: String = "medium", // high, medium, low
    val isMit: Boolean = false,
    val recurrence: String = "none", // none, daily, weekdays, weekly
    val parentRecurringId: String? = null,
    val notes: String = "",
    val completed: Boolean = false,
    val completedAt: Long? = null,
    val sortOrder: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "workouts")
data class WorkoutExerciseEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String = "General",
    val isCustom: Boolean = false
)

@Entity(
    tableName = "workoutLogs",
    indices = [Index("date")]
)
data class WorkoutLogEntity(
    @PrimaryKey val id: String,
    val date: String,
    val exerciseName: String,
    val sets: Int = 3,
    val reps: Int = 10,
    val weightKg: Float = 0f,
    val durationMin: Int = 30,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "hydrationLogs")
data class HydrationLogEntity(
    @PrimaryKey val date: String,
    val glasses: Int = 0,
    val target: Int = 8,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "sleepLogs")
data class SleepLogEntity(
    @PrimaryKey val date: String,
    val bedtime: String = "",
    val waketime: String = "",
    val durationHours: Float = 0f,
    val quality: Int = 4,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "activityLogs")
data class ActivityLogEntity(
    @PrimaryKey val date: String,
    val steps: Int = 0,
    val minutes: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "moodLogs")
data class MoodLogEntity(
    @PrimaryKey val date: String,
    val mood: String = "Calm",
    val energy: Int = 7,
    val stress: Int = 3,
    val notes: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "journalEntries",
    indices = [Index("date"), Index("type")]
)
data class JournalEntryEntity(
    @PrimaryKey val id: String,
    val date: String,
    val type: String = "reflection", // reflection, gratitude, note
    val title: String = "",
    val content: String = "",
    val tagsCsv: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "calendarEvents",
    indices = [Index("date")]
)
data class CalendarEventEntity(
    @PrimaryKey val id: String,
    val title: String,
    val date: String,
    val time: String = "",
    val notes: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "dailyScores")
data class DailyScoreEntity(
    @PrimaryKey val date: String,
    val score: Int = 0,
    val breakdownJson: String = "{}",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "focusSessions",
    indices = [Index("date"), Index("mode")]
)
data class FocusSessionEntity(
    @PrimaryKey val id: String,
    val date: String,
    val mode: String = "focus", // focus, short, long
    val label: String = "Deep Work Session",
    val durationMinutes: Int = 25,
    val completedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "audioAssets")
data class AudioAssetEntity(
    @PrimaryKey val id: String,
    val name: String,
    val mime: String = "audio/*",
    val localPath: String,
    val createdAt: Long = System.currentTimeMillis()
)
