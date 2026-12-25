package com.nebulatech.lumi.home.layouts

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.Healing
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.SentimentDissatisfied
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nebulatech.lumi.R
import com.nebulatech.lumi.analytics.AnalyticsConstants
import com.nebulatech.lumi.analytics.LocalAnalyticsTracker
import com.nebulatech.lumi.home.components.HomeTab
import com.nebulatech.lumi.home.components.HomeTopBar
import com.nebulatech.lumi.home.components.LateLutealHeaderCard
import com.nebulatech.lumi.home.components.LogSymptomsSection
import com.nebulatech.lumi.home.components.LumiBottomNavigationBar
import com.nebulatech.lumi.home.components.LumiInsightPinkCard
import com.nebulatech.lumi.home.components.SymptomCategory
import com.nebulatech.lumi.home.components.ThirtyDayTrendsCard
import com.nebulatech.lumi.logging.LogFlowBottomSheet
import com.nebulatech.lumi.logging.LoggingAction
import com.nebulatech.lumi.logging.LoggingEvent
import com.nebulatech.lumi.logging.LoggingViewModel
import com.nebulatech.lumi.ui.theme.LumiTheme
import com.nebulatech.lumi.ui.theme.LumiThemeDefaults
import com.nebulatech.lumi.ui.theme.ManropeFontFamily

