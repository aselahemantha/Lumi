package com.nebulatech.lumi.home.layouts

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Alignment
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nebulatech.lumi.analytics.AnalyticsConstants
import com.nebulatech.lumi.analytics.LocalAnalyticsTracker
import com.nebulatech.lumi.data.model.LhTest
import com.nebulatech.lumi.home.components.BasalBodyTempChartCard
import com.nebulatech.lumi.home.components.BbtChartPoint
import com.nebulatech.lumi.home.components.FertilityHeaderCard
import com.nebulatech.lumi.home.components.HomeTab
import com.nebulatech.lumi.home.components.HomeTopBar
import com.nebulatech.lumi.home.components.LhStripGalleryCard
import com.nebulatech.lumi.home.components.LibraryFeaturedCard
import com.nebulatech.lumi.home.components.LogEntryItem
import com.nebulatech.lumi.home.components.LumiBottomNavigationBar
import com.nebulatech.lumi.home.components.LumiInsightCard
import com.nebulatech.lumi.home.components.TodaysLogsCard
import com.nebulatech.lumi.logging.LogBBTBottomSheet
import com.nebulatech.lumi.logging.LogFlowBottomSheet
import com.nebulatech.lumi.logging.LogLHTestBottomSheet
import com.nebulatech.lumi.logging.LoggingAction
import com.nebulatech.lumi.logging.LoggingEvent
import com.nebulatech.lumi.logging.LoggingViewModel
import com.nebulatech.lumi.ui.theme.LiterataFontFamily
import com.nebulatech.lumi.ui.theme.LumiTheme
import com.nebulatech.lumi.ui.theme.LumiThemeDefaults
import com.nebulatech.lumi.ui.theme.ManropeFontFamily
import com.nebulatech.lumi.ui.theme.SuccessContainer
import com.nebulatech.lumi.ui.theme.SuccessGreen

