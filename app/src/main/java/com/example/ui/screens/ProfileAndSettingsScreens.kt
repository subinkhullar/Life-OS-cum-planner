package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.LifeOSConstants
import com.example.data.LifeOSRepository
import com.example.notifications.ReminderNotifier
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalLifeOSPalette
import com.example.viewmodel.LifeOSUiState
import com.example.viewmodel.LifeOSViewModel
import kotlinx.coroutines.launch
import java.io.File
import java.util.TimeZone

// =========================================================
// PROFILE SCREEN
// =========================================================
@Composable
fun ProfileScreen(
    state: LifeOSUiState,
    vm: LifeOSViewModel
) {
    val palette = LocalLifeOSPalette.current
    val context = LocalContext.current
    val p = state.profile

    var displayName by remember(p) { mutableStateOf(p.displayName) }
    var motto by remember(p) { mutableStateOf(p.motto) }
    var dob by remember(p) { mutableStateOf(p.dob) }
    var timeZone by remember(p) { mutableStateOf(p.timeZone) }
    var language by remember(p) { mutableStateOf(p.language) }
    var wakeTime by remember(p) { mutableStateOf(p.wakeTime) }
    var planTime by remember(p) { mutableStateOf(p.planTime) }
    var weekStart by remember(p) { mutableIntStateOf(p.weekStart) }
    var tzMenuOpen by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.saveProfilePhoto(context, uri)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Personal Profile", style = MaterialTheme.typography.headlineLarge, color = palette.textPrimary)
            Text("Stored locally on your device.", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
        }

        item {
            GlassCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    val photoFile = p.photoPath?.let { File(it) }?.takeIf { it.exists() }
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(palette.accentSoft)
                            .border(2.dp, palette.accent, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (photoFile != null) {
                            AsyncImage(
                                model = photoFile,
                                contentDescription = "Profile photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Text(
                                (p.displayName.firstOrNull() ?: 'S').uppercase(),
                                style = MaterialTheme.typography.headlineLarge,
                                color = palette.accent
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(p.displayName, style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                        Text(p.motto, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }) { Text("Photo") }
                            if (photoFile != null) {
                                TextButton(onClick = { vm.removeProfilePhoto() }) { Text("Remove", color = palette.danger) }
                            }
                        }
                    }
                }
            }
        }

        item {
            GlassCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(displayName, { displayName = it }, label = { Text("Display Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(motto, { motto = it }, label = { Text("Personal Motto") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(dob, { dob = it }, label = { Text("Date of Birth (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Box {
                        OutlinedButton(onClick = { tzMenuOpen = true }, modifier = Modifier.fillMaxWidth()) {
                            Text("Time Zone: $timeZone")
                        }
                        val commonZones = remember {
                            (listOf("UTC", "Asia/Kolkata", "America/New_York", "America/Los_Angeles", "Europe/London", "Europe/Paris", "Asia/Tokyo", "Australia/Sydney") +
                                TimeZone.getAvailableIDs().take(40)).distinct()
                        }
                        DropdownMenu(expanded = tzMenuOpen, onDismissRequest = { tzMenuOpen = false }) {
                            commonZones.forEach { z ->
                                DropdownMenuItem(text = { Text(z) }, onClick = { timeZone = z; tzMenuOpen = false })
                            }
                        }
                    }
                    OutlinedTextField(language, { language = it }, label = { Text("Language Code (e.g., en)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(wakeTime, { wakeTime = it }, label = { Text("Wake Time") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(planTime, { planTime = it }, label = { Text("Plan Time") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = weekStart == 1, onClick = { weekStart = 1 }, label = { Text("Week starts Mon") })
                        FilterChip(selected = weekStart == 0, onClick = { weekStart = 0 }, label = { Text("Week starts Sun") })
                    }
                    Button(
                        onClick = {
                            vm.saveProfile(
                                p.copy(
                                    displayName = displayName.trim().ifBlank { "Explorer" },
                                    motto = motto.trim(),
                                    dob = dob.trim(),
                                    timeZone = timeZone,
                                    language = language.trim().ifBlank { "en" },
                                    wakeTime = wakeTime.trim().ifBlank { "06:30" },
                                    planTime = planTime.trim().ifBlank { "08:00" },
                                    weekStart = weekStart
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.textOnAccent),
                        modifier = Modifier.testTag("save_profile_button")
                    ) { Text("Save Profile") }
                }
            }
        }
    }
}

// =========================================================
// SETTINGS SCREEN
// =========================================================
@Composable
fun SettingsScreen(
    state: LifeOSUiState,
    vm: LifeOSViewModel
) {
    val palette = LocalLifeOSPalette.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val s = state.settings
    val lifeAreas = remember(s.lifeAreasJson) { LifeOSRepository.parseLifeAreas(s.lifeAreasJson) }

    var newArea by remember { mutableStateOf("") }
    var replaceMode by remember { mutableStateOf(false) }
    var showPasteModal by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var clearConfirmText by remember { mutableStateOf("") }
    var pendingExportContent by remember { mutableStateOf<String?>(null) }

    var customBgHex by remember(s.customBgHex) { mutableStateOf(s.customBgHex) }
    var customSurfaceHex by remember(s.customSurfaceHex) { mutableStateOf(s.customSurfaceHex) }
    var customAccentHex by remember(s.customAccentHex) { mutableStateOf(s.customAccentHex) }
    var customTextHex by remember(s.customTextHex) { mutableStateOf(s.customTextHex) }

    var wHabits by remember(s.habitsWeight) { mutableStateOf(s.habitsWeight.toString()) }
    var wPriorities by remember(s.prioritiesWeight) { mutableStateOf(s.prioritiesWeight.toString()) }
    var wHealth by remember(s.healthWeight) { mutableStateOf(s.healthWeight.toString()) }
    var wGoals by remember(s.goalsWeight) { mutableStateOf(s.goalsWeight.toString()) }
    var wReflection by remember(s.reflectionWeight) { mutableStateOf(s.reflectionWeight.toString()) }

    val bgPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.saveCustomBackground(context, uri)
    }

    val notifPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        vm.showToast(if (granted) "Notifications enabled." else "Notifications blocked; in-app reminders stay active.")
    }

    val jsonExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        val content = pendingExportContent ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(content.toByteArray()) }
            }.onSuccess { vm.showToast("JSON backup saved.") }
                .onFailure { vm.showToast("Export failed: ${it.message}") }
        }
        pendingExportContent = null
    }

    val csvExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        val content = pendingExportContent ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(content.toByteArray()) }
            }.onSuccess { vm.showToast("CSV exported.") }
                .onFailure { vm.showToast("CSV export failed: ${it.message}") }
        }
        pendingExportContent = null
    }

    val jsonImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
            }.onSuccess { txt ->
                if (txt.isNotBlank()) vm.importBackupJson(txt, replaceMode)
            }.onFailure { vm.showToast("Could not read file.") }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Settings", style = MaterialTheme.typography.headlineLarge, color = palette.textPrimary)
                    Text("Themes, score weights, reminders & backups.", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                }
                OutlinedButton(onClick = { vm.openOnboarding() }) { Text("Setup Wizard") }
            }
        }

        // Theme & Atmosphere
        item {
            GlassCard {
                SectionHeader("Theme & Atmosphere")
                Spacer(Modifier.height(8.dp))
                LifeOSConstants.THEME_OPTIONS.chunked(2).forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { (id, lbl) ->
                            FilterChip(
                                selected = s.theme == id,
                                onClick = { vm.saveSettings(s.copy(theme = id)) },
                                label = { Text(lbl, maxLines = 1) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
                if (s.theme == "custom") {
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(customBgHex, { customBgHex = it }, label = { Text("Bg Hex") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(customSurfaceHex, { customSurfaceHex = it }, label = { Text("Surface") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(customAccentHex, { customAccentHex = it }, label = { Text("Accent") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(customTextHex, { customTextHex = it }, label = { Text("Text") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                    Spacer(Modifier.height(6.dp))
                    Button(onClick = {
                        vm.saveSettings(s.copy(customBgHex = customBgHex, customSurfaceHex = customSurfaceHex, customAccentHex = customAccentHex, customTextHex = customTextHex), "Custom theme applied.")
                    }) { Text("Apply Custom Colours") }
                }
                HorizontalDivider(color = palette.border, modifier = Modifier.padding(vertical = 10.dp))
                Text("Visual Atmosphere", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                Spacer(Modifier.height(6.dp))
                LifeOSConstants.ATMOSPHERE_OPTIONS.chunked(2).forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { (id, lbl) ->
                            FilterChip(
                                selected = s.atmosphere == id,
                                onClick = { vm.saveSettings(s.copy(atmosphere = id)) },
                                label = { Text(lbl, maxLines = 1) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(6.dp))
                OutlinedButton(onClick = {
                    bgPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }) { Text("Choose Custom Background Photo") }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Reduced Motion", color = palette.textPrimary)
                    Switch(checked = s.reducedMotion, onCheckedChange = { vm.saveSettings(s.copy(reducedMotion = it)) })
                }
            }
        }

        // Life Score Weights
        item {
            GlassCard {
                SectionHeader("Life Score Weights", "Disabled weights redistribute proportionally")
                Spacer(Modifier.height(8.dp))
                WeightRow("Daily Habits", s.habitsEnabled, wHabits, { vm.saveSettings(s.copy(habitsEnabled = it)) }, { wHabits = it })
                WeightRow("Daily Priorities", s.prioritiesEnabled, wPriorities, { vm.saveSettings(s.copy(prioritiesEnabled = it)) }, { wPriorities = it })
                WeightRow("Health Activities", s.healthEnabled, wHealth, { vm.saveSettings(s.copy(healthEnabled = it)) }, { wHealth = it })
                WeightRow("Goal Progress", s.goalsEnabled, wGoals, { vm.saveSettings(s.copy(goalsEnabled = it)) }, { wGoals = it })
                WeightRow("Daily Reflection", s.reflectionEnabled, wReflection, { vm.saveSettings(s.copy(reflectionEnabled = it)) }, { wReflection = it })
                Spacer(Modifier.height(8.dp))
                Button(onClick = {
                    vm.saveSettings(
                        s.copy(
                            habitsWeight = (wHabits.toIntOrNull() ?: 30).coerceAtLeast(0),
                            prioritiesWeight = (wPriorities.toIntOrNull() ?: 25).coerceAtLeast(0),
                            healthWeight = (wHealth.toIntOrNull() ?: 20).coerceAtLeast(0),
                            goalsWeight = (wGoals.toIntOrNull() ?: 15).coerceAtLeast(0),
                            reflectionWeight = (wReflection.toIntOrNull() ?: 10).coerceAtLeast(0)
                        ),
                        "Life Score weights updated."
                    )
                }) { Text("Save Weights") }
            }
        }

        // Life Areas
        item {
            GlassCard {
                SectionHeader("Life Areas")
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(newArea, { newArea = it }, label = { Text("Add life area") }, modifier = Modifier.weight(1f), singleLine = true)
                    Button(onClick = { vm.addLifeArea(newArea); newArea = "" }) { Text("Add") }
                }
                Spacer(Modifier.height(8.dp))
                lifeAreas.chunked(2).forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        pair.forEach { area ->
                            Surface(
                                modifier = Modifier.weight(1f),
                                color = palette.bgElevated,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 12.dp, end = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(area, style = MaterialTheme.typography.labelSmall, color = palette.textPrimary)
                                    IconButton(onClick = { vm.removeLifeArea(area) }) {
                                        Icon(Icons.Filled.Close, contentDescription = "Remove $area", modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        // Reminders & Notifications
        item {
            val hasPerm = ReminderNotifier.hasNotificationPermission(context)
            GlassCard {
                SectionHeader("Reminders & Notifications")
                Spacer(Modifier.height(6.dp))
                Text(
                    if (hasPerm) "Notification permission granted. In-app reminders remain active."
                    else "In-app reminders are always active. Optionally grant Android notifications below.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
                if (!hasPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(onClick = { notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                        Text("Allow Notifications")
                    }
                }
                Spacer(Modifier.height(8.dp))
                ReminderSwitch("Daily Planning", s.remindPlanning) { vm.saveSettings(s.copy(remindPlanning = it)) }
                ReminderSwitch("Daily Habits", s.remindHabits) { vm.saveSettings(s.copy(remindHabits = it)) }
                ReminderSwitch("Scheduled Workout", s.remindWorkout) { vm.saveSettings(s.copy(remindWorkout = it)) }
                ReminderSwitch("Hydration", s.remindWater) { vm.saveSettings(s.copy(remindWater = it)) }
                ReminderSwitch("Evening Reflection", s.remindReflection) { vm.saveSettings(s.copy(remindReflection = it)) }
            }
        }

        // Backup, Restore & CSV Exports
        item {
            GlassCard {
                SectionHeader("Backup, Export & Local Storage", "100% offline local Room database")
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            scope.launch {
                                pendingExportContent = vm.buildBackupJson()
                                jsonExportLauncher.launch("Subin-LifeOS-Backup-${state.todayKey}.json")
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Export JSON") }
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val json = vm.buildBackupJson()
                                clipboard.setText(AnnotatedString(json))
                                vm.showToast("Backup JSON copied to clipboard.")
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Copy JSON") }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = !replaceMode, onClick = { replaceMode = false }, label = { Text("Merge Import") })
                    FilterChip(selected = replaceMode, onClick = { replaceMode = true }, label = { Text("Replace All") })
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { jsonImportLauncher.launch(arrayOf("application/json", "text/*")) },
                        modifier = Modifier.weight(1f)
                    ) { Text("Import File") }
                    OutlinedButton(
                        onClick = { showPasteModal = true },
                        modifier = Modifier.weight(1f)
                    ) { Text("Paste JSON") }
                }
                HorizontalDivider(color = palette.border, modifier = Modifier.padding(vertical = 10.dp))
                Text("Formula-Safe CSV Exports", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { scope.launch { pendingExportContent = vm.buildTasksCsv(); csvExportLauncher.launch("Subin-LifeOS-Tasks-${state.todayKey}.csv") } }, modifier = Modifier.weight(1f)) { Text("Tasks CSV") }
                    OutlinedButton(onClick = { scope.launch { pendingExportContent = vm.buildScoresCsv(); csvExportLauncher.launch("Subin-LifeOS-Scores-${state.todayKey}.csv") } }, modifier = Modifier.weight(1f)) { Text("Scores CSV") }
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { scope.launch { pendingExportContent = vm.buildJournalCsv(); csvExportLauncher.launch("Subin-LifeOS-Journal-${state.todayKey}.csv") } }, modifier = Modifier.weight(1f)) { Text("Journal CSV") }
                    OutlinedButton(onClick = { scope.launch { pendingExportContent = vm.buildHealthCsv(); csvExportLauncher.launch("Subin-LifeOS-Health-${state.todayKey}.csv") } }, modifier = Modifier.weight(1f)) { Text("Health CSV") }
                }
                HorizontalDivider(color = palette.border, modifier = Modifier.padding(vertical = 10.dp))
                OutlinedButton(
                    onClick = { clearConfirmText = ""; showClearConfirm = true },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.danger),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Clear All Local Data") }
            }
        }

        // About & Legal Notice
        item {
            GlassCard {
                SectionHeader("About Life OS")
                Spacer(Modifier.height(6.dp))
                Text("Life Operating System cum Planner by Subin Khullar", style = MaterialTheme.typography.titleMedium, color = palette.accent)
                Text("2027 Edition | Version 1.0", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Subin Khullar — Patent Professional, Software Engineer, Data Science Expert, Published Author & Content Creator.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Copyright © 2026 Subin Khullar. All rights reserved.",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted
                )
            }
        }
    }

    if (showPasteModal) {
        var jsonInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPasteModal = false },
            containerColor = palette.surfaceGlassStrong,
            title = { Text("Paste Backup JSON", color = palette.textPrimary) },
            text = {
                OutlinedTextField(
                    value = jsonInput,
                    onValueChange = { jsonInput = it },
                    placeholder = { Text("Paste Life OS JSON backup...") },
                    minLines = 6,
                    maxLines = 10,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    vm.importBackupJson(jsonInput, replaceMode) { ok ->
                        if (ok) showPasteModal = false
                    }
                }) { Text("Validate & Restore") }
            },
            dismissButton = { TextButton(onClick = { showPasteModal = false }) { Text("Cancel") } }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = palette.surfaceGlassStrong,
            title = { Text("Erase All Local Data?", color = palette.danger) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("This permanently deletes all tasks, goals, habits, health logs, journal entries, and settings on this device.", color = palette.textSecondary)
                    OutlinedTextField(
                        value = clearConfirmText,
                        onValueChange = { clearConfirmText = it },
                        label = { Text("Type CLEAR to confirm") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (clearConfirmText == "CLEAR") {
                            vm.clearAllData()
                            showClearConfirm = false
                        } else {
                            vm.showToast("Type CLEAR exactly to confirm.")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.danger)
                ) { Text("Erase Everything") }
            },
            dismissButton = { TextButton(onClick = { showClearConfirm = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun WeightRow(
    label: String,
    enabled: Boolean,
    weightStr: String,
    onToggle: (Boolean) -> Unit,
    onWeightChange: (String) -> Unit
) {
    val palette = LocalLifeOSPalette.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Checkbox(checked = enabled, onCheckedChange = onToggle)
        Text(label, modifier = Modifier.weight(1f), color = palette.textPrimary, style = MaterialTheme.typography.bodyMedium)
        OutlinedTextField(
            value = weightStr,
            onValueChange = { onWeightChange(it.filter(Char::isDigit)) },
            modifier = Modifier.width(72.dp),
            singleLine = true
        )
    }
}

@Composable
private fun ReminderSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val palette = LocalLifeOSPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = palette.textPrimary)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
