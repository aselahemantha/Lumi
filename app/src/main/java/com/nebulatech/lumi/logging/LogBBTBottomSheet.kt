package com.nebulatech.lumi.logging

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ModeNight
import androidx.compose.material.icons.outlined.Sick
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nebulatech.lumi.R
import com.nebulatech.lumi.analytics.AnalyticsConstants
import com.nebulatech.lumi.analytics.LocalAnalyticsTracker
import com.nebulatech.lumi.analytics.TrackScreenView
import com.nebulatech.lumi.ui.theme.LiterataFontFamily
import com.nebulatech.lumi.ui.theme.ManropeFontFamily
import com.nebulatech.lumi.ui.theme.Primary
import com.nebulatech.lumi.ui.theme.BorderSoft
import com.nebulatech.lumi.ui.theme.DestructiveRed
import com.nebulatech.lumi.ui.theme.DividerSubtle
import com.nebulatech.lumi.ui.theme.OutlineVariant
import com.nebulatech.lumi.ui.theme.RoseTintLight
import com.nebulatech.lumi.ui.theme.RoseTintLightest
import com.nebulatech.lumi.ui.theme.RoseTintMedium
import com.nebulatech.lumi.ui.theme.TextPrimary
import com.nebulatech.lumi.ui.theme.TextSecondary
import com.nebulatech.lumi.ui.theme.TextStrong
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogBBTBottomSheet(
    onDismissRequest: () -> Unit,
    onSaveReading: (String, String, Boolean, Boolean, String) -> Unit = { _, _, _, _, _ -> },
    initialUnit: String = "F",
    isSaving: Boolean = false,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    modifier: Modifier = Modifier
) {
    val tracker = LocalAnalyticsTracker.current
    TrackScreenView("log_bbt_sheet")

    val currentTime = remember { LocalTime.now() }
    val displayTimeText = remember(currentTime) {
        "Today, ${currentTime.format(DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault()))}"
    }
    val storageTimeText = remember(currentTime) {
        currentTime.format(DateTimeFormatter.ofPattern("HH:mm", Locale.US))
    }

    var tempUnit by remember(initialUnit) { mutableStateOf(if (initialUnit == "C") "C" else "F") }
    var tempValue by remember(initialUnit) { mutableStateOf(if (initialUnit == "C") "36.6" else "97.8") }
    var disturbedSleep by remember { mutableStateOf(false) }
    var feverIllness by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 10.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(OutlineVariant)
            )
        },
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header Row: Log BBT + Close Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.log_bbt_title),
                    fontFamily = LiterataFontFamily,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Primary
                )

                IconButton(
                    onClick = {
                        tracker.trackButtonClick(AnalyticsConstants.Buttons.CANCEL_DAILY_LOG, "log_bbt_sheet")
                        onDismissRequest()
                    }
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.close_desc),
                        tint = TextStrong,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Time Sublabel
            Text(
                text = displayTimeText,
                fontFamily = ManropeFontFamily,
                fontSize = 13.sp,
                color = TextSecondary
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Temperature Value Display
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = tempValue.ifEmpty { "0" },
                        fontFamily = LiterataFontFamily,
                        fontSize = 44.sp,
                        fontWeight = FontWeight.Bold,
                        color = Primary
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .padding(bottom = 6.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(RoseTintLight)
                            .clickable {
                                val numeric = tempValue.toDoubleOrNull()
                                if (tempUnit == "F") {
                                    tempUnit = "C"
                                    if (numeric != null) {
                                        val celsius = (numeric - 32.0) * 5.0 / 9.0
                                        tempValue = String.format(java.util.Locale.US, "%.1f", celsius)
                                    } else {
                                        tempValue = "36.6"
                                    }
                                } else {
                                    tempUnit = "F"
                                    if (numeric != null) {
                                        val fahrenheit = numeric * 9.0 / 5.0 + 32.0
                                        tempValue = String.format(java.util.Locale.US, "%.1f", fahrenheit)
                                    } else {
                                        tempValue = "97.8"
                                    }
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = stringResource(if (tempUnit == "C") R.string.unit_celsius else R.string.unit_fahrenheit),
                            fontFamily = LiterataFontFamily,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = Primary
                        )
                    }
                }

                // Underline line
                Box(
                    modifier = Modifier
                        .width(140.dp)
                        .height(2.dp)
                        .background(if (validationError != null) DestructiveRed else RoseTintMedium)
                )

                validationError?.let { error ->
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = error,
                        fontFamily = ManropeFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = DestructiveRed,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Excludable Factor Cards (2 columns)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Card 1: Disturbed Sleep
                val isSleepSelected = disturbedSleep
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .height(84.dp)
                        .clickable { disturbedSleep = !disturbedSleep },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSleepSelected) RoseTintLightest else Color.White
                    ),
                    border = androidx.compose.foundation.BorderStroke(
                        width = if (isSleepSelected) 1.5.dp else 1.dp,
                        color = if (isSleepSelected) Primary else BorderSoft
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ModeNight,
                            contentDescription = null,
                            tint = if (isSleepSelected) Primary else TextStrong,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.disturbed_sleep_label),
                            fontFamily = ManropeFontFamily,
                            fontSize = 12.sp,
                            fontWeight = if (isSleepSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSleepSelected) Primary else TextStrong
                        )
                    }
                }

                // Card 2: Fever / Illness
                val isFeverSelected = feverIllness
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .height(84.dp)
                        .clickable { feverIllness = !feverIllness },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isFeverSelected) RoseTintLightest else Color.White
                    ),
                    border = androidx.compose.foundation.BorderStroke(
                        width = if (isFeverSelected) 1.5.dp else 1.dp,
                        color = if (isFeverSelected) Primary else BorderSoft
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Sick,
                            contentDescription = null,
                            tint = if (isFeverSelected) Primary else TextStrong,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.fever_illness_label),
                            fontFamily = ManropeFontFamily,
                            fontSize = 12.sp,
                            fontWeight = if (isFeverSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isFeverSelected) Primary else TextStrong
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Custom Number Numpad Keyboard
            BBTNumpad(
                onNumberClick = { num ->
                    if (tempValue.length < 5) {
                        tempValue += num
                        validationError = null
                    }
                },
                onDotClick = {
                    if (!tempValue.contains(".")) {
                        tempValue += "."
                        validationError = null
                    }
                },
                onBackspaceClick = {
                    if (tempValue.isNotEmpty()) {
                        tempValue = tempValue.dropLast(1)
                        validationError = null
                    }
                }
            )

            Spacer(modifier = Modifier.height(20.dp))

            HorizontalDivider(color = DividerSubtle)

            Spacer(modifier = Modifier.height(16.dp))

            // Save Reading Button
            Button(
                onClick = {
                    val numeric = tempValue.toDoubleOrNull()
                    val validRange = if (tempUnit == "C") 35.0..42.0 else 95.0..107.6
                    if (numeric == null || numeric !in validRange) {
                        validationError = if (tempUnit == "C") {
                            "Enter a valid temperature (35.0–42.0°C)"
                        } else {
                            "Enter a valid temperature (95.0–107.6°F)"
                        }
                        return@Button
                    }
                    validationError = null
                    tracker.trackButtonClick(
                        buttonName = "btn_save_bbt_reading",
                        screenName = "log_bbt_sheet",
                    )
                    tracker.trackEvent("bbt_reading_logged")
                    onSaveReading(tempValue, tempUnit, disturbedSleep, feverIllness, storageTimeText)
                },
                enabled = !isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Primary)
            ) {
                Text(
                    text = stringResource(R.string.save_reading_button),
                    fontFamily = ManropeFontFamily,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun BBTNumpad(
    onNumberClick: (String) -> Unit,
    onDotClick: () -> Unit,
    onBackspaceClick: () -> Unit
) {
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf(".", "0", "DEL")
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                row.forEach { item ->
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .clickable {
                                when (item) {
                                    "." -> onDotClick()
                                    "DEL" -> onBackspaceClick()
                                    else -> onNumberClick(item)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (item == "DEL") {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Backspace,
                                contentDescription = stringResource(R.string.delete_desc),
                                tint = TextStrong,
                                modifier = Modifier.size(24.dp)
                            )
                        } else {
                            Text(
                                text = item,
                                fontFamily = LiterataFontFamily,
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}
