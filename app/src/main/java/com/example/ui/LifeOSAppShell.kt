package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import coil.compose.AsyncImage
import com.example.data.DateUtils
import com.example.ui.components.CelebrationOverlay
import com.example.ui.components.StatusPill
import com.example.ui.screens.*
import com.example.ui.theme.LocalLifeOSPalette
import com.example.viewmodel.LifeOSViewModel
import java.io.File

private data class NavDest(
    val route: String,
    val label: String,
    val iconSelected: ImageVector,
    val iconUnselected: ImageVector
)

private val PRIMARY_TABS = listOf(
    NavDest("home", "Home", Icons.Filled.Home, Icons.Outlined.Home),
    NavDest("planner", "Planner", Icons.Filled.CheckCircle, Icons.Outlined.CheckCircle),
    NavDest("calendar", "Calendar", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
    NavDest("health", "Health", Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder)
)

private val MORE_DESTS = listOf(
    NavDest("goals", "Goals", Icons.Filled.Flag, Icons.Outlined.Flag),
    NavDest("habits", "Habits", Icons.Filled.Repeat, Icons.Outlined.Repeat),
    NavDest("insights", "Insights", Icons.Filled.Insights, Icons.Outlined.Insights),
    NavDest("journal", "Journal", Icons.Filled.EditNote, Icons.Outlined.EditNote),
    NavDest("focus", "Focus", Icons.Filled.Timer, Icons.Outlined.Timer),
    NavDest("profile", "Profile", Icons.Filled.Person, Icons.Outlined.Person),
    NavDest("settings", "Settings", Icons.Filled.Settings, Icons.Outlined.Settings)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LifeOSAppShell(vm: LifeOSViewModel) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val palette = LocalLifeOSPalette.current
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: "home"
    val snackbarHostState = remember { SnackbarHostState() }

    var showMoreSheet by remember { mutableStateOf(false) }
    var showSearchDialog by remember { mutableStateOf(false) }
    var showRemindersDialog by remember { mutableStateOf(false) }
    var triggerNewTask by remember { mutableIntStateOf(0) }
    var triggerNewHabit by remember { mutableIntStateOf(0) }
    var triggerNewGoal by remember { mutableIntStateOf(0) }
    var triggerNewJournal by remember { mutableIntStateOf(0) }

    fun navigateTo(route: String) {
        vm.playSfx("nav")
        if (currentRoute != route) {
            navController.navigate(route) {
                popUpTo("home") { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
        showMoreSheet = false
    }

    LaunchedEffect(state.toastMessage) {
        val msg = state.toastMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
        vm.clearToast()
    }

    if (state.showSplash) {
        SplashScreen()
        return
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg)
    ) {
        val isWide = maxWidth >= 840.dp

        // Atmosphere glowing backdrop + optional custom photo
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(palette.atmo1, Color.Transparent),
                        radius = 1000f
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color.Transparent, palette.atmo2)
                    )
                )
        )
        if (state.settings.atmosphere == "custom-bg") {
            val bgFile = state.settings.customBackgroundPath?.let { File(it) }?.takeIf { it.exists() }
            if (bgFile != null) {
                AsyncImage(
                    model = bgFile,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().alpha(0.24f)
                )
            }
        }

        val greeting = remember(state.profile.timeZone, state.profile.displayName, state.headerDateTime) {
            val h = DateUtils.getCurrentHour(state.profile.timeZone)
            val part = when {
                h < 12 -> "Good morning"
                h < 17 -> "Good afternoon"
                else -> "Good evening"
            }
            "$part, ${state.profile.displayName}"
        }

        Row(modifier = Modifier.fillMaxSize()) {
            // NavigationRail for Expanded tablets
            if (isWide) {
                NavigationRail(
                    containerColor = palette.surfaceGlassStrong,
                    contentColor = palette.textPrimary,
                    modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start))
                ) {
                    (PRIMARY_TABS + MORE_DESTS).forEach { dest ->
                        val selected = currentRoute == dest.route
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTo(dest.route) },
                            icon = { Icon(if (selected) dest.iconSelected else dest.iconUnselected, contentDescription = dest.label) },
                            label = { Text(dest.label, maxLines = 1) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = palette.accent,
                                selectedTextColor = palette.accent,
                                indicatorColor = palette.accentSoft
                            )
                        )
                    }
                }
            }

            Scaffold(
                containerColor = Color.Transparent,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    Surface(
                        color = palette.surfaceGlassStrong,
                        border = BorderStroke(0.5.dp, palette.border)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(greeting, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary, maxLines = 1)
                                Text(state.headerDateTime, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, maxLines = 1)
                            }
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { navigateTo("insights") }
                                    .testTag("header_score_pill"),
                                color = palette.accentSoft,
                                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.45f)),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    "${state.todayScore}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.accent,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                            IconButton(
                                onClick = { vm.performGlobalSearch(""); showSearchDialog = true },
                                modifier = Modifier.testTag("header_search_button")
                            ) {
                                Icon(Icons.Filled.Search, contentDescription = "Search and Command Centre", tint = palette.textPrimary)
                            }
                            BadgedBox(
                                badge = {
                                    if (state.reminders.isNotEmpty()) {
                                        Badge(containerColor = palette.warning) {
                                            Text(state.reminders.size.toString())
                                        }
                                    }
                                }
                            ) {
                                IconButton(
                                    onClick = { showRemindersDialog = true },
                                    modifier = Modifier.testTag("header_reminders_button")
                                ) {
                                    Icon(Icons.Outlined.Notifications, contentDescription = "Reminders", tint = palette.textPrimary)
                                }
                            }
                            val photoFile = state.profile.photoPath?.let { File(it) }?.takeIf { it.exists() }
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(palette.accentSoft)
                                    .border(1.5.dp, palette.accent, CircleShape)
                                    .clickable { navigateTo("profile") },
                                contentAlignment = Alignment.Center
                            ) {
                                if (photoFile != null) {
                                    AsyncImage(
                                        model = photoFile,
                                        contentDescription = "Open Profile",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Text(
                                        (state.profile.displayName.firstOrNull() ?: 'S').uppercase(),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = palette.accent
                                    )
                                }
                            }
                        }
                    }
                },
                bottomBar = {
                    if (!isWide) {
                        NavigationBar(
                            containerColor = palette.surfaceGlassStrong,
                            contentColor = palette.textPrimary,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            PRIMARY_TABS.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTo(dest.route) },
                                    icon = { Icon(if (selected) dest.iconSelected else dest.iconUnselected, contentDescription = dest.label) },
                                    label = { Text(dest.label, maxLines = 1) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = palette.accent,
                                        selectedTextColor = palette.accent,
                                        indicatorColor = palette.accentSoft,
                                        unselectedIconColor = palette.textSecondary,
                                        unselectedTextColor = palette.textSecondary
                                    ),
                                    modifier = Modifier.testTag("nav_${dest.route}")
                                )
                            }
                            val moreSelected = MORE_DESTS.any { it.route == currentRoute }
                            NavigationBarItem(
                                selected = moreSelected,
                                onClick = { showMoreSheet = true },
                                icon = { Icon(Icons.Filled.MoreHoriz, contentDescription = "More") },
                                label = { Text("More", maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = palette.accent,
                                    selectedTextColor = palette.accent,
                                    indicatorColor = palette.accentSoft,
                                    unselectedIconColor = palette.textSecondary,
                                    unselectedTextColor = palette.textSecondary
                                ),
                                modifier = Modifier.testTag("nav_more")
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    NavHost(navController = navController, startDestination = "home") {
                        composable("home") {
                            DashboardScreen(
                                state = state,
                                vm = vm,
                                onNavigate = { navigateTo(it) },
                                onOpenQuickTask = { triggerNewTask++; navigateTo("planner") },
                                onOpenQuickHabit = { triggerNewHabit++; navigateTo("habits") },
                                onOpenQuickGoal = { triggerNewGoal++; navigateTo("goals") }
                            )
                        }
                        composable("planner") {
                            BackHandler { navigateTo("home") }
                            PlannerScreen(state = state, vm = vm, triggerNewTask = triggerNewTask)
                        }
                        composable("calendar") {
                            BackHandler { navigateTo("home") }
                            CalendarScreen(
                                state = state,
                                vm = vm,
                                onOpenDateInPlanner = { dateKey ->
                                    vm.setPlannerDate(dateKey)
                                    navigateTo("planner")
                                }
                            )
                        }
                        composable("goals") {
                            BackHandler { navigateTo("home") }
                            GoalsScreen(state = state, vm = vm, triggerNewGoal = triggerNewGoal)
                        }
                        composable("habits") {
                            BackHandler { navigateTo("home") }
                            HabitsScreen(state = state, vm = vm, triggerNewHabit = triggerNewHabit)
                        }
                        composable("health") {
                            BackHandler { navigateTo("home") }
                            HealthScreen(state = state, vm = vm)
                        }
                        composable("insights") {
                            BackHandler { navigateTo("home") }
                            InsightsScreen(state = state)
                        }
                        composable("journal") {
                            BackHandler { navigateTo("home") }
                            JournalScreen(state = state, vm = vm, triggerNewEntry = triggerNewJournal)
                        }
                        composable("focus") {
                            BackHandler { navigateTo("home") }
                            FocusScreen(state = state, vm = vm)
                        }
                        composable("profile") {
                            BackHandler { navigateTo("home") }
                            ProfileScreen(state = state, vm = vm)
                        }
                        composable("settings") {
                            BackHandler { navigateTo("home") }
                            SettingsScreen(state = state, vm = vm)
                        }
                    }
                }
            }
        }

        // First-Launch Onboarding Wizard
        if (state.showOnboarding) {
            OnboardingWizardOverlay(state = state, vm = vm)
        }

        // Mastered Day 100/100 Celebration Overlay
        if (state.showCelebration) {
            CelebrationOverlay(
                reducedMotion = state.settings.reducedMotion,
                onDismiss = { vm.dismissCelebration() }
            )
        }
    }

    // Mobile "More" Bottom Sheet
    if (showMoreSheet) {
        ModalBottomSheet(
            onDismissRequest = { showMoreSheet = false },
            containerColor = palette.surfaceGlassStrong
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("Life OS Modules", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                Spacer(Modifier.height(6.dp))
                MORE_DESTS.forEach { dest ->
                    val selected = currentRoute == dest.route
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { navigateTo(dest.route) }
                            .testTag("more_${dest.route}"),
                        color = if (selected) palette.accentSoft else Color.Transparent,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(if (selected) dest.iconSelected else dest.iconUnselected, contentDescription = null, tint = if (selected) palette.accent else palette.textSecondary)
                            Text(dest.label, style = MaterialTheme.typography.titleMedium, color = if (selected) palette.accent else palette.textPrimary)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }

    // Global Command Centre & Smart Search Dialog
    if (showSearchDialog) {
        var query by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSearchDialog = false },
            containerColor = palette.surfaceGlassStrong,
            title = { Text("Command Centre & Search", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it; vm.performGlobalSearch(it) },
                        placeholder = { Text("Search tasks, goals, habits, journal, events...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("global_search_input")
                    )
                    if (query.isBlank()) {
                        (PRIMARY_TABS + MORE_DESTS).take(8).forEach { dest ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        showSearchDialog = false
                                        navigateTo(dest.route)
                                    },
                                color = palette.bgElevated
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Go to ${dest.label}", color = palette.textPrimary)
                                    StatusPill("Nav")
                                }
                            }
                        }
                    } else if (state.searchResults.isEmpty()) {
                        Text("No matching records found.", color = palette.textSecondary)
                    } else {
                        state.searchResults.take(10).forEach { res ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        if (res.route == "planner" && res.date != null) vm.setPlannerDate(res.date)
                                        showSearchDialog = false
                                        navigateTo(res.route)
                                    },
                                color = palette.bgElevated
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(res.title, color = palette.textPrimary, style = MaterialTheme.typography.titleMedium)
                                        Text(res.subtitle, color = palette.textSecondary, style = MaterialTheme.typography.labelSmall)
                                    }
                                    StatusPill(res.type, accent = true)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSearchDialog = false }) { Text("Close") } }
        )
    }

    // Reminders Dialog
    if (showRemindersDialog) {
        AlertDialog(
            onDismissRequest = { showRemindersDialog = false },
            containerColor = palette.surfaceGlassStrong,
            title = { Text("Reminders & Nudges", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (state.reminders.isEmpty()) {
                        Text("All active reminders are caught up for right now.", color = palette.textSecondary)
                    } else {
                        state.reminders.forEach { rem ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                color = palette.bgElevated,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(rem.title, color = palette.textPrimary, style = MaterialTheme.typography.titleMedium)
                                        Text(rem.message, color = palette.textSecondary, style = MaterialTheme.typography.bodyMedium)
                                    }
                                    TextButton(onClick = {
                                        showRemindersDialog = false
                                        navigateTo(rem.route)
                                    }) { Text("Open →", color = palette.accent) }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { Button(onClick = { showRemindersDialog = false }) { Text("Close") } }
        )
    }
}
