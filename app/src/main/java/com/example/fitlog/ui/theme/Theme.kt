package com.example.fitlog.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.example.fitlog.data.preferences.AppThemePreset

private val GraphiteMintScheme = darkColorScheme(
    primary = Color(0xFF2EE59D),
    onPrimary = Color(0xFF062016),
    primaryContainer = Color(0xFF14352A),
    onPrimaryContainer = Color(0xFF2EE59D),
    secondary = Color(0xFF58A6FF),
    onSecondary = Color(0xFF05192D),
    secondaryContainer = Color(0xFF16332B),
    onSecondaryContainer = Color(0xFF2EE59D),
    background = Color(0xFF0D1117),
    onBackground = Color(0xFFF0F6FC),
    surface = Color(0xFF161B22),
    onSurface = Color(0xFFF0F6FC),
    surfaceVariant = Color(0xFF21262D),
    onSurfaceVariant = Color(0xFF8B949E),
    outline = Color(0xFF30363D),
    outlineVariant = Color(0xFF262C36),
    error = Color(0xFFFF6B6B)
)

private val AmoledBlackScheme = darkColorScheme(
    primary = Color(0xFF2EE59D),
    onPrimary = Color(0xFF062016),
    primaryContainer = Color(0xFF122E24),
    onPrimaryContainer = Color(0xFF2EE59D),
    secondary = Color(0xFF58A6FF),
    onSecondary = Color(0xFF05192D),
    secondaryContainer = Color(0xFF132D25),
    onSecondaryContainer = Color(0xFF2EE59D),
    background = Color(0xFF000000),
    onBackground = Color(0xFFF5F7FA),
    surface = Color(0xFF0E1014),
    onSurface = Color(0xFFF5F7FA),
    surfaceVariant = Color(0xFF1A1E24),
    onSurfaceVariant = Color(0xFF8E96A0),
    outline = Color(0xFF2A2F38),
    outlineVariant = Color(0xFF1E222A),
    error = Color(0xFFFF6B6B)
)

private val OceanDarkScheme = darkColorScheme(
    primary = Color(0xFF58A6FF),
    onPrimary = Color(0xFF041A33),
    primaryContainer = Color(0xFF132B47),
    onPrimaryContainer = Color(0xFF79B8FF),
    secondary = Color(0xFF2EE59D),
    onSecondary = Color(0xFF062016),
    secondaryContainer = Color(0xFF142A45),
    onSecondaryContainer = Color(0xFF58A6FF),
    background = Color(0xFF0A111D),
    onBackground = Color(0xFFEFF5FC),
    surface = Color(0xFF111B2B),
    onSurface = Color(0xFFEFF5FC),
    surfaceVariant = Color(0xFF1B283C),
    onSurfaceVariant = Color(0xFF8DA0B8),
    outline = Color(0xFF2C3D55),
    outlineVariant = Color(0xFF203047),
    error = Color(0xFFFF6B6B)
)

private val CleanLightScheme = lightColorScheme(
    primary = Color(0xFF0FA968),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD9F7E9),
    onPrimaryContainer = Color(0xFF085C38),
    secondary = Color(0xFF1D74E8),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDDF5EA),
    onSecondaryContainer = Color(0xFF0B6E43),
    background = Color(0xFFF5F7FA),
    onBackground = Color(0xFF111827),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF111827),
    surfaceVariant = Color(0xFFEAEFF5),
    onSurfaceVariant = Color(0xFF5A6577),
    outline = Color(0xFFCBD4E1),
    outlineVariant = Color(0xFFE2E8F0),
    error = Color(0xFFDC2626)
)

@Composable
fun FitLogMDTheme(
    preset: AppThemePreset = AppThemePreset.GRAPHITE_MINT,
    content: @Composable () -> Unit
) {
    val colorScheme = when (preset) {
        AppThemePreset.GRAPHITE_MINT -> GraphiteMintScheme
        AppThemePreset.AMOLED_BLACK -> AmoledBlackScheme
        AppThemePreset.OCEAN_DARK -> OceanDarkScheme
        AppThemePreset.CLEAN_LIGHT -> CleanLightScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = preset.isLight
            insetsController.isAppearanceLightNavigationBars = preset.isLight
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}