package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.LocalLifeOSPalette
import com.example.viewmodel.LifeOSUiState
import com.example.viewmodel.LifeOSViewModel
import kotlinx.coroutines.delay

// =========================================================
// JOURNAL SCREEN
// =========================================================
@Composable
fun JournalScreen(
    state: LifeOSUiState,
    vm: LifeOSViewModel,
    triggerNewEntry: Int = 0
) {
    val palette = LocalLifeOSPalette.current
    var activeId by remember { mutableStateOf<String?>(null) }
    var entryDate by remember { mutableStateOf(state.todayKey) }
    var entryType by remember { mutableStateOf("reflection") }
    var entryTitle by remember { mutableStateOf("") }
    var entryContent by remember { mutableStateOf("") }
    var entryTags by remember { mutableStateOf("") }
    var searchQ by remember { mutableStateOf("") }
    var dateFilter by remember { mutableStateOf("") }
    var autosaveStatus by remember { mutableStateOf("New entry") }

    fun startNew() {
        activeId = null
        entryDate = state.todayKey
        entryType = "reflection"
        entryTitle = ""
        entryContent = ""
        entryTags = ""
        autosaveStatus = "New entry"
    }

    LaunchedEffect(triggerNewEntry) {
        if (triggerNewEntry > 0) startNew()
    }

    // Debounced auto-save preserving historical IDs
    LaunchedEffect(entryTitle, entryContent, entryTags, entryType, entryDate) {
        if (entryContent.isBlank() && entryTitle.isBlank()) return@LaunchedEffect
        autosaveStatus = "Typing..."
        delay(1000L)
        val id = activeId ?: DateUtils.generateId("journal").also { activeId = it }
        vm.saveJournalEntry(
            JournalEntryEntity(
                id = id,
                date = entryDate.ifBlank { state.todayKey },
                type = entryType,
                title = entryTitle.trim(),
                content = entryContent.trim(),
                tagsCsv = entryTags.trim()
            ),
            showConfirmation = false
        )
        autosaveStatus = "Auto-saved"
    }

    val promptList = LifeOSConstants.JOURNAL_PROMPTS[entryType] ?: LifeOSConstants.JOURNAL_PROMPTS["reflection"].orEmpty()
    val prompt = promptList[DateUtils.dayOfMonth(entryDate.ifBlank { state.todayKey }) % promptList.size.coerceAtLeast(1)]

    val filteredEntries = remember(state.journalEntries, searchQ, dateFilter) {
        val q = searchQ.trim().lowercase()
        state.journalEntries.filter { e ->
            if (dateFilter.isNotBlank() && e.date != dateFilter.trim()) return@filter false
            if (q.isNotEmpty()) {
                val match = e.title.lowercase().contains(q) ||
                    e.content.lowercase().contains(q) ||
                    e.tagsCsv.lowercase().contains(q)
                if (!match) return@filter false
            }
            true
        }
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
                    Text("Notes & Journal", style = MaterialTheme.typography.headlineLarge, color = palette.textPrimary)
                    Text("Reflections, gratitude & ideas · $autosaveStatus", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                }
                Button(
                    onClick = { startNew() },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.textOnAccent)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New")
                }
            }
        }

        item {
            GlassCard {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("reflection" to "Reflection", "gratitude" to "Gratitude", "note" to "Note").forEach { (id, lbl) ->
                        FilterChip(selected = entryType == id, onClick = { entryType = id }, label = { Text(lbl) })
                    }
                }
                Spacer(Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.accentSoft)
                        .padding(12.dp)
                ) {
                    Text(prompt, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(entryDate, { entryDate = it }, label = { Text("Date (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(entryTitle, { entryTitle = it }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth().testTag("journal_title_input"), singleLine = true)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    entryContent,
                    { entryContent = it },
                    label = { Text("Write freely...") },
                    modifier = Modifier.fillMaxWidth().testTag("journal_content_input"),
                    minLines = 5,
                    maxLines = 12
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(entryTags, { entryTags = it }, label = { Text("Tags (comma separated)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    if (activeId != null) {
                        TextButton(onClick = {
                            vm.deleteJournalEntry(activeId!!)
                            startNew()
                        }) {
                            Text("Delete", color = palette.danger)
                        }
                    } else Spacer(Modifier.width(1.dp))
                    Button(
                        onClick = {
                            val id = activeId ?: DateUtils.generateId("journal").also { activeId = it }
                            vm.saveJournalEntry(
                                JournalEntryEntity(
                                    id = id,
                                    date = entryDate.ifBlank { state.todayKey },
                                    type = entryType,
                                    title = entryTitle.trim(),
                                    content = entryContent.trim(),
                                    tagsCsv = entryTags.trim()
                                ),
                                showConfirmation = true
                            )
                            autosaveStatus = "Saved"
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.textOnAccent),
                        modifier = Modifier.testTag("save_journal_button")
                    ) { Text("Save Entry") }
                }
            }
        }

        item {
            SectionHeader("Past Entries (${filteredEntries.size})")
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(searchQ, { searchQ = it }, label = { Text("Search entries") }, modifier = Modifier.weight(1.3f), singleLine = true)
                OutlinedTextField(dateFilter, { dateFilter = it }, label = { Text("Date") }, placeholder = { Text("YYYY-MM-DD") }, modifier = Modifier.weight(0.7f), singleLine = true)
            }
        }

        if (filteredEntries.isEmpty()) {
            item { EmptyStateInline(Icons.Outlined.EditNote, "No journal entries match your filter yet.") }
        } else {
            items(filteredEntries, key = { it.id }) { entry ->
                val isSelected = entry.id == activeId
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            activeId = entry.id
                            entryDate = entry.date
                            entryType = entry.type
                            entryTitle = entry.title
                            entryContent = entry.content
                            entryTags = entry.tagsCsv
                            autosaveStatus = "Loaded (${entry.date})"
                        },
                    color = if (isSelected) palette.accentSoft else palette.surfaceGlass,
                    border = BorderStroke(1.dp, if (isSelected) palette.accent else palette.border),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(entry.title.ifBlank { "Untitled" }, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                            Text(
                                "${entry.date} · ${entry.content.take(65)}${if (entry.content.length > 65) "…" else ""}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        StatusPill(entry.type, accent = isSelected)
                    }
                }
            }
        }
    }
}

