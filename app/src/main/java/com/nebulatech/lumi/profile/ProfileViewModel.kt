package com.nebulatech.lumi.profile

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nebulatech.lumi.core.AppPreferences
import com.nebulatech.lumi.core.domain.Result
import com.nebulatech.lumi.data.backup.LumiBackupManager
import com.nebulatech.lumi.data.export.HealthExportFormatter
import com.nebulatech.lumi.data.export.PdfReportGenerator
import com.nebulatech.lumi.data.local.database.LumiDatabase
import com.nebulatech.lumi.data.model.CycleDefaults
import com.nebulatech.lumi.data.model.PrimaryGoal
import com.nebulatech.lumi.data.model.UserProfile
import com.nebulatech.lumi.data.model.WeightUnit
import com.nebulatech.lumi.data.repository.BbtRepository
import com.nebulatech.lumi.data.repository.CycleRepository
import com.nebulatech.lumi.data.repository.DailyLogRepository
import com.nebulatech.lumi.data.repository.LhTestRepository
import com.nebulatech.lumi.data.repository.NotificationRepository
import com.nebulatech.lumi.data.repository.RoomUserRepository
import com.nebulatech.lumi.data.repository.UserRepository
import com.nebulatech.lumi.notifications.LumiNotificationScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.UUID

