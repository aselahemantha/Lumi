package com.nebulatech.lumi.calendar.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.outlined.Biotech
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.NoteAlt
import androidx.compose.material.icons.outlined.SentimentSatisfied
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nebulatech.lumi.calendar.SelectedDayDetail
import com.nebulatech.lumi.ui.theme.LiterataFontFamily
import com.nebulatech.lumi.ui.theme.LumiThemeDefaults
import com.nebulatech.lumi.ui.theme.ManropeFontFamily
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CalendarDaySummaryBottomSheet(
    detail: SelectedDayDetail,
    onDismissRequest: () -> Unit,
    onEditLogClick: () -> Unit,
) {
    val c = LumiThemeDefaults.colors
    val dateLabel = detail.date.format(DateTimeFormatter.ofPattern("EEEE, MMM d, yyyy", Locale.getDefault()))
    val dayTypeLabel = when (detail.dayType) {
        CalendarDayType.PERIOD_HEAVY -> "Heavy / Medium Period"
        CalendarDayType.PERIOD_LIGHT -> "Light Period / Spotting"
        CalendarDayType.PERIOD_PREDICTED -> "Predicted Period"
        CalendarDayType.PERIOD_MISSED -> "Missed / Overdue"
        CalendarDayType.OVULATION -> "Ovulation Day"
        CalendarDayType.FERTILE_FILLED -> "High Fertility Window"
        CalendarDayType.FERTILE_OUTLINE -> "Fertile Window"
        CalendarDayType.NORMAL -> "Regular Cycle Day"
    }
    val hasAnyData = detail.log != null || detail.bbt != null || detail.lhTest != null

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = c.cardSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 8.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = dateLabel,
                        fontFamily = LiterataFontFamily,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = c.textPrimary,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(c.roseTintLight)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = dayTypeLabel,
                            fontFamily = ManropeFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = c.primary,
                        )
                    }
                }
                IconButton(onClick = onDismissRequest) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close",
                        tint = c.textSecondary,
                    )
                }
            }

            if (!hasAnyData) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = c.surfaceSoft),
                ) {
                    Text(
                        text = if (detail.isFuture) {
                            "This is a projected future day based on your rolling cycle average. Come back on this day to log entries."
                        } else {
                            "No logs recorded for this day yet. Tap below to add flow, symptoms, mood, or notes."
                        },
                        fontFamily = ManropeFontFamily,
                        fontSize = 13.sp,
                        lineHeight = 20.sp,
                        color = c.textMuted,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            } else {
                detail.log?.flowIntensity?.let { flow ->
                    SummaryRow(
                        icon = Icons.Outlined.WaterDrop,
                        label = "Flow",
                        value = flow.name.lowercase().replaceFirstChar { it.uppercase() },
                    )
                }
                detail.log?.mood?.let { mood ->
                    SummaryRow(
                        icon = Icons.Outlined.SentimentSatisfied,
                        label = "Mood",
                        value = mood.name.lowercase().replaceFirstChar { it.uppercase() },
                    )
                }
                detail.bbt?.let { bbt ->
                    val flags = buildList {
                        if (!bbt.readingTime.isNullOrBlank()) add(bbt.readingTime)
                        if (bbt.disturbedSleep) add("Disturbed sleep")
                        if (bbt.feverIllness) add("Fever/illness")
                    }.joinToString(" • ")
                    SummaryRow(
                        icon = Icons.Outlined.Thermostat,
                        label = "Basal Body Temp",
                        value = buildString {
                            append("${bbt.temperature}°${bbt.temperatureUnit}")
                            if (flags.isNotEmpty()) append(" ($flags)")
                        },
                    )
                }
                detail.lhTest?.let { lh ->
                    val brand = lh.testBrand?.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
                    SummaryRow(
                        icon = Icons.Outlined.Biotech,
                        label = "LH Ovulation Test",
                        value = "${lh.intensity.name.lowercase().replaceFirstChar { it.uppercase() }}$brand",
                    )
                }

                val symptoms = detail.log?.symptoms.orEmpty()
                if (symptoms.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "SYMPTOMS & TAGS",
                            fontFamily = ManropeFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            color = c.textMuted,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            symptoms.forEach { symptom ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(c.roseTintLightest)
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                ) {
                                    Text(
                                        text = symptom.symptomDisplayName,
                                        fontFamily = ManropeFontFamily,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = c.primary,
                                    )
                                }
                            }
                        }
                    }
                }

                detail.log?.notes?.takeIf { it.isNotBlank() }?.let { notes ->
                    SummaryRow(
                        icon = Icons.Outlined.NoteAlt,
                        label = "Notes",
                        value = notes,
                    )
                }
            }

            if (!detail.isFuture) {
                Button(
                    onClick = onEditLogClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = c.primary),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (detail.log != null) "Edit Day Log" else "Add Day Log",
                        fontFamily = ManropeFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryRow(
    icon: ImageVector,
    label: String,
    value: String,
) {
    val c = LumiThemeDefaults.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(c.surfaceSoft)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(c.roseTintLightest),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = c.primary,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(
                text = label,
                fontFamily = ManropeFontFamily,
                fontSize = 11.sp,
                color = c.textMuted,
            )
            Text(
                text = value,
                fontFamily = ManropeFontFamily,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = c.textPrimary,
            )
        }
    }
}
