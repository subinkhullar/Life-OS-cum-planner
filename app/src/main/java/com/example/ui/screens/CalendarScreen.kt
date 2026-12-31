package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalLifeOSPalette
import com.example.viewmodel.LifeOSUiState
import com.example.viewmodel.LifeOSViewModel

@Composable
fun CalendarScreen(
    state: LifeOSUiState,
    vm: LifeOSViewModel,
    onOpenDateInPlanner: (String) -> Unit
) {
    val palette = LocalLifeOSPalette.current
    val todayParts = state.todayKey.split("-").mapNotNull { it.toIntOrNull() }
    var viewMode by remember { mutableStateOf("3d") } // 3d, month, week, day, year
    var flatMode by remember { mutableStateOf(false) }
    var year by remember { mutableIntStateOf(if ((todayParts.getOrNull(0) ?: 2026) >= 2027) todayParts[0] else 2027) }
    var monthZero by remember { mutableIntStateOf(if ((todayParts.getOrNull(0) ?: 2026) >= 2027) (todayParts[1] - 1) else 0) }
    var selectedDate by remember { mutableStateOf(state.todayKey) }
    var tiltX by remember { mutableFloatStateOf(0f) }
    var tiltY by remember { mutableFloatStateOf(0f) }
    var showEventDialog by remember { mutableStateOf(false) }
    var editingEvent by remember { mutableStateOf<CalendarEventEntity?>(null) }

    val scoreMap = remember(state.dailyScores) { state.dailyScores.associate { it.date to it.score } }
    val eventsByDate = remember(state.calendarEvents) { state.calendarEvents.groupBy { it.date } }
    val is3DActive = viewMode == "3d" && !flatMode && !state.settings.reducedMotion

    fun shiftPeriod(dir: Int) {
        when (viewMode) {
            "year" -> year += dir
            "day" -> {
                selectedDate = DateUtils.shiftDateKey(selectedDate, dir)
                val p = selectedDate.split("-")
                year = p[0].toIntOrNull() ?: year
                monthZero = (p[1].toIntOrNull() ?: 1) - 1
            }
            "week" -> {
                selectedDate = DateUtils.shiftDateKey(selectedDate, dir * 7)
                val p = selectedDate.split("-")
                year = p[0].toIntOrNull() ?: year
                monthZero = (p[1].toIntOrNull() ?: 1) - 1
            }
            else -> {
                monthZero += dir
                if (monthZero < 0) { monthZero = 11; year-- }
                else if (monthZero > 11) { monthZero = 0; year++ }
            }
        }
        vm.playSfx("calendar")
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("3D Calendar", style = MaterialTheme.typography.headlineLarge, color = palette.textPrimary)
                    Text("Score-illuminated timeline · 2027 & beyond", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                }
                Button(
                    onClick = { editingEvent = null; showEventDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.textOnAccent),
                    modifier = Modifier.testTag("add_calendar_event_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Event")
                }
            }
        }

        item {
            // 5 view mode tabs + Flat Mode toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("3d" to "3D", "month" to "Month", "week" to "Week", "day" to "Day", "year" to "Year").forEach { (id, lbl) ->
                    FilterChip(
                        selected = viewMode == id,
                        onClick = { viewMode = id; tiltX = 0f; tiltY = 0f; vm.playSfx("calendar") },
                        label = { Text(lbl, maxLines = 1) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { shiftPeriod(-1) }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous", tint = palette.textPrimary)
                    }
                    Text(
                        text = when (viewMode) {
                            "year" -> "$year Overview"
                            "day" -> DateUtils.formatPrettyDate(selectedDate)
                            else -> "${LifeOSConstants.MONTHS[monthZero]} $year"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary
                    )
                    IconButton(onClick = { shiftPeriod(1) }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next", tint = palette.textPrimary)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = {
                        val p = state.todayKey.split("-")
                        year = p[0].toIntOrNull() ?: 2027
                        monthZero = (p[1].toIntOrNull() ?: 1) - 1
                        selectedDate = state.todayKey
                    }) {
                        Text("Today", color = palette.accent)
                    }
                    FilterChip(
                        selected = flatMode,
                        onClick = { flatMode = !flatMode; tiltX = 0f; tiltY = 0f },
                        label = { Text("Flat") }
                    )
                }
            }
        }

        item {
            GlassCard(
                modifier = Modifier
                    .pointerInput(is3DActive) {
                        if (!is3DActive) return@pointerInput
                        detectDragGestures(
                            onDragEnd = { tiltX = 0f; tiltY = 0f },
                            onDragCancel = { tiltX = 0f; tiltY = 0f },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                tiltY = (tiltY + dragAmount.x * 0.12f).coerceIn(-14f, 14f)
                                tiltX = (tiltX - dragAmount.y * 0.10f).coerceIn(-12f, 12f)
                            }
                        )
                    }
                    .graphicsLayer {
                        if (is3DActive) {
                            rotationX = 8f + tiltX
                            rotationY = tiltY
                            cameraDistance = 14f * density
                        }
                    },
                contentPadding = PaddingValues(12.dp),
                borderColor = if (is3DActive) palette.accent.copy(alpha = 0.35f) else palette.border
            ) {
                when (viewMode) {
                    "year" -> YearOverviewGrid(year, state.todayKey, selectedDate, scoreMap) {
                        selectedDate = it
                        vm.playSfx("calendar")
                    }
                    "week" -> WeekCalendarGrid(selectedDate, state.todayKey, state.profile.weekStart, scoreMap, eventsByDate) {
                        selectedDate = it
                        vm.playSfx("calendar")
                    }
                    "day" -> DayCalendarView(selectedDate, scoreMap[selectedDate] ?: 0, eventsByDate[selectedDate].orEmpty())
                    else -> MonthCalendarGrid(
                        year = year,
                        monthZero = monthZero,
                        weekStart = state.profile.weekStart,
                        todayKey = state.todayKey,
                        selectedDate = selectedDate,
                        scoreMap = scoreMap,
                        eventsByDate = eventsByDate,
                        is3D = is3DActive
                    ) {
                        selectedDate = it
                        vm.playSfx("calendar")
                    }
                }
            }
        }

        // Date Record Inspector
        item {
            DateInspectorCard(
                dateKey = selectedDate,
                state = state,
                score = scoreMap[selectedDate] ?: 0,
                events = eventsByDate[selectedDate].orEmpty(),
                onOpenPlanner = { onOpenDateInPlanner(selectedDate) },
                onEditEvent = { editingEvent = it; showEventDialog = true },
                onDeleteEvent = { vm.deleteCalendarEvent(it.id) }
            )
        }
    }

    if (showEventDialog) {
        CalendarEventDialog(
            initial = editingEvent,
            defaultDate = selectedDate,
            onDismiss = { showEventDialog = false },
            onSave = { ev ->
                vm.saveCalendarEvent(ev)
                selectedDate = ev.date
                showEventDialog = false
            }
        )
    }
}

