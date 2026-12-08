package com.example.fitlog.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.fitlog.data.preferences.AppThemePreset
import com.example.fitlog.ui.components.FitCard
import com.example.fitlog.ui.components.SectionHeader
import com.example.fitlog.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit
) {
    val prefs by viewModel.preferences.collectAsState()

    var kcalText by remember(prefs.kcalGoal) { mutableStateOf(prefs.kcalGoal.toString()) }
    var proteinText by remember(prefs.proteinGoalG) { mutableStateOf(prefs.proteinGoalG.toString()) }
    var carbsText by remember(prefs.carbsGoalG) { mutableStateOf(prefs.carbsGoalG.toString()) }
    var fatText by remember(prefs.fatGoalG) { mutableStateOf(prefs.fatGoalG.toString()) }
    var waterText by remember(prefs.waterGoalMl) { mutableStateOf(prefs.waterGoalMl.toString()) }
    var poolLength by remember(prefs.defaultPoolLengthM) { mutableIntStateOf(prefs.defaultPoolLengthM) }

    var showSavedBanner by remember { mutableStateOf(false) }
    var showClearConfirmDialog by remember { mutableStateOf(false) }

    val healthState by viewModel.healthState.collectAsState()
    var stepsGoalText by remember(prefs.stepsGoal) { mutableStateOf(prefs.stepsGoal.toString()) }

    val hcPermissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.health.connect.client.PermissionController.createRequestPermissionResultContract()
    ) { _ ->
        viewModel.refreshHealthPermissions()
    }

    val notifPermissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { /* uprawnienie odświeżone */ }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Ustawienia", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Wróć")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. WYGLĄD I MOTYWY
            item {
                FitCard {
                    SectionHeader(title = "Motyw aplikacji")
                    Spacer(Modifier.height(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        AppThemePreset.entries.forEach { preset ->
                            ThemePresetRow(
                                preset = preset,
                                selected = prefs.themePreset == preset,
                                onClick = { viewModel.selectTheme(preset) }
                            )
                        }
                    }
                }
            }

            // 2. CELE DZIENNE
            item {
                FitCard {
                    SectionHeader(title = "Cele dzienne")
                    Spacer(Modifier.height(12.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = kcalText,
                            onValueChange = { kcalText = it.filter(Char::isDigit); showSavedBanner = false },
                            label = { Text("Kalorie (kcal)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = waterText,
                            onValueChange = { waterText = it.filter(Char::isDigit); showSavedBanner = false },
                            label = { Text("Woda (ml)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    OutlinedTextField(
                        value = stepsGoalText,
                        onValueChange = { stepsGoalText = it.filter(Char::isDigit); showSavedBanner = false },
                        label = { Text(stringResource(R.string.settings_steps_goal_label)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(10.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = proteinText,
                            onValueChange = { proteinText = it.filter(Char::isDigit); showSavedBanner = false },
                            label = { Text("Białko (g)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = carbsText,
                            onValueChange = { carbsText = it.filter(Char::isDigit); showSavedBanner = false },
                            label = { Text("Węgle (g)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = fatText,
                            onValueChange = { fatText = it.filter(Char::isDigit); showSavedBanner = false },
                            label = { Text("Tłuszcze (g)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Domyślny basen:",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        listOf(25, 50).forEach { len ->
                            FilterChip(
                                selected = poolLength == len,
                                onClick = { poolLength = len; showSavedBanner = false },
                                label = { Text("${len}m") },
                                shape = RoundedCornerShape(10.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    Button(
                        onClick = {
                            viewModel.saveGoals(
                                kcal = kcalText.toIntOrNull() ?: prefs.kcalGoal,
                                proteinG = proteinText.toIntOrNull() ?: prefs.proteinGoalG,
                                carbsG = carbsText.toIntOrNull() ?: prefs.carbsGoalG,
                                fatG = fatText.toIntOrNull() ?: prefs.fatGoalG,
                                waterMl = waterText.toIntOrNull() ?: prefs.waterGoalMl,
                                poolLengthM = poolLength,
                                stepsGoal = stepsGoalText.toIntOrNull() ?: prefs.stepsGoal
                            )
                            showSavedBanner = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = if (showSavedBanner) "Zapisano cele ✓" else "Zapisz cele",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // 3. INTEGRACJA: HEALTH CONNECT (SUUNTO + VITAFIT)
            item {
                FitCard {
                    SectionHeader(title = androidx.compose.ui.res.stringResource(com.example.fitlog.R.string.settings_hc_section))
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = androidx.compose.ui.res.stringResource(com.example.fitlog.R.string.settings_hc_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))

                    val statusText = when {
                        healthState.availability != com.example.fitlog.data.health.HealthConnectAvailability.AVAILABLE ->
                            androidx.compose.ui.res.stringResource(com.example.fitlog.R.string.settings_hc_status_unavailable)
                        healthState.hasPermissions ->
                            androidx.compose.ui.res.stringResource(com.example.fitlog.R.string.settings_hc_status_connected)
                        else ->
                            androidx.compose.ui.res.stringResource(com.example.fitlog.R.string.settings_hc_status_needed)
                    }
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (healthState.hasPermissions) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                    )

                    Spacer(Modifier.height(12.dp))

                    if (healthState.availability == com.example.fitlog.data.health.HealthConnectAvailability.AVAILABLE) {
                        if (!healthState.hasPermissions) {
                            Button(
                                onClick = {
                                    hcPermissionLauncher.launch(viewModel.healthConnectManager.requiredPermissions)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text(
                                    androidx.compose.ui.res.stringResource(com.example.fitlog.R.string.settings_hc_btn_connect),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        } else {
                            Button(
                                onClick = { viewModel.syncHealthConnectNow() },
                                enabled = !healthState.isSyncing,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text(
                                    text = androidx.compose.ui.res.stringResource(
                                        if (healthState.isSyncing) com.example.fitlog.R.string.settings_hc_syncing
                                        else com.example.fitlog.R.string.settings_hc_btn_sync
                                    ),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    healthState.lastResult?.let { res ->
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = androidx.compose.ui.res.stringResource(
                                com.example.fitlog.R.string.settings_hc_sync_result,
                                res.workoutsImported,
                                res.weightsImported,
                                res.stepDaysUpdated
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    healthState.lastError?.let { err ->
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = androidx.compose.ui.res.stringResource(com.example.fitlog.R.string.settings_hc_sync_error, err),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            // 4. POWIADOMIENIA CYKLICZNE (WORKMANAGER)
            item {
                val context = androidx.compose.ui.platform.LocalContext.current
                fun ensureNotifPermission() {
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU &&
                        androidx.core.content.ContextCompat.checkSelfPermission(
                            context,
                            android.Manifest.permission.POST_NOTIFICATIONS
                        ) != android.content.pm.PackageManager.PERMISSION_GRANTED
                    ) {
                        notifPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                    }
                }

                FitCard {
                    SectionHeader(title = androidx.compose.ui.res.stringResource(com.example.fitlog.R.string.settings_notif_section))
                    Spacer(Modifier.height(8.dp))

                    ReminderSwitchRow(
                        title = androidx.compose.ui.res.stringResource(com.example.fitlog.R.string.settings_notif_weekly_title),
                        subtitle = androidx.compose.ui.res.stringResource(com.example.fitlog.R.string.settings_notif_weekly_desc),
                        checked = prefs.weeklyReminderEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled) ensureNotifPermission()
                            viewModel.updateReminders(enabled, prefs.monthlyReminderEnabled, prefs.dailyHabitsReminderEnabled)
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.7.dp)
                    ReminderSwitchRow(
                        title = androidx.compose.ui.res.stringResource(com.example.fitlog.R.string.settings_notif_monthly_title),
                        subtitle = androidx.compose.ui.res.stringResource(com.example.fitlog.R.string.settings_notif_monthly_desc),
                        checked = prefs.monthlyReminderEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled) ensureNotifPermission()
                            viewModel.updateReminders(prefs.weeklyReminderEnabled, enabled, prefs.dailyHabitsReminderEnabled)
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.7.dp)
                    ReminderSwitchRow(
                        title = androidx.compose.ui.res.stringResource(com.example.fitlog.R.string.settings_notif_daily_title),
                        subtitle = androidx.compose.ui.res.stringResource(com.example.fitlog.R.string.settings_notif_daily_desc),
                        checked = prefs.dailyHabitsReminderEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled) ensureNotifPermission()
                            viewModel.updateReminders(prefs.weeklyReminderEnabled, prefs.monthlyReminderEnabled, enabled)
                        }
                    )
                }
            }

            // 3. ZARZĄDZANIE DANYMI
            item {
                FitCard {
                    SectionHeader(title = "Dane aplikacji")
                    Spacer(Modifier.height(8.dp))
                    val backupMsg by viewModel.backupStatusMessage.collectAsState()
                    val exportedText = androidx.compose.ui.res.stringResource(com.example.fitlog.R.string.settings_backup_exported)
                    val importedText = androidx.compose.ui.res.stringResource(com.example.fitlog.R.string.settings_backup_imported)

                    val createBackupLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
                        androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/json")
                    ) { uri ->
                        if (uri != null) viewModel.exportBackup(uri, exportedText, "Błąd:")
                    }
                    val openBackupLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
                        androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
                    ) { uri ->
                        if (uri != null) viewModel.importBackup(uri, importedText, "Błąd:")
                    }
                    Text(
                        text = "Możesz wyeksportować lub przywrócić kopię zapasową (JSON) albo zresetować bazę do stanu początkowego.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { createBackupLauncher.launch("fitlog_backup_${java.time.LocalDate.now()}.json") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                androidx.compose.ui.res.stringResource(com.example.fitlog.R.string.settings_backup_export),
                                maxLines = 1
                            )
                        }
                        FilledTonalButton(
                            onClick = { openBackupLauncher.launch(arrayOf("application/json")) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                androidx.compose.ui.res.stringResource(com.example.fitlog.R.string.settings_backup_import),
                                maxLines = 1
                            )
                        }
                    }
                    backupMsg?.let { msg ->
                        Spacer(Modifier.height(8.dp))
                        Text(msg, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { showClearConfirmDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Wyczyść wszystkie dane lokalne", fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }

    if (showClearConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showClearConfirmDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Wyczyścić wszystkie dane?") },
            text = {
                Text(
                    "Usunie to trwale wszystkie zapisane posiłki, treningi, pomiary oraz historię nawyków z tego urządzenia. Tej operacji nie można cofnąć."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.clearAllData()
                        showClearConfirmDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Usuń wszystko")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirmDialog = false }) {
                    Text("Anuluj")
                }
            }
        )
    }
}

@Composable
private fun ThemePresetRow(
    preset: AppThemePreset,
    selected: Boolean,
    onClick: () -> Unit
) {
    val (bgSwatch, accentSwatch) = when (preset) {
        AppThemePreset.GRAPHITE_MINT -> Color(0xFF0D1117) to Color(0xFF2EE59D)
        AppThemePreset.AMOLED_BLACK -> Color(0xFF000000) to Color(0xFF2EE59D)
        AppThemePreset.OCEAN_DARK -> Color(0xFF0A111D) to Color(0xFF58A6FF)
        AppThemePreset.CLEAN_LIGHT -> Color(0xFFF5F7FA) to Color(0xFF0FA968)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Podgląd 2 kolorów motywu
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(bgSwatch),
                    contentAlignment = Alignment.BottomEnd
                ) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(accentSwatch)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = preset.label,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = preset.subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (selected) {
                Icon(
                    Icons.Rounded.Check,
                    contentDescription = "Wybrany motyw",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun ReminderSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}