package com.nebulatech.lumi.profile.components

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.nebulatech.lumi.R
import com.nebulatech.lumi.core.ThemeMode
import com.nebulatech.lumi.security.BiometricAuthManager
import com.nebulatech.lumi.ui.theme.LiterataFontFamily
import com.nebulatech.lumi.ui.theme.LumiThemeDefaults
import com.nebulatech.lumi.ui.theme.ManropeFontFamily
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val TimeBadgeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault())

private fun formatReminderTime(pair: Pair<Int, Int>?): String {
    val (h, m) = pair ?: (7 to 0)
    return LocalTime.of(h.coerceIn(0, 23), m.coerceIn(0, 59)).format(TimeBadgeFormatter)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppSettingsCard(
    modifier: Modifier = Modifier,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    onThemeModeChange: (ThemeMode) -> Unit = {},
    notificationsEnabled: Boolean = true,
    notifDailyLog: Boolean = true,
    notifMorningBbt: Boolean = true,
    notifPeriodAlerts: Boolean = true,
    notifFertilityAlerts: Boolean = true,
    notifPhaseInsights: Boolean = true,
    reminderTimes: Map<String, Pair<Int, Int>> = emptyMap(),
    onNotificationsToggle: (Boolean) -> Unit = {},
    onGranularToggle: (type: String, enabled: Boolean) -> Unit = { _, _ -> },
    onReminderTimeChange: (type: String, hour: Int, minute: Int) -> Unit = { _, _, _ -> },
    onPrivacyClick: () -> Unit = {},
) {
    val c = LumiThemeDefaults.colors
    val context = LocalContext.current

    var isNotificationsExpanded by remember { mutableStateOf(false) }
    var isBiometricLockOn by remember {
        mutableStateOf(BiometricAuthManager.isBiometricEnabled(context))
    }
    var editingTimeTarget by remember { mutableStateOf<Pair<String, String>?>(null) }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = c.cardSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
        ) {
            Text(
                text = stringResource(R.string.app_settings_title),
                fontFamily = LiterataFontFamily,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = c.primary,
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 1. Appearance (System / Light / Dark OLED)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = Icons.Outlined.DarkMode,
                    contentDescription = null,
                    tint = c.textStrong,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column {
                    Text(
                        text = "Appearance",
                        fontFamily = ManropeFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = c.textPrimary,
                    )
                    Text(
                        text = "Choose system, light, or OLED dark mode",
                        fontFamily = ManropeFontFamily,
                        fontSize = 12.sp,
                        color = c.textSubtle,
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    ThemeMode.SYSTEM to "System",
                    ThemeMode.LIGHT to "Light",
                    ThemeMode.DARK to "Dark",
                ).forEach { (mode, label) ->
                    val isSelected = mode == themeMode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) c.primary else c.surfaceSoft)
                            .border(
                                BorderStroke(1.dp, if (isSelected) c.primary else c.borderSoft),
                                RoundedCornerShape(12.dp),
                            )
                            .clickable { onThemeModeChange(mode) }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            fontFamily = ManropeFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) Color.White else c.textPrimary,
                        )
                    }
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 14.dp),
                color = c.dividerSubtle,
            )

            // 2. Master Notifications Item with Expandable Trigger & Switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = notificationsEnabled) {
                            isNotificationsExpanded = !isNotificationsExpanded
                        }
                        .padding(vertical = 4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Notifications,
                        contentDescription = null,
                        tint = c.textStrong,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = stringResource(R.string.notifications_title),
                                fontFamily = ManropeFontFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = c.textPrimary,
                            )
                            if (notificationsEnabled) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = if (isNotificationsExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                    contentDescription = if (isNotificationsExpanded) "Collapse" else "Expand",
                                    tint = c.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        Text(
                            text = when {
                                !notificationsEnabled -> "All reminders paused"
                                isNotificationsExpanded -> "Tap any time badge to customize"
                                else -> "Tap to customize 5 reminders & times"
                            },
                            fontFamily = ManropeFontFamily,
                            fontSize = 12.sp,
                            color = if (notificationsEnabled) c.primary else c.textSubtle,
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Switch(
                    checked = notificationsEnabled,
                    onCheckedChange = { enabled ->
                        if (!enabled) isNotificationsExpanded = false
                        onNotificationsToggle(enabled)
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = c.primary,
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = c.outlineVariant,
                    ),
                )
            }

            // Expandable Granular Reminders Sub-section
            AnimatedVisibility(
                visible = notificationsEnabled && isNotificationsExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 14.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(c.surfaceWarm)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    NotificationSubToggleRow(
                        title = "Daily Log Reflection",
                        timeBadge = formatReminderTime(reminderTimes["DAILY_LOG"] ?: (20 to 30)),
                        isChecked = notifDailyLog,
                        onTimeClick = { editingTimeTarget = "DAILY_LOG" to "Daily Log Reflection" },
                        onCheckedChange = { onGranularToggle("DAILY_LOG", it) },
                    )

                    HorizontalDivider(color = c.dividerSubtle, thickness = 1.dp)

                    NotificationSubToggleRow(
                        title = "Morning BBT Reminder",
                        timeBadge = formatReminderTime(reminderTimes["BBT_REMINDER"] ?: (7 to 0)),
                        isChecked = notifMorningBbt,
                        onTimeClick = { editingTimeTarget = "BBT_REMINDER" to "Morning BBT Reminder" },
                        onCheckedChange = { onGranularToggle("BBT_REMINDER", it) },
                    )

                    HorizontalDivider(color = c.dividerSubtle, thickness = 1.dp)

                    NotificationSubToggleRow(
                        title = "Period Predictions & Alerts",
                        timeBadge = formatReminderTime(reminderTimes["PERIOD_START"] ?: (7 to 0)),
                        isChecked = notifPeriodAlerts,
                        onTimeClick = { editingTimeTarget = "PERIOD_START" to "Period Predictions & Alerts" },
                        onCheckedChange = { onGranularToggle("PERIOD_START", it) },
                    )

                    HorizontalDivider(color = c.dividerSubtle, thickness = 1.dp)

                    NotificationSubToggleRow(
                        title = "Fertile Window & Peak Ovulation",
                        timeBadge = formatReminderTime(reminderTimes["FERTILE_WINDOW"] ?: (11 to 0)),
                        isChecked = notifFertilityAlerts,
                        onTimeClick = { editingTimeTarget = "FERTILE_WINDOW" to "Fertile Window & Peak Ovulation" },
                        onCheckedChange = { onGranularToggle("FERTILE_WINDOW", it) },
                    )

                    HorizontalDivider(color = c.dividerSubtle, thickness = 1.dp)

                    NotificationSubToggleRow(
                        title = "Cycle Phase & Morning Readiness",
                        timeBadge = formatReminderTime(reminderTimes["PHASE_INSIGHT"] ?: (7 to 0)),
                        isChecked = notifPhaseInsights,
                        onTimeClick = { editingTimeTarget = "PHASE_INSIGHT" to "Cycle Phase & Morning Readiness" },
                        onCheckedChange = { onGranularToggle("PHASE_INSIGHT", it) },
                    )
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 14.dp),
                color = c.dividerSubtle,
            )

            // 3. Biometric App Lock
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Fingerprint,
                        contentDescription = null,
                        tint = c.textStrong,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.biometric_app_lock_title),
                            fontFamily = ManropeFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = c.textPrimary,
                        )
                        Text(
                            text = stringResource(R.string.biometric_app_lock_desc),
                            fontFamily = ManropeFontFamily,
                            fontSize = 12.sp,
                            color = c.textSubtle,
                        )
                    }
                }

                Switch(
                    checked = isBiometricLockOn,
                    onCheckedChange = { turnOn ->
                        val activity = context as? FragmentActivity
                        if (activity != null) {
                            if (turnOn) {
                                if (BiometricAuthManager.canAuthenticate(context)) {
                                    BiometricAuthManager.showBiometricPrompt(
                                        activity = activity,
                                        title = "Enable Biometric Lock",
                                        subtitle = "Scan your fingerprint or face to verify identity",
                                        onSuccess = {
                                            BiometricAuthManager.setBiometricEnabled(context, true)
                                            isBiometricLockOn = true
                                            Toast.makeText(context, "Biometric lock enabled", Toast.LENGTH_SHORT).show()
                                        },
                                        onError = {
                                            isBiometricLockOn = false
                                        },
                                    )
                                } else {
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.biometric_not_supported),
                                        Toast.LENGTH_LONG,
                                    ).show()
                                }
                            } else {
                                BiometricAuthManager.showBiometricPrompt(
                                    activity = activity,
                                    title = "Disable Biometric Lock",
                                    subtitle = "Confirm your identity to turn off app lock",
                                    onSuccess = {
                                        BiometricAuthManager.setBiometricEnabled(context, false)
                                        isBiometricLockOn = false
                                        Toast.makeText(context, "Biometric lock disabled", Toast.LENGTH_SHORT).show()
                                    },
                                )
                            }
                        }
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = c.primary,
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = c.outlineVariant,
                    ),
                )
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 12.dp),
                color = c.dividerSubtle,
            )

            // 4. Data Privacy & Export Item
            SettingsRowItem(
                icon = Icons.Outlined.Security,
                title = "Data Privacy & Export",
                subtitle = "PDF/CSV export, encrypted backup & erasure",
                onClick = onPrivacyClick,
            )
        }
    }

    editingTimeTarget?.let { (type, label) ->
        val currentPair = reminderTimes[type] ?: (7 to 0)
        val timePickerState = rememberTimePickerState(
            initialHour = currentPair.first.coerceIn(0, 23),
            initialMinute = currentPair.second.coerceIn(0, 59),
            is24Hour = false,
        )

        AlertDialog(
            onDismissRequest = { editingTimeTarget = null },
            containerColor = c.cardSurface,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = label,
                    fontFamily = LiterataFontFamily,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = c.primary,
                )
            },
            text = {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    TimePicker(state = timePickerState)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onReminderTimeChange(type, timePickerState.hour, timePickerState.minute)
                        editingTimeTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = c.primary),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text("Save Time", color = Color.White, fontFamily = ManropeFontFamily, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingTimeTarget = null }) {
                    Text("Cancel", fontFamily = ManropeFontFamily, color = c.textMuted)
                }
            },
        )
    }
}

