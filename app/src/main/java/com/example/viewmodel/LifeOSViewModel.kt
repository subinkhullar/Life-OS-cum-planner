package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.LifeOSApplication
import com.example.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.ceil

data class FocusTimerState(
    val mode: String = "focus", // focus, short, long
    val label: String = "",
    val focusMinutes: Int = 25,
    val shortMinutes: Int = 5,
    val longMinutes: Int = 15,
    val totalSeconds: Int = 25 * 60,
    val remainingSeconds: Int = 25 * 60,
    val running: Boolean = false,
    val fullscreen: Boolean = false
)

data class LifeOSUiState(
    val isReady: Boolean = false,
    val showSplash: Boolean = true,
    val showOnboarding: Boolean = false,
    val profile: ProfileEntity = ProfileEntity(),
    val settings: SettingsEntity = SettingsEntity(),
    val goals: List<GoalEntity> = emptyList(),
    val milestones: List<MilestoneEntity> = emptyList(),
    val habits: List<HabitEntity> = emptyList(),
    val habitLogs: List<HabitLogEntity> = emptyList(),
    val tasks: List<TaskEntity> = emptyList(),
    val exercises: List<WorkoutExerciseEntity> = emptyList(),
    val workoutLogs: List<WorkoutLogEntity> = emptyList(),
    val hydrationLogs: List<HydrationLogEntity> = emptyList(),
    val sleepLogs: List<SleepLogEntity> = emptyList(),
    val activityLogs: List<ActivityLogEntity> = emptyList(),
    val moodLogs: List<MoodLogEntity> = emptyList(),
    val journalEntries: List<JournalEntryEntity> = emptyList(),
    val calendarEvents: List<CalendarEventEntity> = emptyList(),
    val dailyScores: List<DailyScoreEntity> = emptyList(),
    val focusSessions: List<FocusSessionEntity> = emptyList(),
    val audioAssets: List<AudioAssetEntity> = emptyList(),
    val todayKey: String = DateUtils.getLocalDateKey(),
    val todayScore: Int = 0,
    val todayBreakdown: List<ScoreBreakdownItem> = emptyList(),
    val lifeScoreStreak: Int = 0,
    val plannerDate: String = DateUtils.getLocalDateKey(),
    val healthDate: String = DateUtils.getLocalDateKey(),
    val inspirationIndex: Int = 0,
    val showCelebration: Boolean = false,
    val reminders: List<ReminderItem> = emptyList(),
    val headerDateTime: String = DateUtils.formatHeaderDateTime(),
    val focusTimer: FocusTimerState = FocusTimerState(),
    val audioPlaying: Boolean = false,
    val audioActiveLabel: String = "Ambient Off",
    val searchResults: List<SearchResult> = emptyList(),
    val toastMessage: String? = null
)

class LifeOSViewModel(app: Application) : AndroidViewModel(app) {
    private val lifeOSApp = app as LifeOSApplication
    private val repo = lifeOSApp.repository
    val audioEngine = lifeOSApp.audioEngine

    private val _uiState = MutableStateFlow(LifeOSUiState())
    val uiState: StateFlow<LifeOSUiState> = _uiState.asStateFlow()

    private val celebratedDates = mutableSetOf<String>()
    private var focusJob: Job? = null
    private var focusTargetEndMs: Long = 0L

    init {
        bootstrap()
    }

    private fun bootstrap() {
        viewModelScope.launch {
            val (profile, settings) = repo.ensureInitialSetup()
            val today = DateUtils.getLocalDateKey(timeZoneId = profile.timeZone)
            repo.handleDailyBoundaryCheck(today)
            audioEngine.applyPreferences(
                settings.masterVolume, settings.musicVolume, settings.sfxVolume,
                settings.audioMuted, settings.sfxEnabled, settings.audioLoop
            )
            val (score, breakdown) = repo.calculateAndSaveDailyScore(today)
            _uiState.update {
                it.copy(
                    isReady = true,
                    showOnboarding = !settings.onboardingCompleted,
                    profile = profile,
                    settings = settings,
                    todayKey = today,
                    plannerDate = today,
                    healthDate = today,
                    todayScore = score,
                    todayBreakdown = breakdown,
                    headerDateTime = DateUtils.formatHeaderDateTime(profile.timeZone)
                )
            }
            observeAllStreams()
            startClockTicker()
            delay(650)
            _uiState.update { it.copy(showSplash = false) }
        }
    }

