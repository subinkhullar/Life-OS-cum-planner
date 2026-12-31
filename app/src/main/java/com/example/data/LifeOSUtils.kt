package com.example.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import kotlin.math.roundToInt

data class ScoreBreakdownItem(
    val key: String,
    val label: String,
    val effectiveWeight: Int,
    val ratio: Float,
    val points: Int
)

data class DashboardModuleConfig(
    val id: String,
    val label: String,
    val visible: Boolean = true
)

data class SearchResult(
    val type: String,
    val route: String,
    val id: String,
    val date: String? = null,
    val title: String,
    val subtitle: String
)

data class ReminderItem(
    val key: String,
    val title: String,
    val message: String,
    val route: String
)

object LifeOSConstants {
    val DEFAULT_LIFE_AREAS = listOf(
        "Health",
        "Career",
        "Family",
        "Finance",
        "Learning",
        "Personal Growth",
        "Creativity",
        "Relationships"
    )

    val DEFAULT_DASHBOARD_MODULES = listOf(
        DashboardModuleConfig("life-score", "Life Score", true),
        DashboardModuleConfig("quick-actions", "Quick Actions", true),
        DashboardModuleConfig("priorities", "Today's Priorities", true),
        DashboardModuleConfig("habits", "Daily Habits", true),
        DashboardModuleConfig("goals", "Goal Progress", true),
        DashboardModuleConfig("health", "Health Snapshot", true),
        DashboardModuleConfig("calendar", "Calendar Preview", true),
        DashboardModuleConfig("insights", "Productivity Insights", true),
        DashboardModuleConfig("reflection", "Daily Reflection", true),
        DashboardModuleConfig("motivation", "Daily Inspiration", true)
    )

    val STARTER_EXERCISES = listOf(
        WorkoutExerciseEntity("ex-pushups", "Push-Ups", "Upper Body", false),
        WorkoutExerciseEntity("ex-squats", "Bodyweight Squats", "Lower Body", false),
        WorkoutExerciseEntity("ex-plank", "Core Plank", "Core", false),
        WorkoutExerciseEntity("ex-running", "Running / Jogging", "Cardio", false),
        WorkoutExerciseEntity("ex-cycling", "Cycling", "Cardio", false),
        WorkoutExerciseEntity("ex-yoga", "Yoga & Mobility Flow", "Mobility", false),
        WorkoutExerciseEntity("ex-deadlift", "Deadlifts", "Strength", false),
        WorkoutExerciseEntity("ex-bench", "Dumbbell / Bench Press", "Strength", false)
    )

    val INSPIRATIONS = listOf(
        "Clarity precedes mastery. One deliberate step today builds the year you envision.",
        "Consistency outlasts intensity. Protect your daily fundamentals.",
        "Design your environment so good habits become effortless.",
        "Progress is forged in quiet focus when nobody is watching.",
        "Measure days by alignment with your priorities, not mere busyness.",
        "Rest intentionally on scheduled recovery days; sustainable excellence is a marathon.",
        "Small promises kept to yourself compound into unshakable confidence."
    )

    val REFLECTION_PROMPTS = listOf(
        "What is one meaningful win you want to create today?",
        "Which priority, if completed today, would make everything else feel lighter?",
        "What are you genuinely grateful for in this season of 2027?",
        "What distraction can you remove today to reclaim your focus?",
        "How did you honour your health and energy today?"
    )

    val JOURNAL_PROMPTS = mapOf(
        "reflection" to listOf(
            "What did you learn about yourself today, and what deserves your focus tomorrow?",
            "Which moment today felt most aligned with the person you are becoming in 2027?",
            "What challenge did you handle well today, and what would you refine next time?"
        ),
        "gratitude" to listOf(
            "List three specific people, moments, or quiet blessings you are grateful for today.",
            "What simple everyday comfort made today better?",
            "Who helped or inspired you recently, even in a small way?"
        ),
        "note" to listOf(
            "Capture ideas, project blueprints, reading notes, or mental clarity here."
        )
    )