// =========================================================
// FOCUS STUDIO & PROCEDURAL AUDIO SCREEN
// =========================================================
@Composable
fun FocusScreen(
    state: LifeOSUiState,
    vm: LifeOSViewModel
) {
    val palette = LocalLifeOSPalette.current
    val context = LocalContext.current
    val timer = state.focusTimer
    val settings = state.settings
    val ratio = if (timer.totalSeconds > 0) (timer.remainingSeconds.toFloat() / timer.totalSeconds).coerceIn(0f, 1f) else 0f
    val mm = timer.remainingSeconds / 60
    val ss = timer.remainingSeconds % 60
    val formattedTime = String.format("%02d:%02d", mm, ss)

    var focusMinText by remember(timer.focusMinutes) { mutableStateOf(timer.focusMinutes.toString()) }
    var shortMinText by remember(timer.shortMinutes) { mutableStateOf(timer.shortMinutes.toString()) }
    var longMinText by remember(timer.longMinutes) { mutableStateOf(timer.longMinutes.toString()) }

    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.importLocalAudio(context, uri)
    }

    val totalFocusMinutes = remember(state.focusSessions) {
        state.focusSessions.filter { it.mode == "focus" }.sumOf { it.durationMinutes }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Focus Studio", style = MaterialTheme.typography.headlineLarge, color = palette.textPrimary)
                    Text("Pomodoro timer & procedural ambient soundscapes.", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                }
                OutlinedButton(onClick = { vm.toggleFocusFullscreen() }) {
                    Text(if (timer.fullscreen) "Normal" else "Zen")
                }
            }
        }

        // Timer Card
        item {
            GlassCard(borderColor = palette.accent.copy(alpha = 0.3f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("focus" to "Deep Focus", "short" to "Short Break", "long" to "Long Break").forEach { (mode, lbl) ->
                        FilterChip(
                            selected = timer.mode == mode,
                            onClick = { vm.switchFocusMode(mode) },
                            label = { Text(lbl, maxLines = 1) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Box(modifier = Modifier.size(210.dp), contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val stroke = 14.dp.toPx()
                            val r = (size.minDimension - stroke) / 2f
                            val center = Offset(size.width / 2f, size.height / 2f)
                            drawCircle(color = palette.border, radius = r, center = center, style = Stroke(stroke))
                            drawArc(
                                brush = Brush.linearGradient(listOf(palette.accent, palette.success)),
                                startAngle = -90f,
                                sweepAngle = ratio * 360f,
                                useCenter = false,
                                topLeft = Offset(center.x - r, center.y - r),
                                size = Size(r * 2f, r * 2f),
                                style = Stroke(stroke, cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(formattedTime, fontSize = 44.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                            Text(
                                when (timer.mode) {
                                    "short" -> "SHORT BREAK"
                                    "long" -> "LONG BREAK"
                                    else -> "DEEP FOCUS"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accent,
                                letterSpacing = 1.4.sp
                            )
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = timer.label,
                    onValueChange = { vm.updateFocusLabel(it) },
                    label = { Text("Session intention (optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { if (timer.running) vm.pauseFocusTimer() else vm.startFocusTimer() },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.textOnAccent),
                        modifier = Modifier.weight(1f).testTag("focus_start_pause_button")
                    ) {
                        Icon(if (timer.running) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(if (timer.running) "Pause" else "Start")
                    }
                    OutlinedButton(onClick = { vm.resetFocusTimer() }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.Replay, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Reset")
                    }
                }
                if (!timer.fullscreen) {
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(focusMinText, { focusMinText = it.filter(Char::isDigit) }, label = { Text("Focus") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(shortMinText, { shortMinText = it.filter(Char::isDigit) }, label = { Text("Short") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(longMinText, { longMinText = it.filter(Char::isDigit) }, label = { Text("Long") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedButton(onClick = {
                            vm.updateFocusDurations(
                                focusMinText.toIntOrNull() ?: 25,
                                shortMinText.toIntOrNull() ?: 5,
                                longMinText.toIntOrNull() ?: 15
                            )
                        }) { Text("Set") }
                    }
                }
            }
        }

        // Ambient Soundscapes Studio
        if (!timer.fullscreen) {
            item {
                GlassCard {
                    SectionHeader(
                        title = "Ambient Soundscapes",
                        subtitle = state.audioActiveLabel,
                        trailing = {
                            Row {
                                IconButton(onClick = { vm.toggleAmbientPlayPause() }) {
                                    Icon(if (state.audioPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = "Toggle ambient", tint = palette.accent)
                                }
                                IconButton(onClick = { vm.stopAmbient() }) {
                                    Icon(Icons.Filled.Stop, contentDescription = "Stop ambient", tint = palette.textSecondary)
                                }
                            }
                        }
                    )
                    Spacer(Modifier.height(8.dp))
                    LifeOSConstants.AMBIENT_TYPES.chunked(3).forEach { chunk ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            chunk.forEach { (id, lbl) ->
                                FilterChip(
                                    selected = settings.ambientType == id,
                                    onClick = { vm.selectAmbientType(id) },
                                    label = { Text(lbl, maxLines = 1) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(3 - chunk.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Master Volume: ${(settings.masterVolume * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    Slider(
                        value = settings.masterVolume,
                        onValueChange = { vm.saveSettings(settings.copy(masterVolume = it)) }
                    )
                    Text("Ambient Volume: ${(settings.musicVolume * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    Slider(
                        value = settings.musicVolume,
                        onValueChange = { vm.saveSettings(settings.copy(musicVolume = it)) }
                    )
                    Text("SFX Volume: ${(settings.sfxVolume * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    Slider(
                        value = settings.sfxVolume,
                        onValueChange = { vm.saveSettings(settings.copy(sfxVolume = it)) }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = settings.audioLoop, onCheckedChange = { vm.saveSettings(settings.copy(audioLoop = it)) })
                            Text("Loop", color = palette.textPrimary)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = settings.audioMuted, onCheckedChange = { vm.saveSettings(settings.copy(audioMuted = it)) })
                            Text("Mute All", color = palette.textPrimary)
                        }
                    }
                    HorizontalDivider(color = palette.border, modifier = Modifier.padding(vertical = 8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Local Audio Tracks", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        OutlinedButton(onClick = { audioPicker.launch(arrayOf("audio/*")) }) {
                            Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Import")
                        }
                    }
                    if (state.audioAssets.isEmpty()) {
                        Text("No imported local audio tracks yet.", style = MaterialTheme.typography.bodyMedium, color = palette.textMuted)
                    } else {
                        state.audioAssets.forEach { asset ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(asset.name, modifier = Modifier.weight(1f), color = palette.textPrimary, style = MaterialTheme.typography.bodyMedium)
                                IconButton(onClick = { vm.playCustomAudio(asset) }) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = "Play ${asset.name}", tint = palette.accent)
                                }
                                IconButton(onClick = { vm.deleteAudioAsset(asset) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete ${asset.name}", tint = palette.danger)
                                }
                            }
                        }
                    }
                }
            }

            // Session History
            item {
                GlassCard {
                    SectionHeader("Session History", "$totalFocusMinutes min focus total")
                    Spacer(Modifier.height(8.dp))
                    if (state.focusSessions.isEmpty()) {
                        EmptyStateInline(Icons.Outlined.Timer, "No completed focus sessions yet.")
                    } else {
                        state.focusSessions.take(20).forEach { s ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(s.label, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        StatusPill("${s.durationMinutes} min", accent = true)
                                        StatusPill(s.mode)
                                        StatusPill(s.date)
                                    }
                                }
                                IconButton(onClick = { vm.deleteFocusSession(s.id) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete session", modifier = Modifier.size(18.dp), tint = palette.danger)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
