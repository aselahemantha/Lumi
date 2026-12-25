package com.nebulatech.lumi.profile.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nebulatech.lumi.R
import com.nebulatech.lumi.data.model.CycleDefaults
import com.nebulatech.lumi.data.model.HealthConditionType
import com.nebulatech.lumi.data.model.WeightUnit
import com.nebulatech.lumi.ui.theme.LiterataFontFamily
import com.nebulatech.lumi.ui.theme.LumiThemeDefaults
import com.nebulatech.lumi.ui.theme.ManropeFontFamily

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditHealthProfileBottomSheet(
    initialName: String = "",
    initialAge: Int? = null,
    initialWeight: Double? = null,
    initialWeightUnit: WeightUnit = WeightUnit.KG,
    initialHealthConditions: List<HealthConditionType> = emptyList(),
    initialTempUnit: String = "F",
    initialCycleLength: Int = CycleDefaults.DEFAULT_CYCLE_LENGTH,
    initialPeriodDuration: Int = CycleDefaults.DEFAULT_PERIOD_DURATION,
    initialPrimaryGoal: String = "Track Cycles",
    onDismissRequest: () -> Unit = {},
    onSave: (
        name: String,
        age: Int?,
        weight: Double?,
        weightUnit: WeightUnit,
        healthConditions: List<HealthConditionType>,
        tempUnit: String,
        cycleLength: Int,
        periodDuration: Int,
        primaryGoal: String,
    ) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    modifier: Modifier = Modifier,
) {
    val c = LumiThemeDefaults.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var name by remember(initialName) { mutableStateOf(initialName) }
    var ageText by remember(initialAge) { mutableStateOf(initialAge?.toString().orEmpty()) }
    var weightText by remember(initialWeight) { mutableStateOf(initialWeight?.toString().orEmpty()) }
    var weightUnit by remember(initialWeightUnit) { mutableStateOf(initialWeightUnit) }
    var selectedConditions by remember(initialHealthConditions) { mutableStateOf(initialHealthConditions.toSet()) }
    var tempUnit by remember(initialTempUnit) { mutableStateOf(if (initialTempUnit == "C") "C" else "F") }
    var cycleLength by remember(initialCycleLength) { mutableIntStateOf(initialCycleLength) }
    var periodDuration by remember(initialPeriodDuration) { mutableIntStateOf(initialPeriodDuration) }
    var primaryGoal by remember(initialPrimaryGoal) { mutableStateOf(initialPrimaryGoal) }

    val goalsList = listOf("Track Cycles", "Understand Symptoms", "Optimize Fertility", "Avoid Pregnancy")
    val conditionOptions = listOf(
        HealthConditionType.PCOS to "PCOS",
        HealthConditionType.ENDOMETRIOSIS to "Endometriosis",
        HealthConditionType.THYROID to "Thyroid",
    )

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = c.cardSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 8.dp)
                .padding(bottom = 28.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.edit_health_profile_title),
                    fontFamily = LiterataFontFamily,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = c.primary,
                )
                IconButton(
                    onClick = onDismissRequest,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(c.surfaceContainerLow),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.close_desc),
                        tint = c.textSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Name
            SectionHeader("DISPLAY NAME")
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                placeholder = { Text("Your name", color = c.textSubtle) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = c.primary,
                    unfocusedBorderColor = c.borderSoft,
                    focusedTextColor = c.textPrimary,
                    unfocusedTextColor = c.textPrimary,
                ),
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Age & Weight row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(modifier = Modifier.weight(0.9f)) {
                    SectionHeader("AGE")
                    OutlinedTextField(
                        value = ageText,
                        onValueChange = { if (it.length <= 3 && it.all(Char::isDigit)) ageText = it },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        placeholder = { Text("e.g., 28", color = c.textSubtle) },
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = c.primary,
                            unfocusedBorderColor = c.borderSoft,
                            focusedTextColor = c.textPrimary,
                            unfocusedTextColor = c.textPrimary,
                        ),
                    )
                }
                Column(modifier = Modifier.weight(1.4f)) {
                    SectionHeader("WEIGHT (${weightUnit.name})")
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = weightText,
                            onValueChange = { if (it.length <= 5) weightText = it },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            placeholder = { Text("e.g., 60", color = c.textSubtle) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = c.primary,
                                unfocusedBorderColor = c.borderSoft,
                                focusedTextColor = c.textPrimary,
                                unfocusedTextColor = c.textPrimary,
                            ),
                        )
                        UnitPill("KG", weightUnit == WeightUnit.KG) { weightUnit = WeightUnit.KG }
                        UnitPill("LBS", weightUnit == WeightUnit.LBS) { weightUnit = WeightUnit.LBS }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Preferred Temperature Unit
            SectionHeader("TEMPERATURE UNIT (BBT)")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                UnitPill("Fahrenheit (°F)", tempUnit == "F") { tempUnit = "F" }
                UnitPill("Celsius (°C)", tempUnit == "C") { tempUnit = "C" }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Health Conditions
            SectionHeader("HEALTH CONDITIONS")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                conditionOptions.forEach { (type, label) ->
                    val isSelected = type in selectedConditions
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isSelected) c.primary else c.surfaceSoft)
                            .border(
                                width = if (isSelected) 0.dp else 1.dp,
                                color = if (isSelected) Color.Transparent else c.borderSoft,
                                shape = RoundedCornerShape(14.dp),
                            )
                            .clickable {
                                selectedConditions = if (isSelected) selectedConditions - type else selectedConditions + type
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = label,
                            fontFamily = ManropeFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isSelected) Color.White else c.textPrimary,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Cycle Length Stepper
            SectionHeader(stringResource(R.string.cycle_length_upper))
            StepperCard(
                valueText = stringResource(R.string.cycle_length_days_format, cycleLength),
                hint = stringResource(R.string.cycle_length_hint),
                onDecrease = { if (cycleLength > CycleDefaults.MIN_EDITABLE_CYCLE_LENGTH) cycleLength-- },
                onIncrease = { if (cycleLength < CycleDefaults.MAX_CYCLE_LENGTH) cycleLength++ },
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Period Duration Stepper
            SectionHeader(stringResource(R.string.period_duration_upper))
            StepperCard(
                valueText = stringResource(R.string.cycle_length_days_format, periodDuration),
                hint = stringResource(R.string.period_duration_hint),
                onDecrease = { if (periodDuration > CycleDefaults.MIN_PERIOD_DURATION) periodDuration-- },
                onIncrease = { if (periodDuration < CycleDefaults.MAX_PERIOD_DURATION) periodDuration++ },
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Primary Goal Picker
            SectionHeader(stringResource(R.string.primary_goal_upper))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                goalsList.forEach { goalOption ->
                    val isSelected = goalOption == primaryGoal
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isSelected) c.roseTintLight else c.surfaceSoft)
                            .border(
                                width = if (isSelected) 1.5.dp else 0.dp,
                                color = if (isSelected) c.primary else Color.Transparent,
                                shape = RoundedCornerShape(14.dp),
                            )
                            .clickable { primaryGoal = goalOption }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = goalOption,
                            fontFamily = ManropeFontFamily,
                            fontSize = 14.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) c.primary else c.textPrimary,
                        )
                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(c.primary),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = stringResource(R.string.selected_desc),
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Button(
                onClick = {
                    onSave(
                        name.trim(),
                        ageText.toIntOrNull(),
                        weightText.toDoubleOrNull(),
                        weightUnit,
                        selectedConditions.toList(),
                        tempUnit,
                        cycleLength,
                        periodDuration,
                        primaryGoal,
                    )
                    onDismissRequest()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(26.dp),
                colors = ButtonDefaults.buttonColors(containerColor = c.primary),
            ) {
                Text(
                    text = stringResource(R.string.save_changes_button),
                    fontFamily = ManropeFontFamily,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    val c = LumiThemeDefaults.colors
    Text(
        text = text,
        fontFamily = ManropeFontFamily,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp,
        color = c.textMuted,
        modifier = Modifier.padding(bottom = 8.dp),
    )
}

@Composable
private fun UnitPill(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val c = LumiThemeDefaults.colors
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) c.primary else c.surfaceSoft)
            .border(
                BorderStroke(1.dp, if (isSelected) c.primary else c.borderSoft),
                RoundedCornerShape(12.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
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

@Composable
private fun StepperCard(
    valueText: String,
    hint: String,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
) {
    val c = LumiThemeDefaults.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(c.surfaceSoft)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            Text(
                text = valueText,
                fontFamily = ManropeFontFamily,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = c.textPrimary,
            )
            Text(
                text = hint,
                fontFamily = ManropeFontFamily,
                fontSize = 12.sp,
                color = c.textSubtle,
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onDecrease,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(c.cardSurface)
                    .border(1.dp, c.borderSoft, CircleShape),
            ) {
                Icon(Icons.Outlined.Remove, contentDescription = null, tint = c.primary, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            IconButton(
                onClick = onIncrease,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(c.cardSurface)
                    .border(1.dp, c.borderSoft, CircleShape),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, tint = c.primary, modifier = Modifier.size(18.dp))
            }
        }
    }
}