class ProfileViewModel(
    private val userRepository: UserRepository,
    private val notificationRepository: NotificationRepository,
    private val cycleRepository: CycleRepository,
    private val dailyLogRepository: DailyLogRepository,
    private val bbtRepository: BbtRepository,
    private val lhTestRepository: LhTestRepository,
    private val database: LumiDatabase? = null,
    private val appContext: Context? = null,
) : ViewModel() {

    private val userId = RoomUserRepository.DEFAULT_LOCAL_USER_ID

    private val _events = Channel<ProfileEvent>()
    val events = _events.receiveAsFlow()

    val state: StateFlow<ProfileState> = combine(
        userRepository.getCurrentUser(),
        userRepository.getUserProfileFlow(userId),
        notificationRepository.getSettingsFlow(userId),
        cycleRepository.getAllCycles(userId),
        AppPreferences.temperatureUnitFlow,
    ) { user, profile, settings, cycles, tempUnit ->
        if (user == null) return@combine ProfileState(isLoading = false)

        val settingsMap = settings.associate { it.reminderType to it.isEnabled }
        val masterEnabled = profile?.notificationsEnabled ?: true
        val timesMap = listOf("DAILY_LOG", "BBT_REMINDER", "PERIOD_START", "FERTILE_WINDOW", "PHASE_INSIGHT")
            .associateWith { type ->
                val entity = settings.firstOrNull { it.reminderType == type }
                val (defH, defM) = LumiNotificationScheduler.defaultTimeForType(type)
                (entity?.reminderHour ?: defH) to (entity?.reminderMinute ?: defM)
            }

        ProfileState(
            isLoading = false,
            userName = user.name,
            userEmail = user.email,
            isPremium = user.isPremium,
            memberSince = user.memberSince,
            trackingDuration = computeTrackingDuration(user.memberSince),
            cycleLength = profile?.cycleLength ?: CycleDefaults.DEFAULT_CYCLE_LENGTH,
            periodDuration = profile?.periodDuration ?: CycleDefaults.DEFAULT_PERIOD_DURATION,
            primaryGoal = profile?.primaryGoal ?: PrimaryGoal.TRACK_CYCLE,
            age = profile?.age,
            weight = profile?.weight,
            weightUnit = profile?.weightUnit ?: WeightUnit.KG,
            preferredTempUnit = tempUnit,
            healthConditions = profile?.healthConditions ?: emptyList(),
            cycles = cycles,
            notificationsEnabled = masterEnabled,
            notifDailyLog = settingsMap["DAILY_LOG"] ?: false,
            notifMorningBbt = settingsMap["BBT_REMINDER"] ?: false,
            notifPeriodAlerts = settingsMap["PERIOD_START"] ?: masterEnabled,
            notifFertilityAlerts = settingsMap["FERTILE_WINDOW"] ?: masterEnabled,
            notifPhaseInsights = settingsMap["PHASE_INSIGHT"] ?: false,
            reminderTimes = timesMap,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProfileState(),
    )

    fun onAction(action: ProfileAction) {
        when (action) {
            ProfileAction.LoadProfile -> Unit

            is ProfileAction.UpdateHealthProfile -> {
                viewModelScope.launch {
                    action.userName?.trim()?.takeIf { it.isNotEmpty() }?.let { newName ->
                        userRepository.updateUserName(userId, newName)
                    }
                    val currentProfileResult = userRepository.getUserProfile(userId)
                    val currentProfile = (currentProfileResult as? Result.Success)?.data
                    val now = Instant.now().toString()
                    val updated = (
                        currentProfile ?: UserProfile(
                            id = UUID.randomUUID().toString(),
                            userId = userId,
                            cycleLength = action.cycleLength,
                            periodDuration = action.periodDuration,
                            primaryGoal = action.primaryGoal,
                            notificationsEnabled = true,
                            trackingStartedDate = now,
                            healthConditions = emptyList(),
                            updatedAt = now,
                        )
                        ).copy(
                        age = action.age ?: currentProfile?.age,
                        weight = action.weight ?: currentProfile?.weight,
                        weightUnit = action.weightUnit,
                        healthConditions = action.healthConditions ?: currentProfile?.healthConditions.orEmpty(),
                        cycleLength = action.cycleLength,
                        periodDuration = action.periodDuration,
                        primaryGoal = action.primaryGoal,
                        updatedAt = now,
                    )
                    userRepository.saveUserProfile(updated)
                    cycleRepository.syncBaselineWithProfile(
                        userId = userId,
                        cycleLength = action.cycleLength,
                        periodDuration = action.periodDuration,
                    )
                }
            }

            is ProfileAction.UpdateCycle -> {
                viewModelScope.launch {
                    cycleRepository.updateCycle(action.cycle)
                }
            }

            is ProfileAction.DeleteCycle -> {
                viewModelScope.launch {
                    cycleRepository.deleteCycle(userId, action.cycleId)
                }
            }

            is ProfileAction.UpdateNotifications -> {
                viewModelScope.launch {
                    val currentProfileResult = userRepository.getUserProfile(userId)
                    val currentProfile = (currentProfileResult as? Result.Success)?.data
                    val now = Instant.now().toString()
                    val updated = (
                        currentProfile ?: UserProfile(
                            id = UUID.randomUUID().toString(),
                            userId = userId,
                            cycleLength = CycleDefaults.DEFAULT_CYCLE_LENGTH,
                            periodDuration = CycleDefaults.DEFAULT_PERIOD_DURATION,
                            primaryGoal = PrimaryGoal.TRACK_CYCLE,
                            notificationsEnabled = action.enabled,
                            trackingStartedDate = now,
                            healthConditions = emptyList(),
                            updatedAt = now,
                        )
                        ).copy(
                        notificationsEnabled = action.enabled,
                        updatedAt = now,
                    )
                    userRepository.saveUserProfile(updated)
                    notificationRepository.toggleAllSettings(userId, action.enabled)
                }
            }

            is ProfileAction.ToggleNotificationSetting -> {
                viewModelScope.launch {
                    notificationRepository.updateSetting(userId, action.type, action.enabled)
                }
            }

            is ProfileAction.UpdateNotificationTime -> {
                viewModelScope.launch {
                    notificationRepository.updateSettingTime(userId, action.type, action.hour, action.minute)
                    appContext?.let { ctx ->
                        LumiNotificationScheduler.scheduleReminder(
                            context = ctx,
                            reminderType = action.type,
                            hour = action.hour,
                            minute = action.minute,
                        )
                    }
                }
            }

            ProfileAction.ExportHealthSummaryCsv -> {
                viewModelScope.launch(Dispatchers.IO) {
                    val user = userRepository.getCurrentUser().first()
                    val profile = userRepository.getUserProfileFlow(userId).first()
                    val cycles = cycleRepository.getAllCycles(userId).first()
                    val avgCycleLength = cycleRepository.getAverageCycleLength(userId).first()
                    val avgPeriodLength = cycleRepository.getAveragePeriodLength(userId).first()

                    val today = LocalDate.now()
                    val earliestCycleDate = cycles
                        .mapNotNull { runCatching { LocalDate.parse(it.startDate) }.getOrNull() }
                        .minOrNull()
                    val fromDate = earliestCycleDate ?: LocalDate.of(2000, 1, 1)
                    val toDate = today.plusDays(1)

                    val logs = dailyLogRepository.getLogsInRange(userId, fromDate, toDate).first()
                    val bbtReadings = bbtRepository.getBbtInRange(userId, fromDate, toDate).first()
                    val lhTests = lhTestRepository.getLhTestsInRange(userId, fromDate, toDate).first()

                    val csv = HealthExportFormatter.buildCsvSummary(
                        userName = user?.name,
                        profile = profile,
                        avgCycleLength = avgCycleLength,
                        avgPeriodLength = avgPeriodLength,
                        cycles = cycles,
                        logs = logs,
                        bbtReadings = bbtReadings,
                        lhTests = lhTests,
                        generatedDate = today,
                    )
                    _events.send(ProfileEvent.ShareCsvExport(csv))
                }
            }

            ProfileAction.ExportClinicalPdf -> {
                val ctx = appContext ?: return
                viewModelScope.launch(Dispatchers.IO) {
                    runCatching {
                        val user = userRepository.getCurrentUser().first()
                        val profile = userRepository.getUserProfileFlow(userId).first()
                        val cycles = cycleRepository.getAllCycles(userId).first()
                        val avgCycleLength = cycleRepository.getAverageCycleLength(userId).first()
                        val avgPeriodLength = cycleRepository.getAveragePeriodLength(userId).first()
                        val today = LocalDate.now()
                        val earliestCycleDate = cycles
                            .mapNotNull { runCatching { LocalDate.parse(it.startDate) }.getOrNull() }
                            .minOrNull()
                        val fromDate = earliestCycleDate ?: LocalDate.of(2000, 1, 1)
                        val toDate = today.plusDays(1)

                        val logs = dailyLogRepository.getLogsInRange(userId, fromDate, toDate).first()
                        val bbtReadings = bbtRepository.getBbtInRange(userId, fromDate, toDate).first()
                        val lhTests = lhTestRepository.getLhTestsInRange(userId, fromDate, toDate).first()

                        PdfReportGenerator.generateClinicalReport(
                            context = ctx,
                            userName = user?.name,
                            profile = profile,
                            avgCycleLength = avgCycleLength,
                            avgPeriodLength = avgPeriodLength,
                            preferredTempUnit = AppPreferences.temperatureUnitFlow.value,
                            cycles = cycles,
                            logs = logs,
                            bbtReadings = bbtReadings,
                            lhTests = lhTests,
                            generatedDate = today,
                        )
                    }.onSuccess { pdfFile ->
                        _events.send(ProfileEvent.SharePdfReport(pdfFile.absolutePath))
                    }.onFailure { err ->
                        _events.send(ProfileEvent.BackupError(err.message ?: "Failed to generate PDF report"))
                    }
                }
            }

            is ProfileAction.CreateEncryptedBackup -> {
                val db = database ?: return
                viewModelScope.launch(Dispatchers.IO) {
                    runCatching {
                        val payload = LumiBackupManager.snapshotFromDatabase(db, userId)
                        LumiBackupManager.encryptBackup(payload, action.passphrase)
                    }.onSuccess { bytes ->
                        _events.send(ProfileEvent.WriteEncryptedBackup(bytes))
                    }.onFailure { err ->
                        _events.send(ProfileEvent.BackupError(err.message ?: "Backup creation failed"))
                    }
                }
            }

            is ProfileAction.RestoreEncryptedBackup -> {
                val db = database ?: return
                viewModelScope.launch(Dispatchers.IO) {
                    runCatching {
                        val payload = LumiBackupManager.decryptBackup(action.bytes, action.passphrase)
                        LumiBackupManager.restoreToDatabase(db, payload)
                    }.onSuccess {
                        _events.send(ProfileEvent.BackupRestored)
                    }.onFailure { err ->
                        _events.send(ProfileEvent.BackupError(err.message ?: "Backup restore failed"))
                    }
                }
            }

            ProfileAction.LogoutAndClearData -> {
                viewModelScope.launch(Dispatchers.IO) {
                    userRepository.clearAllData()
                    _events.send(ProfileEvent.LoggedOutAndAppClosed)
                }
            }
        }
    }

    private fun computeTrackingDuration(memberSince: String): String =
        try {
            val start = Instant.parse(memberSince)
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
            val months = ChronoUnit.MONTHS.between(start, LocalDate.now()).toInt()
            when {
                months < 1 -> "Just started tracking"
                months == 1 -> "Tracking for 1 month"
                months < 12 -> "Tracking for $months months"
                months < 24 -> "Tracking for 1 year"
                else -> "Tracking for ${months / 12} years"
            }
        } catch (_: Exception) {
            "Tracking with Lumi"
        }
}
