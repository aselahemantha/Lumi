package com.nebulatech.lumi.profile

import com.nebulatech.lumi.data.model.Cycle
import com.nebulatech.lumi.data.model.HealthConditionType
import com.nebulatech.lumi.data.model.PrimaryGoal
import com.nebulatech.lumi.data.model.WeightUnit

data class ProfileState(
    val isLoading: Boolean = true,
    val userName: String = "",
    val userEmail: String? = null,
    val isPremium: Boolean = false,
    val memberSince: String = "",
    val trackingDuration: String = "",
    val cycleLength: Int = 28,
    val periodDuration: Int = 5,
    val primaryGoal: PrimaryGoal = PrimaryGoal.TRACK_CYCLE,
    val age: Int? = null,
    val weight: Double? = null,
    val weightUnit: WeightUnit = WeightUnit.KG,
    val preferredTempUnit: String = "F",
    val healthConditions: List<HealthConditionType> = emptyList(),
    val cycles: List<Cycle> = emptyList(),
    val notificationsEnabled: Boolean = true,
    val notifDailyLog: Boolean = true,
    val notifMorningBbt: Boolean = true,
    val notifPeriodAlerts: Boolean = true,
    val notifFertilityAlerts: Boolean = true,
    val notifPhaseInsights: Boolean = true,
    val reminderTimes: Map<String, Pair<Int, Int>> = mapOf(
        "DAILY_LOG" to (20 to 30),
        "BBT_REMINDER" to (7 to 0),
        "PERIOD_START" to (7 to 0),
        "FERTILE_WINDOW" to (11 to 0),
        "PHASE_INSIGHT" to (7 to 0),
    ),
)

sealed interface ProfileAction {
    data object LoadProfile : ProfileAction
    data class UpdateHealthProfile(
        val cycleLength: Int,
        val periodDuration: Int,
        val primaryGoal: PrimaryGoal,
        val userName: String? = null,
        val age: Int? = null,
        val weight: Double? = null,
        val weightUnit: WeightUnit = WeightUnit.KG,
        val healthConditions: List<HealthConditionType>? = null,
    ) : ProfileAction
    data class UpdateCycle(val cycle: Cycle) : ProfileAction
    data class DeleteCycle(val cycleId: String) : ProfileAction
    data class UpdateNotifications(val enabled: Boolean) : ProfileAction
    data class ToggleNotificationSetting(val type: String, val enabled: Boolean) : ProfileAction
    data class UpdateNotificationTime(val type: String, val hour: Int, val minute: Int) : ProfileAction
    data object ExportHealthSummaryCsv : ProfileAction
    data object ExportClinicalPdf : ProfileAction
    data class CreateEncryptedBackup(val passphrase: String) : ProfileAction
    data class RestoreEncryptedBackup(val bytes: ByteArray, val passphrase: String) : ProfileAction
    data object LogoutAndClearData : ProfileAction
}

sealed interface ProfileEvent {
    data object NavigateToSignIn : ProfileEvent
    data class ShareCsvExport(val csvContent: String) : ProfileEvent
    data class SharePdfReport(val pdfPath: String) : ProfileEvent
    data class WriteEncryptedBackup(val bytes: ByteArray) : ProfileEvent
    data object BackupRestored : ProfileEvent
    data class BackupError(val message: String) : ProfileEvent
    data object LoggedOutAndAppClosed : ProfileEvent
}
