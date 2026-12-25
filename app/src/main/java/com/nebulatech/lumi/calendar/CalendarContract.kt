package com.nebulatech.lumi.calendar

import com.nebulatech.lumi.calendar.components.CalendarDayType
import com.nebulatech.lumi.calendar.components.CalendarGridCell
import com.nebulatech.lumi.data.model.BbtReading
import com.nebulatech.lumi.data.model.CyclePhase
import com.nebulatech.lumi.data.model.DailyLog
import com.nebulatech.lumi.data.model.LhTest
import java.time.LocalDate
import java.time.YearMonth

data class SelectedDayDetail(
    val date: LocalDate,
    val dayType: CalendarDayType,
    val log: DailyLog? = null,
    val bbt: BbtReading? = null,
    val lhTest: LhTest? = null,
    val isFuture: Boolean = false,
)

data class CalendarState(
    val isLoading: Boolean = true,
    val selectedYearMonth: YearMonth = YearMonth.now(),
    val selectedDate: LocalDate? = null,
    val selectedDayDetail: SelectedDayDetail? = null,
    val isEditingSelectedDay: Boolean = false,
    val gridCells: List<CalendarGridCell> = emptyList(),
    val currentPhase: CyclePhase = CyclePhase.FOLLICULAR,
    val phaseDisplayName: String = "Follicular Phase",
    val cycleDay: Int = 1,
    val daysUntilNextPeriod: Int = 21,
    val periodStatusBadgeText: String = "Next period in 21 days",
    val cycleStatusBannerText: String = "",
    val isPeriodOverdue: Boolean = false,
    val overdueDays: Int = 0,
    val cycleLength: Int = 28,
    val phaseDescription: String = "",
    val userName: String = ""
)

sealed interface CalendarAction {
    data class ChangeMonth(val yearMonth: YearMonth) : CalendarAction
    data class SelectDay(val day: CalendarGridCell) : CalendarAction
    data object OpenEditorForSelectedDay : CalendarAction
    data object CloseEditor : CalendarAction
    data object DismissSelectedDay : CalendarAction
}
