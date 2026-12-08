package com.example.fitlog

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import com.example.fitlog.data.preferences.UserPreferences
import com.example.fitlog.di.AppContainer
import com.example.fitlog.ui.navigation.MainAppShell
import com.example.fitlog.ui.screens.onboarding.OnboardingScreen
import com.example.fitlog.ui.theme.FitLogMDTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var appContainer: AppContainer

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        appContainer = AppContainer(applicationContext)

        lifecycleScope.launch {
            val prefs = appContainer.preferencesRepository.preferencesFlow.first()
            appContainer.healthConnectManager.scheduleBackgroundSync(prefs.autoHealthSyncEnabled)
        }

        setContent {
            val prefsOrNull by appContainer.preferencesRepository.preferencesFlow
                .collectAsState(initial = null)
            val scope = rememberCoroutineScope()

            FitLogMDTheme(preset = prefsOrNull?.themePreset ?: UserPreferences().themePreset) {
                when (val prefs = prefsOrNull) {
                    null -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.background)
                        )
                    }
                    else -> if (!prefs.onboardingCompleted) {
                        OnboardingScreen(
                            initialPrefs = prefs,
                            healthConnectManager = appContainer.healthConnectManager,
                            onFinish = { kcal, water, weekly ->
                                scope.launch {
                                    appContainer.preferencesRepository.completeOnboarding(
                                        kcalGoal = kcal,
                                        waterGoalMl = water,
                                        weeklyWorkoutGoal = weekly
                                    )
                                }
                            }
                        )
                    } else {
                        MainAppShell(appContainer = appContainer)
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        lifecycleScope.launch {
            appContainer.healthConnectManager.syncIfStale(minIntervalMinutes = 15L)
        }
    }
}