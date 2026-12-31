package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.LocalLifeOSPalette
import com.example.viewmodel.LifeOSUiState
import com.example.viewmodel.LifeOSViewModel

@Composable
fun PlannerScreen(
    state: LifeOSUiState,
    vm: LifeOSViewModel,
    triggerNewTask: Int = 0
) {
    val palette = LocalLifeOSPalette.current
    val dateKey = state.plannerDate
    var filterArea by remember { mutableStateOf("all") }
    var editingTask by remember { mutableStateOf<TaskEntity?>(null) }
    var showTaskDialog by remember { mutableStateOf(false) }

    LaunchedEffect(triggerNewTask) {
        if (triggerNewTask > 0) {
            editingTask = null
            showTaskDialog = true
        }
    }

    val lifeAreas = remember(state.settings.lifeAreasJson) {
        LifeOSRepository.parseLifeAreas(state.settings.lifeAreasJson)
    }
    val tasksForDate = remember(state.tasks, dateKey) {
        state.tasks.filter { it.date == dateKey }.sortedBy { it.sortOrder }
    }
    val mits = remember(tasksForDate) { tasksForDate.filter { it.isMit } }
    val others = remember(tasksForDate, filterArea) {
        tasksForDate.filter { !it.isMit && (filterArea == "all" || it.category == filterArea) }
    }

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editingTask = null; showTaskDialog = true },
                containerColor = palette.accent,
                contentColor = palette.textOnAccent,
                modifier = Modifier.testTag("add_task_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add Task")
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
                Text("Daily Planner", style = MaterialTheme.typography.headlineLarge, color = palette.textPrimary)
                Text(DateUtils.formatPrettyDate(dateKey), style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                Spacer(Modifier.height(10.dp))
                GlassCard(contentPadding = PaddingValues(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { vm.setPlannerDate(DateUtils.shiftDateKey(dateKey, -1)) }) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous day", tint = palette.textPrimary)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(dateKey, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                            TextButton(onClick = { vm.setPlannerDate(state.todayKey) }) {
                                Text("Jump to Today", color = palette.accent, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        IconButton(onClick = { vm.setPlannerDate(DateUtils.shiftDateKey(dateKey, 1)) }) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next day", tint = palette.textPrimary)
                        }
                    }
                }
            }

            item {
                // Life area filter strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    var menuOpen by remember { mutableStateOf(false) }
                    Box {
                        FilterChip(
                            selected = filterArea != "all",
                            onClick = { menuOpen = true },
                            label = { Text(if (filterArea == "all") "All Areas" else filterArea) },
                            leadingIcon = { Icon(Icons.Filled.FilterList, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        )
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            DropdownMenuItem(text = { Text("All Areas") }, onClick = { filterArea = "all"; menuOpen = false })
                            lifeAreas.forEach { area ->
                                DropdownMenuItem(text = { Text(area) }, onClick = { filterArea = area; menuOpen = false })
                            }
                        }
                    }
                    StatusPill("MITs: ${mits.count { it.completed }}/${mits.size}", accent = true)
                    StatusPill("Total: ${tasksForDate.count { it.completed }}/${tasksForDate.size}")
                }
            }

            item {
                SectionHeader("Top 3 Priorities (MITs)", "Highest-impact tasks for your Life Score")
            }

            if (mits.isEmpty()) {
                item { EmptyStateInline(Icons.Outlined.TaskAlt, "No Top 3 priorities set for this date.") }
            } else {
                itemsIndexed(mits, key = { _, t -> t.id }) { idx, task ->
                    TaskRowCard(
                        task = task,
                        canMoveUp = idx > 0,
                        onToggle = { vm.toggleTask(task.id) },
                        onMoveUp = { vm.swapTaskOrder(task.id, mits[idx - 1].id) },
                        onEdit = { editingTask = task; showTaskDialog = true },
                        onDelete = { vm.deleteTask(task.id) }
                    )
                }
            }

            item {
                Spacer(Modifier.height(4.dp))
                SectionHeader("Additional Tasks")
            }

            if (others.isEmpty()) {
                item { EmptyStateInline(Icons.Outlined.TaskAlt, "No additional tasks for this filter.") }
            } else {
                itemsIndexed(others, key = { _, t -> t.id }) { idx, task ->
                    TaskRowCard(
                        task = task,
                        canMoveUp = idx > 0,
                        onToggle = { vm.toggleTask(task.id) },
                        onMoveUp = { vm.swapTaskOrder(task.id, others[idx - 1].id) },
                        onEdit = { editingTask = task; showTaskDialog = true },
                        onDelete = { vm.deleteTask(task.id) }
                    )
                }
            }
        }
    }

    if (showTaskDialog) {
        TaskEditorDialog(
            initial = editingTask,
            defaultDate = dateKey,
            lifeAreas = lifeAreas,
            onDismiss = { showTaskDialog = false },
            onSave = { task ->
                vm.saveTask(task)
                showTaskDialog = false
            }
        )
    }
}