/**
 * Layout 3: High Fertility Dashboard Screen
 * Triggered during FERTILE_WINDOW phase.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FertilityDashboardHomeScreen(
    modifier: Modifier = Modifier,
    userName: String = "",
    fertilityDescription: String = "",
    insightTitle: String = "Peak Fertility Window",
    insightText: String = "Your luteinizing hormone (LH) is surging. Likelihood of ovulation is peaking over the next 24–48 hours.",
    todaysLogs: List<LogEntryItem> = emptyList(),
    todayBbtTemperature: String? = null,
    bbtPoints: List<BbtChartPoint> = emptyList(),
    preferredTempUnit: String = "F",
    ovulationConfirmationText: String? = null,
    recentLhTests: List<LhTest> = emptyList(),
    currentCycleDay: Int = 14,
    loggingViewModel: LoggingViewModel? = null,
    onLogBBTClick: () -> Unit = {},
    onLogLHClick: () -> Unit = {},
    onAddMoreLogsClick: () -> Unit = {},
    onReadArticleClick: () -> Unit = {},
    onNotificationClick: () -> Unit = {},
    onTabSelected: (HomeTab) -> Unit = {}
) {
    val c = LumiThemeDefaults.colors
    var showBBTSheet by remember { mutableStateOf(false) }
    var showLHSheet by remember { mutableStateOf(false) }
    var showFlowSheet by remember { mutableStateOf(false) }
    var showLhArticleSheet by remember { mutableStateOf(false) }
    val tracker = LocalAnalyticsTracker.current
    val context = LocalContext.current
    val loggingState = loggingViewModel?.state?.collectAsStateWithLifecycle()?.value
    val customSymptomNames = loggingViewModel?.customSymptomNames?.collectAsStateWithLifecycle()?.value.orEmpty()

    LaunchedEffect(loggingViewModel) {
        loggingViewModel?.events?.collect { event ->
            when (event) {
                is LoggingEvent.BbtSaved -> {
                    showBBTSheet = false
                    Toast.makeText(context, "BBT reading saved", Toast.LENGTH_SHORT).show()
                }
                is LoggingEvent.LhSaved -> {
                    showLHSheet = false
                    Toast.makeText(context, "LH test saved", Toast.LENGTH_SHORT).show()
                }
                is LoggingEvent.FlowSaved -> {
                    showFlowSheet = false
                    Toast.makeText(context, "Daily log saved", Toast.LENGTH_SHORT).show()
                }
                is LoggingEvent.SaveError -> {
                    Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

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
            FertilityHeaderCard(
                statusTag = "CURRENT STATUS",
                title = "High Fertility Today",
                description = fertilityDescription.ifBlank {
                    "You are in your peak fertility window."
                },
                onLogBBTClick = {
                    tracker.trackButtonClick("btn_log_bbt", AnalyticsConstants.Screens.HOME)
                    showBBTSheet = true
                    onLogBBTClick()
                },
                onLogLHClick = {
                    tracker.trackButtonClick("btn_log_lh", AnalyticsConstants.Screens.HOME)
                    showLHSheet = true
                    onLogLHClick()
                }
            )

            ovulationConfirmationText?.let { confirmation ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = SuccessContainer),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = SuccessGreen,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = confirmation,
                            fontFamily = ManropeFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SuccessGreen,
                        )
                    }
                }
            }

            LumiInsightCard(
                title = insightTitle,
                text = insightText
            )

            BasalBodyTempChartCard(
                points = bbtPoints,
                currentCycleDay = currentCycleDay,
                todayTemperature = todayBbtTemperature,
                onLogBBTClick = {
                    tracker.trackButtonClick("btn_log_bbt", AnalyticsConstants.Screens.HOME)
                    showBBTSheet = true
                    onLogBBTClick()
                }
            )

            LhStripGalleryCard(
                tests = recentLhTests,
                onLogLhClick = {
                    tracker.trackButtonClick("btn_log_lh", AnalyticsConstants.Screens.HOME)
                    showLHSheet = true
                    onLogLHClick()
                },
            )

            TodaysLogsCard(
                logs = todaysLogs,
                onAddMoreLogsClick = {
                    tracker.trackButtonClick(AnalyticsConstants.Buttons.QUICK_LOG_TODAY, AnalyticsConstants.Screens.HOME)
                    showFlowSheet = true
                    onAddMoreLogsClick()
                }
            )

            LibraryFeaturedCard(
                title = "Understanding LH Surges",
                onReadArticleClick = {
                    tracker.trackButtonClick("btn_read_article_lh", AnalyticsConstants.Screens.HOME)
                    showLhArticleSheet = true
                    onReadArticleClick()
                }
            )

            Spacer(modifier = Modifier.height(16.dp))
        }

        if (showBBTSheet) {
            LogBBTBottomSheet(
                initialUnit = preferredTempUnit.ifBlank { bbtPoints.lastOrNull()?.unit ?: "F" },
                isSaving = loggingState?.isSaving == true,
                onDismissRequest = { showBBTSheet = false },
                onSaveReading = { tempStr, unit, disturbedSleep, feverIllness, readingTime ->
                    loggingViewModel?.onAction(
                        LoggingAction.SaveBbt(
                            temperatureStr = tempStr,
                            temperatureUnit = unit,
                            disturbedSleep = disturbedSleep,
                            feverIllness = feverIllness,
                            readingTime = readingTime,
                        )
                    ) ?: run { showBBTSheet = false }
                }
            )
        }

        if (showLHSheet) {
            LogLHTestBottomSheet(
                isSaving = loggingState?.isSaving == true,
                onDismissRequest = { showLHSheet = false },
                onSaveResult = { intensity, brand, photoPath ->
                    loggingViewModel?.onAction(
                        LoggingAction.SaveLhTest(
                            intensity = intensity,
                            brand = brand.takeIf { it.isNotBlank() },
                            photoLocalPath = photoPath,
                        )
                    ) ?: run { showLHSheet = false }
                }
            )
        }

        if (showFlowSheet) {
            LogFlowBottomSheet(
                initialFlow = null,
                customSymptomNames = customSymptomNames,
                isSaving = loggingState?.isSaving == true,
                logForDateProvider = loggingViewModel?.let { vm -> vm::observeLogForDate },
                onAddCustomSymptom = loggingViewModel?.let { vm -> vm::addCustomSymptom },
                onDismissRequest = { showFlowSheet = false },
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
                    ) ?: run { showFlowSheet = false }
                }
            )
        }

        if (showLhArticleSheet) {
            ModalBottomSheet(
                onDismissRequest = { showLhArticleSheet = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = c.cardSurface,
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "Understanding LH Surges",
                        fontFamily = LiterataFontFamily,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = c.primary,
                    )
                    Text(
                        text = "Luteinizing hormone (LH) rises sharply right before ovulation. Ovulation usually occurs 24 to 36 hours after the first positive or peak LH test.",
                        fontFamily = ManropeFontFamily,
                        fontSize = 14.sp,
                        lineHeight = 21.sp,
                        color = c.textPrimary,
                    )
                    Text(
                        text = "Reading Your Test Strip",
                        fontFamily = ManropeFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = c.textPrimary,
                    )
                    Text(
                        text = "• Low: The test line is noticeably lighter than the control line.\n• High: The test line is about as dark as the control line.\n• Peak: The test line is darker than the control line, signaling ovulation is imminent.",
                        fontFamily = ManropeFontFamily,
                        fontSize = 14.sp,
                        lineHeight = 21.sp,
                        color = c.textSecondary,
                    )
                    Text(
                        text = "Pairing LH with BBT",
                        fontFamily = ManropeFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = c.textPrimary,
                    )
                    Text(
                        text = "An LH test helps predict ovulation ahead of time, while a sustained rise in morning basal body temperature (BBT) confirms that ovulation has likely already occurred.",
                        fontFamily = ManropeFontFamily,
                        fontSize = 14.sp,
                        lineHeight = 21.sp,
                        color = c.textSecondary,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Button(
                        onClick = { showLhArticleSheet = false },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = c.primary),
                    ) {
                        Text(
                            text = "Got it",
                            fontFamily = ManropeFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun FertilityDashboardHomeScreenPreview() {
    LumiTheme {
        FertilityDashboardHomeScreen()
    }
}
