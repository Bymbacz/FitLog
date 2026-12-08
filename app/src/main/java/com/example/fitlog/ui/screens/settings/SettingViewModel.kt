package com.example.fitlog.ui.screens.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.fitlog.data.backup.BackupManager
import com.example.fitlog.data.health.HealthConnectAvailability
import com.example.fitlog.data.health.HealthConnectManager
import com.example.fitlog.data.health.HealthSyncResult
import com.example.fitlog.data.notifications.ReminderScheduler
import com.example.fitlog.data.preferences.AppThemePreset
import com.example.fitlog.data.preferences.UserPreferences
import com.example.fitlog.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class HealthUiState(
    val availability: HealthConnectAvailability = HealthConnectAvailability.UNAVAILABLE,
    val hasPermissions: Boolean = false,
    val isSyncing: Boolean = false,
    val lastResult: HealthSyncResult? = null,
    val lastError: String? = null
)

class SettingsViewModel(
    private val prefsRepository: UserPreferencesRepository,
    val healthConnectManager: HealthConnectManager,
    private val reminderScheduler: ReminderScheduler,
    private val backupManager: BackupManager,
    private val onClearAllData: suspend () -> Unit
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = prefsRepository.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = UserPreferences()
        )

    private val _healthState = MutableStateFlow(
        HealthUiState(availability = healthConnectManager.checkAvailability())
    )
    val healthState: StateFlow<HealthUiState> = _healthState.asStateFlow()

    private val _backupStatusMessage = MutableStateFlow<String?>(null)
    val backupStatusMessage: StateFlow<String?> = _backupStatusMessage.asStateFlow()

    init {
        refreshHealthPermissions()
    }

    fun refreshHealthPermissions(syncIfGranted: Boolean = false) {
        viewModelScope.launch {
            val availability = healthConnectManager.checkAvailability()
            val granted = healthConnectManager.hasAllPermissions()
            _healthState.update { it.copy(availability = availability, hasPermissions = granted) }
            if (granted && syncIfGranted) {
                healthConnectManager.scheduleBackgroundSync(preferences.value.autoHealthSyncEnabled)
                syncHealthConnectNow()
            }
        }
    }

    fun toggleAutoHealthSync(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.updateAutoHealthSync(enabled)
            healthConnectManager.scheduleBackgroundSync(enabled)
        }
    }

    fun syncHealthConnectNow() {
        viewModelScope.launch {
            _healthState.update { it.copy(isSyncing = true, lastError = null, lastResult = null) }
            val result = healthConnectManager.syncLastDays(days = 14)
            _healthState.update { current ->
                result.fold(
                    onSuccess = { res -> current.copy(isSyncing = false, lastResult = res) },
                    onFailure = { err -> current.copy(isSyncing = false, lastError = err.message ?: "Error") }
                )
            }
        }
    }

    fun selectTheme(preset: AppThemePreset) {
        viewModelScope.launch { prefsRepository.updateThemePreset(preset) }
    }

    fun saveGoals(
        kcal: Int,
        proteinG: Int,
        carbsG: Int,
        fatG: Int,
        waterMl: Int,
        stepsGoal: Int,
        weeklyWorkoutGoal: Int,
        poolLengthM: Int
    ) {
        viewModelScope.launch {
            prefsRepository.updateGoals(
                kcal = kcal,
                proteinG = proteinG,
                carbsG = carbsG,
                fatG = fatG,
                waterMl = waterMl,
                stepsGoal = stepsGoal,
                weeklyWorkoutGoal = weeklyWorkoutGoal,
                poolLengthM = poolLengthM
            )
        }
    }

    fun updateReminders(weekly: Boolean, monthly: Boolean, daily: Boolean) {
        viewModelScope.launch {
            prefsRepository.updateReminders(weekly, monthly, daily)
            val updated = prefsRepository.preferencesFlow.first()
            reminderScheduler.syncSchedules(updated)
        }
    }

    fun updateWeeklySchedule(dayOfWeek: Int, hour: Int, minute: Int) {
        viewModelScope.launch {
            prefsRepository.updateWeeklyReminderSchedule(dayOfWeek, hour, minute)
            val updated = prefsRepository.preferencesFlow.first()
            reminderScheduler.syncSchedules(updated)
        }
    }

    fun updateMonthlySchedule(hour: Int, minute: Int) {
        viewModelScope.launch {
            prefsRepository.updateMonthlyReminderSchedule(hour, minute)
            val updated = prefsRepository.preferencesFlow.first()
            reminderScheduler.syncSchedules(updated)
        }
    }

    fun updateDailySchedule(hour: Int, minute: Int) {
        viewModelScope.launch {
            prefsRepository.updateDailyReminderSchedule(hour, minute)
            val updated = prefsRepository.preferencesFlow.first()
            reminderScheduler.syncSchedules(updated)
        }
    }

    fun exportBackup(uri: Uri, successMsg: String, errorPrefix: String) {
        viewModelScope.launch {
            val res = backupManager.exportToUri(uri)
            _backupStatusMessage.value = res.fold(
                onSuccess = { successMsg },
                onFailure = { "$errorPrefix ${it.message ?: ""}" }
            )
        }
    }

    fun importBackup(uri: Uri, successMsg: String, errorPrefix: String) {
        viewModelScope.launch {
            val res = backupManager.importFromUri(uri)
            _backupStatusMessage.value = res.fold(
                onSuccess = { successMsg },
                onFailure = { "$errorPrefix ${it.message ?: ""}" }
            )
        }
    }

    fun clearAllData() {
        viewModelScope.launch { onClearAllData() }
    }

    fun replayOnboarding() {
        viewModelScope.launch { prefsRepository.resetOnboarding() }
    }

    companion object {
        fun factory(
            prefsRepository: UserPreferencesRepository,
            healthConnectManager: HealthConnectManager,
            reminderScheduler: ReminderScheduler,
            backupManager: BackupManager,
            onClearAllData: suspend () -> Unit
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return SettingsViewModel(
                    prefsRepository,
                    healthConnectManager,
                    reminderScheduler,
                    backupManager,
                    onClearAllData
                ) as T
            }
        }
    }
}