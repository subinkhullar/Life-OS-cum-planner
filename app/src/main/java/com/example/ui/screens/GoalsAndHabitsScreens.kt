package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.LocalLifeOSPalette
import com.example.ui.theme.parseHexColor
import com.example.viewmodel.LifeOSUiState
import com.example.viewmodel.LifeOSViewModel

// =========================================================
// GOALS SCREEN
// =========================================================
@Composable
fun GoalsScreen(
    state: LifeOSUiState,
    vm: LifeOSViewModel,
    triggerNewGoal: Int = 0
) {
    val palette = LocalLifeOSPalette.current
    val lifeAreas = remember(state.settings.lifeAreasJson) { LifeOSRepository.parseLifeAreas(state.settings.lifeAreasJson) }
    var yearFilter by remember { mutableStateOf("all") }
    var areaFilter by remember { mutableStateOf("all") }
    var showGoalDialog by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<GoalEntity?>(null) }

    LaunchedEffect(triggerNewGoal) {
        if (triggerNewGoal > 0) {
            editingGoal = null
            showGoalDialog = true
        }
    }

    val filtered = remember(state.goals, yearFilter, areaFilter) {
        state.goals.filter { g ->
            val gYear = g.year.ifBlank { g.targetDate.take(4) }
            (yearFilter == "all" || gYear == yearFilter) && (areaFilter == "all" || g.category == areaFilter)
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editingGoal = null; showGoalDialog = true },
                containerColor = palette.accent,
                contentColor = palette.textOnAccent,
                modifier = Modifier.testTag("add_goal_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add Goal")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("Annual Goals", style = MaterialTheme.typography.headlineLarge, color = palette.textPrimary)
                Text("Turn 2027 ambitions into tracked milestones.", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    var yOpen by remember { mutableStateOf(false) }
                    Box {
                        FilterChip(selected = yearFilter != "all", onClick = { yOpen = true }, label = { Text(if (yearFilter == "all") "All Years" else yearFilter) })
                        DropdownMenu(expanded = yOpen, onDismissRequest = { yOpen = false }) {
                            listOf("all", "2026", "2027", "2028").forEach { y ->
                                DropdownMenuItem(text = { Text(if (y == "all") "All Years" else y) }, onClick = { yearFilter = y; yOpen = false })
                            }
                        }
                    }
                    var aOpen by remember { mutableStateOf(false) }
                    Box {
                        FilterChip(selected = areaFilter != "all", onClick = { aOpen = true }, label = { Text(if (areaFilter == "all") "All Areas" else areaFilter) })
                        DropdownMenu(expanded = aOpen, onDismissRequest = { aOpen = false }) {
                            DropdownMenuItem(text = { Text("All Areas") }, onClick = { areaFilter = "all"; aOpen = false })
                            lifeAreas.forEach { a ->
                                DropdownMenuItem(text = { Text(a) }, onClick = { areaFilter = a; aOpen = false })
                            }
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateInline(Icons.Outlined.Flag, "No goals found for this filter. Create your first 2027 goal to begin.")
                }
            } else {
                items(filtered, key = { it.id }) { goal ->
                    val msList = remember(state.milestones, goal.id) {
                        state.milestones.filter { it.goalId == goal.id }.sortedBy { it.sortOrder }
                    }
                    var expanded by remember { mutableStateOf(false) }
                    GlassCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(goal.title, style = MaterialTheme.typography.titleLarge, color = palette.textPrimary, modifier = Modifier.weight(1f))
                            StatusPill("${goal.progress}%", accent = true)
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusPill(goal.category)
                            StatusPill("Target: ${goal.targetDate}")
                            StatusPill(goal.priority, color = when (goal.priority) { "high" -> palette.danger; "low" -> palette.success; else -> palette.warning })
                        }
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { (goal.progress / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp)),
                            color = if (goal.completed) palette.success else palette.accent,
                            trackColor = palette.border
                        )
                        Spacer(Modifier.height(8.dp))
                        Text("Next Action: ${goal.nextAction.ifBlank { "Not specified" }}", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(onClick = { expanded = !expanded }) {
                            Text("Milestones (${msList.count { it.completed }}/${msList.size})")
                        }
                        AnimatedVisibility(visible = expanded) {
                            Column(modifier = Modifier.padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                if (msList.isEmpty()) {
                                    Text("No milestones added yet.", style = MaterialTheme.typography.bodyMedium, color = palette.textMuted)
                                } else {
                                    msList.forEach { ms ->
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Checkbox(checked = ms.completed, onCheckedChange = { vm.toggleMilestone(ms) })
                                            Text(
                                                ms.title,
                                                style = MaterialTheme.typography.bodyLarge.copy(
                                                    textDecoration = if (ms.completed) TextDecoration.LineThrough else TextDecoration.None
                                                ),
                                                color = if (ms.completed) palette.textMuted else palette.textPrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(onClick = { vm.toggleGoalComplete(goal) }) {
                                Text(if (goal.completed) "Completed ✓" else "Mark Complete", color = if (goal.completed) palette.success else palette.accent)
                            }
                            Row {
                                IconButton(onClick = { editingGoal = goal; showGoalDialog = true }) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Edit Goal", tint = palette.textSecondary)
                                }
                                IconButton(onClick = { vm.deleteGoal(goal.id) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete Goal", tint = palette.danger)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showGoalDialog) {
        val existingMs = editingGoal?.let { g -> state.milestones.filter { it.goalId == g.id }.sortedBy { it.sortOrder } }.orEmpty()
        GoalEditorDialog(
            initial = editingGoal,
            initialMilestones = existingMs,
            lifeAreas = lifeAreas,
            onDismiss = { showGoalDialog = false },
            onSave = { goal, msPairs ->
                vm.saveGoalWithMilestones(goal, msPairs)
                showGoalDialog = false
            }
        )
    }
}

@Composable
fun GoalEditorDialog(
    initial: GoalEntity?,
    initialMilestones: List<MilestoneEntity>,
    lifeAreas: List<String>,
    onDismiss: () -> Unit,
    onSave: (GoalEntity, List<Pair<String?, String>>) -> Unit
) {
    val palette = LocalLifeOSPalette.current
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: lifeAreas.firstOrNull() ?: "Personal Growth") }
    var targetDate by remember { mutableStateOf(initial?.targetDate ?: "2027-12-31") }
    var priority by remember { mutableStateOf(initial?.priority ?: "high") }
    var nextAction by remember { mutableStateOf(initial?.nextAction ?: "") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var areaOpen by remember { mutableStateOf(false) }

    val msRows = remember {
        mutableStateListOf<Pair<String?, String>>().apply {
            if (initialMilestones.isNotEmpty()) {
                initialMilestones.forEach { add(it.id to it.title) }
            } else {
                repeat(4) { add(null to "") }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surfaceGlassStrong,
        title = { Text(if (initial == null) "Add Annual Goal" else "Edit Goal", color = palette.textPrimary) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(title, { title = it }, label = { Text("Goal Title") }, modifier = Modifier.fillMaxWidth().testTag("goal_title_input"), singleLine = true)
                OutlinedTextField(description, { description = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(targetDate, { targetDate = it }, label = { Text("Target Date") }, modifier = Modifier.weight(1f), singleLine = true)
                    Box(modifier = Modifier.weight(1f)) {
                        OutlinedButton(onClick = { areaOpen = true }, modifier = Modifier.fillMaxWidth()) { Text(category, maxLines = 1) }
                        DropdownMenu(expanded = areaOpen, onDismissRequest = { areaOpen = false }) {
                            lifeAreas.forEach { a -> DropdownMenuItem(text = { Text(a) }, onClick = { category = a; areaOpen = false }) }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("high", "medium", "low").forEach { p ->
                        FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p.replaceFirstChar { it.uppercase() }) })
                    }
                }
                OutlinedTextField(nextAction, { nextAction = it }, label = { Text("Next Action Step") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(notes, { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                Spacer(Modifier.height(4.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Milestones", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                    TextButton(onClick = { msRows.add(null to "") }) { Text("+ Add") }
                }
                msRows.forEachIndexed { idx, pair ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = pair.second,
                            onValueChange = { msRows[idx] = pair.first to it },
                            placeholder = { Text("Milestone ${idx + 1}") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        IconButton(onClick = { msRows.removeAt(idx) }) {
                            Icon(Icons.Filled.Close, contentDescription = "Remove milestone", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isBlank()) return@Button
                    val safeTarget = targetDate.trim().ifBlank { "2027-12-31" }
                    onSave(
                        GoalEntity(
                            id = initial?.id ?: DateUtils.generateId("goal"),
                            title = title.trim(),
                            description = description.trim(),
                            category = category,
                            year = safeTarget.take(4),
                            targetDate = safeTarget,
                            priority = priority,
                            progress = initial?.progress ?: 0,
                            nextAction = nextAction.trim(),
                            notes = notes.trim(),
                            completed = initial?.completed ?: false,
                            createdAt = initial?.createdAt ?: System.currentTimeMillis()
                        ),
                        msRows.toList()
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.textOnAccent)
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

// =========================================================
// HABITS SCREEN
// =========================================================
@Composable
fun HabitsScreen(
    state: LifeOSUiState,
    vm: LifeOSViewModel,
    triggerNewHabit: Int = 0
) {
    val palette = LocalLifeOSPalette.current
    val today = state.todayKey
    val todayDow = DateUtils.dayOfWeekIndex(today)
    var showArchived by remember { mutableStateOf(false) }
    var heatmapHabitId by remember { mutableStateOf("all") }
    var showHabitDialog by remember { mutableStateOf(false) }
    var editingHabit by remember { mutableStateOf<HabitEntity?>(null) }

    LaunchedEffect(triggerNewHabit) {
        if (triggerNewHabit > 0) {
            editingHabit = null
            showHabitDialog = true
        }
    }

    val visibleHabits = remember(state.habits, showArchived) {
        state.habits.filter { if (showArchived) it.archived else !it.archived }
    }
    val doneTodaySet = remember(state.habitLogs, today) {
        state.habitLogs.filter { it.date == today && it.completed }.map { it.habitId }.toSet()
    }
    val scheduledToday = visibleHabits.filter { !it.archived && DateUtils.isHabitScheduledOnDay(it, todayDow) }
    val doneTodayCount = scheduledToday.count { it.id in doneTodaySet }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editingHabit = null; showHabitDialog = true },
                containerColor = palette.accent,
                contentColor = palette.textOnAccent,
                modifier = Modifier.testTag("add_habit_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add Habit")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Habit Tracker", style = MaterialTheme.typography.headlineLarge, color = palette.textPrimary)
                        Text("Consistency & 2027 annual heatmap.", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                    }
                    StatusPill("$doneTodayCount / ${scheduledToday.size}", accent = true)
                }
                Spacer(Modifier.height(8.dp))
                FilterChip(
                    selected = showArchived,
                    onClick = { showArchived = !showArchived },
                    label = { Text(if (showArchived) "Showing Archived" else "Show Archived") }
                )
            }

            if (visibleHabits.isEmpty()) {
                item {
                    EmptyStateInline(
                        Icons.Outlined.AutoAwesome,
                        if (showArchived) "No archived habits." else "No active habits yet. Add one to begin building consistency."
                    )
                }
            } else {
                items(visibleHabits, key = { it.id }) { habit ->
                    val done = habit.id in doneTodaySet
                    val streak = remember(state.habitLogs, habit, today) { vm.computeHabitStreak(habit) }
                    val scheduled = DateUtils.isHabitScheduledOnDay(habit, todayDow)
                    val color = parseHexColor(habit.colorHex, palette.accent)
                    GlassCard(contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RoundCheckButton(
                                checked = done,
                                onToggle = { vm.toggleHabitForDate(habit.id, today) },
                                contentDescription = "Toggle ${habit.title}",
                                borderColor = color
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    habit.title,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None
                                    ),
                                    color = if (done) palette.textMuted else palette.textPrimary
                                )
                                Spacer(Modifier.height(4.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StatusPill("$streak streak", accent = true)
                                    StatusPill(habit.frequency)
                                    if (!scheduled) StatusPill("Off-schedule")
                                }
                            }
                            IconButton(onClick = { editingHabit = habit; showHabitDialog = true }) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit habit", modifier = Modifier.size(18.dp), tint = palette.textSecondary)
                            }
                            IconButton(onClick = { vm.toggleHabitArchive(habit) }) {
                                Icon(if (habit.archived) Icons.Filled.Unarchive else Icons.Filled.Archive, contentDescription = "Archive toggle", modifier = Modifier.size(18.dp), tint = palette.textSecondary)
                            }
                            IconButton(onClick = { vm.deleteHabit(habit.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete habit", modifier = Modifier.size(18.dp), tint = palette.danger)
                            }
                        }
                    }
                }
            }

            // 2027 Annual Habit Consistency Heatmap
            item {
                Spacer(Modifier.height(4.dp))
                GlassCard {
                    var menuOpen by remember { mutableStateOf(false) }
                    val selectedHabitName = state.habits.find { it.id == heatmapHabitId }?.title ?: "All Habits"
                    SectionHeader(
                        title = "2027 Habit Heatmap",
                        trailing = {
                            Box {
                                OutlinedButton(onClick = { menuOpen = true }) {
                                    Text(selectedHabitName, maxLines = 1)
                                }
                                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                    DropdownMenuItem(text = { Text("All Habits Combined") }, onClick = { heatmapHabitId = "all"; menuOpen = false })
                                    state.habits.filter { !it.archived }.forEach { h ->
                                        DropdownMenuItem(text = { Text(h.title) }, onClick = { heatmapHabitId = h.id; menuOpen = false })
                                    }
                                }
                            }
                        }
                    )
                    Spacer(Modifier.height(10.dp))
                    AnnualHabitHeatmap(
                        year = 2027,
                        habitLogs = state.habitLogs,
                        dailyScores = state.dailyScores,
                        filterHabitId = heatmapHabitId
                    )
                }
            }
        }
    }

    if (showHabitDialog) {
        HabitEditorDialog(
            initial = editingHabit,
            onDismiss = { showHabitDialog = false },
            onSave = { habit ->
                vm.saveHabit(habit)
                showHabitDialog = false
            }
        )
    }
}

@Composable
private fun AnnualHabitHeatmap(
    year: Int,
    habitLogs: List<HabitLogEntity>,
    dailyScores: List<DailyScoreEntity>,
    filterHabitId: String
) {
    val palette = LocalLifeOSPalette.current
    val counts = remember(habitLogs, filterHabitId) {
        val map = mutableMapOf<String, Int>()
        habitLogs.forEach { l ->
            if (!l.completed) return@forEach
            if (filterHabitId != "all" && l.habitId != filterHabitId) return@forEach
            map[l.date] = (map[l.date] ?: 0) + 1
        }
        map
    }
    val scoreMap = remember(dailyScores) { dailyScores.associate { it.date to it.score } }
    val allDates = remember(year) {
        val list = mutableListOf<String>()
        var cursor = "$year-01-01"
        val end = "$year-12-31"
        while (cursor <= end) {
            list.add(cursor)
            cursor = DateUtils.shiftDateKey(cursor, 1)
        }
        list
    }
    val weeks = (allDates.size + 6) / 7
    val cellSize = 11.dp
    val gap = 3.dp
    val totalWidth = (cellSize + gap) * weeks

    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
        Canvas(modifier = Modifier.width(totalWidth).height((cellSize + gap) * 7)) {
            val cs = cellSize.toPx()
            val g = gap.toPx()
            allDates.forEachIndexed { idx, dKey ->
                val col = idx / 7
                val row = idx % 7
                val c = counts[dKey] ?: 0
                val sc = scoreMap[dKey] ?: 0
                val color = if (c > 0) {
                    val alpha = if (filterHabitId == "all") (0.32f + sc / 140f).coerceIn(0.32f, 1f) else 0.85f
                    palette.accent.copy(alpha = alpha)
                } else {
                    if (palette.isLight) Color(0x180F172A) else Color(0x14FFFFFF)
                }
                drawRoundRect(
                    color = color,
                    topLeft = Offset(col * (cs + g), row * (cs + g)),
                    size = Size(cs, cs),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                )
            }
        }
    }
}

@Composable
fun HabitEditorDialog(
    initial: HabitEntity?,
    onDismiss: () -> Unit,
    onSave: (HabitEntity) -> Unit
) {
    val palette = LocalLifeOSPalette.current
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var frequency by remember { mutableStateOf(initial?.frequency ?: "daily") }
    var selectedDays by remember { mutableStateOf(if (initial != null) DateUtils.parseIntSetCsv(initial.daysCsv) else setOf(1, 2, 3, 4, 5)) }
    var colorHex by remember { mutableStateOf(initial?.colorHex ?: "#00D4FF") }
    var reminderTime by remember { mutableStateOf(initial?.reminderTime ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surfaceGlassStrong,
        title = { Text(if (initial == null) "Add Habit" else "Edit Habit", color = palette.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("Habit Title") }, modifier = Modifier.fillMaxWidth().testTag("habit_title_input"), singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("daily" to "Daily", "custom" to "Custom Days").forEach { (id, lbl) ->
                        FilterChip(selected = frequency == id, onClick = { frequency = id }, label = { Text(lbl) })
                    }
                }
                if (frequency != "daily") {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(1 to "M", 2 to "T", 3 to "W", 4 to "T", 5 to "F", 6 to "S", 0 to "S").forEach { (d, lbl) ->
                            val active = d in selectedDays
                            FilterChip(
                                selected = active,
                                onClick = { selectedDays = if (active) selectedDays - d else selectedDays + d },
                                label = { Text(lbl) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                Text("Accent Colour", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LifeOSConstants.HABIT_COLORS.forEach { hex ->
                        val c = parseHexColor(hex, palette.accent)
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(c)
                                .border(if (colorHex == hex) 2.5.dp else 0.dp, palette.textPrimary, CircleShape)
                                .clickable { colorHex = hex }
                        )
                    }
                }
                OutlinedTextField(reminderTime, { reminderTime = it }, label = { Text("Reminder Time (HH:mm, optional)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isBlank()) return@Button
                    val days = if (frequency == "daily") (0..6).toSet() else selectedDays.ifEmpty { setOf(1, 2, 3, 4, 5) }
                    onSave(
                        HabitEntity(
                            id = initial?.id ?: DateUtils.generateId("habit"),
                            title = title.trim(),
                            frequency = frequency,
                            daysCsv = DateUtils.formatIntSetCsv(days),
                            colorHex = colorHex,
                            reminderTime = reminderTime.trim(),
                            archived = initial?.archived ?: false,
                            createdAt = initial?.createdAt ?: System.currentTimeMillis()
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.textOnAccent)
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