    private fun observeAllStreams() {
        viewModelScope.launch {
            repo.profile.collect { p ->
                if (p != null) {
                    val today = DateUtils.getLocalDateKey(timeZoneId = p.timeZone)
                    _uiState.update {
                        it.copy(
                            profile = p,
                            todayKey = today,
                            headerDateTime = DateUtils.formatHeaderDateTime(p.timeZone)
                        )
                    }
                    refreshReminders()
                }
            }
        }
        viewModelScope.launch {
            repo.settings.collect { s ->
                if (s != null) {
                    audioEngine.applyPreferences(
                        s.masterVolume, s.musicVolume, s.sfxVolume,
                        s.audioMuted, s.sfxEnabled, s.audioLoop
                    )
                    _uiState.update { it.copy(settings = s) }
                    refreshReminders()
                }
            }
        }
        viewModelScope.launch { repo.goals.collect { v -> _uiState.update { it.copy(goals = v) } } }
        viewModelScope.launch { repo.milestones.collect { v -> _uiState.update { it.copy(milestones = v) } } }
        viewModelScope.launch { repo.habits.collect { v -> _uiState.update { it.copy(habits = v) } } }
        viewModelScope.launch { repo.habitLogs.collect { v -> _uiState.update { it.copy(habitLogs = v) } } }
        viewModelScope.launch { repo.tasks.collect { v -> _uiState.update { it.copy(tasks = v) } } }
        viewModelScope.launch { repo.exercises.collect { v -> _uiState.update { it.copy(exercises = v) } } }
        viewModelScope.launch { repo.workoutLogs.collect { v -> _uiState.update { it.copy(workoutLogs = v) } } }
        viewModelScope.launch { repo.hydrationLogs.collect { v -> _uiState.update { it.copy(hydrationLogs = v) } } }
        viewModelScope.launch { repo.sleepLogs.collect { v -> _uiState.update { it.copy(sleepLogs = v) } } }
        viewModelScope.launch { repo.activityLogs.collect { v -> _uiState.update { it.copy(activityLogs = v) } } }
        viewModelScope.launch { repo.moodLogs.collect { v -> _uiState.update { it.copy(moodLogs = v) } } }
        viewModelScope.launch { repo.journalEntries.collect { v -> _uiState.update { it.copy(journalEntries = v) } } }
        viewModelScope.launch { repo.calendarEvents.collect { v -> _uiState.update { it.copy(calendarEvents = v) } } }
        viewModelScope.launch {
            repo.dailyScores.collect { scores ->
                val today = _uiState.value.todayKey
                val streak = computeLifeScoreStreak(scores, today)
                val todayRec = scores.find { it.date == today }
                _uiState.update {
                    it.copy(
                        dailyScores = scores,
                        lifeScoreStreak = streak,
                        todayScore = todayRec?.score ?: it.todayScore
                    )
                }
            }
        }
        viewModelScope.launch { repo.focusSessions.collect { v -> _uiState.update { it.copy(focusSessions = v) } } }
        viewModelScope.launch { repo.audioAssets.collect { v -> _uiState.update { it.copy(audioAssets = v) } } }
        viewModelScope.launch { audioEngine.isPlaying.collect { p -> _uiState.update { it.copy(audioPlaying = p) } } }
        viewModelScope.launch { audioEngine.activeLabel.collect { l -> _uiState.update { it.copy(audioActiveLabel = l) } } }
    }

    private fun startClockTicker() {
        viewModelScope.launch {
            while (true) {
                delay(30_000L)
                val tz = _uiState.value.profile.timeZone
                val today = DateUtils.getLocalDateKey(timeZoneId = tz)
                if (today != _uiState.value.todayKey) {
                    repo.handleDailyBoundaryCheck(today)
                    recalculateTodayScore()
                }
                _uiState.update {
                    it.copy(
                        todayKey = today,
                        headerDateTime = DateUtils.formatHeaderDateTime(tz)
                    )
                }
                refreshReminders()
            }
        }
    }

