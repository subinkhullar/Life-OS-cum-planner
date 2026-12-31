package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.LocalLifeOSPalette
import com.example.ui.theme.parseHexColor
import com.example.viewmodel.LifeOSUiState
import com.example.viewmodel.LifeOSViewModel

@Composable
fun DashboardScreen(
    state: LifeOSUiState,
    vm: LifeOSViewModel,
    onNavigate: (String) -> Unit,
    onOpenQuickTask: () -> Unit,
    onOpenQuickHabit: () -> Unit,
    onOpenQuickGoal: () -> Unit
) {
    val palette = LocalLifeOSPalette.current
    val today = state.todayKey
    val todayDow = DateUtils.dayOfWeekIndex(today)
    var showBriefing by remember { mutableStateOf(false) }
    var showCustomise by remember { mutableStateOf(false) }

    val modules = remember(state.settings.dashboardModulesJson) {
        LifeOSRepository.parseModules(state.settings.dashboardModulesJson)
    }
    val todayTasks = remember(state.tasks, today) {
        state.tasks.filter { it.date == today }.sortedBy { it.sortOrder }
    }
    val displayPriorities = remember(todayTasks) {
        val mits = todayTasks.filter { it.isMit }
        if (mits.isNotEmpty()) mits else todayTasks.take(3)
    }
    val scheduledHabits = remember(state.habits, todayDow) {
        state.habits.filter { !it.archived && DateUtils.isHabitScheduledOnDay(it, todayDow) }
    }
    val completedHabitIds = remember(state.habitLogs, today) {
        state.habitLogs.filter { it.date == today && it.completed }.map { it.habitId }.toSet()
    }
    val waterToday = remember(state.hydrationLogs, today) {
        state.hydrationLogs.find { it.date == today }?.glasses ?: 0
    }
    val sleepToday = remember(state.sleepLogs, today) {
        state.sleepLogs.find { it.date == today }
    }
    val activityToday = remember(state.activityLogs, today) {
        state.activityLogs.find { it.date == today }
    }
    val workoutsToday = remember(state.workoutLogs, today) {
        state.workoutLogs.filter { it.date == today }
    }
    val scoreMap = remember(state.dailyScores) {
        state.dailyScores.associate { it.date to it.score }
    }
    val existingReflection = remember(state.journalEntries, today) {
        state.journalEntries.firstOrNull { it.date == today && it.type == "reflection" }?.content ?: ""
    }
    var reflectionDraft by remember(existingReflection) { mutableStateOf(existingReflection) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Mission Control",
                        style = MaterialTheme.typography.headlineLarge,
                        color = palette.textPrimary
                    )
                    Text(
                        "Authentic progress only — every point is earned.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    FilledTonalIconButton(
                        onClick = { showBriefing = true },
                        modifier = Modifier.testTag("open_briefing_button")
                    ) {
                        Icon(Icons.Outlined.Assessment, contentDescription = "Daily Briefing", tint = palette.accent)
                    }
                    FilledTonalIconButton(
                        onClick = { showCustomise = true },
                        modifier = Modifier.testTag("customize_dashboard_button")
                    ) {
                        Icon(Icons.Outlined.Tune, contentDescription = "Customise Dashboard", tint = palette.textPrimary)
                    }
                }
            }
        }

        modules.filter { it.visible }.forEach { mod ->
            when (mod.id) {
                "life-score" -> item(key = "mod-score") {
                    GlassCard(borderColor = palette.accent.copy(alpha = 0.25f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            GlowingScoreRing(
                                score = state.todayScore,
                                size = 148.dp,
                                reducedMotion = state.settings.reducedMotion
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                StatusPill("${state.lifeScoreStreak} Day Streak", accent = true)
                                Spacer(Modifier.height(2.dp))
                                if (state.todayBreakdown.isEmpty()) {
                                    Text(
                                        "Complete a habit, task, health log, or reflection to build your score.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.textSecondary
                                    )
                                } else {
                                    state.todayBreakdown.forEach { item ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                "${item.label.substringAfter(" ")} (${item.effectiveWeight}%)",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.textSecondary
                                            )
                                            Text(
                                                "${item.points} pts",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.textPrimary,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                "quick-actions" -> item(key = "mod-qa") {
                    GlassCard {
                        SectionHeader("Quick Actions")
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            QuickActionChip("Task", Icons.Filled.AddTask, Modifier.weight(1f), onOpenQuickTask)
                            QuickActionChip("Habit", Icons.Filled.Repeat, Modifier.weight(1f), onOpenQuickHabit)
                            QuickActionChip("+1 Water", Icons.Filled.WaterDrop, Modifier.weight(1f)) {
                                vm.incrementWater(1, today)
                            }
                            QuickActionChip("Focus", Icons.Filled.Timer, Modifier.weight(1f)) {
                                onNavigate("focus")
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            QuickActionChip("Goal", Icons.Filled.Flag, Modifier.weight(1f), onOpenQuickGoal)
                            QuickActionChip("Workout", Icons.Filled.FitnessCenter, Modifier.weight(1f)) {
                                onNavigate("health")
                            }
                            QuickActionChip("Journal", Icons.Filled.EditNote, Modifier.weight(1f)) {
                                onNavigate("journal")
                            }
                            QuickActionChip("3D Cal", Icons.Filled.CalendarMonth, Modifier.weight(1f)) {
                                onNavigate("calendar")
                            }
                        }
                    }
                }

                "priorities" -> item(key = "mod-priorities") {
                    GlassCard {
                        SectionHeader(
                            title = "Today's Priorities",
                            trailing = {
                                TextButton(onClick = { onNavigate("planner") }) {
                                    Text("Planner →", color = palette.accent)
                                }
                            }
                        )
                        Spacer(Modifier.height(8.dp))
                        if (displayPriorities.isEmpty()) {
                            EmptyStateInline(Icons.Outlined.TaskAlt, "No priorities scheduled for today yet.")
                        } else {
                            displayPriorities.forEach { task ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RoundCheckButton(
                                        checked = task.completed,
                                        onToggle = { vm.toggleTask(task.id) },
                                        contentDescription = "Toggle ${task.title}"
                                    )
                                    Text(
                                        text = task.title,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None
                                        ),
                                        color = if (task.completed) palette.textMuted else palette.textPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (task.isMit) StatusPill("MIT", accent = true)
                                }
                            }
                        }
                    }
                }

                "habits" -> item(key = "mod-habits") {
                    GlassCard {
                        SectionHeader(
                            title = "Daily Habits",
                            trailing = {
                                TextButton(onClick = { onNavigate("habits") }) {
                                    Text("Habits →", color = palette.accent)
                                }
                            }
                        )
                        Spacer(Modifier.height(8.dp))
                        if (scheduledHabits.isEmpty()) {
                            EmptyStateInline(Icons.Outlined.AutoAwesome, "No habits scheduled for today.")
                        } else {
                            scheduledHabits.take(5).forEach { habit ->
                                val done = habit.id in completedHabitIds
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RoundCheckButton(
                                        checked = done,
                                        onToggle = { vm.toggleHabitForDate(habit.id, today) },
                                        contentDescription = "Toggle ${habit.title}",
                                        borderColor = parseHexColor(habit.colorHex, palette.accent)
                                    )
                                    Text(
                                        text = habit.title,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None
                                        ),
                                        color = if (done) palette.textMuted else palette.textPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                "goals" -> item(key = "mod-goals") {
                    GlassCard {
                        SectionHeader(
                            title = "2027 Goal Progress",
                            trailing = {
                                TextButton(onClick = { onNavigate("goals") }) {
                                    Text("Goals →", color = palette.accent)
                                }
                            }
                        )
                        Spacer(Modifier.height(8.dp))
                        if (state.goals.isEmpty()) {
                            EmptyStateInline(Icons.Outlined.Flag, "Define your 2027 goals to track milestones here.")
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                state.goals.take(3).forEach { goal ->
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(goal.title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary, modifier = Modifier.weight(1f))
                                            Text("${goal.progress}%", style = MaterialTheme.typography.labelLarge, color = palette.accent)
                                        }
                                        LinearProgressIndicator(
                                            progress = { (goal.progress / 100f).coerceIn(0f, 1f) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(8.dp)
                                                .clip(RoundedCornerShape(999.dp)),
                                            color = palette.accent,
                                            trackColor = palette.border
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                "health" -> item(key = "mod-health") {
                    GlassCard {
                        SectionHeader(
                            title = "Health Snapshot",
                            trailing = {
                                TextButton(onClick = { onNavigate("health") }) {
                                    Text("Health →", color = palette.accent)
                                }
                            }
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SnapshotTile("Water", "$waterToday/${state.settings.waterTarget}", Modifier.weight(1f))
                            SnapshotTile("Sleep", if (sleepToday != null && sleepToday.durationHours > 0f) "${sleepToday.durationHours}h" else "—", Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val workoutLabel = when {
                                workoutsToday.isNotEmpty() -> "${workoutsToday.size} Done"
                                DateUtils.isWorkoutScheduledOnDay(state.profile, todayDow) -> "Scheduled"
                                else -> "Rest Day"
                            }
                            SnapshotTile("Workout", workoutLabel, Modifier.weight(1f))
                            SnapshotTile("Steps", (activityToday?.steps ?: 0).toString(), Modifier.weight(1f))
                        }
                    }
                }

                "calendar" -> item(key = "mod-calendar") {
                    GlassCard {
                        SectionHeader(
                            title = "7-Day Calendar Preview",
                            trailing = {
                                TextButton(onClick = { onNavigate("calendar") }) {
                                    Text("3D View →", color = palette.accent)
                                }
                            }
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            for (offset in -3..3) {
                                val dKey = DateUtils.shiftDateKey(today, offset)
                                val sc = scoreMap[dKey] ?: 0
                                val isToday = offset == 0
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onNavigate("calendar") },
                                    color = when {
                                        isToday -> palette.accentSoft
                                        sc >= 50 -> palette.accent.copy(alpha = 0.14f)
                                        else -> palette.bgElevated
                                    },
                                    border = BorderStroke(1.dp, if (isToday) palette.accent else palette.border),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(DateUtils.shortWeekday(dKey), style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                                        Text(DateUtils.dayOfMonth(dKey).toString(), style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                        Text("$sc", style = MaterialTheme.typography.labelSmall, color = if (sc > 0) palette.accent else palette.textMuted)
                                    }
                                }
                            }
                        }
                    }
                }

                "insights" -> item(key = "mod-insights") {
                    val last7Keys = (6 downTo 0).map { DateUtils.shiftDateKey(today, -it) }
                    val vals = last7Keys.map { (scoreMap[it] ?: 0).toFloat() }
                    val recorded = vals.filter { it > 0f }
                    val avg7 = if (recorded.isNotEmpty()) recorded.average().toInt() else 0
                    GlassCard {
                        SectionHeader(
                            title = "7-Day Life Score Trend",
                            subtitle = "Recorded Avg: $avg7/100 · Streak: ${state.lifeScoreStreak}d",
                            trailing = {
                                TextButton(onClick = { onNavigate("insights") }) {
                                    Text("Insights →", color = palette.accent)
                                }
                            }
                        )
                        Spacer(Modifier.height(6.dp))
                        LineSparkChart(
                            values = vals,
                            emptyMessage = "Complete daily actions to plot your 7-day trend.",
                            height = 110.dp,
                            showAxis = false
                        )
                    }
                }

                "reflection" -> item(key = "mod-reflection") {
                    val dayIdx = DateUtils.dayOfMonth(today)
                    val prompt = LifeOSConstants.REFLECTION_PROMPTS[dayIdx % LifeOSConstants.REFLECTION_PROMPTS.size]
                    GlassCard {
                        SectionHeader(title = "Daily Reflection", subtitle = prompt)
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = reflectionDraft,
                            onValueChange = { reflectionDraft = it },
                            placeholder = { Text("Capture a thoughtful line for today...") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2,
                            maxLines = 4
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Button(
                                onClick = { vm.saveQuickDashboardReflection(reflectionDraft) },
                                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.textOnAccent),
                                modifier = Modifier.testTag("save_dashboard_reflection_button")
                            ) {
                                Text("Save Reflection")
                            }
                        }
                    }
                }

                "motivation" -> item(key = "mod-motivation") {
                    val dayIdx = DateUtils.dayOfMonth(today)
                    val quote = LifeOSConstants.INSPIRATIONS[(dayIdx + state.inspirationIndex) % LifeOSConstants.INSPIRATIONS.size]
                    GlassCard {
                        SectionHeader(
                            title = "Daily Inspiration",
                            trailing = {
                                IconButton(onClick = { vm.nextInspiration() }) {
                                    Icon(Icons.Filled.Refresh, contentDescription = "Next inspiration", tint = palette.accent)
                                }
                            }
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "\"$quote\"",
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.textPrimary
                        )
                    }
                }
            }
        }
    }

    if (showBriefing) {
        val mits = todayTasks.filter { it.isMit }
        AlertDialog(
            onDismissRequest = { showBriefing = false },
            containerColor = palette.surfaceGlassStrong,
            title = { Text("Daily Briefing · $today", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Hello ${state.profile.displayName}. Here is your mission briefing for today:", color = palette.textSecondary)
                    BriefingTile("Top Priorities: ${mits.count { it.completed }} of ${mits.size} completed (${todayTasks.size} total tasks).")
                    BriefingTile("Scheduled Habits: ${scheduledHabits.count { it.id in completedHabitIds }} of ${scheduledHabits.size} completed.")
                    BriefingTile("Active 2027 Goals: ${state.goals.count { !it.completed }} in progress.")
                    BriefingTile("Hydration: $waterToday / ${state.settings.waterTarget} glasses.")
                }
            },
            confirmButton = {
                Button(onClick = { showBriefing = false }) { Text("Got It") }
            }
        )
    }

    if (showCustomise) {
        var draft by remember(modules) { mutableStateOf(modules) }
        AlertDialog(
            onDismissRequest = { showCustomise = false },
            containerColor = palette.surfaceGlassStrong,
            title = { Text("Customise Dashboard", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    draft.forEachIndexed { idx, mod ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = mod.visible,
                                onCheckedChange = { checked ->
                                    draft = draft.toMutableList().also { it[idx] = mod.copy(visible = checked) }
                                }
                            )
                            Text(mod.label, modifier = Modifier.weight(1f), color = palette.textPrimary, style = MaterialTheme.typography.bodyMedium)
                            IconButton(
                                onClick = {
                                    if (idx > 0) {
                                        val m = draft.toMutableList()
                                        val tmp = m[idx - 1]; m[idx - 1] = m[idx]; m[idx] = tmp
                                        draft = m
                                    }
                                },
                                enabled = idx > 0
                            ) {
                                Icon(Icons.Filled.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = {
                                    if (idx < draft.lastIndex) {
                                        val m = draft.toMutableList()
                                        val tmp = m[idx + 1]; m[idx + 1] = m[idx]; m[idx] = tmp
                                        draft = m
                                    }
                                },
                                enabled = idx < draft.lastIndex
                            ) {
                                Icon(Icons.Filled.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.updateDashboardModules(draft)
                    showCustomise = false
                }) { Text("Save Layout") }
            },
            dismissButton = {
                TextButton(onClick = { showCustomise = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun QuickActionChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = LocalLifeOSPalette.current
    Surface(
        modifier = modifier
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        color = palette.bgElevated,
        border = BorderStroke(1.dp, palette.border),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = label, tint = palette.accent, modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(4.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = palette.textPrimary, maxLines = 1)
        }
    }
}

@Composable
private fun SnapshotTile(label: String, value: String, modifier: Modifier = Modifier) {
    val palette = LocalLifeOSPalette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(palette.bgElevated)
            .padding(12.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
        Spacer(Modifier.height(2.dp))
        Text(value, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
    }
}

@Composable
private fun BriefingTile(text: String) {
    val palette = LocalLifeOSPalette.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(palette.bgElevated)
            .padding(12.dp)
    ) {
        Text(text, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
    }
}
