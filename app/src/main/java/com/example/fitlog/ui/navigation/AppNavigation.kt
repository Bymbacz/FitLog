package com.example.fitlog.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.fitlog.data.local.MealBlock
import com.example.fitlog.di.AppContainer
import com.example.fitlog.ui.screens.dashboard.DashboardScreen
import com.example.fitlog.ui.screens.dashboard.DashboardViewModel
import com.example.fitlog.ui.screens.diet.AddMealScreen
import com.example.fitlog.ui.screens.diet.AddMealViewModel
import com.example.fitlog.ui.screens.diet.DietScreen
import com.example.fitlog.ui.screens.diet.DietViewModel
import com.example.fitlog.ui.screens.export.ExportReportSheet
import com.example.fitlog.ui.screens.progress.MonthlySummaryShareScreen
import com.example.fitlog.ui.screens.progress.PhotoSessionScreen
import com.example.fitlog.ui.screens.progress.ProgressScreen
import com.example.fitlog.ui.screens.progress.ProgressViewModel
import com.example.fitlog.ui.screens.settings.SettingsScreen
import com.example.fitlog.ui.screens.settings.SettingsViewModel
import com.example.fitlog.ui.screens.workout.ActiveWorkoutScreen
import com.example.fitlog.ui.screens.workout.WorkoutScreen
import com.example.fitlog.ui.screens.workout.WorkoutViewModel
import java.time.LocalDate

sealed class BottomNavItem(val route: String, val label: String, val icon: ImageVector) {
    data object Dashboard : BottomNavItem("dashboard", "Dziś", Icons.Rounded.Home)
    data object Workout : BottomNavItem("workout", "Trening", Icons.Rounded.FitnessCenter)
    data object Diet : BottomNavItem("diet", "Dieta", Icons.Rounded.Restaurant)
    data object Progress : BottomNavItem("progress", "Progres", Icons.AutoMirrored.Rounded.ShowChart)
}

private const val ROUTE_MAIN_TABS = "main_tabs"
private const val ROUTE_SETTINGS = "settings"
private const val ROUTE_ADD_MEAL = "diet/add/{epochDay}/{block}"
private const val ROUTE_PHOTO_SESSION = "progress/photo_session"
private const val ROUTE_ACTIVE_WORKOUT = "workout/active/{planId}"
private const val ROUTE_SHARE_SUMMARY = "share_summary"

private fun tabIndex(route: String?): Int = when (route) {
    BottomNavItem.Dashboard.route -> 0
    BottomNavItem.Workout.route -> 1
    BottomNavItem.Diet.route -> 2
    BottomNavItem.Progress.route -> 3
    else -> 0
}

