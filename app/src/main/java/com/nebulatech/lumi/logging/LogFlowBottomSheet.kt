package com.nebulatech.lumi.logging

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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ModeNight
import androidx.compose.material.icons.outlined.SentimentSatisfied
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nebulatech.lumi.R
import com.nebulatech.lumi.analytics.AnalyticsConstants
import com.nebulatech.lumi.analytics.LocalAnalyticsTracker
import com.nebulatech.lumi.analytics.TrackScreenView
import com.nebulatech.lumi.data.model.DailyLog
import com.nebulatech.lumi.data.model.FlowIntensityType
import com.nebulatech.lumi.data.model.MoodType
import com.nebulatech.lumi.ui.theme.LiterataFontFamily
import com.nebulatech.lumi.ui.theme.LumiThemeDefaults
import com.nebulatech.lumi.ui.theme.ManropeFontFamily
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

enum class FlowIntensity(val label: String) {
    SPOTTING("Spotting"),
    LIGHT("Light"),
    MEDIUM("Medium"),
    HEAVY("Heavy"),
}

enum class MoodItem(val label: String, val icon: ImageVector) {
    CALM("Calm", Icons.Outlined.SentimentSatisfied),
    ENERGETIC("Energetic", Icons.Outlined.Bolt),
    SENSITIVE("Sensitive", Icons.Outlined.WaterDrop),
    TIRED("Tired", Icons.Outlined.ModeNight),
}

