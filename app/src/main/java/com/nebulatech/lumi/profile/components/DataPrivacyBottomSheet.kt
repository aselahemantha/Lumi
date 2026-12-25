package com.nebulatech.lumi.profile.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.VpnKey
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nebulatech.lumi.R
import com.nebulatech.lumi.ui.theme.Error
import com.nebulatech.lumi.ui.theme.LiterataFontFamily
import com.nebulatech.lumi.ui.theme.LumiThemeDefaults
import com.nebulatech.lumi.ui.theme.ManropeFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DataPrivacyBottomSheet(
    onDismissRequest: () -> Unit,
    onExportCsv: () -> Unit = {},
    onExportPdf: () -> Unit = {},
    onCreateBackup: (passphrase: String) -> Unit = {},
    onRestoreBackupRequest: () -> Unit = {},
    onDeleteAllData: () -> Unit = {},
) {
    val c = LumiThemeDefaults.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var showBackupPassphraseDialog by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = c.background,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(c.roseTintMedium),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Security,
                        contentDescription = null,
                        tint = c.primary,
                        modifier = Modifier.size(22.dp),
                    )
                }

                Column {
                    Text(
                        text = stringResource(R.string.data_privacy_title),
                        fontFamily = LiterataFontFamily,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = c.primary,
                    )
                    Text(
                        text = stringResource(R.string.data_privacy_subtitle),
                        fontFamily = ManropeFontFamily,
                        fontSize = 12.sp,
                        color = c.textMuted,
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 1. Privacy Protection Highlights Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = c.cardSurface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    PrivacyBulletItem(
                        icon = Icons.Outlined.Lock,
                        title = "Local-First Storage",
                        description = "Your cycle and symptom records are stored directly on your device.",
                    )

                    HorizontalDivider(color = c.dividerSubtle, thickness = 1.dp)

                    PrivacyBulletItem(
                        icon = Icons.Outlined.Shield,
                        title = "Zero Ad Trackers",
                        description = "Lumi never sells or shares your reproductive health data with third parties.",
                    )

                    HorizontalDivider(color = c.dividerSubtle, thickness = 1.dp)

                    PrivacyBulletItem(
                        icon = Icons.Outlined.VpnKey,
                        title = "End-to-End Encryption",
                        description = "Your database is encrypted at rest with SQLCipher and Android Keystore.",
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 2. Export Health Report Section
            Text(
                text = stringResource(R.string.export_health_records),
                fontFamily = LiterataFontFamily,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = c.primary,
            )

            Spacer(modifier = Modifier.height(8.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = c.cardSurface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                ) {
                    Text(
                        text = stringResource(R.string.clinical_cycle_summary_title),
                        fontFamily = ManropeFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = c.textPrimary,
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = stringResource(R.string.clinical_cycle_summary_desc),
                        fontFamily = ManropeFontFamily,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        color = c.textMuted,
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = {
                            onExportPdf()
                            onDismissRequest()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = c.primary),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.PictureAsPdf,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Export Clinical PDF Report",
                                fontFamily = ManropeFontFamily,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedButton(
                        onClick = {
                            onExportCsv()
                            onDismissRequest()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, c.primary),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = c.primary),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.FileDownload,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.export_health_summary_csv),
                                fontFamily = ManropeFontFamily,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 3. Encrypted Backup & Restore Section (.lumi)
            Text(
                text = "Encrypted Local Backup",
                fontFamily = LiterataFontFamily,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = c.primary,
            )

            Spacer(modifier = Modifier.height(8.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = c.cardSurface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                ) {
                    Text(
                        text = "Passphrase-Protected .lumi Archive",
                        fontFamily = ManropeFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = c.textPrimary,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Save or restore an AES-256 encrypted copy of your cycles, logs, BBT, LH tests, and custom symptoms when switching phones.",
                        fontFamily = ManropeFontFamily,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        color = c.textMuted,
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = { showBackupPassphraseDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = c.primary),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Backup,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Back Up",
                                fontFamily = ManropeFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                onRestoreBackupRequest()
                                onDismissRequest()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, c.primary),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = c.primary),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Restore,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Restore",
                                fontFamily = ManropeFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 4. Delete All Data (Danger Zone)
            OutlinedButton(
                onClick = { showDeleteConfirmDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Error),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Error),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.erase_all_health_data_button),
                        fontFamily = ManropeFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }

        // Delete Confirmation Alert Dialog
        if (showDeleteConfirmDialog) {
            AlertDialog(
                onDismissRequest = { showDeleteConfirmDialog = false },
                title = {
                    Text(
                        text = stringResource(R.string.erase_all_data_dialog_title),
                        fontFamily = LiterataFontFamily,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Error,
                    )
                },
                text = {
                    Text(
                        text = stringResource(R.string.erase_all_data_dialog_body),
                        fontFamily = ManropeFontFamily,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        color = c.textSecondary,
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showDeleteConfirmDialog = false
                            onDeleteAllData()
                            onDismissRequest()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Error),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.yes_delete_everything),
                            fontFamily = ManropeFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                    }
                },
                dismissButton = {
                    OutlinedButton(
                        onClick = { showDeleteConfirmDialog = false },
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.cancel_button),
                            fontFamily = ManropeFontFamily,
                            color = c.textPrimary,
                        )
                    }
                },
                containerColor = c.cardSurface,
                shape = RoundedCornerShape(24.dp),
            )
        }

        // Backup Passphrase Dialog
        if (showBackupPassphraseDialog) {
            var passphrase by remember { mutableStateOf("") }
            var confirmPassphrase by remember { mutableStateOf("") }
            var errorMessage by remember { mutableStateOf<String?>(null) }

            AlertDialog(
                onDismissRequest = { showBackupPassphraseDialog = false },
                containerColor = c.cardSurface,
                shape = RoundedCornerShape(24.dp),
                title = {
                    Text(
                        text = "Protect Backup",
                        fontFamily = LiterataFontFamily,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = c.primary,
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Choose a passphrase (at least 6 characters). You will need it to restore this backup later.",
                            fontFamily = ManropeFontFamily,
                            fontSize = 12.sp,
                            color = c.textMuted,
                        )
                        OutlinedTextField(
                            value = passphrase,
                            onValueChange = {
                                passphrase = it
                                errorMessage = null
                            },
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
                        OutlinedTextField(
                            value = confirmPassphrase,
                            onValueChange = {
                                confirmPassphrase = it
                                errorMessage = null
                            },
                            label = { Text("Confirm Passphrase") },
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
                        errorMessage?.let {
                            Text(
                                text = it,
                                fontFamily = ManropeFontFamily,
                                fontSize = 12.sp,
                                color = Error,
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            when {
                                passphrase.length < 6 -> errorMessage = "Passphrase must be at least 6 characters."
                                passphrase != confirmPassphrase -> errorMessage = "Passphrases do not match."
                                else -> {
                                    showBackupPassphraseDialog = false
                                    onCreateBackup(passphrase)
                                    onDismissRequest()
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = c.primary),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text("Create Backup", color = Color.White, fontFamily = ManropeFontFamily, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    OutlinedButton(
                        onClick = { showBackupPassphraseDialog = false },
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text(stringResource(R.string.cancel_button), fontFamily = ManropeFontFamily, color = c.textPrimary)
                    }
                },
            )
        }
    }
}

@Composable
private fun PrivacyBulletItem(
    icon: ImageVector,
    title: String,
    description: String,
) {
    val c = LumiThemeDefaults.colors
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(c.roseTintLight),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = c.primary,
                modifier = Modifier.size(16.dp),
            )
        }

        Column {
            Text(
                text = title,
                fontFamily = ManropeFontFamily,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = c.textPrimary,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = description,
                fontFamily = ManropeFontFamily,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = c.textMuted,
            )
        }
    }
}
