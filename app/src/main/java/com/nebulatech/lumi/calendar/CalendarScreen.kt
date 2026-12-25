package com.nebulatech.lumi.calendar

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import com.nebulatech.lumi.calendar.components.CalendarDaySummaryBottomSheet
import com.nebulatech.lumi.calendar.components.CalendarLegend
import com.nebulatech.lumi.calendar.components.CycleStatusBannerCard
import com.nebulatech.lumi.calendar.components.MonthlyCalendarCard
import com.nebulatech.lumi.calendar.components.PhaseDetailCard
import com.nebulatech.lumi.data.model.CyclePhase
import com.nebulatech.lumi.home.components.HomeTab
import com.nebulatech.lumi.home.components.LumiBottomNavigationBar
import com.nebulatech.lumi.logging.LogFlowBottomSheet
import com.nebulatech.lumi.logging.LoggingAction
import com.nebulatech.lumi.logging.LoggingEvent
import com.nebulatech.lumi.logging.LoggingViewModel
import com.nebulatech.lumi.ui.theme.LiterataFontFamily
import com.nebulatech.lumi.ui.theme.LumiTheme
import com.nebulatech.lumi.ui.theme.LumiThemeDefaults
import org.koin.androidx.compose.koinViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(modifier: Modifier = Modifier, onTabSelected: (HomeTab) -> Unit = {}) {
    val c = LumiThemeDefaults.colors
    val calendarVm: CalendarViewModel = koinViewModel()
    val loggingVm: LoggingViewModel = koinViewModel()
    val state by calendarVm.state.collectAsStateWithLifecycle()
    val loggingState by loggingVm.state.collectAsStateWithLifecycle()
    val customSymptomNames by loggingVm.customSymptomNames.collectAsStateWithLifecycle()
    val tracker = LocalAnalyticsTracker.current
    val context = LocalContext.current

    LaunchedEffect(loggingVm) {
        loggingVm.events.collect { event ->
            when (event) {
                LoggingEvent.FlowSaved -> {
                    calendarVm.onAction(CalendarAction.DismissSelectedDay)
                    Toast.makeText(context, "Daily log saved", Toast.LENGTH_SHORT).show()
                }
                is LoggingEvent.SaveError -> {
                    Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
                }
                else -> Unit
            }
        }
    }

    val formattedMonthYear = remember(state.selectedYearMonth) {
        state.selectedYearMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH))
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        bottomBar = {
            LumiBottomNavigationBar(
                selectedTab = HomeTab.CALENDAR,
                onTabSelected = onTabSelected,
            )
        },
        containerColor = c.background,
    ) { innerPadding ->
        if (state.isLoading) {
            com.nebulatech.lumi.calendar.components.CalendarScreenSkeleton(
                modifier = Modifier.padding(innerPadding),
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .statusBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Month Header Row with Interactive Navigation Arrows (< and >)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = formattedMonthYear,
                        fontFamily = LiterataFontFamily,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = c.textPrimary,
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                tracker.trackButtonClick(
                                    buttonName = AnalyticsConstants.Buttons.CALENDAR_MONTH_PREV,
                                    screenName = AnalyticsConstants.Screens.CALENDAR,
                                )
                                calendarVm.onAction(CalendarAction.ChangeMonth(state.selectedYearMonth.minusMonths(1)))
                            },
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                                contentDescription = stringResource(R.string.previous_month_desc),
                                tint = c.textStrong,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        IconButton(
                            onClick = {
                                tracker.trackButtonClick(
                                    buttonName = AnalyticsConstants.Buttons.CALENDAR_MONTH_NEXT,
                                    screenName = AnalyticsConstants.Screens.CALENDAR,
                                )
                                calendarVm.onAction(CalendarAction.ChangeMonth(state.selectedYearMonth.plusMonths(1)))
                            },
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                contentDescription = stringResource(R.string.next_month_desc),
                                tint = c.textStrong,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                }

                // 1. Monthly Calendar Grid Card (Dynamically populated from Room)
                MonthlyCalendarCard(
                    yearMonth = state.selectedYearMonth,
                    cells = state.gridCells,
                    onDayClick = { cell ->
                        tracker.trackButtonClick(
                            buttonName = AnalyticsConstants.Buttons.CALENDAR_DAY_CLICK,
                            screenName = AnalyticsConstants.Screens.CALENDAR,
                        )
                        if (cell.isCurrentMonth) {
                            calendarVm.onAction(CalendarAction.SelectDay(cell))
                        }
                    },
                )

                // 2. Calendar Legend
                CalendarLegend()

                Spacer(modifier = Modifier.height(4.dp))

                // 3. Phase Detail Info Card
                PhaseDetailCard(
                    phaseName = state.phaseDisplayName,
                    dayNumber = state.cycleDay,
                    description = state.phaseDescription,
                    daysUntilNextPeriod = state.daysUntilNextPeriod,
                    statusBadgeText = state.periodStatusBadgeText,
                    isOverdue = state.isPeriodOverdue,
                )

                // 4. Cycle Status Banner Card (View All navigates to Insights)
                CycleStatusBannerCard(
                    text = state.cycleStatusBannerText.ifBlank {
                        stringResource(R.string.calendar_cycle_steady, state.cycleLength)
                    },
                    onViewAllClick = {
                        tracker.trackButtonClick(
                            buttonName = "btn_calendar_view_insights",
                            screenName = AnalyticsConstants.Screens.CALENDAR,
                        )
                        onTabSelected(HomeTab.INSIGHTS)
                    },
                )

                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        val detail = state.selectedDayDetail
        if (detail != null && !state.isEditingSelectedDay) {
            CalendarDaySummaryBottomSheet(
                detail = detail,
                onDismissRequest = { calendarVm.onAction(CalendarAction.DismissSelectedDay) },
                onEditLogClick = { calendarVm.onAction(CalendarAction.OpenEditorForSelectedDay) },
            )
        } else if (detail != null && state.isEditingSelectedDay) {
            LogFlowBottomSheet(
                initialDate = detail.date,
                initialFlow = null,
                customSymptomNames = customSymptomNames,
                logForDateProvider = loggingVm::observeLogForDate,
                onAddCustomSymptom = loggingVm::addCustomSymptom,
                isSaving = loggingState.isSaving,
                onDismissRequest = { calendarVm.onAction(CalendarAction.CloseEditor) },
                onSaveLog = { date, flow, symptoms, mood, notes ->
                    loggingVm.onAction(
                        LoggingAction.SaveFlowLog(
                            flow = flow,
                            mood = mood,
                            symptoms = symptoms,
                            logDate = date,
                            notes = notes,
                            updateNotes = true,
                        ),
                    )
                },
            )
        }
    }
}

private fun CyclePhase.toDisplayName(): String =
    when (this) {
        CyclePhase.MENSTRUATION -> "Menstrual Phase"
        CyclePhase.FOLLICULAR -> "Follicular Phase"
        CyclePhase.FERTILE_WINDOW -> "Fertile Window"
        CyclePhase.LUTEAL -> "Luteal Phase"
        CyclePhase.LATE_LUTEAL -> "Late Luteal Phase"
        CyclePhase.PERIOD_PREDICTED -> "Period Expected"
        CyclePhase.PERIOD_MISSED -> "Period Missed"
    }

@Preview(showBackground = true)
@Composable
private fun CalendarScreenPreview() {
    LumiTheme {
        CalendarScreen()
    }
}
