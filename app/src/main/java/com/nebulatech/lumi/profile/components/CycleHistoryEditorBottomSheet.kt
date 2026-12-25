package com.nebulatech.lumi.profile.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nebulatech.lumi.data.model.Cycle
import com.nebulatech.lumi.data.model.CycleDefaults
import com.nebulatech.lumi.ui.theme.Error
import com.nebulatech.lumi.ui.theme.LiterataFontFamily
import com.nebulatech.lumi.ui.theme.LumiThemeDefaults
import com.nebulatech.lumi.ui.theme.ManropeFontFamily
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CycleHistoryEditorBottomSheet(
    cycles: List<Cycle>,
    onDismissRequest: () -> Unit,
    onUpdateCycle: (Cycle) -> Unit,
    onDeleteCycle: (String) -> Unit,
) {
    val c = LumiThemeDefaults.colors
    var editingCycle by remember { mutableStateOf<Cycle?>(null) }
    var deletingCycle by remember { mutableStateOf<Cycle?>(null) }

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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Cycle History",
                        fontFamily = LiterataFontFamily,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = c.primary,
                    )
                    Text(
                        text = "Edit start dates, lengths, or remove mistaken entries",
                        fontFamily = ManropeFontFamily,
                        fontSize = 12.sp,
                        color = c.textMuted,
                    )
                }
                IconButton(onClick = onDismissRequest) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close", tint = c.textSecondary)
                }
            }

            if (cycles.isEmpty()) {
                Text(
                    text = "No cycles recorded yet.",
                    fontFamily = ManropeFontFamily,
                    fontSize = 13.sp,
                    color = c.textMuted,
                    modifier = Modifier.padding(vertical = 16.dp),
                )
            } else {
                cycles.sortedByDescending { it.startDate }.forEach { cycle ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = c.surfaceSoft),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "Cycle #${cycle.cycleNumber}",
                                        fontFamily = ManropeFontFamily,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = c.textPrimary,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    val badge = when {
                                        cycle.isMissed -> "Missed"
                                        cycle.isCurrent -> "Active"
                                        else -> "Completed"
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(c.roseTintLight)
                                            .padding(horizontal = 8.dp, vertical = 2.dp),
                                    ) {
                                        Text(
                                            text = badge,
                                            fontFamily = ManropeFontFamily,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = c.primary,
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = buildString {
                                        append("Start: ${cycle.startDate}")
                                        cycle.cycleLength?.let { append(" • ${it}d cycle") }
                                        cycle.periodLength?.let { append(" • ${it}d flow") }
                                    },
                                    fontFamily = ManropeFontFamily,
                                    fontSize = 12.sp,
                                    color = c.textMuted,
                                )
                            }

                            Row {
                                IconButton(onClick = { editingCycle = cycle }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = "Edit cycle",
                                        tint = c.primary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                if (cycles.size > 1) {
                                    IconButton(onClick = { deletingCycle = cycle }) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "Delete cycle",
                                            tint = Error,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingCycle?.let { cycle ->
        EditSingleCycleDialog(
            cycle = cycle,
            onDismiss = { editingCycle = null },
            onSave = { updated ->
                onUpdateCycle(updated)
                editingCycle = null
            },
        )
    }

    deletingCycle?.let { cycle ->
        AlertDialog(
            onDismissRequest = { deletingCycle = null },
            containerColor = c.cardSurface,
            title = {
                Text(
                    text = "Delete Cycle #${cycle.cycleNumber}?",
                    fontFamily = LiterataFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = c.textPrimary,
                )
            },
            text = {
                Text(
                    text = "This removes the cycle record starting ${cycle.startDate}. Your daily logs will be preserved.",
                    fontFamily = ManropeFontFamily,
                    fontSize = 13.sp,
                    color = c.textSecondary,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCycle(cycle.id)
                        deletingCycle = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Error),
                ) {
                    Text("Delete", color = Color.White, fontFamily = ManropeFontFamily, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { deletingCycle = null }) {
                    Text("Cancel", fontFamily = ManropeFontFamily)
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditSingleCycleDialog(
    cycle: Cycle,
    onDismiss: () -> Unit,
    onSave: (Cycle) -> Unit,
) {
    val c = LumiThemeDefaults.colors
    var startDate by remember(cycle) {
        mutableStateOf(runCatching { LocalDate.parse(cycle.startDate) }.getOrDefault(LocalDate.now()))
    }
    var cycleLength by remember(cycle) {
        mutableIntStateOf(cycle.cycleLength ?: CycleDefaults.DEFAULT_CYCLE_LENGTH)
    }
    var periodLength by remember(cycle) {
        mutableIntStateOf(cycle.periodLength ?: CycleDefaults.DEFAULT_PERIOD_DURATION)
    }
    var isMissed by remember(cycle) { mutableStateOf(cycle.isMissed) }
    var showDatePicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.cardSurface,
        title = {
            Text(
                text = "Edit Cycle #${cycle.cycleNumber}",
                fontFamily = LiterataFontFamily,
                fontWeight = FontWeight.Bold,
                color = c.primary,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(c.surfaceSoft)
                        .clickable { showDatePicker = true }
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.CalendarToday, contentDescription = null, tint = c.primary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Start: $startDate", fontFamily = ManropeFontFamily, fontSize = 13.sp, color = c.textPrimary)
                    }
                    Text("Change", fontFamily = ManropeFontFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = c.primary)
                }

                if (!cycle.isCurrent) {
                    CompactStepperRow(
                        label = "Cycle Length",
                        valueText = "$cycleLength days",
                        onDecrease = { if (cycleLength > CycleDefaults.MIN_CYCLE_LENGTH) cycleLength-- },
                        onIncrease = { if (cycleLength < CycleDefaults.MAX_CYCLE_LENGTH) cycleLength++ },
                    )
                }

                CompactStepperRow(
                    label = "Period Duration",
                    valueText = "$periodLength days",
                    onDecrease = { if (periodLength > CycleDefaults.MIN_PERIOD_DURATION) periodLength-- },
                    onIncrease = { if (periodLength < CycleDefaults.MAX_PERIOD_DURATION) periodLength++ },
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Mark as missed", fontFamily = ManropeFontFamily, fontSize = 13.sp, color = c.textPrimary)
                    Switch(
                        checked = isMissed,
                        onCheckedChange = { isMissed = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = c.primary),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val newEndDate = if (!cycle.isCurrent) {
                        startDate.plusDays((cycleLength - 1).toLong()).toString()
                    } else {
                        cycle.endDate
                    }
                    onSave(
                        cycle.copy(
                            startDate = startDate.toString(),
                            endDate = newEndDate,
                            cycleLength = if (cycle.isCurrent) null else cycleLength,
                            periodLength = periodLength,
                            isMissed = isMissed,
                            isRegular = !isMissed,
                        ),
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = c.primary),
            ) {
                Text("Save", color = Color.White, fontFamily = ManropeFontFamily, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", fontFamily = ManropeFontFamily, color = c.textMuted)
            }
        },
    )

    if (showDatePicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = startDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let { millis ->
                            startDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        }
                        showDatePicker = false
                    },
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            },
        ) {
            DatePicker(state = state)
        }
    }
}

@Composable
private fun CompactStepperRow(
    label: String,
    valueText: String,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
) {
    val c = LumiThemeDefaults.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(c.surfaceSoft)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            Text(label, fontFamily = ManropeFontFamily, fontSize = 11.sp, color = c.textMuted)
            Text(valueText, fontFamily = ManropeFontFamily, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = c.textPrimary)
        }
        Row {
            IconButton(
                onClick = onDecrease,
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(c.cardSurface),
            ) {
                Icon(Icons.Outlined.Remove, contentDescription = "Decrease", tint = c.primary, modifier = Modifier.size(16.dp))
            }
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = onIncrease,
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(c.cardSurface),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Increase", tint = c.primary, modifier = Modifier.size(16.dp))
            }
        }
    }
}
