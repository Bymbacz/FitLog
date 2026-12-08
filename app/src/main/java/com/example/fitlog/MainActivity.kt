package com.example.fitlog

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.example.fitlog.data.preferences.UserPreferences
import com.example.fitlog.di.AppContainer
import com.example.fitlog.ui.navigation.MainAppShell
import com.example.fitlog.ui.theme.FitLogMDTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val appContainer = AppContainer(applicationContext)
        setContent {
            val prefs by appContainer.preferencesRepository.preferencesFlow
                .collectAsState(initial = UserPreferences())

            FitLogMDTheme(preset = prefs.themePreset) {
                MainAppShell(appContainer = appContainer)
            }
        }
    }
}