package com.nebulatech.lumi.profile

import android.app.Activity
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nebulatech.lumi.R
import com.nebulatech.lumi.analytics.AnalyticsConstants
import com.nebulatech.lumi.analytics.LocalAnalyticsTracker
import com.nebulatech.lumi.core.AppPreferences
import com.nebulatech.lumi.core.ObserveAsEvents
import com.nebulatech.lumi.data.model.PrimaryGoal
import com.nebulatech.lumi.home.components.HomeTab
import com.nebulatech.lumi.home.components.LumiBottomNavigationBar
import com.nebulatech.lumi.notifications.LumiNotificationScheduler
import com.nebulatech.lumi.profile.components.AppSettingsCard
import com.nebulatech.lumi.profile.components.CycleHistoryEditorBottomSheet
import com.nebulatech.lumi.profile.components.DataPrivacyBottomSheet
import com.nebulatech.lumi.profile.components.EditHealthProfileBottomSheet
import com.nebulatech.lumi.profile.components.HealthProfileCard
import com.nebulatech.lumi.profile.components.HelpCenterBottomSheet
import com.nebulatech.lumi.profile.components.HeroUserCard
import com.nebulatech.lumi.profile.components.SupportAndLogoutCard
import com.nebulatech.lumi.profile.components.TermsOfServiceBottomSheet
import com.nebulatech.lumi.security.BiometricAuthManager
import com.nebulatech.lumi.ui.theme.LiterataFontFamily
import com.nebulatech.lumi.ui.theme.LumiTheme
import com.nebulatech.lumi.ui.theme.LumiThemeDefaults
import com.nebulatech.lumi.ui.theme.ManropeFontFamily
import org.koin.androidx.compose.koinViewModel
import java.io.File
import java.time.LocalDate