@Composable
private fun TaskRowCard(
    task: TaskEntity,
    canMoveUp: Boolean,
    onToggle: () -> Unit,
    onMoveUp: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalLifeOSPalette.current
    GlassCard(contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RoundCheckButton(
                checked = task.completed,
                onToggle = onToggle,
                contentDescription = "Mark ${task.title} complete"
            )
            Column(modifier = Modifier.weight(1f).padding(end = 4.dp)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = if (task.completed) palette.textMuted else palette.textPrimary
                )
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill(task.category)
                    StatusPill(
                        task.priority,
                        color = when (task.priority) {
                            "high" -> palette.danger
                            "low" -> palette.success
                            else -> palette.warning
                        }
                    )
                    if (task.dueTime.isNotBlank()) StatusPill("⏰ ${task.dueTime}")
                    if (task.recurrence != "none") StatusPill("↻ ${task.recurrence}", accent = true)
                }
                if (task.notes.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(task.notes, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row {
                    if (canMoveUp) {
                        IconButton(onClick = onMoveUp) {
                            Icon(Icons.Filled.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(18.dp), tint = palette.textSecondary)
                        }
                    }
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit task", modifier = Modifier.size(18.dp), tint = palette.textSecondary)
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete task", modifier = Modifier.size(18.dp), tint = palette.danger)
                    }
                }
            }
        }
    }
}

@Composable
fun TaskEditorDialog(
    initial: TaskEntity?,
    defaultDate: String,
    lifeAreas: List<String>,
    onDismiss: () -> Unit,
    onSave: (TaskEntity) -> Unit
) {
    val palette = LocalLifeOSPalette.current
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var date by remember { mutableStateOf(initial?.date ?: defaultDate) }
    var dueTime by remember { mutableStateOf(initial?.dueTime ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: lifeAreas.firstOrNull() ?: "Personal Growth") }
    var priority by remember { mutableStateOf(initial?.priority ?: "medium") }
    var isMit by remember { mutableStateOf(initial?.isMit ?: false) }
    var recurrence by remember { mutableStateOf(initial?.recurrence ?: "none") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var areaMenuOpen by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surfaceGlassStrong,
        title = { Text(if (initial == null) "Add Task" else "Edit Task", color = palette.textPrimary) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(title, { title = it }, label = { Text("Task Title") }, modifier = Modifier.fillMaxWidth().testTag("task_title_input"), singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(date, { date = it }, label = { Text("Date (YYYY-MM-DD)") }, modifier = Modifier.weight(1.2f), singleLine = true)
                    OutlinedTextField(dueTime, { dueTime = it }, label = { Text("Time") }, placeholder = { Text("09:00") }, modifier = Modifier.weight(0.8f), singleLine = true)
                }
                Box {
                    OutlinedButton(onClick = { areaMenuOpen = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Area: $category")
                    }
                    DropdownMenu(expanded = areaMenuOpen, onDismissRequest = { areaMenuOpen = false }) {
                        lifeAreas.forEach { a ->
                            DropdownMenuItem(text = { Text(a) }, onClick = { category = a; areaMenuOpen = false })
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("high", "medium", "low").forEach { p ->
                        FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p.replaceFirstChar { it.uppercase() }) })
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isMit, onCheckedChange = { isMit = it })
                    Text("Top 3 Priority (MIT)", color = palette.textPrimary)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("none", "daily", "weekdays", "weekly").forEach { r ->
                        FilterChip(selected = recurrence == r, onClick = { recurrence = r }, label = { Text(r.replaceFirstChar { it.uppercase() }) })
                    }
                }
                OutlinedTextField(notes, { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isBlank()) return@Button
                    onSave(
                        TaskEntity(
                            id = initial?.id ?: DateUtils.generateId("task"),
                            title = title.trim(),
                            date = date.trim().ifBlank { defaultDate },
                            dueTime = dueTime.trim(),
                            category = category,
                            priority = priority,
                            isMit = isMit,
                            recurrence = recurrence,
                            parentRecurringId = initial?.parentRecurringId,
                            notes = notes.trim(),
                            completed = initial?.completed ?: false,
                            completedAt = initial?.completedAt,
                            sortOrder = initial?.sortOrder ?: System.currentTimeMillis(),
                            createdAt = initial?.createdAt ?: System.currentTimeMillis()
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.textOnAccent),
                modifier = Modifier.testTag("save_task_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
