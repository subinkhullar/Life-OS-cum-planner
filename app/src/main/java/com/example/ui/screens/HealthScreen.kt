package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.LocalLifeOSPalette
import com.example.viewmodel.LifeOSUiState
import com.example.viewmodel.LifeOSViewModel

@Composable
fun HealthScreen(
    state: LifeOSUiState,
    vm: LifeOSViewModel
) {
    val palette = LocalLifeOSPalette.current
    val dateKey = state.healthDate
    val dow = DateUtils.dayOfWeekIndex(dateKey)
    val isWorkoutScheduled = DateUtils.isWorkoutScheduledOnDay(state.profile, dow)

    var trendRange by remember { mutableIntStateOf(7) }
    var showWorkoutDialog by remember { mutableStateOf(false) }
    var editingWorkout by remember { mutableStateOf<WorkoutLogEntity?>(null) }
    var showExerciseManager by remember { mutableStateOf(false) }
    var showWaterTargetDialog by remember { mutableStateOf(false) }

    val dayWorkouts = remember(state.workoutLogs, dateKey) { state.workoutLogs.filter { it.date == dateKey } }
    val waterGlasses = remember(state.hydrationLogs, dateKey) { state.hydrationLogs.find { it.date == dateKey }?.glasses ?: 0 }
    val waterTarget = state.settings.waterTarget.coerceAtLeast(1)

    val sleepRec = remember(state.sleepLogs, dateKey) { state.sleepLogs.find { it.date == dateKey } }
    var bedtime by remember(sleepRec, dateKey) { mutableStateOf(sleepRec?.bedtime ?: "") }
    var waketime by remember(sleepRec, dateKey) { mutableStateOf(sleepRec?.waketime ?: "") }
    var sleepQuality by remember(sleepRec, dateKey) { mutableIntStateOf(sleepRec?.quality ?: 4) }

    val activityRec = remember(state.activityLogs, dateKey) { state.activityLogs.find { it.date == dateKey } }
    var stepsInput by remember(activityRec, dateKey) { mutableStateOf(activityRec?.steps?.takeIf { it > 0 }?.toString() ?: "") }
    var minutesInput by remember(activityRec, dateKey) { mutableStateOf(activityRec?.minutes?.takeIf { it > 0 }?.toString() ?: "") }

    val moodRec = remember(state.moodLogs, dateKey) { state.moodLogs.find { it.date == dateKey } }
    var mood by remember(moodRec, dateKey) { mutableStateOf(moodRec?.mood ?: "Calm") }
    var energy by remember(moodRec, dateKey) { mutableFloatStateOf((moodRec?.energy ?: 7).toFloat()) }
    var stress by remember(moodRec, dateKey) { mutableFloatStateOf((moodRec?.stress ?: 3).toFloat()) }
    var wellnessNotes by remember(moodRec, dateKey) { mutableStateOf(moodRec?.notes ?: "") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Health & Wellness", style = MaterialTheme.typography.headlineLarge, color = palette.textPrimary)
            Text("Workouts, hydration, sleep, activity & check-ins.", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
            Spacer(Modifier.height(10.dp))
            GlassCard(contentPadding = PaddingValues(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { vm.setHealthDate(DateUtils.shiftDateKey(dateKey, -1)) }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous day", tint = palette.textPrimary)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(dateKey, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        TextButton(onClick = { vm.setHealthDate(state.todayKey) }) {
                            Text("Today", color = palette.accent, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    IconButton(onClick = { vm.setHealthDate(DateUtils.shiftDateKey(dateKey, 1)) }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next day", tint = palette.textPrimary)
                    }
                }
            }
        }

        // A. Workout Tracker
        item {
            GlassCard {
                SectionHeader(
                    title = "Workout Tracker",
                    subtitle = if (isWorkoutScheduled) "Scheduled Workout Day · ${state.profile.exercisePreference}"
                    else "Planned Recovery / Rest Day",
                    trailing = {
                        TextButton(onClick = { showExerciseManager = true }) { Text("Library") }
                    }
                )
                Spacer(Modifier.height(8.dp))
                if (dayWorkouts.isEmpty()) {
                    EmptyStateInline(Icons.Outlined.FitnessCenter, "No workouts logged for this date.")
                } else {
                    dayWorkouts.forEach { w ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(w.exerciseName, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StatusPill("${w.sets} × ${w.reps}", accent = true)
                                    if (w.weightKg > 0f) StatusPill("${w.weightKg} kg")
                                    StatusPill("${w.durationMin} min")
                                }
                                if (w.notes.isNotBlank()) Text(w.notes, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                            }
                            IconButton(onClick = { editingWorkout = w; showWorkoutDialog = true }) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit workout", modifier = Modifier.size(18.dp), tint = palette.textSecondary)
                            }
                            IconButton(onClick = { vm.deleteWorkoutLog(w.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete workout", modifier = Modifier.size(18.dp), tint = palette.danger)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { editingWorkout = null; showWorkoutDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.textOnAccent),
                    modifier = Modifier.testTag("log_workout_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Log Workout")
                }
            }
        }

        // B. Hydration Tracker
        item {
            GlassCard {
                SectionHeader(
                    title = "Water Tracker",
                    subtitle = "$waterGlasses of $waterTarget glasses completed",
                    trailing = {
                        TextButton(onClick = { showWaterTargetDialog = true }) { Text("Target") }
                    }
                )
                Spacer(Modifier.height(10.dp))
                val totalToShow = maxOf(waterTarget, waterGlasses)
                val rows = (totalToShow + 7) / 8
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (r in 0 until rows) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            for (c in 0 until 8) {
                                val idx = r * 8 + c + 1
                                if (idx > totalToShow) {
                                    Spacer(Modifier.weight(1f).height(44.dp))
                                } else {
                                    val filled = idx <= waterGlasses
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                val next = if (idx == waterGlasses) idx - 1 else idx
                                                vm.setWaterGlasses(dateKey, next)
                                            },
                                        color = if (filled) palette.accent else palette.bgElevated,
                                        border = BorderStroke(1.dp, if (filled) palette.accent else palette.border),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Filled.WaterDrop,
                                                contentDescription = "Glass $idx",
                                                tint = if (filled) palette.textOnAccent else palette.textMuted,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { vm.incrementWater(-1, dateKey) }) { Text("−1 Glass") }
                    Button(
                        onClick = { vm.incrementWater(1, dateKey) },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.textOnAccent),
                        modifier = Modifier.testTag("water_plus_button")
                    ) { Text("+1 Glass") }
                }
            }
        }

        // C. Sleep Tracker
        item {
            val previewHrs = DateUtils.computeSleepHours(bedtime, waketime)
            val sleep7Keys = (6 downTo 0).map { DateUtils.shiftDateKey(dateKey, -it) }
            val sleepMap = state.sleepLogs.associate { it.date to it.durationHours }
            GlassCard {
                SectionHeader(
                    title = "Sleep Tracker",
                    subtitle = if (previewHrs > 0f) "Duration: ${previewHrs}h" else "Overnight-safe calculator"
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(bedtime, { bedtime = it }, label = { Text("Bedtime (23:00)") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(waketime, { waketime = it }, label = { Text("Wake (07:00)") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                Spacer(Modifier.height(8.dp))
                Text("Quality: $sleepQuality / 5", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (1..5).forEach { q ->
                        FilterChip(selected = sleepQuality == q, onClick = { sleepQuality = q }, label = { Text("$q") })
                    }
                }
                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = { vm.saveSleep(dateKey, bedtime.trim(), waketime.trim(), sleepQuality) },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.textOnAccent)
                ) { Text("Save Sleep") }
                Spacer(Modifier.height(10.dp))
                BarChart(
                    values = sleep7Keys.map { sleepMap[it] ?: 0f },
                    emptyMessage = "No sleep records in the past 7 days.",
                    barColor = palette.accent,
                    height = 110.dp,
                    maxScale = 10f
                )
            }
        }

        // D. Manual Activity Log
        item {
            GlassCard {
                SectionHeader("Activity Log", "Manual entry only — no simulated step data")
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(stepsInput, { stepsInput = it.filter(Char::isDigit) }, label = { Text("Steps") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(minutesInput, { minutesInput = it.filter(Char::isDigit) }, label = { Text("Active Min") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { vm.saveActivity(dateKey, stepsInput.toIntOrNull() ?: 0, minutesInput.toIntOrNull() ?: 0) },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.textOnAccent)
                ) { Text("Save Activity") }
            }
        }

        // E. Wellness Check-In
        item {
            var moodMenuOpen by remember { mutableStateOf(false) }
            GlassCard {
                SectionHeader("Wellness Check-In")
                Spacer(Modifier.height(8.dp))
                Box {
                    OutlinedButton(onClick = { moodMenuOpen = true }) { Text("Mood: $mood") }
                    DropdownMenu(expanded = moodMenuOpen, onDismissRequest = { moodMenuOpen = false }) {
                        LifeOSConstants.MOODS.forEach { m ->
                            DropdownMenuItem(text = { Text(m) }, onClick = { mood = m; moodMenuOpen = false })
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("Energy: ${energy.toInt()} / 10", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
                Slider(value = energy, onValueChange = { energy = it }, valueRange = 1f..10f, steps = 8)
                Text("Stress: ${stress.toInt()} / 10", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
                Slider(value = stress, onValueChange = { stress = it }, valueRange = 1f..10f, steps = 8)
                OutlinedTextField(wellnessNotes, { wellnessNotes = it }, label = { Text("Wellness Notes") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { vm.saveMood(dateKey, mood, energy.toInt(), stress.toInt(), wellnessNotes) },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.textOnAccent)
                ) { Text("Save Check-In") }
            }
        }

        // F. Health Trends
        item {
            val keys = (trendRange - 1 downTo 0).map { DateUtils.shiftDateKey(dateKey, -it) }
            val hMap = state.hydrationLogs.associate { it.date to it.glasses.toFloat() }
            val sMap = state.sleepLogs.associate { it.date to it.durationHours }
            GlassCard {
                SectionHeader(
                    title = "Health Trends",
                    trailing = {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(selected = trendRange == 7, onClick = { trendRange = 7 }, label = { Text("7D") })
                            FilterChip(selected = trendRange == 30, onClick = { trendRange = 30 }, label = { Text("30D") })
                        }
                    }
                )
                Spacer(Modifier.height(8.dp))
                DualLineChart(
                    seriesA = keys.map { hMap[it] ?: 0f },
                    seriesB = keys.map { sMap[it] ?: 0f },
                    labelA = "Water (glasses)",
                    labelB = "Sleep (hours)",
                    emptyMessage = "Log water or sleep data to view your real health trends."
                )
            }
        }
    }

    if (showWorkoutDialog) {
        WorkoutLogDialog(
            initial = editingWorkout,
            defaultDate = dateKey,
            exercises = state.exercises,
            onDismiss = { showWorkoutDialog = false },
            onSave = { log -> vm.saveWorkoutLog(log); showWorkoutDialog = false }
        )
    }

    if (showExerciseManager) {
        ExerciseManagerDialog(
            exercises = state.exercises,
            onAdd = { name, cat -> vm.saveExercise(name, cat) },
            onDelete = { id -> vm.deleteExercise(id) },
            onDismiss = { showExerciseManager = false }
        )
    }

    if (showWaterTargetDialog) {
        var targetDraft by remember { mutableStateOf(waterTarget.toString()) }
        AlertDialog(
            onDismissRequest = { showWaterTargetDialog = false },
            containerColor = palette.surfaceGlassStrong,
            title = { Text("Daily Hydration Target", color = palette.textPrimary) },
            text = {
                OutlinedTextField(
                    value = targetDraft,
                    onValueChange = { targetDraft = it.filter(Char::isDigit) },
                    label = { Text("Glasses per day (1–24)") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    vm.updateWaterTarget(targetDraft.toIntOrNull() ?: 8)
                    showWaterTargetDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showWaterTargetDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun WorkoutLogDialog(
    initial: WorkoutLogEntity?,
    defaultDate: String,
    exercises: List<WorkoutExerciseEntity>,
    onDismiss: () -> Unit,
    onSave: (WorkoutLogEntity) -> Unit
) {
    val palette = LocalLifeOSPalette.current
    var exName by remember { mutableStateOf(initial?.exerciseName ?: exercises.firstOrNull()?.name ?: "Push-Ups") }
    var sets by remember { mutableStateOf((initial?.sets ?: 3).toString()) }
    var reps by remember { mutableStateOf((initial?.reps ?: 10).toString()) }
    var weight by remember { mutableStateOf((initial?.weightKg ?: 0f).toString()) }
    var duration by remember { mutableStateOf((initial?.durationMin ?: 30).toString()) }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var exOpen by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surfaceGlassStrong,
        title = { Text(if (initial == null) "Log Workout" else "Edit Workout", color = palette.textPrimary) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box {
                    OutlinedButton(onClick = { exOpen = true }, modifier = Modifier.fillMaxWidth()) { Text("Exercise: $exName") }
                    DropdownMenu(expanded = exOpen, onDismissRequest = { exOpen = false }) {
                        exercises.forEach { ex ->
                            DropdownMenuItem(text = { Text("${ex.name} (${ex.category})") }, onClick = { exName = ex.name; exOpen = false })
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(sets, { sets = it.filter(Char::isDigit) }, label = { Text("Sets") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(reps, { reps = it.filter(Char::isDigit) }, label = { Text("Reps") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(weight, { weight = it }, label = { Text("Weight (kg)") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(duration, { duration = it.filter(Char::isDigit) }, label = { Text("Minutes") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                OutlinedTextField(notes, { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        WorkoutLogEntity(
                            id = initial?.id ?: DateUtils.generateId("wk"),
                            date = initial?.date ?: defaultDate,
                            exerciseName = exName,
                            sets = (sets.toIntOrNull() ?: 1).coerceAtLeast(1),
                            reps = (reps.toIntOrNull() ?: 1).coerceAtLeast(1),
                            weightKg = (weight.toFloatOrNull() ?: 0f).coerceAtLeast(0f),
                            durationMin = (duration.toIntOrNull() ?: 15).coerceAtLeast(1),
                            notes = notes.trim()
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.textOnAccent)
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun ExerciseManagerDialog(
    exercises: List<WorkoutExerciseEntity>,
    onAdd: (String, String) -> Unit,
    onDelete: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalLifeOSPalette.current
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surfaceGlassStrong,
        title = { Text("Manage Exercise Library", color = palette.textPrimary) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("New exercise") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(category, { category = it }, label = { Text("Category (e.g., Strength)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Button(onClick = {
                    if (name.isNotBlank()) { onAdd(name, category); name = ""; category = "" }
                }) { Text("Add Exercise") }
                HorizontalDivider(color = palette.border)
                exercises.forEach { ex ->
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("${ex.name} · ${ex.category}", modifier = Modifier.weight(1f), color = palette.textPrimary, style = MaterialTheme.typography.bodyMedium)
                        IconButton(onClick = { onDelete(ex.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete exercise", modifier = Modifier.size(18.dp), tint = palette.danger)
                        }
                    }
                }
            }
        },
        confirmButton = { Button(onClick = onDismiss) { Text("Done") } }
    )
}
