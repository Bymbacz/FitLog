package com.example.fitlog.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.fitlog.di.AppContainer
import com.example.fitlog.ui.screens.dashboard.DashboardScreen
import com.example.fitlog.ui.screens.dashboard.DashboardViewModel
import com.example.fitlog.ui.screens.diet.DietScreen
import com.example.fitlog.ui.screens.diet.DietViewModel
import com.example.fitlog.ui.screens.progress.ProgressScreen
import com.example.fitlog.ui.screens.progress.ProgressViewModel
import com.example.fitlog.ui.screens.settings.SettingsScreen
import com.example.fitlog.ui.screens.settings.SettingsViewModel
import com.example.fitlog.ui.screens.workout.WorkoutScreen
import com.example.fitlog.ui.screens.workout.WorkoutViewModel
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.example.fitlog.data.local.MealBlock
import com.example.fitlog.ui.screens.diet.AddMealScreen
import com.example.fitlog.ui.screens.diet.AddMealViewModel
import com.example.fitlog.ui.screens.export.ExportReportSheet

sealed class BottomNavItem(val route: String, val label: String, val icon: ImageVector) {
    data object Dashboard : BottomNavItem("dashboard", "Dziś", Icons.Rounded.Home)
    data object Workout : BottomNavItem("workout", "Trening", Icons.Rounded.FitnessCenter)
    data object Diet : BottomNavItem("diet", "Dieta", Icons.Rounded.Restaurant)
    data object Progress : BottomNavItem("progress", "Progres", Icons.Rounded.ShowChart)
}

private const val ROUTE_SETTINGS = "settings"
private const val ROUTE_ADD_MEAL = "diet/add/{epochDay}/{block}"
private const val ROUTE_PHOTO_SESSION = "progress/photo_session"
private const val ROUTE_ACTIVE_WORKOUT = "workout/active/{planId}"

@Composable
fun MainAppShell(appContainer: AppContainer) {
    val navController = rememberNavController()
    val items = listOf(
        BottomNavItem.Dashboard,
        BottomNavItem.Workout,
        BottomNavItem.Diet,
        BottomNavItem.Progress
    )
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showBottomBar = items.any { it.route == currentRoute }
    var showExportSheet by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp
                ) {
                    items.forEach { item ->
                        NavigationBarItem(
                            selected = currentRoute == item.route,
                            onClick = {
                                navController.navigate(item.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(item.icon, contentDescription = item.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                indicatorColor = MaterialTheme.colorScheme.secondaryContainer
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = BottomNavItem.Dashboard.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(BottomNavItem.Dashboard.route) {
                val vm: DashboardViewModel = viewModel(
                    factory = DashboardViewModel.factory(
                        repository = appContainer.repository,
                        prefsRepository = appContainer.preferencesRepository
                    )
                )
                DashboardScreen(
                    viewModel = vm,
                    onNavigateToDiet = {
                        navController.navigate(BottomNavItem.Diet.route) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onOpenSettings = { navController.navigate(ROUTE_SETTINGS) },
                    onOpenExport = { showExportSheet = true }
                )
            }
            composable(BottomNavItem.Workout.route) {
                val vm: WorkoutViewModel = viewModel(
                    factory = WorkoutViewModel.factory(
                        repository = appContainer.workoutRepository,
                        prefsRepository = appContainer.preferencesRepository
                    )
                )
                WorkoutScreen(
                    viewModel = vm,
                    onStartActivePlan = { planId ->
                        navController.navigate("workout/active/$planId")
                    }
                )
            }
            composable(BottomNavItem.Diet.route) {
                val vm: DietViewModel = viewModel(
                    factory = DietViewModel.factory(appContainer.repository)
                )
                DietScreen(
                    viewModel = vm,
                    onOpenAddMeal = { epochDay, block ->
                        navController.navigate("diet/add/$epochDay/${block.name}")
                    }
                )
            }
            composable(BottomNavItem.Progress.route) {
                val vm: ProgressViewModel = viewModel(
                    factory = ProgressViewModel.factory(
                        progressRepository = appContainer.progressRepository,
                        workoutRepository = appContainer.workoutRepository,
                        photoRepository = appContainer.photoRepository
                    )
                )
                ProgressScreen(
                    viewModel = vm,
                    onOpenPhotoSession = { navController.navigate(ROUTE_PHOTO_SESSION) }
                )
            }
            composable(ROUTE_SETTINGS) {
                val vm: SettingsViewModel = viewModel(
                    factory = SettingsViewModel.factory(
                        prefsRepository = appContainer.preferencesRepository,
                        onClearAllData = { appContainer.clearAllDatabaseData() },
                        healthConnectManager = appContainer.healthConnectManager,
                        reminderScheduler = appContainer.reminderScheduler,
                        backupManager = appContainer.backupManager
                    )
                )
                SettingsScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(
                route = ROUTE_ADD_MEAL,
                arguments = listOf(
                    navArgument("epochDay") { type = NavType.LongType },
                    navArgument("block") { type = NavType.StringType }
                )
            ) { entry ->
                val epochDay = entry.arguments?.getLong("epochDay") ?: java.time.LocalDate.now().toEpochDay()
                val blockName = entry.arguments?.getString("block") ?: MealBlock.BREAKFAST.name
                val block = runCatching { MealBlock.valueOf(blockName) }.getOrDefault(MealBlock.BREAKFAST)
                val vm: AddMealViewModel = viewModel(
                    factory = AddMealViewModel.factory(
                        epochDay = epochDay,
                        targetBlock = block,
                        repository = appContainer.repository,
                        onlineClient = appContainer.openFoodFactsClient
                    )
                )
                AddMealScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(ROUTE_PHOTO_SESSION) {
                com.example.fitlog.ui.screens.progress.PhotoSessionScreen(
                    photoRepository = appContainer.photoRepository,
                    storageManager = appContainer.photoStorageManager,
                    onClose = { navController.popBackStack() }
                )
            }
            composable(
                route = ROUTE_ACTIVE_WORKOUT,
                arguments = listOf(navArgument("planId") { type = NavType.LongType })
            ) { entry ->
                val planId = entry.arguments?.getLong("planId") ?: return@composable
                com.example.fitlog.ui.screens.workout.ActiveWorkoutScreen(
                    planId = planId,
                    workoutRepository = appContainer.workoutRepository,
                    onFinished = { navController.popBackStack() }
                )
            }
        }
    }

    if (showExportSheet) {
        ExportReportSheet(
            generator = appContainer.markdownReportGenerator,
            onDismiss = { showExportSheet = false }
        )
    }
}