@Composable
fun ProfileTopBar(modifier: Modifier = Modifier, onNotificationClick: () -> Unit = {}) {
    val c = LumiThemeDefaults.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.profile_title),
            fontFamily = LiterataFontFamily,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = c.primary,
        )

        IconButton(onClick = onNotificationClick) {
            Icon(
                imageVector = Icons.Outlined.Notifications,
                contentDescription = stringResource(R.string.notifications_desc),
                tint = c.textStrong,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

@Composable
fun ProfileScreen(
    modifier: Modifier = Modifier,
    onTabSelected: (HomeTab) -> Unit = {},
    onNotificationClick: () -> Unit = {},
) {
    val c = LumiThemeDefaults.colors
    val context = LocalContext.current
    val profileVm: ProfileViewModel = koinViewModel()
    val state by profileVm.state.collectAsStateWithLifecycle()
    val themeMode by AppPreferences.themeModeFlow.collectAsStateWithLifecycle()
    val tracker = LocalAnalyticsTracker.current

    var showEditSheet by remember { mutableStateOf(false) }
    var showCycleHistorySheet by remember { mutableStateOf(false) }
    var showPrivacySheet by remember { mutableStateOf(false) }
    var showHelpSheet by remember { mutableStateOf(false) }
    var showTermsSheet by remember { mutableStateOf(false) }
    var showContactDevSheet by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }

    var pendingBackupBytes by remember { mutableStateOf<ByteArray?>(null) }
    var pendingRestoreBytes by remember { mutableStateOf<ByteArray?>(null) }

    val saveBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { uri ->
        val bytes = pendingBackupBytes
        pendingBackupBytes = null
        if (uri != null && bytes != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(bytes)
                }
            }.onSuccess {
                Toast.makeText(context, "Encrypted backup saved", Toast.LENGTH_SHORT).show()
            }.onFailure { err ->
                Toast.makeText(context, "Failed to save backup: ${err.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    val openBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }.onSuccess { bytes ->
                if (bytes != null && bytes.isNotEmpty()) {
                    pendingRestoreBytes = bytes
                } else {
                    Toast.makeText(context, "Selected backup file is empty", Toast.LENGTH_SHORT).show()
                }
            }.onFailure { err ->
                Toast.makeText(context, "Unable to read file: ${err.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    ObserveAsEvents(profileVm.events) { event ->
        when (event) {
            ProfileEvent.NavigateToSignIn -> Unit

            is ProfileEvent.ShareCsvExport -> {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/csv"
                    putExtra(Intent.EXTRA_SUBJECT, "Lumi Health & Cycle Summary")
                    putExtra(Intent.EXTRA_TEXT, event.csvContent)
                }
                context.startActivity(Intent.createChooser(intent, "Export Lumi Health Summary"))
            }

            is ProfileEvent.SharePdfReport -> {
                runCatching {
                    val file = File(event.pdfPath)
                    val uri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        file,
                    )
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "application/pdf"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        putExtra(Intent.EXTRA_SUBJECT, "Lumi Clinical Cycle Report")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(intent, "Share Lumi PDF Report"))
                }.onFailure { err ->
                    Toast.makeText(context, "Could not share PDF: ${err.message}", Toast.LENGTH_LONG).show()
                }
            }

            is ProfileEvent.WriteEncryptedBackup -> {
                pendingBackupBytes = event.bytes
                saveBackupLauncher.launch("lumi-backup-${LocalDate.now()}.lumi")
            }

            ProfileEvent.BackupRestored -> {
                LumiNotificationScheduler.scheduleAllReminders(context)
                Toast.makeText(context, "Backup restored successfully", Toast.LENGTH_LONG).show()
            }

            is ProfileEvent.BackupError -> {
                Toast.makeText(context, event.message, Toast.LENGTH_LONG).show()
            }

            ProfileEvent.LoggedOutAndAppClosed -> {
                LumiNotificationScheduler.cancelAllReminders(context)
                (context as? Activity)?.finishAffinity()
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = { ProfileTopBar(onNotificationClick = onNotificationClick) },
        bottomBar = {
            LumiBottomNavigationBar(
                selectedTab = HomeTab.PROFILE,
                onTabSelected = onTabSelected,
            )
        },
        containerColor = c.background,
    ) { innerPadding ->
        if (state.isLoading) {
            com.nebulatech.lumi.profile.components.ProfileScreenSkeleton(
                modifier = Modifier.padding(innerPadding),
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // 1. Hero User Banner Card
                HeroUserCard(
                    userName = state.userName.ifBlank { "Lumi User" },
                    trackingDuration = state.trackingDuration.ifBlank { "Tracking with Lumi" },
                )

                // 2. Health Profile Card (Editable + Cycle History)
                HealthProfileCard(
                    cycleLengthDays = state.cycleLength,
                    periodDurationDays = state.periodDuration,
                    primaryGoal = state.primaryGoal.toDisplayName(),
                    onEditClick = {
                        tracker.trackButtonClick("btn_edit_health_profile", AnalyticsConstants.Screens.PROFILE)
                        showEditSheet = true
                    },
                    onManageCyclesClick = {
                        tracker.trackButtonClick("btn_manage_cycle_history", AnalyticsConstants.Screens.PROFILE)
                        showCycleHistorySheet = true
                    },
                )

                // 3. App Settings Card (Theme, Reminders with custom times, Biometric, Privacy)
                AppSettingsCard(
                    themeMode = themeMode,
                    onThemeModeChange = { mode ->
                        AppPreferences.setThemeMode(context, mode)
                    },
                    notificationsEnabled = state.notificationsEnabled,
                    notifDailyLog = state.notifDailyLog,
                    notifMorningBbt = state.notifMorningBbt,
                    notifPeriodAlerts = state.notifPeriodAlerts,
                    notifFertilityAlerts = state.notifFertilityAlerts,
                    notifPhaseInsights = state.notifPhaseInsights,
                    reminderTimes = state.reminderTimes,
                    onNotificationsToggle = { enabled ->
                        tracker.trackButtonClick(
                            buttonName = AnalyticsConstants.Buttons.TOGGLE_NOTIFICATIONS,
                            screenName = AnalyticsConstants.Screens.PROFILE,
                            extraParams = mapOf("enabled" to enabled),
                        )
                        if (enabled) {
                            LumiNotificationScheduler.scheduleAllReminders(context)
                        } else {
                            LumiNotificationScheduler.cancelAllReminders(context)
                        }
                        profileVm.onAction(ProfileAction.UpdateNotifications(enabled))
                    },
                    onGranularToggle = { type, enabled ->
                        tracker.trackButtonClick(
                            buttonName = "btn_toggle_granular_notif_${type.lowercase()}",
                            screenName = AnalyticsConstants.Screens.PROFILE,
                            extraParams = mapOf("type" to type, "enabled" to enabled),
                        )
                        profileVm.onAction(ProfileAction.ToggleNotificationSetting(type, enabled))
                    },
                    onReminderTimeChange = { type, hour, minute ->
                        profileVm.onAction(ProfileAction.UpdateNotificationTime(type, hour, minute))
                        LumiNotificationScheduler.scheduleAllReminders(context)
                    },
                    onPrivacyClick = {
                        tracker.trackButtonClick("btn_privacy_settings", AnalyticsConstants.Screens.PROFILE)
                        showPrivacySheet = true
                    },
                )

                // 4. Support & Log Out Card
                SupportAndLogoutCard(
                    onHelpClick = {
                        tracker.trackButtonClick("btn_help_center", AnalyticsConstants.Screens.PROFILE)
                        showHelpSheet = true
                    },
                    onTermsClick = {
                        tracker.trackButtonClick("btn_terms_of_service", AnalyticsConstants.Screens.PROFILE)
                        showTermsSheet = true
                    },
                    onContactDevClick = {
                        tracker.trackButtonClick("btn_contact_dev", AnalyticsConstants.Screens.PROFILE)
                        showContactDevSheet = true
                    },
                    onLogoutClick = {
                        tracker.trackButtonClick(AnalyticsConstants.Buttons.LOGOUT, AnalyticsConstants.Screens.PROFILE)
                        showLogoutDialog = true
                    },
                )

                // 5. Developer Support Lottie & Precision Tag Footer
                com.nebulatech.lumi.profile.components.DeveloperSupportFooter()

                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        // Edit Health Profile Bottom Sheet Modal
        if (showEditSheet) {
            EditHealthProfileBottomSheet(
                initialName = state.userName,
                initialAge = state.age,
                initialWeight = state.weight,
                initialWeightUnit = state.weightUnit,
                initialHealthConditions = state.healthConditions,
                initialTempUnit = state.preferredTempUnit,
                initialCycleLength = state.cycleLength,
                initialPeriodDuration = state.periodDuration,
                initialPrimaryGoal = state.primaryGoal.toDisplayName(),
                onDismissRequest = { showEditSheet = false },
                onSave = { name, age, weight, weightUnit, conditions, tempUnit, newLength, newDuration, newGoal ->
                    AppPreferences.setTemperatureUnit(context, tempUnit)
                    profileVm.onAction(
                        ProfileAction.UpdateHealthProfile(
                            cycleLength = newLength,
                            periodDuration = newDuration,
                            primaryGoal = newGoal.toPrimaryGoal(),
                            userName = name,
                            age = age,
                            weight = weight,
                            weightUnit = weightUnit,
                            healthConditions = conditions,
                        ),
                    )
                    showEditSheet = false
                },
            )
        }

        // Cycle History Editor Bottom Sheet
        if (showCycleHistorySheet) {
            CycleHistoryEditorBottomSheet(
                cycles = state.cycles,
                onDismissRequest = { showCycleHistorySheet = false },
                onUpdateCycle = { updated ->
                    profileVm.onAction(ProfileAction.UpdateCycle(updated))
                },
                onDeleteCycle = { cycleId ->
                    profileVm.onAction(ProfileAction.DeleteCycle(cycleId))
                },
            )
        }

        // Data Privacy & Export Bottom Sheet Modal
        if (showPrivacySheet) {
            DataPrivacyBottomSheet(
                onDismissRequest = { showPrivacySheet = false },
                onExportCsv = {
                    profileVm.onAction(ProfileAction.ExportHealthSummaryCsv)
                },
                onExportPdf = {
                    profileVm.onAction(ProfileAction.ExportClinicalPdf)
                },
                onCreateBackup = { passphrase ->
                    profileVm.onAction(ProfileAction.CreateEncryptedBackup(passphrase))
                },
                onRestoreBackupRequest = {
                    openBackupLauncher.launch(arrayOf("*/*"))
                },
                onDeleteAllData = {
                    LumiNotificationScheduler.cancelAllReminders(context)
                    BiometricAuthManager.setBiometricEnabled(context, false)
                    profileVm.onAction(ProfileAction.LogoutAndClearData)
                },
            )
        }

        // Restore Backup Passphrase Prompt
        pendingRestoreBytes?.let { bytes ->
            var passphrase by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { pendingRestoreBytes = null },
                containerColor = c.cardSurface,
                shape = RoundedCornerShape(24.dp),
                title = {
                    Text(
                        text = "Restore Encrypted Backup",
                        fontFamily = LiterataFontFamily,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = c.primary,
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Enter the passphrase used when creating this .lumi backup. Restoring replaces your current local records.",
                            fontFamily = ManropeFontFamily,
                            fontSize = 12.sp,
                            color = c.textMuted,
                        )
                        OutlinedTextField(
                            value = passphrase,
                            onValueChange = { passphrase = it },
                            label = { Text("Passphrase") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = c.primary,
                                unfocusedBorderColor = c.borderSoft,
                                focusedTextColor = c.textPrimary,
                                unfocusedTextColor = c.textPrimary,
                            ),
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (passphrase.isNotEmpty()) {
                                pendingRestoreBytes = null
                                profileVm.onAction(ProfileAction.RestoreEncryptedBackup(bytes, passphrase))
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = c.primary),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text("Restore", color = Color.White, fontFamily = ManropeFontFamily, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    OutlinedButton(
                        onClick = { pendingRestoreBytes = null },
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text(stringResource(R.string.cancel_button), fontFamily = ManropeFontFamily, color = c.textPrimary)
                    }
                },
            )
        }

        // Help Center Bottom Sheet Modal
        if (showHelpSheet) {
            HelpCenterBottomSheet(
                onDismissRequest = { showHelpSheet = false },
            )
        }

        // Terms of Service Bottom Sheet Modal
        if (showTermsSheet) {
            TermsOfServiceBottomSheet(
                onDismissRequest = { showTermsSheet = false },
            )
        }

        // Contact Developer Bottom Sheet Modal
        if (showContactDevSheet) {
            com.nebulatech.lumi.profile.components.ContactDeveloperBottomSheet(
                onDismissRequest = { showContactDevSheet = false },
            )
        }

        // Log Out Confirmation Custom Modal Dialog
        if (showLogoutDialog) {
            Dialog(
                onDismissRequest = { showLogoutDialog = false },
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = c.cardSurface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(c.roseTintLight),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Logout,
                                contentDescription = null,
                                tint = c.primary,
                                modifier = Modifier.size(26.dp),
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = stringResource(R.string.logout_dialog_title),
                            fontFamily = LiterataFontFamily,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = c.primary,
                            textAlign = TextAlign.Center,
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = stringResource(R.string.logout_dialog_message),
                            fontFamily = ManropeFontFamily,
                            fontSize = 13.sp,
                            lineHeight = 20.sp,
                            color = c.textMuted,
                            textAlign = TextAlign.Center,
                        )

                        Spacer(modifier = Modifier.height(24.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedButton(
                                onClick = { showLogoutDialog = false },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, c.outlineVariant),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = c.textSecondary),
                            ) {
                                Text(
                                    text = stringResource(R.string.cancel_button),
                                    fontFamily = ManropeFontFamily,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }

                            Button(
                                onClick = {
                                    showLogoutDialog = false
                                    LumiNotificationScheduler.cancelAllReminders(context)
                                    BiometricAuthManager.setBiometricEnabled(context, false)
                                    profileVm.onAction(ProfileAction.LogoutAndClearData)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = c.primary),
                            ) {
                                Text(
                                    text = stringResource(R.string.logout_button),
                                    fontFamily = ManropeFontFamily,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun PrimaryGoal.toDisplayName(): String =
    when (this) {
        PrimaryGoal.TRACK_CYCLE -> "Track Cycles"
        PrimaryGoal.UNDERSTAND_SYMPTOMS -> "Understand Symptoms"
        PrimaryGoal.OPTIMIZE_FERTILITY -> "Optimize Fertility"
        PrimaryGoal.AVOID_PREGNANCY -> "Avoid Pregnancy"
    }

private fun String.toPrimaryGoal(): PrimaryGoal =
    when (this) {
        "Track Cycles" -> PrimaryGoal.TRACK_CYCLE
        "Understand Symptoms" -> PrimaryGoal.UNDERSTAND_SYMPTOMS
        "Optimize Fertility" -> PrimaryGoal.OPTIMIZE_FERTILITY
        "Avoid Pregnancy" -> PrimaryGoal.AVOID_PREGNANCY
        else -> PrimaryGoal.TRACK_CYCLE
    }

@Preview(showBackground = true)
@Composable
private fun ProfileScreenPreview() {
    LumiTheme {
        ProfileScreen()
    }
}