    val EXERCISE_PREFERENCES = listOf(
        "Strength & Conditioning",
        "Running & Cardio",
        "Yoga & Mobility",
        "HIIT & Bodyweight",
        "Mixed Training",
        "Walking & Active Living"
    )

    val MOODS = listOf("Energised", "Calm", "Focused", "Grateful", "Neutral", "Tired", "Stressed")

    val MONTHS = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )

    val WEEKDAYS_MON = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    val WEEKDAYS_SUN = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")

    val AMBIENT_TYPES = listOf(
        "none" to "Off",
        "rain" to "Rain",
        "ocean" to "Ocean",
        "forest" to "Forest",
        "piano" to "Soft Piano",
        "meditation" to "Meditation",
        "focus" to "Focus Ambience"
    )

    val THEME_OPTIONS = listOf(
        "midnight-obsidian" to "Midnight Obsidian",
        "arctic-glass" to "Arctic Glass (Light)",
        "ocean-serenity" to "Ocean Serenity",
        "forest-zen" to "Forest Zen",
        "sunset-gold" to "Sunset Gold",
        "graphite-titanium" to "Graphite Titanium",
        "custom" to "Custom Theme"
    )

    val ATMOSPHERE_OPTIONS = listOf(
        "minimalist-dark" to "Minimalist Dark",
        "mountain-lake" to "Mountain Lake",
        "ocean-horizon" to "Ocean Horizon",
        "forest-retreat" to "Forest Retreat",
        "city-night" to "City at Night",
        "northern-lights" to "Northern Lights",
        "custom-bg" to "Custom Background"
    )

    val HABIT_COLORS = listOf(
        "#00D4FF", "#34C759", "#FFB340", "#FF453A",
        "#A78BFA", "#2EE6D6", "#F472B6", "#60A5FA"
    )
}

object DateUtils {
    fun generateId(prefix: String = "id"): String = "$prefix-${UUID.randomUUID()}"

    fun systemTimeZone(): String = TimeZone.getDefault().id ?: "UTC"

    fun getLocalDateKey(date: Date = Date(), timeZoneId: String? = null): String {
        val tz = runCatching {
            if (!timeZoneId.isNullOrBlank()) TimeZone.getTimeZone(timeZoneId) else TimeZone.getDefault()
        }.getOrDefault(TimeZone.getDefault())
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        fmt.timeZone = tz
        return fmt.format(date)
    }

    fun getCurrentHHMM(timeZoneId: String? = null): String {
        val tz = runCatching {
            if (!timeZoneId.isNullOrBlank()) TimeZone.getTimeZone(timeZoneId) else TimeZone.getDefault()
        }.getOrDefault(TimeZone.getDefault())
        val fmt = SimpleDateFormat("HH:mm", Locale.US)
        fmt.timeZone = tz
        return fmt.format(Date())
    }

    fun getCurrentHour(timeZoneId: String? = null): Int {
        val tz = runCatching {
            if (!timeZoneId.isNullOrBlank()) TimeZone.getTimeZone(timeZoneId) else TimeZone.getDefault()
        }.getOrDefault(TimeZone.getDefault())
        val cal = Calendar.getInstance(tz)
        return cal.get(Calendar.HOUR_OF_DAY)
    }

    fun formatHeaderDateTime(timeZoneId: String? = null): String {
        val tz = runCatching {
            if (!timeZoneId.isNullOrBlank()) TimeZone.getTimeZone(timeZoneId) else TimeZone.getDefault()
        }.getOrDefault(TimeZone.getDefault())
        val fmt = SimpleDateFormat("EEE, d MMM yyyy · HH:mm", Locale.getDefault())
        fmt.timeZone = tz
        return fmt.format(Date())
    }

