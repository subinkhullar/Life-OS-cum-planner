package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.LifeOSConstants
import com.example.ui.components.GlassCard
import com.example.ui.components.LifeOSLogo
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalLifeOSPalette
import com.example.viewmodel.LifeOSUiState
import com.example.viewmodel.LifeOSViewModel

@Composable
fun SplashScreen() {
    val palette = LocalLifeOSPalette.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(palette.atmo1, palette.bg),
                    radius = 900f
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        GlassCard(
            modifier = Modifier
                .padding(24.dp)
                .widthIn(max = 360.dp),
            contentPadding = PaddingValues(32.dp),
            borderColor = palette.accent.copy(alpha = 0.35f)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                LifeOSLogo(size = 76.dp)
                Spacer(Modifier.height(18.dp))
                Text(
                    "Life Operating System cum Planner",
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.textPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "by Subin Khullar",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.accent
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Design Your Days. Master Your Life.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(22.dp))
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth(0.7f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = palette.accent,
                    trackColor = palette.border
                )
                Spacer(Modifier.height(18.dp))
                Text(
                    "2027 Edition | Version 1.0",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted
                )
                Text(
                    "Copyright © 2026 Subin Khullar. All rights reserved.",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun OnboardingWizardOverlay(
    state: LifeOSUiState,
    vm: LifeOSViewModel
) {
    val palette = LocalLifeOSPalette.current
    var step by remember { mutableIntStateOf(1) }
    var focusScope by remember { mutableStateOf(state.profile.focusScope.ifBlank { "complete" }) }
    var goal1 by remember { mutableStateOf("") }
    var goal2 by remember { mutableStateOf("") }
    var goal3 by remember { mutableStateOf("") }
    var habit1 by remember { mutableStateOf("") }
    var habit2 by remember { mutableStateOf("") }
    var habit3 by remember { mutableStateOf("") }
    var habit4 by remember { mutableStateOf("") }
    var habit5 by remember { mutableStateOf("") }
    var workoutDays by remember { mutableStateOf(setOf(1, 3, 5)) }
    var exercisePref by remember { mutableStateOf(state.profile.exercisePreference) }
    var atmosphere by remember { mutableStateOf(state.settings.atmosphere) }
    var displayName by remember { mutableStateOf(state.profile.displayName.takeIf { it != "Explorer" } ?: "") }
    var theme by remember { mutableStateOf(state.settings.theme) }
    var accentHex by remember { mutableStateOf(state.settings.customAccentHex) }
    var wakeTime by remember { mutableStateOf(state.profile.wakeTime) }
    var planTime by remember { mutableStateOf(state.profile.planTime) }
    var weekStart by remember { mutableIntStateOf(state.profile.weekStart) }
    var notifEnabled by remember { mutableStateOf(true) }
    var sfxEnabled by remember { mutableStateOf(state.settings.sfxEnabled) }

    val progress by animateFloatAsState(
        targetValue = step / 6f,
        animationSpec = tween(250),
        label = "onboardProgress"
    )

    fun finish(skipped: Boolean) {
        vm.completeOnboarding(
            skipped = skipped,
            focusScope = focusScope,
            goalTitles = listOf(goal1, goal2, goal3),
            habitTitles = listOf(habit1, habit2, habit3, habit4, habit5),
            workoutDays = workoutDays,
            exercisePref = exercisePref,
            atmosphere = atmosphere,
            displayName = displayName,
            theme = theme,
            accentHex = accentHex,
            wakeTime = wakeTime,
            planTime = planTime,
            weekStart = weekStart,
            notifEnabled = notifEnabled,
            sfxEnabled = sfxEnabled
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg.copy(alpha = 0.96f))
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        GlassCard(
            modifier = Modifier
                .padding(16.dp)
                .widthIn(max = 560.dp)
                .fillMaxHeight(0.92f),
            contentPadding = PaddingValues(20.dp),
            borderColor = palette.accent.copy(alpha = 0.35f)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatusPill("Life OS · 2027", accent = true)
                    Text("Step $step of 6", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                }
                TextButton(
                    onClick = { finish(true) },
                    modifier = Modifier.testTag("skip_onboarding_button")
                ) {
                    Text("Skip Setup", color = palette.textSecondary)
                }
            }
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = palette.accent,
                trackColor = palette.border
            )
            Spacer(Modifier.height(16.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (step) {
                    1 -> {
                        Text("What would you like to manage?", style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
                        Text("Choose your primary focus. You can unlock or adjust modules anytime.", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                        val options = listOf(
                            Triple("year", "My Year", "Goals, habits, planning and productivity."),
                            Triple("health", "My Health", "Fitness, water, sleep and activity."),
                            Triple("complete", "My Complete Life", "Everything integrated into one system.")
                        )
                        options.forEach { (id, title, desc) ->
                            val selected = focusScope == id
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { focusScope = id },
                                color = if (selected) palette.accentSoft else palette.surface,
                                border = BorderStroke(1.5.dp, if (selected) palette.accent else palette.border),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    RadioButton(
                                        selected = selected,
                                        onClick = { focusScope = id },
                                        colors = RadioButtonDefaults.colors(selectedColor = palette.accent)
                                    )
                                    Column {
                                        Text(title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                        Text(desc, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                                    }
                                }
                            }
                        }
                    }
                    2 -> {
                        Text("What are your three biggest goals for 2027?", style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
                        Text("Each goal starts with 4 milestone slots you can refine anytime.", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                        OutlinedTextField(goal1, { goal1 = it }, label = { Text("Goal 1 (Primary Focus)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        OutlinedTextField(goal2, { goal2 = it }, label = { Text("Goal 2") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        OutlinedTextField(goal3, { goal3 = it }, label = { Text("Goal 3") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    }
                    3 -> {
                        Text("Which daily habits would you like to build?", style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
                        Text("Enter 3 to 5 daily habits to begin tracking cleanly from day one.", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                        OutlinedTextField(habit1, { habit1 = it }, label = { Text("Habit 1") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        OutlinedTextField(habit2, { habit2 = it }, label = { Text("Habit 2") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        OutlinedTextField(habit3, { habit3 = it }, label = { Text("Habit 3") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        OutlinedTextField(habit4, { habit4 = it }, label = { Text("Habit 4 (Optional)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        OutlinedTextField(habit5, { habit5 = it }, label = { Text("Habit 5 (Optional)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    }
                    4 -> {
                        Text("Which days do you exercise?", style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
                        Text("Rest days never penalise your Life Score.", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                        val days = listOf(1 to "Mon", 2 to "Tue", 3 to "Wed", 4 to "Thu", 5 to "Fri", 6 to "Sat", 0 to "Sun")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            days.forEach { (idx, label) ->
                                val active = idx in workoutDays
                                FilterChip(
                                    selected = active,
                                    onClick = { workoutDays = if (active) workoutDays - idx else workoutDays + idx },
                                    label = { Text(label, maxLines = 1) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text("Preferred Exercise Style", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        LifeOSConstants.EXERCISE_PREFERENCES.forEach { pref ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { exercisePref = pref }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = exercisePref == pref, onClick = { exercisePref = pref })
                                Text(pref, color = palette.textPrimary, style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                    }
                    5 -> {
                        Text("Choose your personal visual atmosphere.", style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
                        Text("You can also upload a custom background image later in Settings.", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                        LifeOSConstants.ATMOSPHERE_OPTIONS.filter { it.first != "custom-bg" }.forEach { (id, label) ->
                            val selected = atmosphere == id
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { atmosphere = id },
                                color = if (selected) palette.accentSoft else palette.surface,
                                border = BorderStroke(1.dp, if (selected) palette.accent else palette.border),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(label, color = palette.textPrimary, style = MaterialTheme.typography.titleMedium)
                                    if (selected) Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = palette.accent)
                                }
                            }
                        }
                    }
                    6 -> {
                        Text("Personalise your Life OS", style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
                        OutlinedTextField(displayName, { displayName = it }, label = { Text("Display Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        Text("Theme", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LifeOSConstants.THEME_OPTIONS.take(3).forEach { (id, lbl) ->
                                FilterChip(
                                    selected = theme == id,
                                    onClick = { theme = id },
                                    label = { Text(lbl.substringBefore(" "), maxLines = 1) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LifeOSConstants.THEME_OPTIONS.drop(3).take(3).forEach { (id, lbl) ->
                                FilterChip(
                                    selected = theme == id,
                                    onClick = { theme = id },
                                    label = { Text(lbl.substringBefore(" "), maxLines = 1) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(wakeTime, { wakeTime = it }, label = { Text("Wake Time (HH:mm)") }, modifier = Modifier.weight(1f), singleLine = true)
                            OutlinedTextField(planTime, { planTime = it }, label = { Text("Plan Time (HH:mm)") }, modifier = Modifier.weight(1f), singleLine = true)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = weekStart == 1, onClick = { weekStart = 1 }, label = { Text("Week starts Mon") })
                            FilterChip(selected = weekStart == 0, onClick = { weekStart = 0 }, label = { Text("Week starts Sun") })
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Enable in-app reminders", color = palette.textPrimary)
                            Switch(checked = notifEnabled, onCheckedChange = { notifEnabled = it })
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Subtle sound effects", color = palette.textPrimary)
                            Switch(checked = sfxEnabled, onCheckedChange = { sfxEnabled = it })
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                OutlinedButton(
                    onClick = { if (step > 1) step-- },
                    enabled = step > 1
                ) {
                    Text("Back")
                }
                if (step < 6) {
                    Button(
                        onClick = { step++ },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.textOnAccent),
                        modifier = Modifier.testTag("onboarding_next_button")
                    ) {
                        Text("Next")
                    }
                } else {
                    Button(
                        onClick = { finish(false) },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.textOnAccent),
                        modifier = Modifier.testTag("onboarding_finish_button")
                    ) {
                        Text("Launch Life OS")
                    }
                }
            }
        }
    }
}