@Composable
fun MainAppShell(appContainer: AppContainer) {
    val rootNavController = rememberNavController()
    var showExportSheet by remember { mutableStateOf(false) }

    val slideSpec = remember {
        tween<IntOffset>(durationMillis = 240, easing = FastOutSlowInEasing)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        NavHost(
            navController = rootNavController,
            startDestination = ROUTE_MAIN_TABS,
            enterTransition = { slideInHorizontally(animationSpec = slideSpec) { it } },
            exitTransition = { slideOutHorizontally(animationSpec = slideSpec) { -it / 4 } },
            popEnterTransition = { slideInHorizontally(animationSpec = slideSpec) { -it / 4 } },
            popExitTransition = { slideOutHorizontally(animationSpec = slideSpec) { it } },
            predictivePopEnterTransition = { slideInHorizontally(animationSpec = slideSpec) { -it / 4 } },
            predictivePopExitTransition = { slideOutHorizontally(animationSpec = slideSpec) { it } }
        ) {
            // 1. GŁÓWNA WARSTWA ZE STAŁYM DOLNYM PASKIEM NAWIGACJI
            composable(ROUTE_MAIN_TABS) {
                val tabNavController = rememberNavController()
                val items = remember {
                    listOf(
                        BottomNavItem.Dashboard,
                        BottomNavItem.Workout,
                        BottomNavItem.Diet,
                        BottomNavItem.Progress
                    )
                }
                val navBackStackEntry by tabNavController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route

                fun navigateToTab(route: String) {
                    if (currentRoute == route) return
                    tabNavController.navigate(route) {
                        popUpTo(tabNavController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                }

                // Kierunkowe przesuwanie 4 głównych zakładek (w lewo / w prawo wg kolejności na pasku)
                val tabEnter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
                    val from = tabIndex(initialState.destination.route)
                    val to = tabIndex(targetState.destination.route)
                    when {
                        to > from -> slideInHorizontally(animationSpec = slideSpec) { it }
                        to < from -> slideInHorizontally(animationSpec = slideSpec) { -it }
                        else -> EnterTransition.None
                    }
                }
                val tabExit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
                    val from = tabIndex(initialState.destination.route)
                    val to = tabIndex(targetState.destination.route)
                    when {
                        to > from -> slideOutHorizontally(animationSpec = slideSpec) { -it }
                        to < from -> slideOutHorizontally(animationSpec = slideSpec) { it }
                        else -> ExitTransition.None
                    }
                }

                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    bottomBar = {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp
                        ) {
                            items.forEach { item ->
                                NavigationBarItem(
                                    selected = currentRoute == item.route,
                                    onClick = { navigateToTab(item.route) },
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
                ) { innerPadding ->
                    NavHost(
                        navController = tabNavController,
                        startDestination = BottomNavItem.Dashboard.route,
                        modifier = Modifier.padding(innerPadding),
                        enterTransition = tabEnter,
                        exitTransition = tabExit,
                        popEnterTransition = tabEnter,
                        popExitTransition = tabExit,
                        predictivePopEnterTransition = { _ -> tabEnter() },
                        predictivePopExitTransition = { _ -> tabExit() }
                    ) {
                        composable(BottomNavItem.Dashboard.route) {
                            TabScreenContainer {
                                val vm: DashboardViewModel = viewModel(
                                    factory = DashboardViewModel.factory(
                                        repository = appContainer.repository,
                                        workoutRepository = appContainer.workoutRepository,
                                        prefsRepository = appContainer.preferencesRepository,
                                        insightsRepository = appContainer.activityInsightsRepository,
                                        healthConnectManager = appContainer.healthConnectManager
                                    )
                                )
                                DashboardScreen(
                                    viewModel = vm,
                                    onNavigateToDiet = { navigateToTab(BottomNavItem.Diet.route) },
                                    onNavigateToWorkout = { navigateToTab(BottomNavItem.Workout.route) },
                                    onOpenSettings = { rootNavController.navigate(ROUTE_SETTINGS) },
                                    onOpenExport = { showExportSheet = true }
                                )
                            }
                        }

                        composable(BottomNavItem.Workout.route) {
                            TabScreenContainer {
                                val vm: WorkoutViewModel = viewModel(
                                    factory = WorkoutViewModel.factory(
                                        repository = appContainer.workoutRepository,
                                        prefsRepository = appContainer.preferencesRepository
                                    )
                                )
                                WorkoutScreen(
                                    viewModel = vm,
                                    onStartActivePlan = { planId ->
                                        rootNavController.navigate("workout/active/$planId")
                                    }
                                )
                            }
                        }

                        composable(BottomNavItem.Diet.route) {
                            TabScreenContainer {
                                val vm: DietViewModel = viewModel(
                                    factory = DietViewModel.factory(appContainer.repository)
                                )
                                DietScreen(
                                    viewModel = vm,
                                    onOpenAddMeal = { epochDay, block ->
                                        rootNavController.navigate("diet/add/$epochDay/${block.name}")
                                    }
                                )
                            }
                        }

                        composable(BottomNavItem.Progress.route) {
                            TabScreenContainer {
                                val vm: ProgressViewModel = viewModel(
                                    factory = ProgressViewModel.factory(
                                        progressRepository = appContainer.progressRepository,
                                        workoutRepository = appContainer.workoutRepository,
                                        photoRepository = appContainer.photoRepository,
                                        insightsRepository = appContainer.activityInsightsRepository,
                                        preferencesRepository = appContainer.preferencesRepository
                                    )
                                )
                                ProgressScreen(
                                    viewModel = vm,
                                    onOpenPhotoSession = { rootNavController.navigate(ROUTE_PHOTO_SESSION) },
                                    onOpenShareSummary = { rootNavController.navigate(ROUTE_SHARE_SUMMARY) }
                                )
                            }
                        }
                    }
                }
            }

            // 2. EKRANY PODRZĘDNE (wsuwają się płynnie nad dolnym paskiem)
            composable(ROUTE_SETTINGS) {
                SubScreenContainer {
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
                        onBack = { rootNavController.popBackStack() }
                    )
                }
            }

            composable(
                route = ROUTE_ADD_MEAL,
                arguments = listOf(
                    navArgument("epochDay") { type = NavType.LongType },
                    navArgument("block") { type = NavType.StringType }
                )
            ) { entry ->
                SubScreenContainer {
                    val epochDay = entry.arguments?.getLong("epochDay") ?: LocalDate.now().toEpochDay()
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
                        onBack = { rootNavController.popBackStack() }
                    )
                }
            }

            composable(
                route = ROUTE_ACTIVE_WORKOUT,
                arguments = listOf(navArgument("planId") { type = NavType.LongType })
            ) { entry ->
                val planId = entry.arguments?.getLong("planId") ?: return@composable
                SubScreenContainer {
                    ActiveWorkoutScreen(
                        planId = planId,
                        workoutRepository = appContainer.workoutRepository,
                        onFinished = { rootNavController.popBackStack() }
                    )
                }
            }

            composable(ROUTE_SHARE_SUMMARY) {
                SubScreenContainer {
                    MonthlySummaryShareScreen(
                        appContainer = appContainer,
                        onBack = { rootNavController.popBackStack() }
                    )
                }
            }

            // Kamera działa pełnoekranowo od krawędzi do krawędzi (bez SubScreenContainer)
            composable(ROUTE_PHOTO_SESSION) {
                PhotoSessionScreen(
                    photoRepository = appContainer.photoRepository,
                    storageManager = appContainer.photoStorageManager,
                    onClose = { rootNavController.popBackStack() }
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

@Composable
private fun TabScreenContainer(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        content()
    }
}

@Composable
private fun SubScreenContainer(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        content()
    }
}