/**
 * Layout 1: Late Luteal / Symptom Grid Screen
 * Triggered during LATE_LUTEAL phase.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LateLutealHomeScreen(
    modifier: Modifier = Modifier,
    cycleDay: Int = 24,
    progressRatio: Float = 0.85f,
    userName: String = "",
    insightText: String = "",
    mostFrequentSymptom: String? = null,
    todaysSymptomNames: Set<String> = emptySet(),
    loggingViewModel: LoggingViewModel? = null,
    onViewAllSymptoms: () -> Unit = {},
    onNotificationClick: () -> Unit = {},
    onTabSelected: (HomeTab) -> Unit = {}
) {
    val c = LumiThemeDefaults.colors
    var showLogSheet by remember { mutableStateOf(false) }
    var expandSheetDetails by remember { mutableStateOf(false) }
    var showAddCustomDialog by remember { mutableStateOf(false) }
    var customSymptomInput by remember { mutableStateOf("") }
    var customSymptoms by remember { mutableStateOf(listOf<String>()) }
    var selectedSymptoms by remember(todaysSymptomNames) { mutableStateOf(todaysSymptomNames) }
    val tracker = LocalAnalyticsTracker.current
    val context = LocalContext.current
    val loggingState = loggingViewModel?.state?.collectAsStateWithLifecycle()?.value
    val persistedCustomSymptoms = loggingViewModel?.customSymptomNames?.collectAsStateWithLifecycle()?.value.orEmpty()

    LaunchedEffect(loggingViewModel) {
        loggingViewModel?.events?.collect { event ->
            when (event) {
                is LoggingEvent.FlowSaved -> {
                    showLogSheet = false
                    Toast.makeText(context, "Daily log saved", Toast.LENGTH_SHORT).show()
                }
                is LoggingEvent.SaveError -> {
                    Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
                }
                else -> Unit
            }
        }
    }

    val defaultSymptomCategories = listOf(
        SymptomCategory("energy", "Energy", Icons.Outlined.Spa),
        SymptomCategory("mood", "Mood", Icons.Outlined.SentimentDissatisfied),
        SymptomCategory("skin", "Skin", Icons.Outlined.Face),
        SymptomCategory("digestion", "Digestion", Icons.Outlined.Restaurant),
        SymptomCategory("pain", "Pain", Icons.Outlined.Healing),
    )
    val allExtraSymptoms = (persistedCustomSymptoms + customSymptoms + todaysSymptomNames)
        .filter { name -> defaultSymptomCategories.none { it.name.equals(name, ignoreCase = true) } }
        .distinct()
    val symptomCards = defaultSymptomCategories.map {
        it.copy(isSelected = selectedSymptoms.contains(it.name))
    } + allExtraSymptoms.map { name ->
        SymptomCategory(
            id = "custom_${name.lowercase()}",
            name = name,
            icon = Icons.Outlined.Healing,
            isSelected = selectedSymptoms.contains(name),
        )
    } + SymptomCategory("add", "Add Custom", Icons.Outlined.Add, isCustom = true)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            HomeTopBar(
                userName = userName,
                showNotificationBell = true,
                onNotificationClick = onNotificationClick,
                onProfileClick = { onTabSelected(HomeTab.PROFILE) }
            )
        },
        bottomBar = {
            LumiBottomNavigationBar(
                selectedTab = HomeTab.TODAY,
                onTabSelected = onTabSelected
            )
        },
        containerColor = c.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            LateLutealHeaderCard(
                dayNumber = cycleDay,
                title = "Late Luteal Phase",
                description = "Progesterone is dropping. You may notice shifts in energy and mood.",
                progressRatio = progressRatio
            )

            // Direct Flow / Period Start Button if period arrives early
            OutlinedButton(
                onClick = {
                    tracker.trackButtonClick("btn_period_started_early_flow", AnalyticsConstants.Screens.HOME)
                    showLogSheet = true
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, c.primary.copy(alpha = 0.5f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = c.primary
                )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.WaterDrop,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.period_started_early),
                        fontFamily = ManropeFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            LogSymptomsSection(
                symptoms = symptomCards,
                onSymptomToggle = { symptom ->
                    if (symptom.isCustom) {
                        showAddCustomDialog = true
                    } else {
                        selectedSymptoms = if (selectedSymptoms.contains(symptom.name)) {
                            selectedSymptoms - symptom.name
                        } else {
                            selectedSymptoms + symptom.name
                        }
                    }
                },
                onSaveClick = {
                    tracker.trackButtonClick(AnalyticsConstants.Buttons.QUICK_LOG_TODAY, AnalyticsConstants.Screens.HOME)
                    if (loggingViewModel != null && selectedSymptoms.isNotEmpty()) {
                        loggingViewModel.saveQuickSymptoms(selectedSymptoms)
                    } else {
                        expandSheetDetails = true
                        showLogSheet = true
                    }
                },
                onViewAllClick = {
                    tracker.trackButtonClick("btn_view_all_symptoms", AnalyticsConstants.Screens.HOME)
                    expandSheetDetails = true
                    showLogSheet = true
                    onViewAllSymptoms()
                }
            )

            LumiInsightPinkCard(
                insightText = insightText.ifBlank {
                    "Estrogen and progesterone taper down around Day $cycleDay. Staying well-hydrated and getting restful sleep can help ease pre-menstrual shifts."
                },
                actionText = "Action: Prioritize hydration and magnesium-rich foods today."
            )

            ThirtyDayTrendsCard(
                mostFrequentSymptom = mostFrequentSymptom
            )

            Spacer(modifier = Modifier.height(16.dp))
        }

        if (showLogSheet) {
            LogFlowBottomSheet(
                initialFlow = null,
                initialSymptoms = selectedSymptoms,
                customSymptomNames = allExtraSymptoms,
                initialExpandDetails = expandSheetDetails,
                isSaving = loggingState?.isSaving == true,
                logForDateProvider = loggingViewModel?.let { vm -> vm::observeLogForDate },
                onAddCustomSymptom = loggingViewModel?.let { vm -> vm::addCustomSymptom },
                onDismissRequest = {
                    showLogSheet = false
                    expandSheetDetails = false
                },
                onSaveLog = { date, flow, symptoms, mood, notes ->
                    loggingViewModel?.onAction(
                        LoggingAction.SaveFlowLog(
                            flow = flow,
                            mood = mood,
                            symptoms = symptoms,
                            logDate = date,
                            notes = notes,
                            updateNotes = true,
                        )
                    ) ?: run { showLogSheet = false }
                }
            )
        }

        if (showAddCustomDialog) {
            AlertDialog(
                onDismissRequest = {
                    showAddCustomDialog = false
                    customSymptomInput = ""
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
                        value = customSymptomInput,
                        onValueChange = { customSymptomInput = it },
                        singleLine = true,
                        placeholder = { Text("e.g., Cravings, Brain fog") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val trimmed = customSymptomInput.trim()
                            if (trimmed.isNotEmpty()) {
                                if (customSymptoms.none { it.equals(trimmed, ignoreCase = true) }) {
                                    customSymptoms = customSymptoms + trimmed
                                }
                                loggingViewModel?.addCustomSymptom(trimmed)
                                selectedSymptoms = selectedSymptoms + trimmed
                            }
                            customSymptomInput = ""
                            showAddCustomDialog = false
                        },
                    ) {
                        Text("Add", fontFamily = ManropeFontFamily, fontWeight = FontWeight.Bold, color = c.primary)
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            customSymptomInput = ""
                            showAddCustomDialog = false
                        },
                    ) {
                        Text(stringResource(R.string.cancel_button), fontFamily = ManropeFontFamily)
                    }
                },
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun LateLutealHomeScreenPreview() {
    LumiTheme {
        LateLutealHomeScreen(cycleDay = 24, progressRatio = 0.85f)
    }
}