    fun parseDateKey(dateKey: String): Calendar {
        val parts = dateKey.split("-")
        val y = parts.getOrNull(0)?.toIntOrNull() ?: 2027
        val m = (parts.getOrNull(1)?.toIntOrNull() ?: 1) - 1
        val d = parts.getOrNull(2)?.toIntOrNull() ?: 1
        return Calendar.getInstance().apply {
            clear()
            set(y, m, d, 12, 0, 0)
        }
    }

    /** Returns JS-compatible weekday: 0=Sun, 1=Mon, ..., 6=Sat */
    fun dayOfWeekIndex(dateKey: String): Int {
        val calDow = parseDateKey(dateKey).get(Calendar.DAY_OF_WEEK) // 1=Sun..7=Sat
        return calDow - 1
    }

    fun dayOfMonth(dateKey: String): Int = parseDateKey(dateKey).get(Calendar.DAY_OF_MONTH)

    fun shortWeekday(dateKey: String): String {
        val fmt = SimpleDateFormat("EEE", Locale.getDefault())
        return fmt.format(parseDateKey(dateKey).time)
    }

    fun formatPrettyDate(dateKey: String): String {
        val fmt = SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault())
        return fmt.format(parseDateKey(dateKey).time)
    }

    fun shiftDateKey(dateKey: String, deltaDays: Int): String {
        val cal = parseDateKey(dateKey)
        cal.add(Calendar.DAY_OF_MONTH, deltaDays)
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return fmt.format(cal.time)
    }

    fun dateKeyFor(year: Int, monthZero: Int, day: Int): String {
        return String.format(Locale.US, "%04d-%02d-%02d", year, monthZero + 1, day)
    }

    fun daysInMonth(year: Int, monthZero: Int): Int {
        val cal = Calendar.getInstance().apply {
            clear()
            set(year, monthZero, 1)
        }
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    fun firstDayOfMonthJs(year: Int, monthZero: Int): Int {
        val cal = Calendar.getInstance().apply {
            clear()
            set(year, monthZero, 1)
        }
        return cal.get(Calendar.DAY_OF_WEEK) - 1 // 0=Sun..6=Sat
    }

    fun computeSleepHours(bedStr: String, wakeStr: String): Float {
        if (bedStr.isBlank() || wakeStr.isBlank()) return 0f
        val bParts = bedStr.split(":")
        val wParts = wakeStr.split(":")
        val bh = bParts.getOrNull(0)?.toIntOrNull() ?: return 0f
        val bm = bParts.getOrNull(1)?.toIntOrNull() ?: 0
        val wh = wParts.getOrNull(0)?.toIntOrNull() ?: return 0f
        val wm = wParts.getOrNull(1)?.toIntOrNull() ?: 0
        val bedMin = bh * 60 + bm
        var wakeMin = wh * 60 + wm
        if (wakeMin <= bedMin) wakeMin += 24 * 60
        return (((wakeMin - bedMin) / 60f) * 10f).roundToInt() / 10f
    }

    fun parseIntSetCsv(csv: String): Set<Int> {
        if (csv.isBlank()) return emptySet()
        return csv.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet()
    }

    fun formatIntSetCsv(days: Collection<Int>): String = days.sorted().joinToString(",")

    fun isHabitScheduledOnDay(habit: HabitEntity, dowJs: Int): Boolean {
        if (habit.frequency.isBlank() || habit.frequency == "daily") return true
        val days = parseIntSetCsv(habit.daysCsv)
        return if (days.isNotEmpty()) dowJs in days else true
    }

    fun isWorkoutScheduledOnDay(profile: ProfileEntity, dowJs: Int): Boolean {
        return dowJs in parseIntSetCsv(profile.workoutDaysCsv)
    }

    fun csvEscape(value: Any?): String {
        var str = value?.toString() ?: ""
        if (str.isNotEmpty() && (str[0] == '=' || str[0] == '+' || str[0] == '-' || str[0] == '@')) {
            str = "'$str"
        }
        return "\"${str.replace("\"", "\"\"")}\""
    }
}