@Composable
private fun NotificationSubToggleRow(
    title: String,
    timeBadge: String,
    isChecked: Boolean,
    onTimeClick: () -> Unit,
    onCheckedChange: (Boolean) -> Unit,
) {
    val c = LumiThemeDefaults.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = title,
                fontFamily = ManropeFontFamily,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = c.textPrimary,
            )

            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(c.dividerSubtle)
                    .clickable(onClick = onTimeClick)
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Schedule,
                    contentDescription = "Change reminder time",
                    tint = c.primary,
                    modifier = Modifier.size(12.dp),
                )
                Text(
                    text = timeBadge,
                    fontFamily = ManropeFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = c.primary,
                )
            }
        }

        Switch(
            checked = isChecked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = c.primary,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = c.outlineVariant,
            ),
        )
    }
}

@Composable
fun SupportAndLogoutCard(
    modifier: Modifier = Modifier,
    onHelpClick: () -> Unit = {},
    onTermsClick: () -> Unit = {},
    onContactDevClick: () -> Unit = {},
    onLogoutClick: () -> Unit = {},
) {
    val c = LumiThemeDefaults.colors
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = c.cardSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
        ) {
            SettingsRowItem(
                icon = Icons.Outlined.Info,
                title = "Help Center",
                onClick = onHelpClick,
            )

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 12.dp),
                color = c.dividerSubtle,
            )

            SettingsRowItem(
                icon = Icons.Outlined.Description,
                title = "Terms of Service",
                onClick = onTermsClick,
            )

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 12.dp),
                color = c.dividerSubtle,
            )

            SettingsRowItem(
                icon = Icons.Outlined.MailOutline,
                title = "Contact Developer",
                subtitle = "Send direct feedback or questions",
                onClick = onContactDevClick,
            )

            Spacer(modifier = Modifier.height(20.dp))

            OutlinedButton(
                onClick = onLogoutClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = c.primary),
                border = BorderStroke(1.dp, c.primary),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.logout_button),
                        fontFamily = ManropeFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsRowItem(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    badgeText: String? = null,
    onClick: () -> Unit,
) {
    val c = LumiThemeDefaults.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = c.textStrong,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        fontFamily = ManropeFontFamily,
                        fontSize = 15.sp,
                        color = c.textPrimary,
                    )
                    if (badgeText != null) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(c.roseTintLight)
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = badgeText,
                                fontFamily = ManropeFontFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = c.primary,
                            )
                        }
                    }
                }
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        fontFamily = ManropeFontFamily,
                        fontSize = 12.sp,
                        color = c.textSubtle,
                    )
                }
            }
        }

        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = c.textSubtle,
            modifier = Modifier.size(20.dp),
        )
    }
}
