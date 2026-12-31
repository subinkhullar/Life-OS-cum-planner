package com.example.data

import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class LifeOSRepository(private val dao: LifeOSDao) {

    val profile: Flow<ProfileEntity?> = dao.observeProfile()
    val settings: Flow<SettingsEntity?> = dao.observeSettings()
    val goals: Flow<List<GoalEntity>> = dao.observeGoals()
    val milestones: Flow<List<MilestoneEntity>> = dao.observeMilestones()
    val habits: Flow<List<HabitEntity>> = dao.observeHabits()
    val habitLogs: Flow<List<HabitLogEntity>> = dao.observeHabitLogs()
    val tasks: Flow<List<TaskEntity>> = dao.observeTasks()
    val exercises: Flow<List<WorkoutExerciseEntity>> = dao.observeExercises()
    val workoutLogs: Flow<List<WorkoutLogEntity>> = dao.observeWorkoutLogs()
    val hydrationLogs: Flow<List<HydrationLogEntity>> = dao.observeHydrationLogs()
    val sleepLogs: Flow<List<SleepLogEntity>> = dao.observeSleepLogs()
    val activityLogs: Flow<List<ActivityLogEntity>> = dao.observeActivityLogs()
    val moodLogs: Flow<List<MoodLogEntity>> = dao.observeMoodLogs()
    val journalEntries: Flow<List<JournalEntryEntity>> = dao.observeJournalEntries()
    val calendarEvents: Flow<List<CalendarEventEntity>> = dao.observeCalendarEvents()
    val dailyScores: Flow<List<DailyScoreEntity>> = dao.observeDailyScores()
    val focusSessions: Flow<List<FocusSessionEntity>> = dao.observeFocusSessions()
    val audioAssets: Flow<List<AudioAssetEntity>> = dao.observeAudioAssets()

    suspend fun ensureInitialSetup(): Pair<ProfileEntity, SettingsEntity> {
        var profile = dao.getProfile()
        if (profile == null) {
            profile = ProfileEntity(timeZone = DateUtils.systemTimeZone())
            dao.upsertProfile(profile)
        }
        var settings = dao.getSettings()
        if (settings == null) {
            settings = SettingsEntity(
                dashboardModulesJson = serializeModules(LifeOSConstants.DEFAULT_DASHBOARD_MODULES)
            )
            dao.upsertSettings(settings)
        }
        if (dao.getAllExercises().isEmpty()) {
            LifeOSConstants.STARTER_EXERCISES.forEach { dao.upsertExercise(it) }
        }
        return profile to settings
    }

    suspend fun handleDailyBoundaryCheck(todayKey: String) {
        val settings = dao.getSettings() ?: return
        if (settings.lastActiveDate == todayKey) return

        val allTasks = dao.getAllTasks()
        val existingRecurringIdsToday = allTasks
            .filter { it.date == todayKey && it.parentRecurringId != null }
            .mapNotNull { it.parentRecurringId }
            .toSet()

        val templates = allTasks.filter {
            it.recurrence != "none" && it.parentRecurringId == null && it.date < todayKey
        }
        val todayDow = DateUtils.dayOfWeekIndex(todayKey)

        for (tpl in templates) {
            if (tpl.id in existingRecurringIdsToday) continue
            val dueToday = when (tpl.recurrence) {
                "daily" -> true
                "weekdays" -> todayDow in 1..5
                "weekly" -> DateUtils.dayOfWeekIndex(tpl.date) == todayDow
                else -> false
            }
            if (dueToday) {
                dao.upsertTask(
                    TaskEntity(
                        id = DateUtils.generateId("task"),
                        title = tpl.title,
                        date = todayKey,
                        dueTime = tpl.dueTime,
                        category = tpl.category,
                        priority = tpl.priority,
                        isMit = tpl.isMit,
                        recurrence = "none",
                        parentRecurringId = tpl.id,
                        notes = tpl.notes,
                        completed = false,
                        sortOrder = tpl.sortOrder
                    )
                )
            }
        }
        dao.upsertSettings(settings.copy(lastActiveDate = todayKey))
    }

    // Profile & Settings
    suspend fun getProfile(): ProfileEntity = dao.getProfile() ?: ProfileEntity(timeZone = DateUtils.systemTimeZone())
    suspend fun saveProfile(profile: ProfileEntity) = dao.upsertProfile(profile.copy(updatedAt = System.currentTimeMillis()))
    suspend fun getSettings(): SettingsEntity = dao.getSettings() ?: SettingsEntity()
    suspend fun saveSettings(settings: SettingsEntity) = dao.upsertSettings(settings)

    // Tasks
    suspend fun saveTask(task: TaskEntity) = dao.upsertTask(task)
    suspend fun deleteTask(id: String) = dao.deleteTask(id)
    suspend fun toggleTask(taskId: String) {
        val task = dao.getTask(taskId) ?: return
        val next = !task.completed
        dao.upsertTask(
            task.copy(
                completed = next,
                completedAt = if (next) System.currentTimeMillis() else null
            )
        )
    }

    suspend fun swapTaskOrder(idA: String, idB: String) {
        val a = dao.getTask(idA) ?: return
        val b = dao.getTask(idB) ?: return
        val ordA = a.sortOrder
        val ordB = b.sortOrder
        val newOrdA = if (ordB == ordA) ordB + 1 else ordB
        dao.upsertTask(a.copy(sortOrder = newOrdA))
        dao.upsertTask(b.copy(sortOrder = ordA))
    }

    // Goals & Milestones
    suspend fun saveGoalWithMilestones(goal: GoalEntity, milestonePairs: List<Pair<String?, String>>) {
        val oldMilestones = dao.getMilestonesForGoal(goal.id).associateBy { it.id }
        val keptIds = mutableSetOf<String>()
        var doneCount = 0
        var total = 0
        milestonePairs.forEachIndexed { idx, (msId, rawTitle) ->
            val title = rawTitle.trim()
            if (title.isEmpty()) return@forEachIndexed
            val id = if (!msId.isNullOrBlank()) msId else DateUtils.generateId("ms")
            val prev = oldMilestones[id]
            val completed = prev?.completed ?: false
            if (completed) doneCount++
            total++
            keptIds.add(id)
            dao.upsertMilestone(
                MilestoneEntity(
                    id = id,
                    goalId = goal.id,
                    title = title,
                    completed = completed,
                    sortOrder = idx + 1
                )
            )
        }
        oldMilestones.keys.filter { it !in keptIds }.forEach { dao.deleteMilestone(it) }
        val progress = if (total > 0) ((doneCount.toFloat() / total) * 100f).toInt() else goal.progress
        dao.upsertGoal(goal.copy(progress = progress, completed = if (total > 0) progress == 100 else goal.completed))
    }

    suspend fun toggleMilestone(milestone: MilestoneEntity) {
        dao.upsertMilestone(milestone.copy(completed = !milestone.completed))
        syncGoalProgress(milestone.goalId)
    }

    suspend fun toggleGoalComplete(goal: GoalEntity) {
        val next = !goal.completed
        dao.upsertGoal(goal.copy(completed = next, progress = if (next) 100 else goal.progress))
    }

    suspend fun syncGoalProgress(goalId: String) {
        val goal = dao.getGoal(goalId) ?: return
        val ms = dao.getMilestonesForGoal(goalId)
        if (ms.isNotEmpty()) {
            val done = ms.count { it.completed }
            val progress = ((done.toFloat() / ms.size) * 100f).toInt()
            dao.upsertGoal(goal.copy(progress = progress, completed = progress == 100))
        }
    }

    suspend fun deleteGoal(goalId: String) {
        dao.deleteMilestonesForGoal(goalId)
        dao.deleteGoal(goalId)
    }

    // Habits
    suspend fun saveHabit(habit: HabitEntity) = dao.upsertHabit(habit)
    suspend fun deleteHabit(id: String) {
        dao.deleteHabitLogsForHabit(id)
        dao.deleteHabit(id)
    }

    suspend fun toggleHabitForDate(habitId: String, dateKey: String): Boolean {
        val existing = dao.getHabitLog(habitId, dateKey)
        return if (existing != null) {
            val next = !existing.completed
            dao.upsertHabitLog(existing.copy(completed = next, timestamp = System.currentTimeMillis()))
            next
        } else {
            dao.upsertHabitLog(
                HabitLogEntity(
                    id = DateUtils.generateId("hlog"),
                    habitId = habitId,
                    date = dateKey,
                    completed = true
                )
            )
            true
        }
    }

    // Health
    suspend fun saveExercise(ex: WorkoutExerciseEntity) = dao.upsertExercise(ex)
    suspend fun deleteExercise(id: String) = dao.deleteExercise(id)
    suspend fun saveWorkoutLog(log: WorkoutLogEntity) = dao.upsertWorkoutLog(log)
    suspend fun deleteWorkoutLog(id: String) = dao.deleteWorkoutLog(id)
    suspend fun setWaterGlasses(dateKey: String, glasses: Int, target: Int) {
        dao.upsertHydration(HydrationLogEntity(dateKey, glasses.coerceIn(0, 30), target))
    }
    suspend fun getWaterGlasses(dateKey: String): Int = dao.getHydrationByDate(dateKey)?.glasses ?: 0
    suspend fun saveSleep(log: SleepLogEntity) = dao.upsertSleep(log)
    suspend fun saveActivity(log: ActivityLogEntity) = dao.upsertActivity(log)
    suspend fun saveMood(log: MoodLogEntity) = dao.upsertMood(log)

    // Journal
    suspend fun saveJournalEntry(entry: JournalEntryEntity) = dao.upsertJournalEntry(entry)
    suspend fun deleteJournalEntry(id: String) = dao.deleteJournalEntry(id)
    suspend fun getJournalByDate(dateKey: String): List<JournalEntryEntity> = dao.getJournalByDate(dateKey)

    // Calendar Events
    suspend fun saveCalendarEvent(event: CalendarEventEntity) = dao.upsertCalendarEvent(event)
    suspend fun deleteCalendarEvent(id: String) = dao.deleteCalendarEvent(id)

    // Focus
    suspend fun saveFocusSession(session: FocusSessionEntity) = dao.upsertFocusSession(session)
    suspend fun deleteFocusSession(id: String) = dao.deleteFocusSession(id)

    // Audio
    suspend fun saveAudioAsset(asset: AudioAssetEntity) = dao.upsertAudioAsset(asset)
    suspend fun deleteAudioAsset(id: String) = dao.deleteAudioAsset(id)

    // Daily Score deterministic engine matching analytics.js
    suspend fun calculateAndSaveDailyScore(dateKey: String): Pair<Int, List<ScoreBreakdownItem>> {
        val settings = getSettings()
        val profile = getProfile()
        val dow = DateUtils.dayOfWeekIndex(dateKey)

        val allHabits = dao.getAllHabits()
        val habitLogs = dao.getHabitLogsByDate(dateKey)
        val tasks = dao.getTasksByDate(dateKey)
        val goals = dao.getAllGoals()
        val hydro = dao.getHydrationByDate(dateKey)
        val sleep = dao.getSleepByDate(dateKey)
        val activity = dao.getActivityByDate(dateKey)
        val workouts = dao.getWorkoutLogsByDate(dateKey)
        val journals = dao.getJournalByDate(dateKey)

        // 1. Habits
        val scheduledHabits = allHabits.filter { !it.archived && DateUtils.isHabitScheduledOnDay(it, dow) }
        val doneHabitIds = habitLogs.filter { it.completed }.map { it.habitId }.toSet()
        val habitsDoneCount = scheduledHabits.count { it.id in doneHabitIds }
        val habitsScheduled = scheduledHabits.isNotEmpty()
        val habitsRatio = if (habitsScheduled) habitsDoneCount.toFloat() / scheduledHabits.size else 0f

        // 2. Priorities (MITs prioritized, fallback to all tasks)
        val mits = tasks.filter { it.isMit }
        val pool = if (mits.isNotEmpty()) mits else tasks
        val prioritiesScheduled = pool.isNotEmpty()
        val prioritiesDoneCount = pool.count { it.completed }
        val prioritiesRatio = if (prioritiesScheduled) prioritiesDoneCount.toFloat() / pool.size else 0f

        // 3. Health
        val waterTarget = settings.waterTarget.coerceAtLeast(1)
        val waterGlasses = hydro?.glasses ?: 0
        val hasSleep = (sleep?.durationHours ?: 0f) > 0f
        val hasSteps = (activity?.steps ?: 0) > 0 || (activity?.minutes ?: 0) > 0
        val workoutScheduled = DateUtils.isWorkoutScheduledOnDay(profile, dow)
        val hasWorkout = workouts.isNotEmpty()
        val hasAnyHealth = waterGlasses > 0 || hasSleep || hasSteps || hasWorkout
        val healthRatio = if (hasAnyHealth) {
            val subs = mutableListOf((waterGlasses.toFloat() / waterTarget).coerceAtMost(1f))
            if (hasSleep) subs.add(1f)
            if (hasSteps) subs.add(1f)
            if (workoutScheduled || hasWorkout) subs.add(if (hasWorkout) 1f else 0f)
            subs.average().toFloat()
        } else 0f

        // 4. Goals
        val goalsExist = goals.isNotEmpty()
        val avgGoalRatio = if (goalsExist) goals.sumOf { it.progress }.toFloat() / (goals.size * 100f) else 0f

        // 5. Daily Reflection
        val hasReflection = journals.any { it.type == "reflection" && it.content.trim().isNotEmpty() }
        val reflectionRatio = if (hasReflection) 1f else 0f

        val anyGenuineActivity = habitsDoneCount > 0 || prioritiesDoneCount > 0 || hasAnyHealth || avgGoalRatio > 0f || hasReflection

        data class Comp(val key: String, val label: String, val ratio: Float, val scheduled: Boolean, val enabled: Boolean, val weight: Int)
        val comps = listOf(
            Comp("habits", "Daily Habits", habitsRatio, habitsScheduled, settings.habitsEnabled, settings.habitsWeight),
            Comp("priorities", "Daily Priorities", prioritiesRatio, prioritiesScheduled, settings.prioritiesEnabled, settings.prioritiesWeight),
            Comp("health", "Health Activities", healthRatio, true, settings.healthEnabled, settings.healthWeight),
            Comp("goals", "Goal Progress", avgGoalRatio, goalsExist, settings.goalsEnabled, settings.goalsWeight),
            Comp("reflection", "Daily Reflection", reflectionRatio, true, settings.reflectionEnabled, settings.reflectionWeight)
        )

        val activeWeightSum = comps.filter { it.enabled && it.weight > 0 && it.scheduled }.sumOf { it.weight }
        var total = 0f
        val breakdown = mutableListOf<ScoreBreakdownItem>()
        val breakdownJson = JSONObject()

        for (c in comps) {
            val included = c.enabled && c.weight > 0 && c.scheduled && activeWeightSum > 0
            val effW = if (included) (c.weight.toFloat() / activeWeightSum) * 100f else 0f
            val pts = if (anyGenuineActivity && included) c.ratio * effW else 0f
            total += pts
            val item = ScoreBreakdownItem(c.key, c.label, effW.toInt(), c.ratio, pts.toInt())
            breakdown.add(item)
            breakdownJson.put(c.key, JSONObject().apply {
                put("label", c.label)
                put("effectiveWeight", effW.toInt())
                put("ratio", c.ratio.toDouble())
                put("points", pts.toInt())
            })
        }

        val finalScore = if (anyGenuineActivity) total.toInt().coerceIn(0, 100) else 0
        dao.upsertDailyScore(
            DailyScoreEntity(
                date = dateKey,
                score = finalScore,
                breakdownJson = breakdownJson.toString()
            )
        )
        return finalScore to breakdown
    }

    suspend fun getDailyScoreValue(dateKey: String): Int = dao.getDailyScore(dateKey)?.score ?: 0

    // Global Search
    suspend fun searchAll(query: String): List<SearchResult> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return emptyList()
        val results = mutableListOf<SearchResult>()

        dao.getAllTasks().forEach { t ->
            if (t.title.lowercase().contains(q) || t.notes.lowercase().contains(q)) {
                results.add(SearchResult("Task", "planner", t.id, t.date, t.title, "${t.date} · ${t.category}"))
            }
        }
        dao.getAllGoals().forEach { g ->
            if (g.title.lowercase().contains(q) || g.description.lowercase().contains(q)) {
                results.add(SearchResult("Goal", "goals", g.id, null, g.title, "${g.category} · ${g.progress}%"))
            }
        }
        dao.getAllHabits().forEach { h ->
            if (h.title.lowercase().contains(q)) {
                results.add(SearchResult("Habit", "habits", h.id, null, h.title, "${h.frequency} habit"))
            }
        }
        dao.getAllJournalEntries().forEach { j ->
            if (j.title.lowercase().contains(q) || j.content.lowercase().contains(q) || j.tagsCsv.lowercase().contains(q)) {
                results.add(SearchResult("Journal", "journal", j.id, j.date, j.title.ifBlank { "Journal Entry" }, "${j.date} · ${j.type}"))
            }
        }
        dao.getAllCalendarEvents().forEach { ev ->
            if (ev.title.lowercase().contains(q) || ev.notes.lowercase().contains(q)) {
                results.add(SearchResult("Event", "calendar", ev.id, ev.date, ev.title, "${ev.date}${if (ev.time.isNotBlank()) " · ${ev.time}" else ""}"))
            }
        }
        return results.take(40)
    }

    // Export Full JSON Backup
    suspend fun exportAllDataJson(): String {
        val root = JSONObject()
        root.put("metadata", JSONObject().apply {
            put("application", "Life Operating System cum Planner by Subin Khullar")
            put("version", "2027 Edition | Version 1.0")
            put("dbName", "SubinLifeOS")
            put("dbVersion", 1)
            put("exportedAt", SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(Date()))
            put("copyright", "Copyright © 2026 Subin Khullar. All rights reserved.")
        })
        val stores = JSONObject()

        dao.getProfile()?.let { p ->
            stores.put("profile", JSONArray().put(JSONObject().apply {
                put("id", p.id); put("displayName", p.displayName); put("motto", p.motto)
                put("dob", p.dob); put("timeZone", p.timeZone); put("language", p.language)
                put("wakeTime", p.wakeTime); put("planTime", p.planTime); put("weekStart", p.weekStart)
                put("focusScope", p.focusScope)
                put("workoutDays", JSONArray(DateUtils.parseIntSetCsv(p.workoutDaysCsv).toList()))
                put("exercisePreference", p.exercisePreference)
            }))
        }

        dao.getSettings()?.let { s ->
            stores.put("settings", JSONArray().put(JSONObject().apply {
                put("id", s.id); put("onboardingCompleted", s.onboardingCompleted)
                put("theme", s.theme); put("atmosphere", s.atmosphere)
                put("reducedMotion", s.reducedMotion); put("waterTarget", s.waterTarget)
                put("lifeAreas", JSONArray(s.lifeAreasJson))
                put("dashboardModulesJson", s.dashboardModulesJson)
                put("customTheme", JSONObject().apply {
                    put("bg", s.customBgHex); put("surface", s.customSurfaceHex)
                    put("accent", s.customAccentHex); put("text", s.customTextHex)
                })
                put("scoreWeights", JSONObject().apply {
                    put("habits", JSONObject().put("enabled", s.habitsEnabled).put("weight", s.habitsWeight))
                    put("priorities", JSONObject().put("enabled", s.prioritiesEnabled).put("weight", s.prioritiesWeight))
                    put("health", JSONObject().put("enabled", s.healthEnabled).put("weight", s.healthWeight))
                    put("goals", JSONObject().put("enabled", s.goalsEnabled).put("weight", s.goalsWeight))
                    put("reflection", JSONObject().put("enabled", s.reflectionEnabled).put("weight", s.reflectionWeight))
                })
                put("reminders", JSONObject().apply {
                    put("planning", s.remindPlanning); put("habits", s.remindHabits)
                    put("workout", s.remindWorkout); put("water", s.remindWater)
                    put("focus", s.remindFocus); put("reflection", s.remindReflection)
                })
            }))
        }

        stores.put("goals", JSONArray().apply {
            dao.getAllGoals().forEach { g ->
                put(JSONObject().apply {
                    put("id", g.id); put("title", g.title); put("description", g.description)
                    put("category", g.category); put("year", g.year); put("targetDate", g.targetDate)
                    put("priority", g.priority); put("progress", g.progress); put("nextAction", g.nextAction)
                    put("notes", g.notes); put("completed", g.completed)
                })
            }
        })
        stores.put("milestones", JSONArray().apply {
            dao.getAllMilestones().forEach { m ->
                put(JSONObject().apply {
                    put("id", m.id); put("goalId", m.goalId); put("title", m.title)
                    put("completed", m.completed); put("order", m.sortOrder)
                })
            }
        })
        stores.put("habits", JSONArray().apply {
            dao.getAllHabits().forEach { h ->
                put(JSONObject().apply {
                    put("id", h.id); put("title", h.title); put("frequency", h.frequency)
                    put("days", JSONArray(DateUtils.parseIntSetCsv(h.daysCsv).toList()))
                    put("color", h.colorHex); put("reminderTime", h.reminderTime); put("archived", h.archived)
                })
            }
        })
        stores.put("habitLogs", JSONArray().apply {
            dao.getAllHabitLogs().forEach { l ->
                put(JSONObject().apply {
                    put("id", l.id); put("habitId", l.habitId); put("date", l.date); put("completed", l.completed)
                })
            }
        })
        stores.put("tasks", JSONArray().apply {
            dao.getAllTasks().forEach { t ->
                put(JSONObject().apply {
                    put("id", t.id); put("title", t.title); put("date", t.date); put("dueTime", t.dueTime)
                    put("category", t.category); put("priority", t.priority); put("isMit", t.isMit)
                    put("recurrence", t.recurrence); put("parentRecurringId", t.parentRecurringId ?: "")
                    put("notes", t.notes); put("completed", t.completed)
                    put("completedAt", t.completedAt ?: JSONObject.NULL)
                    put("order", t.sortOrder)
                })
            }
        })
        stores.put("workouts", JSONArray().apply {
            dao.getAllExercises().forEach { e ->
                put(JSONObject().apply {
                    put("id", e.id); put("name", e.name); put("category", e.category); put("custom", e.isCustom)
                })
            }
        })
        stores.put("workoutLogs", JSONArray().apply {
            dao.getAllWorkoutLogs().forEach { w ->
                put(JSONObject().apply {
                    put("id", w.id); put("date", w.date); put("exerciseName", w.exerciseName)
                    put("sets", w.sets); put("reps", w.reps); put("weightKg", w.weightKg.toDouble())
                    put("durationMin", w.durationMin); put("notes", w.notes)
                })
            }
        })
        stores.put("hydrationLogs", JSONArray().apply {
            dao.getAllHydrationLogs().forEach { h ->
                put(JSONObject().apply { put("date", h.date); put("glasses", h.glasses); put("target", h.target) })
            }
        })
        stores.put("sleepLogs", JSONArray().apply {
            dao.getAllSleepLogs().forEach { s ->
                put(JSONObject().apply {
                    put("date", s.date); put("bedtime", s.bedtime); put("waketime", s.waketime)
                    put("durationHours", s.durationHours.toDouble()); put("quality", s.quality)
                })
            }
        })
        stores.put("activityLogs", JSONArray().apply {
            dao.getAllActivityLogs().forEach { a ->
                put(JSONObject().apply { put("date", a.date); put("steps", a.steps); put("minutes", a.minutes) })
            }
        })
        stores.put("moodLogs", JSONArray().apply {
            dao.getAllMoodLogs().forEach { m ->
                put(JSONObject().apply {
                    put("date", m.date); put("mood", m.mood); put("energy", m.energy)
                    put("stress", m.stress); put("notes", m.notes)
                })
            }
        })
        stores.put("journalEntries", JSONArray().apply {
            dao.getAllJournalEntries().forEach { j ->
                put(JSONObject().apply {
                    put("id", j.id); put("date", j.date); put("type", j.type); put("title", j.title)
                    put("content", j.content)
                    put("tags", JSONArray(j.tagsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }))
                })
            }
        })
        stores.put("calendarEvents", JSONArray().apply {
            dao.getAllCalendarEvents().forEach { ev ->
                put(JSONObject().apply {
                    put("id", ev.id); put("title", ev.title); put("date", ev.date)
                    put("time", ev.time); put("notes", ev.notes)
                })
            }
        })
        stores.put("dailyScores", JSONArray().apply {
            dao.getAllDailyScores().forEach { s ->
                put(JSONObject().apply { put("date", s.date); put("score", s.score); put("breakdownJson", s.breakdownJson) })
            }
        })
        stores.put("focusSessions", JSONArray().apply {
            dao.getAllFocusSessions().forEach { f ->
                put(JSONObject().apply {
                    put("id", f.id); put("date", f.date); put("mode", f.mode)
                    put("label", f.label); put("durationMinutes", f.durationMinutes)
                })
            }
        })
        root.put("stores", stores)
        return root.toString(2)
    }

    suspend fun importAllDataJson(jsonText: String, replace: Boolean): Result<Int> {
        return runCatching {
            val root = JSONObject(jsonText)
            val stores = root.optJSONObject("stores")
                ?: throw IllegalArgumentException("Missing Life OS backup stores structure.")
            if (!root.has("metadata")) {
                throw IllegalArgumentException("Missing Life OS backup metadata.")
            }

            val priorProfile = dao.getProfile()
            val priorSettings = dao.getSettings()
            if (replace) {
                clearAllDatabaseData(reseed = false)
            }

            var count = 0
            stores.optJSONArray("profile")?.let { arr ->
                if (arr.length() > 0) {
                    val o = arr.getJSONObject(0)
                    val wd = o.optJSONArray("workoutDays")
                    val wdList = if (wd != null) (0 until wd.length()).map { wd.optInt(it) } else listOf(1, 3, 5)
                    dao.upsertProfile(
                        ProfileEntity(
                            id = "primary",
                            displayName = o.optString("displayName", "Explorer"),
                            motto = o.optString("motto", "Design Your Days. Master Your Life."),
                            dob = o.optString("dob", ""),
                            timeZone = o.optString("timeZone", DateUtils.systemTimeZone()),
                            language = o.optString("language", "en"),
                            wakeTime = o.optString("wakeTime", "06:30"),
                            planTime = o.optString("planTime", "08:00"),
                            weekStart = o.optInt("weekStart", 1),
                            focusScope = o.optString("focusScope", "complete"),
                            workoutDaysCsv = DateUtils.formatIntSetCsv(wdList),
                            exercisePreference = o.optString("exercisePreference", "Strength & Conditioning"),
                            photoPath = priorProfile?.photoPath
                        )
                    )
                    count++
                }
            }
            stores.optJSONArray("settings")?.let { arr ->
                if (arr.length() > 0) {
                    val o = arr.getJSONObject(0)
                    val ct = o.optJSONObject("customTheme")
                    val sw = o.optJSONObject("scoreWeights")
                    val rm = o.optJSONObject("reminders")
                    val areasArr = o.optJSONArray("lifeAreas")
                    dao.upsertSettings(
                        SettingsEntity(
                            id = "primary",
                            onboardingCompleted = o.optBoolean("onboardingCompleted", true),
                            theme = o.optString("theme", "midnight-obsidian"),
                            atmosphere = o.optString("atmosphere", "minimalist-dark"),
                            customBgHex = ct?.optString("bg", "#080B12") ?: "#080B12",
                            customSurfaceHex = ct?.optString("surface", "#151A25") ?: "#151A25",
                            customAccentHex = ct?.optString("accent", "#00D4FF") ?: "#00D4FF",
                            customTextHex = ct?.optString("text", "#FFFFFF") ?: "#FFFFFF",
                            customBackgroundPath = priorSettings?.customBackgroundPath,
                            reducedMotion = o.optBoolean("reducedMotion", false),
                            waterTarget = o.optInt("waterTarget", 8),
                            habitsEnabled = sw?.optJSONObject("habits")?.optBoolean("enabled", true) ?: true,
                            habitsWeight = sw?.optJSONObject("habits")?.optInt("weight", 30) ?: 30,
                            prioritiesEnabled = sw?.optJSONObject("priorities")?.optBoolean("enabled", true) ?: true,
                            prioritiesWeight = sw?.optJSONObject("priorities")?.optInt("weight", 25) ?: 25,
                            healthEnabled = sw?.optJSONObject("health")?.optBoolean("enabled", true) ?: true,
                            healthWeight = sw?.optJSONObject("health")?.optInt("weight", 20) ?: 20,
                            goalsEnabled = sw?.optJSONObject("goals")?.optBoolean("enabled", true) ?: true,
                            goalsWeight = sw?.optJSONObject("goals")?.optInt("weight", 15) ?: 15,
                            reflectionEnabled = sw?.optJSONObject("reflection")?.optBoolean("enabled", true) ?: true,
                            reflectionWeight = sw?.optJSONObject("reflection")?.optInt("weight", 10) ?: 10,
                            lifeAreasJson = areasArr?.toString() ?: SettingsEntity().lifeAreasJson,
                            remindPlanning = rm?.optBoolean("planning", true) ?: true,
                            remindHabits = rm?.optBoolean("habits", true) ?: true,
                            remindWorkout = rm?.optBoolean("workout", true) ?: true,
                            remindWater = rm?.optBoolean("water", true) ?: true,
                            remindFocus = rm?.optBoolean("focus", false) ?: false,
                            remindReflection = rm?.optBoolean("reflection", true) ?: true,
                            dashboardModulesJson = o.optString("dashboardModulesJson", serializeModules(LifeOSConstants.DEFAULT_DASHBOARD_MODULES)),
                            masterVolume = priorSettings?.masterVolume ?: 0.7f,
                            musicVolume = priorSettings?.musicVolume ?: 0.6f,
                            sfxVolume = priorSettings?.sfxVolume ?: 0.8f,
                            audioMuted = priorSettings?.audioMuted ?: false,
                            sfxEnabled = priorSettings?.sfxEnabled ?: true,
                            audioLoop = priorSettings?.audioLoop ?: true,
                            ambientType = priorSettings?.ambientType ?: "rain",
                            lastActiveDate = priorSettings?.lastActiveDate ?: ""
                        )
                    )
                    count++
                }
            }
            stores.optJSONArray("goals")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.upsertGoal(GoalEntity(
                        id = o.optString("id", DateUtils.generateId("goal")),
                        title = o.optString("title"),
                        description = o.optString("description"),
                        category = o.optString("category", "Personal Growth"),
                        year = o.optString("year", "2027"),
                        targetDate = o.optString("targetDate", "2027-12-31"),
                        priority = o.optString("priority", "high"),
                        progress = o.optInt("progress", 0),
                        nextAction = o.optString("nextAction"),
                        notes = o.optString("notes"),
                        completed = o.optBoolean("completed", false)
                    ))
                }
                count++
            }
            stores.optJSONArray("milestones")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.upsertMilestone(MilestoneEntity(
                        id = o.optString("id", DateUtils.generateId("ms")),
                        goalId = o.optString("goalId"),
                        title = o.optString("title"),
                        completed = o.optBoolean("completed", false),
                        sortOrder = o.optInt("order", i + 1)
                    ))
                }
                count++
            }
            stores.optJSONArray("habits")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val daysArr = o.optJSONArray("days")
                    val days = if (daysArr != null) (0 until daysArr.length()).map { daysArr.optInt(it) } else (0..6).toList()
                    dao.upsertHabit(HabitEntity(
                        id = o.optString("id", DateUtils.generateId("habit")),
                        title = o.optString("title"),
                        frequency = o.optString("frequency", "daily"),
                        daysCsv = DateUtils.formatIntSetCsv(days),
                        colorHex = o.optString("color", "#00D4FF"),
                        reminderTime = o.optString("reminderTime"),
                        archived = o.optBoolean("archived", false)
                    ))
                }
                count++
            }
            stores.optJSONArray("habitLogs")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.upsertHabitLog(HabitLogEntity(
                        id = o.optString("id", DateUtils.generateId("hlog")),
                        habitId = o.optString("habitId"),
                        date = o.optString("date"),
                        completed = o.optBoolean("completed", true)
                    ))
                }
                count++
            }
            stores.optJSONArray("tasks")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.upsertTask(TaskEntity(
                        id = o.optString("id", DateUtils.generateId("task")),
                        title = o.optString("title"),
                        date = o.optString("date"),
                        dueTime = o.optString("dueTime"),
                        category = o.optString("category", "Personal Growth"),
                        priority = o.optString("priority", "medium"),
                        isMit = o.optBoolean("isMit", false),
                        recurrence = o.optString("recurrence", "none"),
                        parentRecurringId = o.optString("parentRecurringId").ifBlank { null },
                        notes = o.optString("notes"),
                        completed = o.optBoolean("completed", false),
                        completedAt = if (o.isNull("completedAt")) null else o.optLong("completedAt"),
                        sortOrder = o.optLong("order", i.toLong())
                    ))
                }
                count++
            }
            stores.optJSONArray("workouts")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.upsertExercise(WorkoutExerciseEntity(
                        id = o.optString("id", DateUtils.generateId("ex")),
                        name = o.optString("name"),
                        category = o.optString("category", "General"),
                        isCustom = o.optBoolean("custom", false)
                    ))
                }
                count++
            }
            stores.optJSONArray("workoutLogs")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.upsertWorkoutLog(WorkoutLogEntity(
                        id = o.optString("id", DateUtils.generateId("wk")),
                        date = o.optString("date"),
                        exerciseName = o.optString("exerciseName"),
                        sets = o.optInt("sets", 3),
                        reps = o.optInt("reps", 10),
                        weightKg = o.optDouble("weightKg", 0.0).toFloat(),
                        durationMin = o.optInt("durationMin", 30),
                        notes = o.optString("notes")
                    ))
                }
                count++
            }
            stores.optJSONArray("hydrationLogs")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.upsertHydration(HydrationLogEntity(o.optString("date"), o.optInt("glasses", 0), o.optInt("target", 8)))
                }
                count++
            }
            stores.optJSONArray("sleepLogs")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.upsertSleep(SleepLogEntity(
                        o.optString("date"), o.optString("bedtime"), o.optString("waketime"),
                        o.optDouble("durationHours", 0.0).toFloat(), o.optInt("quality", 4)
                    ))
                }
                count++
            }
            stores.optJSONArray("activityLogs")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.upsertActivity(ActivityLogEntity(o.optString("date"), o.optInt("steps", 0), o.optInt("minutes", 0)))
                }
                count++
            }
            stores.optJSONArray("moodLogs")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.upsertMood(MoodLogEntity(
                        o.optString("date"), o.optString("mood", "Calm"),
                        o.optInt("energy", 7), o.optInt("stress", 3), o.optString("notes")
                    ))
                }
                count++
            }
            stores.optJSONArray("journalEntries")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val tagsArr = o.optJSONArray("tags")
                    val tagsCsv = if (tagsArr != null) (0 until tagsArr.length()).map { tagsArr.optString(it) }.joinToString(", ") else ""
                    dao.upsertJournalEntry(JournalEntryEntity(
                        id = o.optString("id", DateUtils.generateId("journal")),
                        date = o.optString("date"),
                        type = o.optString("type", "reflection"),
                        title = o.optString("title"),
                        content = o.optString("content"),
                        tagsCsv = tagsCsv
                    ))
                }
                count++
            }
            stores.optJSONArray("calendarEvents")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.upsertCalendarEvent(CalendarEventEntity(
                        id = o.optString("id", DateUtils.generateId("ev")),
                        title = o.optString("title"),
                        date = o.optString("date"),
                        time = o.optString("time"),
                        notes = o.optString("notes")
                    ))
                }
                count++
            }
            stores.optJSONArray("dailyScores")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.upsertDailyScore(DailyScoreEntity(o.optString("date"), o.optInt("score", 0), o.optString("breakdownJson", "{}")))
                }
                count++
            }
            stores.optJSONArray("focusSessions")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.upsertFocusSession(FocusSessionEntity(
                        id = o.optString("id", DateUtils.generateId("focus")),
                        date = o.optString("date"),
                        mode = o.optString("mode", "focus"),
                        label = o.optString("label", "Deep Work Session"),
                        durationMinutes = o.optInt("durationMinutes", 25)
                    ))
                }
                count++
            }

            ensureInitialSetup()
            count
        }
    }

    // CSV Export Helpers
    private fun buildCsv(headers: List<String>, rows: List<List<Any?>>): String {
        val sb = StringBuilder()
        sb.appendLine("# Life Operating System cum Planner by Subin Khullar | Copyright © 2026 Subin Khullar. All rights reserved.")
        sb.appendLine(headers.joinToString(",") { DateUtils.csvEscape(it) })
        rows.forEach { row ->
            sb.appendLine(row.joinToString(",") { DateUtils.csvEscape(it) })
        }
        return sb.toString()
    }

    suspend fun exportTasksCsv(): String = buildCsv(
        listOf("Date", "Title", "Category", "Priority", "Top3_MIT", "DueTime", "Recurrence", "Completed", "Notes"),
        dao.getAllTasks().map { listOf(it.date, it.title, it.category, it.priority, it.isMit, it.dueTime, it.recurrence, it.completed, it.notes) }
    )

    suspend fun exportScoresCsv(): String = buildCsv(
        listOf("Date", "LifeScore", "UpdatedAt"),
        dao.getAllDailyScores().sortedBy { it.date }.map { listOf(it.date, it.score, it.updatedAt) }
    )

    suspend fun exportJournalCsv(): String = buildCsv(
        listOf("Date", "Type", "Title", "Tags", "Content"),
        dao.getAllJournalEntries().sortedBy { it.date }.map { listOf(it.date, it.type, it.title, it.tagsCsv, it.content) }
    )

    suspend fun exportHealthCsv(): String {
        val hydro = dao.getAllHydrationLogs().associateBy { it.date }
        val sleep = dao.getAllSleepLogs().associateBy { it.date }
        val activity = dao.getAllActivityLogs().associateBy { it.date }
        val mood = dao.getAllMoodLogs().associateBy { it.date }
        val workouts = dao.getAllWorkoutLogs()
        val dates = (hydro.keys + sleep.keys + activity.keys + mood.keys + workouts.map { it.date }).sorted()
        return buildCsv(
            listOf("Date", "WaterGlasses", "SleepHours", "SleepQuality", "Steps", "ActiveMinutes", "WorkoutsLogged", "Mood", "Energy", "Stress"),
            dates.map { d ->
                listOf(
                    d,
                    hydro[d]?.glasses ?: 0,
                    sleep[d]?.durationHours ?: "",
                    sleep[d]?.quality ?: "",
                    activity[d]?.steps ?: "",
                    activity[d]?.minutes ?: "",
                    workouts.count { it.date == d },
                    mood[d]?.mood ?: "",
                    mood[d]?.energy ?: "",
                    mood[d]?.stress ?: ""
                )
            }
        )
    }

    suspend fun clearAllDatabaseData(reseed: Boolean = true) {
        dao.clearProfile(); dao.clearSettings(); dao.clearGoals(); dao.clearMilestones()
        dao.clearHabits(); dao.clearHabitLogs(); dao.clearTasks(); dao.clearWorkouts()
        dao.clearWorkoutLogs(); dao.clearHydrationLogs(); dao.clearSleepLogs(); dao.clearActivityLogs()
        dao.clearMoodLogs(); dao.clearJournalEntries(); dao.clearCalendarEvents()
        dao.clearDailyScores(); dao.clearFocusSessions(); dao.clearAudioAssets()
        if (reseed) ensureInitialSetup()
    }

    companion object {
        fun serializeModules(modules: List<DashboardModuleConfig>): String {
            val arr = JSONArray()
            modules.forEach { m ->
                arr.put(JSONObject().apply {
                    put("id", m.id)
                    put("label", m.label)
                    put("visible", m.visible)
                })
            }
            return arr.toString()
        }

        fun parseModules(json: String): List<DashboardModuleConfig> {
            if (json.isBlank()) return LifeOSConstants.DEFAULT_DASHBOARD_MODULES
            return runCatching {
                val arr = JSONArray(json)
                val list = mutableListOf<DashboardModuleConfig>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    list.add(DashboardModuleConfig(o.getString("id"), o.getString("label"), o.optBoolean("visible", true)))
                }
                if (list.isEmpty()) LifeOSConstants.DEFAULT_DASHBOARD_MODULES else list
            }.getOrDefault(LifeOSConstants.DEFAULT_DASHBOARD_MODULES)
        }

        fun parseLifeAreas(json: String): List<String> {
            if (json.isBlank()) return LifeOSConstants.DEFAULT_LIFE_AREAS
            return runCatching {
                val arr = JSONArray(json)
                val list = (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() }
                if (list.isEmpty()) LifeOSConstants.DEFAULT_LIFE_AREAS else list
            }.getOrDefault(LifeOSConstants.DEFAULT_LIFE_AREAS)
        }

        fun serializeLifeAreas(areas: List<String>): String = JSONArray(areas).toString()
    }
}