private val DEFAULT_SYMPTOMS = listOf("Cramps", "Bloating", "Headache", "Fatigue", "Backache")
private val FERTILITY_TAGS = listOf(
    "Egg White Mucus",
    "Watery Mucus",
    "Creamy Mucus",
    "Sticky Mucus",
    "Intimacy",
    "Medication",
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LogFlowBottomSheet(
    onDismissRequest: () -> Unit,
    initialDate: LocalDate = LocalDate.now(),
    initialFlow: FlowIntensity? = FlowIntensity.MEDIUM,
    initialSymptoms: Set<String> = emptySet(),
    customSymptomNames: List<String> = emptyList(),
    initialExpandDetails: Boolean = false,
    isSaving: Boolean = false,
    logForDateProvider: ((LocalDate) -> Flow<DailyLog?>)? = null,
    onAddCustomSymptom: ((String) -> Unit)? = null,
    onSaveLog: (LocalDate, FlowIntensity?, Set<String>, MoodItem?, String?) -> Unit = { _, _, _, _, _ -> },
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    modifier: Modifier = Modifier,
) {
    val c = LumiThemeDefaults.colors
    val tracker = LocalAnalyticsTracker.current
    TrackScreenView(AnalyticsConstants.Screens.DAILY_LOG)

    var selectedDate by remember(initialDate) { mutableStateOf(initialDate) }
    val showDatePicker = remember { mutableStateOf(false) }
    var selectedFlow by remember(initialFlow) { mutableStateOf(initialFlow) }
    var selectedSymptoms by remember(initialDate, initialSymptoms) { mutableStateOf(initialSymptoms) }
    var selectedMood by remember { mutableStateOf<MoodItem?>(null) }
    var dailyNotes by remember { mutableStateOf("") }
    var isMoreDetailsExpanded by remember(initialExpandDetails) { mutableStateOf(initialExpandDetails) }
    var showAddCustomDialog by remember { mutableStateOf(false) }
    var customInput by remember { mutableStateOf("") }

    LaunchedEffect(selectedDate, logForDateProvider) {
        if (logForDateProvider == null) return@LaunchedEffect
        val existingLog = logForDateProvider(selectedDate).first()
        if (existingLog != null) {
            selectedFlow = existingLog.flowIntensity.toUiFlow()
            selectedMood = existingLog.mood.toUiMood()
            dailyNotes = existingLog.notes.orEmpty()
            val savedSymptoms = existingLog.symptoms.map { it.symptomDisplayName }.toSet()
            selectedSymptoms = if (selectedDate == initialDate && initialSymptoms.isNotEmpty()) {
                savedSymptoms + initialSymptoms
            } else {
                savedSymptoms
            }
            if (selectedSymptoms.isNotEmpty() || selectedMood != null || dailyNotes.isNotBlank()) {
                isMoreDetailsExpanded = true
            }
        } else {
            selectedFlow = if (selectedDate == initialDate) initialFlow else null
            selectedMood = null
            dailyNotes = ""
            selectedSymptoms = if (selectedDate == initialDate) initialSymptoms else emptySet()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = c.cardSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 10.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(c.outlineVariant),
            )
        },
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.daily_log_title),
                    fontFamily = LiterataFontFamily,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = c.textPrimary,
                )

                IconButton(
                    onClick = {
                        tracker.trackButtonClick(
                            buttonName = AnalyticsConstants.Buttons.CANCEL_DAILY_LOG,
                            screenName = AnalyticsConstants.Screens.DAILY_LOG,
                        )
                        onDismissRequest()
                    },
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.close_desc),
                        tint = c.textStrong,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Date Selection Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.log_date_label),
                    fontFamily = ManropeFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = c.textStrong,
                )

                val displayDateText = remember(selectedDate) {
                    val today = LocalDate.now()
                    val yesterday = today.minusDays(1)
                    when {
                        selectedDate.isEqual(today) -> "Today, ${selectedDate.format(DateTimeFormatter.ofPattern("MMM d"))}"
                        selectedDate.isEqual(yesterday) -> "Yesterday, ${selectedDate.format(DateTimeFormatter.ofPattern("MMM d"))}"
                        else -> selectedDate.format(DateTimeFormatter.ofPattern("EEE, MMM d, yyyy"))
                    }
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(c.surfaceSoft)
                        .border(BorderStroke(1.dp, c.borderSoft), RoundedCornerShape(12.dp))
                        .clickable { showDatePicker.value = true }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.DateRange,
                        contentDescription = stringResource(R.string.select_date_desc),
                        tint = c.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = displayDateText,
                        fontFamily = ManropeFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = c.textPrimary,
                    )
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = c.textSubtle,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 12.dp),
                color = c.dividerSubtle,
            )

            // Flow Intensity
            Text(
                text = stringResource(R.string.flow_intensity_label),
                fontFamily = ManropeFontFamily,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = c.textStrong,
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FlowIntensity.entries.forEach { flow ->
                    val isSelected = selectedFlow == flow
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .height(94.dp)
                            .clickable { selectedFlow = if (isSelected) null else flow },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) c.roseTintLightest else c.surfaceContainerLow,
                        ),
                        border = if (isSelected) BorderStroke(1.5.dp, c.primary) else null,
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 6.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            when (flow) {
                                FlowIntensity.SPOTTING -> {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(c.roseTintMedium.copy(alpha = 0.6f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(c.primary.copy(alpha = 0.75f)),
                                        )
                                    }
                                }
                                FlowIntensity.LIGHT -> {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(c.roseTintMedium),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(c.primary),
                                        )
                                    }
                                }
                                FlowIntensity.MEDIUM -> {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(c.roseTintMedium),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(CircleShape)
                                                .background(c.primary),
                                        )
                                    }
                                }
                                FlowIntensity.HEAVY -> {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(c.primary),
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = flow.label,
                                fontFamily = ManropeFontFamily,
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) c.primary else c.textStrong,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Expandable Accordion: Symptoms, Fertility Tags, Mood & Notes
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { isMoreDetailsExpanded = !isMoreDetailsExpanded },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isMoreDetailsExpanded || selectedSymptoms.isNotEmpty() || selectedMood != null || dailyNotes.isNotBlank()) {
                        c.roseTintLightest
                    } else {
                        c.surfaceWarm
                    },
                ),
                border = BorderStroke(
                    1.dp,
                    if (selectedSymptoms.isNotEmpty() || selectedMood != null || dailyNotes.isNotBlank()) {
                        c.primary.copy(alpha = 0.3f)
                    } else {
                        c.borderSoft
                    },
                ),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Symptoms, Tags, Mood & Notes",
                                    fontFamily = ManropeFontFamily,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = c.textPrimary,
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = when {
                                    selectedSymptoms.isEmpty() && selectedMood == null && dailyNotes.isBlank() ->
                                        "Tap to log symptoms, mucus, mood or notes"
                                    else -> buildList {
                                        if (selectedSymptoms.isNotEmpty()) add("${selectedSymptoms.size} tags")
                                        selectedMood?.let { add(it.label) }
                                        if (dailyNotes.isNotBlank()) add("Note added")
                                    }.joinToString(" • ")
                                },
                                fontFamily = ManropeFontFamily,
                                fontSize = 12.sp,
                                color = if (selectedSymptoms.isNotEmpty() || selectedMood != null || dailyNotes.isNotBlank()) {
                                    c.primary
                                } else {
                                    c.textSubtle
                                },
                            )
                        }

                        Icon(
                            imageVector = if (isMoreDetailsExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = if (isMoreDetailsExpanded) "Collapse" else "Expand",
                            tint = c.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    AnimatedVisibility(
                        visible = isMoreDetailsExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut(),
                    ) {
                        Column(modifier = Modifier.padding(top = 14.dp)) {
                            HorizontalDivider(color = c.dividerSubtle)
                            Spacer(modifier = Modifier.height(12.dp))

                            // Symptoms + Custom
                            Text(
                                text = stringResource(R.string.symptoms_label),
                                fontFamily = ManropeFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = c.textStrong,
                            )
                            Spacer(modifier = Modifier.height(8.dp))

                            val symptomChips = (DEFAULT_SYMPTOMS + customSymptomNames + selectedSymptoms)
                                .filterNot { it in FERTILITY_TAGS }
                                .distinct()
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                symptomChips.forEach { symptom ->
                                    TagChip(
                                        label = symptom,
                                        isSelected = selectedSymptoms.contains(symptom),
                                        onClick = {
                                            selectedSymptoms = if (selectedSymptoms.contains(symptom)) {
                                                selectedSymptoms - symptom
                                            } else {
                                                selectedSymptoms + symptom
                                            }
                                        },
                                    )
                                }
                                if (onAddCustomSymptom != null) {
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(c.surfaceSoft)
                                            .border(BorderStroke(1.dp, c.primary.copy(alpha = 0.5f)), RoundedCornerShape(16.dp))
                                            .clickable { showAddCustomDialog = true }
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Add,
                                            contentDescription = null,
                                            tint = c.primary,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Custom",
                                            fontFamily = ManropeFontFamily,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = c.primary,
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Cervical Mucus & Fertility Tags
                            Text(
                                text = "Cervical Mucus & Fertility",
                                fontFamily = ManropeFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = c.textStrong,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                FERTILITY_TAGS.forEach { tag ->
                                    TagChip(
                                        label = tag,
                                        isSelected = selectedSymptoms.contains(tag),
                                        onClick = {
                                            selectedSymptoms = if (selectedSymptoms.contains(tag)) {
                                                selectedSymptoms - tag
                                            } else {
                                                selectedSymptoms + tag
                                            }
                                        },
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Mood Selection
                            Text(
                                text = stringResource(R.string.mood_label),
                                fontFamily = ManropeFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = c.textStrong,
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceAround,
                            ) {
                                MoodItem.entries.forEach { mood ->
                                    val isSelected = selectedMood == mood
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.clickable {
                                            selectedMood = if (isSelected) null else mood
                                        },
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(CircleShape)
                                                .background(if (isSelected) c.primary else c.cardSurface)
                                                .border(
                                                    BorderStroke(1.dp, if (isSelected) c.primary else c.borderSoft),
                                                    CircleShape,
                                                ),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = mood.icon,
                                                contentDescription = mood.label,
                                                tint = if (isSelected) Color.White else c.textStrong,
                                                modifier = Modifier.size(22.dp),
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = mood.label,
                                            fontFamily = ManropeFontFamily,
                                            fontSize = 11.5.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSelected) c.primary else c.textStrong,
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Daily Notes
                            Text(
                                text = "Daily Notes (Optional)",
                                fontFamily = ManropeFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = c.textStrong,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = dailyNotes,
                                onValueChange = { dailyNotes = it },
                                placeholder = {
                                    Text(
                                        text = "Add context (sleep, travel, meds, stress…)",
                                        fontFamily = ManropeFontFamily,
                                        fontSize = 13.sp,
                                        color = c.textSubtle,
                                    )
                                },
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = c.primary,
                                    unfocusedBorderColor = c.borderSoft,
                                    focusedContainerColor = c.cardSurface,
                                    unfocusedContainerColor = c.cardSurface,
                                    focusedTextColor = c.textPrimary,
                                    unfocusedTextColor = c.textPrimary,
                                ),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Button(
                onClick = {
                    tracker.trackButtonClick(
                        buttonName = AnalyticsConstants.Buttons.SAVE_DAILY_LOG,
                        screenName = AnalyticsConstants.Screens.DAILY_LOG,
                    )
                    tracker.trackEvent(
                        AnalyticsConstants.Events.LOG_SAVED,
                        mapOf("log_type" to "daily_log"),
                    )
                    onSaveLog(selectedDate, selectedFlow, selectedSymptoms, selectedMood, dailyNotes)
                },
                enabled = !isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = c.primary),
            ) {
                Text(
                    text = stringResource(R.string.save_log_button),
                    fontFamily = ManropeFontFamily,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showAddCustomDialog && onAddCustomSymptom != null) {
        AlertDialog(
            onDismissRequest = {
                showAddCustomDialog = false
                customInput = ""
            },
            containerColor = c.cardSurface,
            title = {
                Text(
                    text = "Add Custom Symptom",
                    fontFamily = ManropeFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = c.textPrimary,
                )
            },
            text = {
                OutlinedTextField(
                    value = customInput,
                    onValueChange = { customInput = it },
                    singleLine = true,
                    placeholder = { Text("e.g., Cravings, Brain fog") },
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = customInput.trim()
                        if (trimmed.isNotEmpty()) {
                            onAddCustomSymptom(trimmed)
                            selectedSymptoms = selectedSymptoms + trimmed
                        }
                        customInput = ""
                        showAddCustomDialog = false
                    },
                ) {
                    Text("Add", fontFamily = ManropeFontFamily, fontWeight = FontWeight.Bold, color = c.primary)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        customInput = ""
                        showAddCustomDialog = false
                    },
                ) {
                    Text(stringResource(R.string.cancel_button), fontFamily = ManropeFontFamily, color = c.textMuted)
                }
            },
        )
    }

    if (showDatePicker.value) {
        val initialSelectedMillis = remember(selectedDate) {
            selectedDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }
        val maxDateMillis = remember {
            LocalDate.now().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialSelectedMillis,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis <= maxDateMillis
                override fun isSelectableYear(year: Int): Boolean = year <= LocalDate.now().year
            },
        )

        val lumiDatePickerColors = DatePickerDefaults.colors(
            containerColor = c.surfaceWarm,
            titleContentColor = c.primary,
            headlineContentColor = c.primary,
            weekdayContentColor = c.textMuted,
            subheadContentColor = c.textSecondary,
            yearContentColor = c.textPrimary,
            currentYearContentColor = c.primary,
            selectedYearContentColor = Color.White,
            selectedYearContainerColor = c.primary,
            dayContentColor = c.textPrimary,
            selectedDayContentColor = Color.White,
            selectedDayContainerColor = c.primary,
            todayContentColor = c.primary,
            todayDateBorderColor = c.primary,
        )

        DatePickerDialog(
            onDismissRequest = { showDatePicker.value = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            selectedDate = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                        }
                        showDatePicker.value = false
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = c.primary),
                ) {
                    Text(stringResource(R.string.ok_button), fontFamily = ManropeFontFamily, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDatePicker.value = false },
                    colors = ButtonDefaults.textButtonColors(contentColor = c.textMuted),
                ) {
                    Text(stringResource(R.string.cancel_button), fontFamily = ManropeFontFamily)
                }
            },
            shape = RoundedCornerShape(28.dp),
            colors = lumiDatePickerColors,
        ) {
            DatePicker(state = datePickerState, colors = lumiDatePickerColors)
        }
    }
}

@Composable
private fun TagChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val c = LumiThemeDefaults.colors
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (isSelected) c.primary else c.cardSurface)
            .then(if (!isSelected) Modifier.border(BorderStroke(1.dp, c.borderSoft), RoundedCornerShape(16.dp)) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 6.dp),
    ) {
        Text(
            text = label,
            fontFamily = ManropeFontFamily,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = if (isSelected) Color.White else c.textStrong,
        )
    }
}

private fun FlowIntensityType?.toUiFlow(): FlowIntensity? = when (this) {
    FlowIntensityType.SPOTTING -> FlowIntensity.SPOTTING
    FlowIntensityType.LIGHT -> FlowIntensity.LIGHT
    FlowIntensityType.MEDIUM -> FlowIntensity.MEDIUM
    FlowIntensityType.HEAVY -> FlowIntensity.HEAVY
    FlowIntensityType.NONE, null -> null
}

private fun MoodType?.toUiMood(): MoodItem? = when (this) {
    MoodType.CALM -> MoodItem.CALM
    MoodType.ENERGETIC -> MoodItem.ENERGETIC
    MoodType.SENSITIVE -> MoodItem.SENSITIVE
    MoodType.TIRED -> MoodItem.TIRED
    null -> null
}
