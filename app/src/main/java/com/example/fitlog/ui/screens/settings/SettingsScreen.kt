package com.example.fitlog.ui.screens.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.health.connect.client.PermissionController
import com.example.fitlog.R
import com.example.fitlog.data.health.HealthConnectAvailability
import com.example.fitlog.data.preferences.AppThemePreset
import com.example.fitlog.ui.components.FitCard
import com.example.fitlog.ui.components.SectionHeader
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class EditingReminderType { WEEKLY, MONTHLY, DAILY }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit
) {
    val prefs by viewModel.preferences.collectAsState()
    val healthState by viewModel.healthState.collectAsState()
    val backupMsg by viewModel.backupStatusMessage.collectAsState()
    val context = LocalContext.current

    var kcalText by remember(prefs.kcalGoal) { mutableStateOf(prefs.kcalGoal.toString()) }
    var proteinText by remember(prefs.proteinGoalG) { mutableStateOf(prefs.proteinGoalG.toString()) }
    var carbsText by remember(prefs.carbsGoalG) { mutableStateOf(prefs.carbsGoalG.toString()) }
    var fatText by remember(prefs.fatGoalG) { mutableStateOf(prefs.fatGoalG.toString()) }
    var waterText by remember(prefs.waterGoalMl) { mutableStateOf(prefs.waterGoalMl.toString()) }
    var stepsGoalText by remember(prefs.stepsGoal) { mutableStateOf(prefs.stepsGoal.toString()) }
    var weeklyGoalText by remember(prefs.weeklyWorkoutGoal) { mutableStateOf(prefs.weeklyWorkoutGoal.toString()) }
    var poolLength by remember(prefs.defaultPoolLengthM) { mutableIntStateOf(prefs.defaultPoolLengthM) }

    var showSavedBanner by remember { mutableStateOf(false) }
    var showClearConfirmDialog by remember { mutableStateOf(false) }
    var editingReminder by remember { mutableStateOf<EditingReminderType?>(null) }

    val hcPermissionLauncher = rememberLauncherForActivityResult(
        PermissionController.createRequestPermissionResultContract()
    ) { _ ->
        viewModel.refreshHealthPermissions(syncIfGranted = true)
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    val exportedText = stringResource(R.string.settings_backup_exported)
    val importedText = stringResource(R.string.settings_backup_imported)
    val createBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) viewModel.exportBackup(uri, exportedText, "Błąd:")
    }
    val openBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importBackup(uri, importedText, "Błąd:")
    }

    fun ensureNotifPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0),
                title = { Text("Ustawienia", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.common_back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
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

                    OutlinedTextField(
                        value = weeklyGoalText,
                        onValueChange = { weeklyGoalText = it.filter(Char::isDigit); showSavedBanner = false },
                        label = { Text(stringResource(R.string.settings_weekly_workout_goal)) },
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
                                stepsGoal = stepsGoalText.toIntOrNull() ?: prefs.stepsGoal,
                                weeklyWorkoutGoal = weeklyGoalText.toIntOrNull() ?: prefs.weeklyWorkoutGoal,
                                poolLengthM = poolLength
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

            // 3. INTEGRACJA: HEALTH CONNECT (AUTO-SYNC + RĘCZNE ODŚWIEŻENIE)
            item {
                FitCard {
                    SectionHeader(title = stringResource(R.string.settings_hc_section))
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.settings_hc_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))

                    val statusText = when {
                        healthState.availability != HealthConnectAvailability.AVAILABLE ->
                            stringResource(R.string.settings_hc_status_unavailable)
                        healthState.hasPermissions ->
                            stringResource(R.string.settings_hc_status_connected)
                        else ->
                            stringResource(R.string.settings_hc_status_needed)
                    }
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (healthState.hasPermissions) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                    )

                    if (healthState.availability == HealthConnectAvailability.AVAILABLE) {
                        Spacer(Modifier.height(8.dp))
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
                                Text(stringResource(R.string.settings_hc_btn_connect), fontWeight = FontWeight.SemiBold)
                            }
                        } else {
                            ReminderSwitchRow(
                                title = stringResource(R.string.settings_hc_auto_sync),
                                subtitle = stringResource(R.string.settings_hc_auto_sync_desc),
                                checked = prefs.autoHealthSyncEnabled,
                                onCheckedChange = { viewModel.toggleAutoHealthSync(it) },
                                onRowClick = null
                            )

                            val lastSyncLabel = if (prefs.lastHealthSyncMillis > 0L) {
                                val dt = Instant.ofEpochMilli(prefs.lastHealthSyncMillis)
                                    .atZone(ZoneId.systemDefault())
                                    .toLocalDateTime()
                                val fmt = DateTimeFormatter.ofPattern("d MMM, HH:mm", Locale.getDefault())
                                stringResource(R.string.settings_hc_last_sync, dt.format(fmt))
                            } else {
                                stringResource(R.string.settings_hc_last_sync_never)
                            }
                            Text(
                                text = lastSyncLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Spacer(Modifier.height(10.dp))
                            FilledTonalButton(
                                onClick = { viewModel.syncHealthConnectNow() },
                                enabled = !healthState.isSyncing,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(
                                        if (healthState.isSyncing) R.string.settings_hc_syncing
                                        else R.string.settings_hc_btn_sync
                                    ),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    healthState.lastResult?.let { res ->
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = stringResource(
                                R.string.settings_hc_sync_result,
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
                            text = stringResource(R.string.settings_hc_sync_error, err),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            // 4. POWIADOMIENIA CYKLICZNE Z WŁASNYMI GODZINAMI I KOŃCEM MIESIĄCA
            item {
                val weeklyTime = "%02d:%02d".format(prefs.weeklyReminderHour, prefs.weeklyReminderMinute)
                val monthlyTime = "%02d:%02d".format(prefs.monthlyReminderHour, prefs.monthlyReminderMinute)
                val dailyTime = "%02d:%02d".format(prefs.dailyReminderHour, prefs.dailyReminderMinute)
                val weeklyDayName = dayOfWeekPolishName(prefs.weeklyReminderDayOfWeek)

                FitCard {
                    SectionHeader(title = stringResource(R.string.settings_notif_section))
                    Spacer(Modifier.height(8.dp))

                    ReminderSwitchRow(
                        title = stringResource(R.string.settings_notif_weekly_title),
                        subtitle = stringResource(R.string.settings_notif_weekly_custom, weeklyDayName, weeklyTime),
                        checked = prefs.weeklyReminderEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled) ensureNotifPermission()
                            viewModel.updateReminders(enabled, prefs.monthlyReminderEnabled, prefs.dailyHabitsReminderEnabled)
                        },
                        onRowClick = { editingReminder = EditingReminderType.WEEKLY }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.7.dp)
                    ReminderSwitchRow(
                        title = stringResource(R.string.settings_notif_monthly_title),
                        subtitle = stringResource(R.string.settings_notif_monthly_custom, monthlyTime),
                        checked = prefs.monthlyReminderEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled) ensureNotifPermission()
                            viewModel.updateReminders(prefs.weeklyReminderEnabled, enabled, prefs.dailyHabitsReminderEnabled)
                        },
                        onRowClick = { editingReminder = EditingReminderType.MONTHLY }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.7.dp)
                    ReminderSwitchRow(
                        title = stringResource(R.string.settings_notif_daily_title),
                        subtitle = stringResource(R.string.settings_notif_daily_custom, dailyTime),
                        checked = prefs.dailyHabitsReminderEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled) ensureNotifPermission()
                            viewModel.updateReminders(prefs.weeklyReminderEnabled, prefs.monthlyReminderEnabled, enabled)
                        },
                        onRowClick = { editingReminder = EditingReminderType.DAILY }
                    )
                }
            }

            // 5. DANE APLIKACJI (BACKUP / RESTORE / RESET)
            item {
                FitCard {
                    SectionHeader(title = "Dane aplikacji")
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Możesz wyeksportować lub przywrócić pełną kopię zapasową (JSON) albo wyczyścić dane lokalne.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { createBackupLauncher.launch("fitlog_backup_${LocalDate.now()}.json") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(stringResource(R.string.settings_backup_export), maxLines = 1)
                        }
                        FilledTonalButton(
                            onClick = { openBackupLauncher.launch(arrayOf("application/json")) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(stringResource(R.string.settings_backup_import), maxLines = 1)
                        }
                    }
                    backupMsg?.let { msg ->
                        Spacer(Modifier.height(8.dp))
                        Text(msg, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { viewModel.replayOnboarding() },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.settings_replay_onboarding),
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { showClearConfirmDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Wyczyść wszystkie dane lokalne", fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }

    // Dialog TimePicker (+ wybór dnia tygodnia dla podsumowania tygodniowego)
    editingReminder?.let { type ->
        val (initHour, initMin) = when (type) {
            EditingReminderType.WEEKLY -> prefs.weeklyReminderHour to prefs.weeklyReminderMinute
            EditingReminderType.MONTHLY -> prefs.monthlyReminderHour to prefs.monthlyReminderMinute
            EditingReminderType.DAILY -> prefs.dailyReminderHour to prefs.dailyReminderMinute
        }
        ReminderScheduleDialog(
            showDayOfWeekPicker = type == EditingReminderType.WEEKLY,
            initialDayOfWeek = prefs.weeklyReminderDayOfWeek,
            initialHour = initHour,
            initialMinute = initMin,
            onDismiss = { editingReminder = null },
            onConfirm = { dayOfWeek, hour, minute ->
                when (type) {
                    EditingReminderType.WEEKLY -> viewModel.updateWeeklySchedule(dayOfWeek, hour, minute)
                    EditingReminderType.MONTHLY -> viewModel.updateMonthlySchedule(hour, minute)
                    EditingReminderType.DAILY -> viewModel.updateDailySchedule(hour, minute)
                }
                editingReminder = null
            }
        )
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
                    Text(stringResource(R.string.common_cancel))
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderScheduleDialog(
    showDayOfWeekPicker: Boolean,
    initialDayOfWeek: Int,
    initialHour: Int,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (dayOfWeek: Int, hour: Int, minute: Int) -> Unit
) {
    var selectedDay by remember { mutableIntStateOf(initialDayOfWeek) }
    val timeState = rememberTimePickerState(
        initialHour = initialHour,
        initialMinute = initialMinute,
        is24Hour = true
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(stringResource(R.string.settings_notif_pick_time)) },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (showDayOfWeekPicker) {
                    val shortDays = listOf(1 to "Pn", 2 to "Wt", 3 to "Śr", 4 to "Cz", 5 to "Pt", 6 to "Sb", 7 to "Nd")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        shortDays.forEach { (dow, label) ->
                            val isSelected = selectedDay == dow
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { selectedDay = dow },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                },
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    }
                                )
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
                TimeInput(state = timeState)
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(selectedDay, timeState.hour, timeState.minute) }) {
                Text(stringResource(R.string.common_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.common_cancel))
            }
        }
    )
}

private fun dayOfWeekPolishName(isoDay: Int): String = when (isoDay) {
    1 -> "Poniedziałek"
    2 -> "Wtorek"
    3 -> "Środa"
    4 -> "Czwartek"
    5 -> "Piątek"
    6 -> "Sobota"
    else -> "Niedziela"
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
    onCheckedChange: (Boolean) -> Unit,
    onRowClick: (() -> Unit)?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .then(if (onRowClick != null) Modifier.clickable(onClick = onRowClick) else Modifier)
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