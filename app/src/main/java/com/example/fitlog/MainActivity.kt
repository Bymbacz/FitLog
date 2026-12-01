package com.example.fitlog

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.fitlog.di.AppContainer
import com.example.fitlog.ui.navigation.MainAppShell
import com.example.fitlog.ui.theme.FitLogMDTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val appContainer = AppContainer(applicationContext)
        setContent {
            FitLogMDTheme {
                MainAppShell(appContainer = appContainer)
            }
        }
    }
}