private fun scoreTileAlpha(score: Int): Float = when {
    score >= 100 -> 0.58f
    score >= 75 -> 0.42f
    score >= 50 -> 0.28f
    score >= 25 -> 0.16f
    score >= 1 -> 0.08f
    else -> 0f
}

@Composable
private fun MonthCalendarGrid(
    year: Int,
    monthZero: Int,
    weekStart: Int,
    todayKey: String,
    selectedDate: String,
    scoreMap: Map<String, Int>,
    eventsByDate: Map<String, List<CalendarEventEntity>>,
    is3D: Boolean,
    onSelect: (String) -> Unit
) {
    val palette = LocalLifeOSPalette.current
    val headers = if (weekStart == 1) LifeOSConstants.WEEKDAYS_MON else LifeOSConstants.WEEKDAYS_SUN
    val firstDow = DateUtils.firstDayOfMonthJs(year, monthZero)
    val leading = if (weekStart == 1) (if (firstDow == 0) 6 else firstDow - 1) else firstDow
    val days = DateUtils.daysInMonth(year, monthZero)

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth()) {
            headers.forEach { h ->
                Text(
                    h,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                )
            }
        }
        val totalCells = leading + days
        val rows = (totalCells + 6) / 7
        for (r in 0 until rows) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                for (c in 0 until 7) {
                    val idx = r * 7 + c
                    val dayNum = idx - leading + 1
                    if (dayNum < 1 || dayNum > days) {
                        Spacer(Modifier.weight(1f).height(52.dp))
                    } else {
                        val dKey = DateUtils.dateKeyFor(year, monthZero, dayNum)
                        val score = scoreMap[dKey] ?: 0
                        val evCount = eventsByDate[dKey]?.size ?: 0
                        val isToday = dKey == todayKey
                        val isSel = dKey == selectedDate
                        val bgAlpha = scoreTileAlpha(score)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .graphicsLayer {
                                    if (is3D && score > 0) {
                                        translationY = -(score / 100f) * 6f
                                    }
                                }
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (bgAlpha > 0f) palette.accent.copy(alpha = bgAlpha)
                                    else palette.bgElevated
                                )
                                .border(
                                    width = if (isSel || isToday) 1.5.dp else 1.dp,
                                    color = when {
                                        isSel -> palette.accent
                                        isToday -> palette.success
                                        score >= 75 -> palette.accent.copy(alpha = 0.6f)
                                        else -> palette.border
                                    },
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { onSelect(dKey) }
                                .padding(4.dp)
                        ) {
                            Text(
                                dayNum.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textPrimary,
                                fontWeight = if (isToday || isSel) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.align(Alignment.TopStart)
                            )
                            if (evCount > 0) {
                                Text(
                                    "•".repeat(evCount.coerceAtMost(3)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.warning,
                                    modifier = Modifier.align(Alignment.TopEnd)
                                )
                            }
                            Text(
                                if (score > 0) "$score" else "—",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (score >= 50) palette.textPrimary else palette.textMuted,
                                modifier = Modifier.align(Alignment.BottomCenter)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeekCalendarGrid(
    anchorDate: String,
    todayKey: String,
    weekStart: Int,
    scoreMap: Map<String, Int>,
    eventsByDate: Map<String, List<CalendarEventEntity>>,
    onSelect: (String) -> Unit
) {
    val palette = LocalLifeOSPalette.current
    val dow = DateUtils.dayOfWeekIndex(anchorDate)
    val diff = if (weekStart == 1) (if (dow == 0) -6 else 1 - dow) else -dow
    val startKey = DateUtils.shiftDateKey(anchorDate, diff)

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        for (i in 0..6) {
            val dKey = DateUtils.shiftDateKey(startKey, i)
            val score = scoreMap[dKey] ?: 0
            val evs = eventsByDate[dKey]?.size ?: 0
            val isSel = dKey == anchorDate
            val isToday = dKey == todayKey
            Column(
                modifier = Modifier
                    .weight(1f)
                    .height(104.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (score > 0) palette.accent.copy(alpha = scoreTileAlpha(score)) else palette.bgElevated)
                    .border(
                        if (isSel || isToday) 1.5.dp else 1.dp,
                        if (isSel) palette.accent else if (isToday) palette.success else palette.border,
                        RoundedCornerShape(12.dp)
                    )
                    .clickable { onSelect(dKey) }
                    .padding(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(DateUtils.shortWeekday(dKey), style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                Text(DateUtils.dayOfMonth(dKey).toString(), style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                Text("$score", style = MaterialTheme.typography.labelLarge, color = palette.accent)
                Text(if (evs > 0) "$evs ev" else "", style = MaterialTheme.typography.labelSmall, color = palette.warning)
            }
        }
    }
}

@Composable
private fun DayCalendarView(dateKey: String, score: Int, events: List<CalendarEventEntity>) {
    val palette = LocalLifeOSPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("$dateKey · Life Score $score/100", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
        if (events.isEmpty()) {
            Text("No calendar events scheduled for this date.", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
        } else {
            events.forEach { ev ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = palette.bgElevated,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        "${if (ev.time.isNotBlank()) "${ev.time} · " else ""}${ev.title}",
                        modifier = Modifier.padding(12.dp),
                        color = palette.textPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun YearOverviewGrid(
    year: Int,
    todayKey: String,
    selectedDate: String,
    scoreMap: Map<String, Int>,
    onSelect: (String) -> Unit
) {
    val palette = LocalLifeOSPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        for (row in 0 until 4) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (col in 0 until 3) {
                    val m = row * 3 + col
                    val days = DateUtils.daysInMonth(year, m)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.bgElevated)
                            .padding(8.dp)
                    ) {
                        Text(LifeOSConstants.MONTHS[m].take(3), style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
                        Spacer(Modifier.height(4.dp))
                        val rowsCount = (days + 6) / 7
                        for (dr in 0 until rowsCount) {
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.padding(vertical = 1.dp)) {
                                for (dc in 0 until 7) {
                                    val d = dr * 7 + dc + 1
                                    if (d > days) {
                                        Spacer(Modifier.weight(1f).height(9.dp))
                                    } else {
                                        val dKey = DateUtils.dateKeyFor(year, m, d)
                                        val sc = scoreMap[dKey] ?: 0
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(9.dp)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(
                                                    if (sc > 0) palette.accent.copy(alpha = scoreTileAlpha(sc).coerceAtLeast(0.2f))
                                                    else Color(0x14FFFFFF)
                                                )
                                                .border(
                                                    width = if (dKey == selectedDate || dKey == todayKey) 1.dp else 0.dp,
                                                    color = if (dKey == selectedDate) palette.accent else palette.success,
                                                    shape = RoundedCornerShape(2.dp)
                                                )
                                                .clickable { onSelect(dKey) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DateInspectorCard(
    dateKey: String,
    state: LifeOSUiState,
    score: Int,
    events: List<CalendarEventEntity>,
    onOpenPlanner: () -> Unit,
    onEditEvent: (CalendarEventEntity) -> Unit,
    onDeleteEvent: (CalendarEventEntity) -> Unit
) {
    val palette = LocalLifeOSPalette.current
    val tasks = state.tasks.filter { it.date == dateKey }
    val habitMap = state.habits.associate { it.id to it.title }
    val doneHabits = state.habitLogs.filter { it.date == dateKey && it.completed }
    val hydro = state.hydrationLogs.find { it.date == dateKey }
    val sleep = state.sleepLogs.find { it.date == dateKey }
    val activity = state.activityLogs.find { it.date == dateKey }
    val workouts = state.workoutLogs.filter { it.date == dateKey }
    val mood = state.moodLogs.find { it.date == dateKey }
    val journals = state.journalEntries.filter { it.date == dateKey }

    GlassCard {
        SectionHeader(
            title = dateKey,
            subtitle = "Date Record Inspector",
            trailing = { StatusPill("Score: $score", accent = true) }
        )
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = onOpenPlanner) {
            Text("Open Date in Planner →", color = palette.accent)
        }
        Spacer(Modifier.height(10.dp))

        Text("Events (${events.size})", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
        if (events.isEmpty()) {
            Text("No events saved.", style = MaterialTheme.typography.bodyMedium, color = palette.textMuted)
        } else {
            events.forEach { ev ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${if (ev.time.isNotBlank()) "${ev.time} · " else ""}${ev.title}", color = palette.textPrimary, style = MaterialTheme.typography.bodyLarge)
                        if (ev.notes.isNotBlank()) Text(ev.notes, color = palette.textSecondary, style = MaterialTheme.typography.bodyMedium)
                    }
                    IconButton(onClick = { onEditEvent(ev) }) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit event", modifier = Modifier.size(18.dp), tint = palette.textSecondary)
                    }
                    IconButton(onClick = { onDeleteEvent(ev) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete event", modifier = Modifier.size(18.dp), tint = palette.danger)
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("Tasks (${tasks.count { it.completed }}/${tasks.size})", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
        tasks.forEach { t ->
            Text("${if (t.completed) "☑" else "☐"} ${t.title}", color = palette.textPrimary, style = MaterialTheme.typography.bodyMedium)
        }
        if (tasks.isEmpty()) Text("No tasks recorded.", color = palette.textMuted, style = MaterialTheme.typography.bodyMedium)

        Spacer(Modifier.height(8.dp))
        Text("Habits Completed (${doneHabits.size})", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
        doneHabits.forEach { l ->
            Text("✦ ${habitMap[l.habitId] ?: "Habit"}", color = palette.textPrimary, style = MaterialTheme.typography.bodyMedium)
        }
        if (doneHabits.isEmpty()) Text("None logged.", color = palette.textMuted, style = MaterialTheme.typography.bodyMedium)

        Spacer(Modifier.height(8.dp))
        Text("Health & Wellness", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
        Text(
            "Water: ${hydro?.glasses ?: 0} glasses · Sleep: ${if (sleep != null && sleep.durationHours > 0f) "${sleep.durationHours}h" else "—"}",
            color = palette.textPrimary, style = MaterialTheme.typography.bodyMedium
        )
        Text(
            "Workouts: ${workouts.size} · Steps: ${activity?.steps ?: 0}${if (mood != null) " · Mood: ${mood.mood}" else ""}",
            color = palette.textPrimary, style = MaterialTheme.typography.bodyMedium
        )

        if (journals.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text("Journal (${journals.size})", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
            journals.forEach { j ->
                Text("✎ ${j.title}: ${j.content.take(70)}", color = palette.textPrimary, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun CalendarEventDialog(
    initial: CalendarEventEntity?,
    defaultDate: String,
    onDismiss: () -> Unit,
    onSave: (CalendarEventEntity) -> Unit
) {
    val palette = LocalLifeOSPalette.current
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var date by remember { mutableStateOf(initial?.date ?: defaultDate) }
    var time by remember { mutableStateOf(initial?.time ?: "") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surfaceGlassStrong,
        title = { Text(if (initial == null) "Add Calendar Event" else "Edit Event", color = palette.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("Event Title") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(date, { date = it }, label = { Text("Date") }, modifier = Modifier.weight(1.2f), singleLine = true)
                    OutlinedTextField(time, { time = it }, label = { Text("Time") }, placeholder = { Text("14:00") }, modifier = Modifier.weight(0.8f), singleLine = true)
                }
                OutlinedTextField(notes, { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isBlank()) return@Button
                    onSave(
                        CalendarEventEntity(
                            id = initial?.id ?: DateUtils.generateId("ev"),
                            title = title.trim(),
                            date = date.trim().ifBlank { defaultDate },
                            time = time.trim(),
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
