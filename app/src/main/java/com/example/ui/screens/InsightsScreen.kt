package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.DateUtils
import com.example.ui.components.BarChart
import com.example.ui.components.GlassCard
import com.example.ui.components.LineSparkChart
import com.example.ui.components.SectionHeader
import com.example.ui.theme.LocalLifeOSPalette
import com.example.viewmodel.LifeOSUiState

@Composable
fun InsightsScreen(state: LifeOSUiState) {
    val palette = LocalLifeOSPalette.current
    var rangeDays by remember { mutableIntStateOf(7) }
    var showWeeklyReview by remember { mutableStateOf(false) }
    var showYearlyReview by remember { mutableStateOf(false) }

    val today = state.todayKey
    val dateKeys = remember(today, rangeDays) {
        (rangeDays - 1 downTo 0).map { DateUtils.shiftDateKey(today, -it) }
    }
    val rangeSet = remember(dateKeys) { dateKeys.toSet() }
    val scoreMap = remember(state.dailyScores) { state.dailyScores.associate { it.date to it.score } }

    val todayScore = scoreMap[today] ?: 0
    val weekScores = dateKeys.takeLast(7).mapNotNull { scoreMap[it] }
    val monthScores = dateKeys.takeLast(30).mapNotNull { scoreMap[it] }
    val weeklyAvg = if (weekScores.isNotEmpty()) weekScores.average().toInt() else 0
    val monthlyAvg = if (monthScores.isNotEmpty()) monthScores.average().toInt() else 0

    val activeHabits = state.habits.count { !it.archived }
    val habitDoneInRange = state.habitLogs.count { it.completed && it.date in rangeSet }
    val habitPossible = activeHabits * minOf(rangeDays, maxOf(1, state.dailyScores.size))
    val habitConsistency = if (habitPossible > 0) ((habitDoneInRange.toFloat() / habitPossible) * 100f).toInt().coerceAtMost(100) else 0
    val goalsDone = state.goals.count { it.completed }
    val workoutsInRange = state.workoutLogs.count { it.date in rangeSet }
    val focusMinInRange = state.focusSessions.filter { it.mode == "focus" && it.date in rangeSet }.sumOf { it.durationMinutes }

    val hasScore50 = state.dailyScores.any { it.score >= 50 }
    val hasScore100 = state.dailyScores.any { it.score >= 100 }
    val badges = listOf(
        Triple("First Momentum", "Reach a Life Score of 50+ in a day", hasScore50),
        Triple("Mastered Day", "Achieve a perfect 100/100 Life Score", hasScore100),
        Triple("7-Day Consistency", "Maintain a 7-day streak (≥50 pts)", state.lifeScoreStreak >= 7),
        Triple("30-Day Discipline", "Maintain a 30-day streak (≥50 pts)", state.lifeScoreStreak >= 30),
        Triple("Goal Finisher", "Complete an annual goal", goalsDone >= 1),
        Triple("Iron Habit", "Log 5 real workout sessions", state.workoutLogs.size >= 5),
        Triple("Deep Worker", "Complete 5 Focus Pomodoro sessions", state.focusSessions.size >= 5)
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Analytics & Insights", style = MaterialTheme.typography.headlineLarge, color = palette.textPrimary)
            Text("Measured strictly from your real recorded data.", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(7 to "7D", 30 to "30D", 90 to "90D", 365 to "Year").forEach { (d, lbl) ->
                    FilterChip(selected = rangeDays == d, onClick = { rangeDays = d }, label = { Text(lbl) })
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { showWeeklyReview = true }) { Text("Weekly Review") }
                OutlinedButton(onClick = { showYearlyReview = true }) { Text("2027 Review") }
            }
        }

        // KPI Grid (2 columns x 4 rows)
        item {
            val kpis = listOf(
                "Today's Score" to "$todayScore/100",
                "Weekly Avg" to "$weeklyAvg/100",
                "Monthly Avg" to "$monthlyAvg/100",
                "Streak (≥50)" to "${state.lifeScoreStreak} days",
                "Habit Consistency" to "$habitConsistency%",
                "Goals Completed" to "$goalsDone / ${state.goals.size}",
                "Workouts (${rangeDays}d)" to "$workoutsInRange",
                "Focus (${rangeDays}d)" to "$focusMinInRange min"
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                kpis.chunked(2).forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { (label, value) ->
                            GlassCard(modifier = Modifier.weight(1f), contentPadding = PaddingValues(14.dp)) {
                                Text(label, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                                Spacer(Modifier.height(4.dp))
                                Text(value, style = MaterialTheme.typography.headlineMedium, color = palette.accent, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        item {
            GlassCard {
                SectionHeader("Life Score Trend ($rangeDays days)")
                Spacer(Modifier.height(6.dp))
                LineSparkChart(
                    values = dateKeys.map { (scoreMap[it] ?: 0).toFloat() },
                    emptyMessage = "No recorded Life Score history yet for this range.",
                    height = 160.dp,
                    showAxis = true
                )
            }
        }

        item {
            val habitCounts = dateKeys.map { d -> state.habitLogs.count { it.date == d && it.completed }.toFloat() }
            GlassCard {
                SectionHeader("Habit Check-Ins ($rangeDays days)")
                Spacer(Modifier.height(6.dp))
                BarChart(
                    values = habitCounts,
                    emptyMessage = "Complete habits to view your real consistency trend.",
                    barColor = palette.success,
                    height = 150.dp
                )
            }
        }

        item {
            GlassCard {
                SectionHeader("Personal Achievements", "Unlocked strictly from real milestones")
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    badges.forEach { (title, desc, unlocked) ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = if (unlocked) palette.accentSoft else palette.bgElevated,
                            border = BorderStroke(1.dp, if (unlocked) palette.accent else palette.border),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    if (unlocked) Icons.Filled.EmojiEvents else Icons.Filled.Lock,
                                    contentDescription = null,
                                    tint = if (unlocked) palette.accent else palette.textMuted
                                )
                                Column {
                                    Text(title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                    Text(desc, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showWeeklyReview) {
        val last7 = (6 downTo 0).map { DateUtils.shiftDateKey(today, -it) }
        val s7 = last7.toSet()
        val doneTasks = state.tasks.count { it.completed && it.date in s7 }
        val doneHabits = state.habitLogs.count { it.completed && it.date in s7 }
        val scs = state.dailyScores.filter { it.date in s7 }.map { it.score }
        val avg = if (scs.isNotEmpty()) scs.average().toInt() else 0
        val wkWorkouts = state.workoutLogs.count { it.date in s7 }
        val focusMin = state.focusSessions.filter { it.mode == "focus" && it.date in s7 }.sumOf { it.durationMinutes }
        AlertDialog(
            onDismissRequest = { showWeeklyReview = false },
            containerColor = palette.surfaceGlassStrong,
            title = { Text("Weekly Review (${last7.first()} → ${last7.last()})", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReviewRow("Average Life Score: $avg/100 (${scs.size} recorded days)")
                    ReviewRow("Tasks Completed: $doneTasks")
                    ReviewRow("Habit Check-Ins: $doneHabits")
                    ReviewRow("Workouts Logged: $wkWorkouts")
                    ReviewRow("Deep Focus Time: $focusMin minutes")
                }
            },
            confirmButton = { Button(onClick = { showWeeklyReview = false }) { Text("Close") } }
        )
    }

    if (showYearlyReview) {
        val yr = "2027"
        val yScores = state.dailyScores.filter { it.date.startsWith(yr) }
        val avg = if (yScores.isNotEmpty()) yScores.map { it.score }.average().toInt() else 0
        val bestDay = yScores.maxByOrNull { it.score }
        AlertDialog(
            onDismissRequest = { showYearlyReview = false },
            containerColor = palette.surfaceGlassStrong,
            title = { Text("$yr Annual Review", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReviewRow("Recorded Days in $yr: ${yScores.size} (Avg: $avg/100)")
                    ReviewRow("Best Day: ${if (bestDay != null) "${bestDay.date} (${bestDay.score}/100)" else "No records yet"}")
                    ReviewRow("Goals Completed: $goalsDone / ${state.goals.size}")
                    ReviewRow("Tasks Completed ($yr): ${state.tasks.count { it.completed && it.date.startsWith(yr) }}")
                    ReviewRow("Workouts ($yr): ${state.workoutLogs.count { it.date.startsWith(yr) }}")
                    ReviewRow("Journal Entries ($yr): ${state.journalEntries.count { it.date.startsWith(yr) }}")
                }
            },
            confirmButton = { Button(onClick = { showYearlyReview = false }) { Text("Close") } }
        )
    }
}

@Composable
private fun ReviewRow(text: String) {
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