    fun showToast(message: String) {
        _uiState.update { it.copy(toastMessage = message) }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun playSfx(type: String) {
        audioEngine.playEffect(type)
    }

    fun dismissCelebration() {
        _uiState.update { it.copy(showCelebration = false) }
    }

    fun openOnboarding() {
        _uiState.update { it.copy(showOnboarding = true) }
    }

    fun completeOnboarding(
        skipped: Boolean,
        focusScope: String,
        goalTitles: List<String>,
        habitTitles: List<String>,
        workoutDays: Set<Int>,
        exercisePref: String,
        atmosphere: String,
        displayName: String,
        theme: String,
        accentHex: String,
        wakeTime: String,
        planTime: String,
        weekStart: Int,
        notifEnabled: Boolean,
        sfxEnabled: Boolean
    ) {
        viewModelScope.launch {
            val curProfile = _uiState.value.profile
            val curSettings = _uiState.value.settings
            if (!skipped) {
                goalTitles.map { it.trim() }.filter { it.isNotEmpty() }.forEach { title ->
                    val goalId = DateUtils.generateId("goal")
                    val goal = GoalEntity(
                        id = goalId,
                        title = title,
                        description = "2027 Primary Goal",
                        category = "Personal Growth",
                        year = "2027",
                        targetDate = "2027-12-31",
                        priority = "high",
                        progress = 0,
                        nextAction = "Define first action step"
                    )
                    val ms = (1..4).map { idx -> null to "Milestone $idx" }
                    repo.saveGoalWithMilestones(goal, ms)
                }
                habitTitles.map { it.trim() }.filter { it.isNotEmpty() }.forEach { title ->
                    repo.saveHabit(
                        HabitEntity(
                            id = DateUtils.generateId("habit"),
                            title = title,
                            frequency = "daily",
                            daysCsv = "0,1,2,3,4,5,6",
                            colorHex = "#00D4FF"
                        )
                    )
                }
                repo.saveProfile(
                    curProfile.copy(
                        displayName = displayName.trim().ifEmpty { curProfile.displayName },
                        focusScope = focusScope,
                        workoutDaysCsv = DateUtils.formatIntSetCsv(workoutDays),
                        exercisePreference = exercisePref,
                        wakeTime = wakeTime.ifBlank { "06:30" },
                        planTime = planTime.ifBlank { "08:00" },
                        weekStart = weekStart
                    )
                )
                repo.saveSettings(
                    curSettings.copy(
                        onboardingCompleted = true,
                        atmosphere = atmosphere,
                        theme = theme,
                        customAccentHex = if (theme == "custom" && accentHex.isNotBlank()) accentHex else curSettings.customAccentHex,
                        remindPlanning = notifEnabled,
                        remindHabits = notifEnabled,
                        remindWorkout = notifEnabled,
                        remindWater = notifEnabled,
                        remindReflection = notifEnabled,
                        sfxEnabled = sfxEnabled
                    )
                )
            } else {
                repo.saveSettings(curSettings.copy(onboardingCompleted = true))
            }
            _uiState.update { it.copy(showOnboarding = false) }
            recalculateTodayScore()
            showToast(
                if (skipped) "Setup skipped. Personalise anytime in Settings."
                else "Welcome to your personalised Life OS!"
            )
        }
    }

    private suspend fun recalculateTodayScore() {
        recalculateScoreForDate(_uiState.value.todayKey)
    }

    private suspend fun recalculateScoreForDate(dateKey: String) {
        val today = _uiState.value.todayKey
        val isToday = dateKey == today
        val prevScore = _uiState.value.todayScore
        val (newScore, breakdown) = repo.calculateAndSaveDailyScore(dateKey)
        if (isToday) {
            _uiState.update { it.copy(todayScore = newScore, todayBreakdown = breakdown) }
            if (newScore == 100 && prevScore < 100 && today !in celebratedDates) {
                celebratedDates.add(today)
                audioEngine.playEffect("celebration")
                _uiState.update { it.copy(showCelebration = true) }
            }
        }
        refreshReminders()
    }

    private fun computeLifeScoreStreak(scores: List<DailyScoreEntity>, todayKey: String): Int {
        val map = scores.associate { it.date to it.score }
        var streak = 0
        var cursor = if ((map[todayKey] ?: 0) >= 50) todayKey else DateUtils.shiftDateKey(todayKey, -1)
        repeat(1000) {
            if ((map[cursor] ?: 0) >= 50) {
                streak++
                cursor = DateUtils.shiftDateKey(cursor, -1)
            } else {
                return streak
            }
        }
        return streak
    }

    fun computeHabitStreak(habit: HabitEntity): Int {
        val todayKey = _uiState.value.todayKey
        val doneDates = _uiState.value.habitLogs
            .filter { it.habitId == habit.id && it.completed }
            .map { it.date }
            .toSet()
        var streak = 0
        var cursor = todayKey
        for (i in 0 until 365) {
            val dow = DateUtils.dayOfWeekIndex(cursor)
            if (DateUtils.isHabitScheduledOnDay(habit, dow)) {
                if (cursor in doneDates) {
                    streak++
                } else if (i != 0) {
                    break
                }
            }
            cursor = DateUtils.shiftDateKey(cursor, -1)
        }
        return streak
    }

    fun nextInspiration() {
        _uiState.update { it.copy(inspirationIndex = it.inspirationIndex + 1) }
    }

    fun setPlannerDate(dateKey: String) {
        _uiState.update { it.copy(plannerDate = dateKey) }
    }

    fun setHealthDate(dateKey: String) {
        _uiState.update { it.copy(healthDate = dateKey) }
    }

    // Tasks
    fun saveTask(task: TaskEntity) {
        viewModelScope.launch {
            repo.saveTask(task)
            audioEngine.playEffect("click")
            recalculateScoreForDate(task.date)
            showToast("Task saved.")
        }
    }

    fun toggleTask(taskId: String) {
        viewModelScope.launch {
            val taskDate = _uiState.value.tasks.find { it.id == taskId }?.date ?: _uiState.value.todayKey
            repo.toggleTask(taskId)
            audioEngine.playEffect("task")
            recalculateScoreForDate(taskDate)
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            val taskDate = _uiState.value.tasks.find { it.id == taskId }?.date ?: _uiState.value.todayKey
            repo.deleteTask(taskId)
            recalculateScoreForDate(taskDate)
            showToast("Task deleted.")
        }
    }

    fun swapTaskOrder(idA: String, idB: String) {
        viewModelScope.launch { repo.swapTaskOrder(idA, idB) }
    }

    // Goals
    fun saveGoalWithMilestones(goal: GoalEntity, milestonePairs: List<Pair<String?, String>>) {
        viewModelScope.launch {
            repo.saveGoalWithMilestones(goal, milestonePairs)
            recalculateTodayScore()
            showToast("Goal saved.")
        }
    }

    fun toggleMilestone(milestone: MilestoneEntity) {
        viewModelScope.launch {
            repo.toggleMilestone(milestone)
            audioEngine.playEffect("milestone")
            recalculateTodayScore()
        }
    }

    fun toggleGoalComplete(goal: GoalEntity) {
        viewModelScope.launch {
            repo.toggleGoalComplete(goal)
            if (!goal.completed) audioEngine.playEffect("goal")
            recalculateTodayScore()
        }
    }

    fun deleteGoal(goalId: String) {
        viewModelScope.launch {
            repo.deleteGoal(goalId)
            recalculateTodayScore()
            showToast("Goal deleted.")
        }
    }

    // Habits
    fun saveHabit(habit: HabitEntity) {
        viewModelScope.launch {
            repo.saveHabit(habit)
            recalculateTodayScore()
            showToast("Habit saved.")
        }
    }

    fun toggleHabitArchive(habit: HabitEntity) {
        viewModelScope.launch {
            repo.saveHabit(habit.copy(archived = !habit.archived))
            recalculateTodayScore()
        }
    }

    fun toggleHabitForDate(habitId: String, dateKey: String) {
        viewModelScope.launch {
            val done = repo.toggleHabitForDate(habitId, dateKey)
            if (done) audioEngine.playEffect("habit")
            recalculateScoreForDate(dateKey)
        }
    }

    fun deleteHabit(habitId: String) {
        viewModelScope.launch {
            repo.deleteHabit(habitId)
            recalculateTodayScore()
            showToast("Habit deleted.")
        }
    }

    // Health
    fun saveExercise(name: String, category: String) {
        viewModelScope.launch {
            if (name.isBlank()) return@launch
            repo.saveExercise(WorkoutExerciseEntity(DateUtils.generateId("ex"), name.trim(), category.trim().ifBlank { "Custom" }, true))
            showToast("Exercise added.")
        }
    }

    fun deleteExercise(id: String) {
        viewModelScope.launch { repo.deleteExercise(id) }
    }

    fun saveWorkoutLog(log: WorkoutLogEntity) {
        viewModelScope.launch {
            repo.saveWorkoutLog(log)
            audioEngine.playEffect("task")
            recalculateScoreForDate(log.date)
            showToast("Workout logged.")
        }
    }

    fun deleteWorkoutLog(id: String) {
        viewModelScope.launch {
            val dateKey = _uiState.value.workoutLogs.find { it.id == id }?.date ?: _uiState.value.todayKey
            repo.deleteWorkoutLog(id)
            recalculateScoreForDate(dateKey)
        }
    }

    fun setWaterGlasses(dateKey: String, count: Int) {
        viewModelScope.launch {
            val target = _uiState.value.settings.waterTarget.coerceAtLeast(1)
            repo.setWaterGlasses(dateKey, count, target)
            audioEngine.playEffect("click")
            recalculateScoreForDate(dateKey)
        }
    }

    fun incrementWater(delta: Int, dateKey: String = _uiState.value.todayKey) {
        viewModelScope.launch {
            val target = _uiState.value.settings.waterTarget.coerceAtLeast(1)
            val cur = repo.getWaterGlasses(dateKey)
            val next = (cur + delta).coerceIn(0, 30)
            repo.setWaterGlasses(dateKey, next, target)
            audioEngine.playEffect("click")
            recalculateScoreForDate(dateKey)
            if (delta > 0) showToast("Hydration: $next / $target glasses")
        }
    }

    fun updateWaterTarget(target: Int) {
        viewModelScope.launch {
            val safe = target.coerceIn(1, 24)
            repo.saveSettings(_uiState.value.settings.copy(waterTarget = safe))
            recalculateTodayScore()
            showToast("Hydration target updated to $safe glasses.")
        }
    }

    fun saveSleep(dateKey: String, bedtime: String, waketime: String, quality: Int) {
        viewModelScope.launch {
            val hours = DateUtils.computeSleepHours(bedtime, waketime)
            if (hours <= 0f) {
                showToast("Enter valid bedtime and wake time.")
                return@launch
            }
            repo.saveSleep(SleepLogEntity(dateKey, bedtime, waketime, hours, quality.coerceIn(1, 5)))
            recalculateScoreForDate(dateKey)
            showToast("Sleep saved (${hours}h).")
        }
    }

    fun saveActivity(dateKey: String, steps: Int, minutes: Int) {
        viewModelScope.launch {
            repo.saveActivity(ActivityLogEntity(dateKey, steps.coerceAtLeast(0), minutes.coerceAtLeast(0)))
            recalculateScoreForDate(dateKey)
            showToast("Activity logged.")
        }
    }

    fun saveMood(dateKey: String, mood: String, energy: Int, stress: Int, notes: String) {
        viewModelScope.launch {
            repo.saveMood(MoodLogEntity(dateKey, mood, energy.coerceIn(1, 10), stress.coerceIn(1, 10), notes.trim()))
            showToast("Wellness check-in saved.")
        }
    }

    // Journal
    fun saveJournalEntry(entry: JournalEntryEntity, showConfirmation: Boolean = true) {
        viewModelScope.launch {
            if (entry.title.isBlank() && entry.content.isBlank()) {
                if (showConfirmation) showToast("Write a title or content before saving.")
                return@launch
            }
            val safeTitle = entry.title.trim().ifBlank {
                val label = if (entry.type == "gratitude") "Gratitude" else entry.type.replaceFirstChar { it.uppercase() }
                "$label · ${entry.date}"
            }
            repo.saveJournalEntry(entry.copy(title = safeTitle, updatedAt = System.currentTimeMillis()))
            recalculateScoreForDate(entry.date)
            if (showConfirmation) showToast("Journal entry saved.")
        }
    }

    fun saveQuickDashboardReflection(text: String) {
        viewModelScope.launch {
            val trimmed = text.trim()
            if (trimmed.isEmpty()) return@launch
            val today = _uiState.value.todayKey
            val existing = repo.getJournalByDate(today).firstOrNull { it.type == "reflection" }
            val entry = existing?.copy(content = trimmed, updatedAt = System.currentTimeMillis())
                ?: JournalEntryEntity(
                    id = DateUtils.generateId("journal"),
                    date = today,
                    type = "reflection",
                    title = "Daily Reflection · $today",
                    content = trimmed,
                    tagsCsv = "daily-reflection"
                )
            repo.saveJournalEntry(entry)
            recalculateTodayScore()
            showToast("Daily reflection saved.")
        }
    }

    fun deleteJournalEntry(id: String) {
        viewModelScope.launch {
            val dateKey = _uiState.value.journalEntries.find { it.id == id }?.date ?: _uiState.value.todayKey
            repo.deleteJournalEntry(id)
            recalculateScoreForDate(dateKey)
            showToast("Journal entry deleted.")
        }
    }

    // Calendar Events
    fun saveCalendarEvent(event: CalendarEventEntity) {
        viewModelScope.launch {
            repo.saveCalendarEvent(event.copy(updatedAt = System.currentTimeMillis()))
            audioEngine.playEffect("calendar")
            showToast("Calendar event saved.")
        }
    }

    fun deleteCalendarEvent(id: String) {
        viewModelScope.launch {
            repo.deleteCalendarEvent(id)
            showToast("Event removed.")
        }
    }

    // Focus Pomodoro Timer
    private fun modeMinutes(mode: String, s: FocusTimerState): Int = when (mode) {
        "short" -> s.shortMinutes.coerceAtLeast(1)
        "long" -> s.longMinutes.coerceAtLeast(1)
        else -> s.focusMinutes.coerceAtLeast(1)
    }

    fun switchFocusMode(mode: String) {
        pauseFocusTimer()
        _uiState.update { st ->
            val mins = modeMinutes(mode, st.focusTimer)
            st.copy(
                focusTimer = st.focusTimer.copy(
                    mode = mode,
                    totalSeconds = mins * 60,
                    remainingSeconds = mins * 60
                )
            )
        }
    }

    fun updateFocusLabel(label: String) {
        _uiState.update { it.copy(focusTimer = it.focusTimer.copy(label = label)) }
    }

    fun updateFocusDurations(focusMin: Int, shortMin: Int, longMin: Int) {
        _uiState.update { st ->
            val updated = st.focusTimer.copy(
                focusMinutes = focusMin.coerceIn(1, 180),
                shortMinutes = shortMin.coerceIn(1, 60),
                longMinutes = longMin.coerceIn(1, 90)
            )
            if (updated.running) {
                st.copy(focusTimer = updated)
            } else {
                val mins = modeMinutes(updated.mode, updated)
                st.copy(focusTimer = updated.copy(totalSeconds = mins * 60, remainingSeconds = mins * 60))
            }
        }
    }

    fun toggleFocusFullscreen() {
        _uiState.update { it.copy(focusTimer = it.focusTimer.copy(fullscreen = !it.focusTimer.fullscreen)) }
    }

    fun startFocusTimer() {
        val cur = _uiState.value.focusTimer
        if (cur.running) return
        val startSec = if (cur.remainingSeconds > 0) cur.remainingSeconds else modeMinutes(cur.mode, cur) * 60
        focusTargetEndMs = System.currentTimeMillis() + startSec * 1000L
        _uiState.update {
            it.copy(focusTimer = it.focusTimer.copy(running = true, totalSeconds = if (cur.remainingSeconds > 0) cur.totalSeconds else startSec, remainingSeconds = startSec))
        }
        audioEngine.playEffect("click")
        focusJob?.cancel()
        focusJob = viewModelScope.launch {
            while (true) {
                delay(250L)
                val leftSec = ((focusTargetEndMs - System.currentTimeMillis()) / 1000.0).coerceAtLeast(0.0)
                _uiState.update { it.copy(focusTimer = it.focusTimer.copy(remainingSeconds = ceil(leftSec).toInt())) }
                if (leftSec <= 0.0) {
                    completeFocusSession()
                    break
                }
            }
        }
    }

    fun pauseFocusTimer() {
        focusJob?.cancel()
        focusJob = null
        val cur = _uiState.value.focusTimer
        val left = if (cur.running && focusTargetEndMs > 0L) {
            ceil(((focusTargetEndMs - System.currentTimeMillis()) / 1000.0).coerceAtLeast(0.0)).toInt()
        } else cur.remainingSeconds
        _uiState.update { it.copy(focusTimer = it.focusTimer.copy(running = false, remainingSeconds = left)) }
    }

    fun resetFocusTimer() {
        pauseFocusTimer()
        _uiState.update { st ->
            val mins = modeMinutes(st.focusTimer.mode, st.focusTimer)
            st.copy(focusTimer = st.focusTimer.copy(totalSeconds = mins * 60, remainingSeconds = mins * 60))
        }
    }

    private suspend fun completeFocusSession() {
        pauseFocusTimer()
        val f = _uiState.value.focusTimer
        val mins = (f.totalSeconds / 60).coerceAtLeast(1)
        val lbl = f.label.trim().ifBlank { if (f.mode == "focus") "Deep Work Session" else "Recovery Break" }
        repo.saveFocusSession(
            FocusSessionEntity(
                id = DateUtils.generateId("focus"),
                date = _uiState.value.todayKey,
                mode = f.mode,
                label = lbl,
                durationMinutes = mins
            )
        )
        audioEngine.playEffect("milestone")
        showToast(
            if (f.mode == "focus") "Focus session completed ($mins min): $lbl"
            else "$mins-minute break finished!"
        )
        resetFocusTimer()
    }

    fun deleteFocusSession(id: String) {
        viewModelScope.launch { repo.deleteFocusSession(id) }
    }

    // Audio Controls
    fun selectAmbientType(type: String) {
        viewModelScope.launch {
            val s = _uiState.value.settings.copy(ambientType = type)
            repo.saveSettings(s)
            audioEngine.startAmbient(type)
        }
    }

    fun toggleAmbientPlayPause() {
        audioEngine.togglePauseOrResume(_uiState.value.settings.ambientType)
    }

    fun stopAmbient() = audioEngine.stopAmbient()

    fun playCustomAudio(asset: AudioAssetEntity) {
        audioEngine.playCustomTrack(asset.localPath, asset.name)
    }

    fun deleteAudioAsset(asset: AudioAssetEntity) {
        viewModelScope.launch {
            if (_uiState.value.audioActiveLabel == asset.name) audioEngine.stopAmbient()
            runCatching { File(asset.localPath).delete() }
            repo.deleteAudioAsset(asset.id)
            showToast("Audio track removed.")
        }
    }

    fun importLocalAudio(context: Context, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                var displayName = "Custom Track"
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                    if (c.moveToFirst()) displayName = c.getString(0) ?: displayName
                }
                val dir = File(context.filesDir, "audio_assets").apply { mkdirs() }
                val id = DateUtils.generateId("aud")
                val dest = File(dir, "$id-${displayName.replace(Regex("[^a-zA-Z0-9._-]"), "_")}")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(dest).use { out -> input.copyTo(out) }
                } ?: error("Unable to open audio file.")
                repo.saveAudioAsset(AudioAssetEntity(id, displayName, context.contentResolver.getType(uri) ?: "audio/*", dest.absolutePath))
                displayName
            }.onSuccess { name ->
                withContext(Dispatchers.Main) { showToast("Imported \"$name\" locally.") }
            }.onFailure { err ->
                withContext(Dispatchers.Main) { showToast("Import failed: ${err.message}") }
            }
        }
    }

    // Profile & Settings
    fun saveProfile(profile: ProfileEntity) {
        viewModelScope.launch {
            repo.saveProfile(profile)
            showToast("Profile saved.")
        }
    }

    fun saveSettings(settings: SettingsEntity, toast: String? = null) {
        viewModelScope.launch {
            repo.saveSettings(settings)
            recalculateTodayScore()
            if (toast != null) showToast(toast)
        }
    }

    fun saveProfilePhoto(context: Context, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val savedPath = copyAndOptimizeImage(context, uri, "profile_avatar.jpg", 512)
            if (savedPath != null) {
                repo.saveProfile(_uiState.value.profile.copy(photoPath = savedPath))
                withContext(Dispatchers.Main) { showToast("Profile photograph updated.") }
            } else {
                withContext(Dispatchers.Main) { showToast("Could not load image.") }
            }
        }
    }

    fun removeProfilePhoto() {
        viewModelScope.launch {
            _uiState.value.profile.photoPath?.let { runCatching { File(it).delete() } }
            repo.saveProfile(_uiState.value.profile.copy(photoPath = null))
            showToast("Profile photograph removed.")
        }
    }

    fun saveCustomBackground(context: Context, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val savedPath = copyAndOptimizeImage(context, uri, "custom_bg.jpg", 1280)
            if (savedPath != null) {
                repo.saveSettings(
                    _uiState.value.settings.copy(
                        customBackgroundPath = savedPath,
                        atmosphere = "custom-bg"
                    )
                )
                withContext(Dispatchers.Main) { showToast("Custom background updated.") }
            } else {
                withContext(Dispatchers.Main) { showToast("Could not load background image.") }
            }
        }
    }

    private fun copyAndOptimizeImage(context: Context, uri: Uri, filename: String, maxSize: Int): String? {
        return runCatching {
            val original = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it)
            } ?: return null
            val w = original.width
            val h = original.height
            val scale = minOf(maxSize.toFloat() / w, maxSize.toFloat() / h, 1f)
            val scaled = if (scale < 1f) {
                Bitmap.createScaledBitmap(original, (w * scale).toInt().coerceAtLeast(1), (h * scale).toInt().coerceAtLeast(1), true)
            } else original
            val outFile = File(context.filesDir, filename)
            FileOutputStream(outFile).use { fos ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 85, fos)
            }
            if (scaled !== original) scaled.recycle()
            original.recycle()
            outFile.absolutePath
        }.getOrNull()
    }

    fun updateDashboardModules(modules: List<DashboardModuleConfig>) {
        viewModelScope.launch {
            repo.saveSettings(_uiState.value.settings.copy(dashboardModulesJson = LifeOSRepository.serializeModules(modules)))
        }
    }

    fun addLifeArea(area: String) {
        val clean = area.trim()
        if (clean.isEmpty()) return
        val current = LifeOSRepository.parseLifeAreas(_uiState.value.settings.lifeAreasJson)
        if (clean in current) return
        saveSettings(_uiState.value.settings.copy(lifeAreasJson = LifeOSRepository.serializeLifeAreas(current + clean)))
    }

    fun removeLifeArea(area: String) {
        val current = LifeOSRepository.parseLifeAreas(_uiState.value.settings.lifeAreasJson)
        if (current.size <= 1) return
        saveSettings(_uiState.value.settings.copy(lifeAreasJson = LifeOSRepository.serializeLifeAreas(current - area)))
    }

    // Search
    fun performGlobalSearch(query: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(searchResults = repo.searchAll(query)) }
        }
    }

    // Reminders
    private fun refreshReminders() {
        val st = _uiState.value
        val s = st.settings
        val p = st.profile
        val today = st.todayKey
        val dow = DateUtils.dayOfWeekIndex(today)
        val nowHHMM = DateUtils.getCurrentHHMM(p.timeZone)
        val list = mutableListOf<ReminderItem>()

        if (s.remindPlanning && st.tasks.none { it.date == today } && nowHHMM >= p.planTime) {
            list.add(ReminderItem("planning", "Daily Planning", "Set your Top 3 priorities for today in the Planner.", "planner"))
        }
        val doneHabitIds = st.habitLogs.filter { it.date == today && it.completed }.map { it.habitId }.toSet()
        val dueHabits = st.habits.filter { !it.archived && DateUtils.isHabitScheduledOnDay(it, dow) && it.id !in doneHabitIds }
        if (s.remindHabits && dueHabits.isNotEmpty()) {
            val timed = dueHabits.any { it.reminderTime.isNotBlank() && nowHHMM >= it.reminderTime }
            if (timed || nowHHMM >= "12:00") {
                list.add(ReminderItem("habits", "Daily Habits", "${dueHabits.size} scheduled habit(s) remaining today.", "habits"))
            }
        }
        if (s.remindWorkout && DateUtils.isWorkoutScheduledOnDay(p, dow) && st.workoutLogs.none { it.date == today }) {
            list.add(ReminderItem("workout", "Workout Day", "Today is a scheduled ${p.exercisePreference} day.", "health"))
        }
        val waterToday = st.hydrationLogs.find { it.date == today }?.glasses ?: 0
        if (s.remindWater && waterToday < s.waterTarget && nowHHMM >= "11:00") {
            list.add(ReminderItem("water", "Hydration Reminder", "$waterToday of ${s.waterTarget} glasses logged today.", "health"))
        }
        val hasReflection = st.journalEntries.any { it.date == today && it.type == "reflection" && it.content.isNotBlank() }
        if (s.remindReflection && !hasReflection && nowHHMM >= "20:00") {
            list.add(ReminderItem("reflection", "Evening Reflection", "Capture your daily reflection before ending the day.", "journal"))
        }
        _uiState.update { it.copy(reminders = list) }
    }

    // Backup & Export
    suspend fun buildBackupJson(): String = repo.exportAllDataJson()
    suspend fun buildTasksCsv(): String = repo.exportTasksCsv()
    suspend fun buildScoresCsv(): String = repo.exportScoresCsv()
    suspend fun buildJournalCsv(): String = repo.exportJournalCsv()
    suspend fun buildHealthCsv(): String = repo.exportHealthCsv()

    fun importBackupJson(jsonText: String, replace: Boolean, onComplete: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            repo.importAllDataJson(jsonText, replace)
                .onSuccess { stores ->
                    recalculateTodayScore()
                    showToast("Backup restored ($stores stores updated).")
                    onComplete(true)
                }
                .onFailure { err ->
                    showToast("Restore failed: ${err.message}")
                    onComplete(false)
                }
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            audioEngine.stopAmbient()
            withContext(Dispatchers.IO) {
                val filesDir = lifeOSApp.filesDir
                runCatching { File(filesDir, "profile_avatar.jpg").delete() }
                runCatching { File(filesDir, "custom_bg.jpg").delete() }
                runCatching { File(filesDir, "audio_assets").deleteRecursively() }
            }
            repo.clearAllDatabaseData(reseed = true)
            celebratedDates.clear()
            recalculateTodayScore()
            showToast("All local data cleared.")
        }
    }

    override fun onCleared() {
        focusJob?.cancel()
        audioEngine.release()
        super.onCleared()
    }
}
