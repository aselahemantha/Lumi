package com.nebulatech.lumi.profile

import android.app.Activity
import android.content.Intent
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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nebulatech.lumi.R
import com.nebulatech.lumi.analytics.AnalyticsConstants
import com.nebulatech.lumi.analytics.LocalAnalyticsTracker
import com.nebulatech.lumi.analytics.TrackScreenView
import com.nebulatech.lumi.core.ObserveAsEvents
import com.nebulatech.lumi.data.model.PrimaryGoal
import com.nebulatech.lumi.home.components.HomeTab
import com.nebulatech.lumi.home.components.LumiBottomNavigationBar
import com.nebulatech.lumi.notifications.LumiNotificationScheduler
import com.nebulatech.lumi.profile.components.AppSettingsCard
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
import com.nebulatech.lumi.ui.theme.ManropeFontFamily
import com.nebulatech.lumi.ui.theme.Primary
import org.koin.androidx.compose.koinViewModel
import com.nebulatech.lumi.ui.theme.Background
import com.nebulatech.lumi.ui.theme.OutlineVariant
import com.nebulatech.lumi.ui.theme.RoseTintLight
import com.nebulatech.lumi.ui.theme.TextMuted
import com.nebulatech.lumi.ui.theme.TextSecondary
import com.nebulatech.lumi.ui.theme.TextStrong

@Composable
fun ProfileTopBar(modifier: Modifier = Modifier, onNotificationClick: () -> Unit = {}) {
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
            color = Primary,
        )

        IconButton(onClick = onNotificationClick) {
            Icon(
                imageVector = Icons.Outlined.Notifications,
                contentDescription = stringResource(R.string.notifications_desc),
                tint = TextStrong,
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
    val context = LocalContext.current
    val profileVm: ProfileViewModel = koinViewModel()
    val state by profileVm.state.collectAsStateWithLifecycle()
    val tracker = LocalAnalyticsTracker.current

    TrackScreenView(AnalyticsConstants.Screens.PROFILE)

    var showEditSheet by remember { mutableStateOf(false) }
    var showPrivacySheet by remember { mutableStateOf(false) }
    var showHelpSheet by remember { mutableStateOf(false) }
    var showTermsSheet by remember { mutableStateOf(false) }
    var showContactDevSheet by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }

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
        containerColor = Background,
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

                // 2. Health Profile Card (Editable)
                HealthProfileCard(
                    cycleLengthDays = state.cycleLength,
                    periodDurationDays = state.periodDuration,
                    primaryGoal = state.primaryGoal.toDisplayName(),
                    onEditClick = {
                        tracker.trackButtonClick("btn_edit_health_profile", AnalyticsConstants.Screens.PROFILE)
                        showEditSheet = true
                    },
                )

                // 3. App Settings Card (with expanding reminder manager & privacy sheet)
                AppSettingsCard(
                    notificationsEnabled = state.notificationsEnabled,
                    notifDailyLog = state.notifDailyLog,
                    notifMorningBbt = state.notifMorningBbt,
                    notifPeriodAlerts = state.notifPeriodAlerts,
                    notifFertilityAlerts = state.notifFertilityAlerts,
                    notifPhaseInsights = state.notifPhaseInsights,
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
                initialCycleLength = state.cycleLength,
                initialPeriodDuration = state.periodDuration,
                initialPrimaryGoal = state.primaryGoal.toDisplayName(),
                onDismissRequest = { showEditSheet = false },
                onSave = { newLength, newDuration, newGoal ->
                    profileVm.onAction(
                        ProfileAction.UpdateHealthProfile(
                            cycleLength = newLength,
                            periodDuration = newDuration,
                            primaryGoal = newGoal.toPrimaryGoal(),
                        ),
                    )
                    showEditSheet = false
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
                onDeleteAllData = {
                    LumiNotificationScheduler.cancelAllReminders(context)
                    BiometricAuthManager.setBiometricEnabled(context, false)
                    profileVm.onAction(ProfileAction.LogoutAndClearData)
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
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        // Top Icon Badge
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(RoseTintLight),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Logout,
                                contentDescription = null,
                                tint = Primary,
                                modifier = Modifier.size(26.dp),
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Title
                        Text(
                            text = stringResource(R.string.logout_dialog_title),
                            fontFamily = LiterataFontFamily,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = Primary,
                            textAlign = TextAlign.Center,
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Message
                        Text(
                            text = stringResource(R.string.logout_dialog_message),
                            fontFamily = ManropeFontFamily,
                            fontSize = 13.sp,
                            lineHeight = 20.sp,
                            color = TextMuted,
                            textAlign = TextAlign.Center,
                        )

                        Spacer(modifier = Modifier.height(24.dp))

                        // Action Buttons Row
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
                                border = BorderStroke(1.dp, OutlineVariant),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary),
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
                                colors = ButtonDefaults.buttonColors(containerColor = Primary),
                            ) {
                                Text(
                                    text = stringResource(R.string.logout_button),
                                    fontFamily = ManropeFontFamily,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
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
