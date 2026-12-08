package com.example.fitlog.ui.screens.onboarding

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.health.connect.client.PermissionController
import com.example.fitlog.R
import com.example.fitlog.data.health.HealthConnectAvailability
import com.example.fitlog.data.health.HealthConnectManager
import com.example.fitlog.data.preferences.UserPreferences
import com.example.fitlog.ui.components.FitCard
import com.example.fitlog.ui.components.MacroCarbsColor
import com.example.fitlog.ui.components.MacroFatColor
import kotlinx.coroutines.launch

private data class OnboardingInfoPage(
    val icon: ImageVector,
    val accent: Color,
    val titleRes: Int,
    val descRes: Int,
    val highlights: List<String>
)

@Composable
fun OnboardingScreen(
    initialPrefs: UserPreferences,
    healthConnectManager: HealthConnectManager,
    onFinish: (kcalGoal: Int?, waterGoalMl: Int?, weeklyWorkoutGoal: Int?) -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { 4 })
    val scope = rememberCoroutineScope()

    var kcalText by remember(initialPrefs.kcalGoal) { mutableStateOf(initialPrefs.kcalGoal.toString()) }
    var waterText by remember(initialPrefs.waterGoalMl) { mutableStateOf(initialPrefs.waterGoalMl.toString()) }
    var weeklyGoal by remember(initialPrefs.weeklyWorkoutGoal) { mutableIntStateOf(initialPrefs.weeklyWorkoutGoal) }

    val hcAvailable = remember { healthConnectManager.checkAvailability() == HealthConnectAvailability.AVAILABLE }
    var hcConnected by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (hcAvailable) {
            hcConnected = healthConnectManager.hasAllPermissions()
        }
    }

    val hcPermissionLauncher = rememberLauncherForActivityResult(
        PermissionController.createRequestPermissionResultContract()
    ) { _ ->
        scope.launch {
            hcConnected = healthConnectManager.hasAllPermissions()
            if (hcConnected) {
                healthConnectManager.scheduleBackgroundSync(true)
                healthConnectManager.syncLastDays(days = 14)
            }
        }
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val infoPages = remember(primaryColor, secondaryColor) {
        listOf(
            OnboardingInfoPage(
                icon = Icons.Rounded.DashboardCustomize,
                accent = primaryColor,
                titleRes = R.string.onboarding_s1_title,
                descRes = R.string.onboarding_s1_desc,
                highlights = listOf("100% offline", "Eksport Markdown", "Kopia JSON", "4 motywy")
            ),
            OnboardingInfoPage(
                icon = Icons.Rounded.QrCodeScanner,
                accent = secondaryColor,
                titleRes = R.string.onboarding_s2_title,
                descRes = R.string.onboarding_s2_desc,
                highlights = listOf("Skaner kodów", "Open Food Facts PL", "Miary domowe", "Płyny + kawa")
            ),
            OnboardingInfoPage(
                icon = Icons.Rounded.CameraAlt,
                accent = MacroCarbsColor,
                titleRes = R.string.onboarding_s3_title,
                descRes = R.string.onboarding_s3_desc,
                highlights = listOf("Plany + stoper", "Ścianka 1–10", "Ghost Overlay AI", "Timelapse MP4")
            )
        )
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            // Górny pasek: logo + przycisk Pomiń
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "FitLog",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                if (pagerState.currentPage < 3) {
                    TextButton(onClick = { onFinish(null, null, null) }) {
                        Text(
                            text = stringResource(R.string.onboarding_skip),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Spacer(Modifier.height(40.dp))
                }
            }

            // Zawartość slajdów
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { page ->
                if (page < infoPages.size) {
                    OnboardingInfoSlide(page = infoPages[page])
                } else {
                    OnboardingSetupSlide(
                        kcalText = kcalText,
                        onKcalChange = { kcalText = it.filter(Char::isDigit) },
                        waterText = waterText,
                        onWaterChange = { waterText = it.filter(Char::isDigit) },
                        weeklyGoal = weeklyGoal,
                        onWeeklyGoalChange = { weeklyGoal = it.coerceIn(1, 14) },
                        hcAvailable = hcAvailable,
                        hcConnected = hcConnected,
                        onConnectHc = { hcPermissionLauncher.launch(healthConnectManager.requiredPermissions) }
                    )
                }
            }

            // Kropki postępu
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 14.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(4) { idx ->
                    val active = pagerState.currentPage == idx
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .height(8.dp)
                            .width(if (active) 24.dp else 8.dp)
                            .clip(CircleShape)
                            .background(
                                if (active) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                    )
                }
            }

            // Dolne przyciski nawigacji
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (pagerState.currentPage > 0) {
                    OutlinedButton(
                        onClick = {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                        },
                        modifier = Modifier
                            .weight(0.9f)
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(stringResource(R.string.onboarding_back), fontWeight = FontWeight.Medium)
                    }
                }

                Button(
                    onClick = {
                        if (pagerState.currentPage < 3) {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        } else {
                            onFinish(
                                kcalText.toIntOrNull(),
                                waterText.toIntOrNull(),
                                weeklyGoal
                            )
                        }
                    },
                    modifier = Modifier
                        .weight(1.4f)
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = stringResource(
                            if (pagerState.currentPage < 3) R.string.onboarding_next else R.string.onboarding_finish
                        ),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingInfoSlide(page: OnboardingInfoPage) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            modifier = Modifier.size(96.dp),
            shape = RoundedCornerShape(28.dp),
            color = page.accent.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, page.accent.copy(alpha = 0.35f))
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = page.icon,
                    contentDescription = null,
                    tint = page.accent,
                    modifier = Modifier.size(46.dp)
                )
            }
        }

        Spacer(Modifier.height(28.dp))

        Text(
            text = stringResource(page.titleRes),
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(12.dp))

        Text(
            text = stringResource(page.descRes),
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(24.dp))

        // 2x2 siatka pigułek z kluczowymi funkcjami
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            page.highlights.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pair.forEach { tag ->
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = page.accent,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = tag,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingSetupSlide(
    kcalText: String,
    onKcalChange: (String) -> Unit,
    waterText: String,
    onWaterChange: (String) -> Unit,
    weeklyGoal: Int,
    onWeeklyGoalChange: (Int) -> Unit,
    hcAvailable: Boolean,
    hcConnected: Boolean,
    onConnectHc: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            modifier = Modifier
                .size(64.dp)
                .align(Alignment.CenterHorizontally),
            shape = RoundedCornerShape(20.dp),
            color = MacroFatColor.copy(alpha = 0.14f)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Rounded.Tune,
                    contentDescription = null,
                    tint = MacroFatColor,
                    modifier = Modifier.size(32.dp)
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        Text(
            text = stringResource(R.string.onboarding_s4_title),
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.onboarding_s4_desc),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(20.dp))

        FitCard {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = kcalText,
                    onValueChange = onKcalChange,
                    label = { Text("Kalorie (kcal)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = waterText,
                    onValueChange = onWaterChange,
                    label = { Text("Płyny (ml)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_weekly_workout_goal),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Do tygodniowej serii treningów",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FilledTonalIconButton(
                        onClick = { onWeeklyGoalChange(weeklyGoal - 1) },
                        enabled = weeklyGoal > 1,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Text(
                        text = "$weeklyGoal",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(horizontal = 14.dp)
                    )
                    FilledTonalIconButton(
                        onClick = { onWeeklyGoalChange(weeklyGoal + 1) },
                        enabled = weeklyGoal < 14,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        if (hcAvailable) {
            Spacer(Modifier.height(14.dp))
            FilledTonalButton(
                onClick = onConnectHc,
                enabled = !hcConnected,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(
                    imageVector = if (hcConnected) Icons.Rounded.CheckCircle else Icons.Rounded.Watch,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(
                        if (hcConnected) R.string.onboarding_hc_connected else R.string.onboarding_hc_connect
                    ),
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}