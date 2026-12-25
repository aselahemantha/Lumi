package com.nebulatech.lumi.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nebulatech.lumi.calendar.components.CalendarDayType
import com.nebulatech.lumi.calendar.components.CalendarGridCell
import com.nebulatech.lumi.core.currentDateFlow
import com.nebulatech.lumi.data.model.Cycle
import com.nebulatech.lumi.data.model.CycleDefaults
import com.nebulatech.lumi.data.model.CyclePhase
import com.nebulatech.lumi.data.model.DailyLog
import com.nebulatech.lumi.data.model.FlowIntensityType
import com.nebulatech.lumi.data.repository.BbtRepository
import com.nebulatech.lumi.data.repository.CycleRepository
import com.nebulatech.lumi.data.repository.DailyLogRepository
import com.nebulatech.lumi.data.repository.LhTestRepository
import com.nebulatech.lumi.data.repository.RoomUserRepository
import com.nebulatech.lumi.data.repository.UserRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

@OptIn(ExperimentalCoroutinesApi::class)
class CalendarViewModel(
    private val userRepository: UserRepository,
    private val cycleRepository: CycleRepository,
    private val dailyLogRepository: DailyLogRepository,
    private val bbtRepository: BbtRepository,
    private val lhTestRepository: LhTestRepository,
    dateFlow: Flow<LocalDate> = currentDateFlow(),
) : ViewModel() {

    private val userId = RoomUserRepository.DEFAULT_LOCAL_USER_ID
    private val selectedYearMonth = MutableStateFlow(YearMonth.now())
    private val selectedDateFlow = MutableStateFlow<LocalDate?>(null)
    private val isEditingFlow = MutableStateFlow(false)

    val state: StateFlow<CalendarState> = combine(
        selectedYearMonth,
        dateFlow,
        selectedDateFlow,
        isEditingFlow,
    ) { ym, today, selectedDate, isEditing ->
        listOf<Any?>(ym, today, selectedDate, isEditing)
    }.flatMapLatest { tuple ->
        val ym = tuple[0] as YearMonth
        val today = tuple[1] as LocalDate
        val selectedDate = tuple[2] as LocalDate?
        val isEditing = tuple[3] as Boolean
        val startOfMonth = ym.atDay(1).minusDays(7)
        val endOfMonth = ym.atEndOfMonth().plusDays(7)

        combine(
            combine(
                userRepository.getCurrentUser(),
                cycleRepository.getAllCycles(userId),
                dailyLogRepository.getLogsInRange(userId, startOfMonth, endOfMonth),
                bbtRepository.getBbtInRange(userId, startOfMonth, endOfMonth),
                lhTestRepository.getLhTestsInRange(userId, startOfMonth, endOfMonth),
            ) { user, cycles, logs, bbtReadings, lhTests ->
                listOf<Any?>(user, cycles, logs, bbtReadings, lhTests)
            },
            combine(
                cycleRepository.getAverageCycleLength(userId),
                cycleRepository.getAveragePeriodLength(userId),
                cycleRepository.getCurrentPhase(userId, today),
            ) { avgCycleLength, avgPeriodLength, currentPhase ->
                Triple(avgCycleLength, avgPeriodLength, currentPhase)
            },
        ) { base, (avgCycleLength, avgPeriodLength, currentPhase) ->
            val user = base[0] as com.nebulatech.lumi.data.model.User?
            @Suppress("UNCHECKED_CAST")
            val cycles = base[1] as List<Cycle>
            @Suppress("UNCHECKED_CAST")
            val logs = base[2] as List<DailyLog>
            @Suppress("UNCHECKED_CAST")
            val bbtReadings = base[3] as List<com.nebulatech.lumi.data.model.BbtReading>
            @Suppress("UNCHECKED_CAST")
            val lhTests = base[4] as List<com.nebulatech.lumi.data.model.LhTest>

            val cycleDay = calculateCycleDay(cycles, today)
            val logsMap = logs.associateBy { it.logDate }
            val bbtMap = bbtReadings.associateBy { it.readingDate }
            val lhMap = lhTests.associateBy { it.testDate }
            val cells = buildCalendarGrid(ym, today, cycles, logsMap, avgCycleLength, avgPeriodLength)

            val selectedDetail = selectedDate?.let { date ->
                val dateStr = date.toString()
                val log = logsMap[dateStr]
                val type = deriveDayType(date, today, log, cycles, avgCycleLength, avgPeriodLength)
                SelectedDayDetail(
                    date = date,
                    dayType = type,
                    log = log,
                    bbt = bbtMap[dateStr],
                    lhTest = lhMap[dateStr],
                    isFuture = date.isAfter(today),
                )
            }

            val daysDiff = avgCycleLength - cycleDay
            val isOverdue = (currentPhase == CyclePhase.PERIOD_PREDICTED || currentPhase == CyclePhase.PERIOD_MISSED) && cycleDay > avgCycleLength
            val overdueDays = if (isOverdue) cycleDay - avgCycleLength else 0

            val statusBadge = when {
                currentPhase == CyclePhase.MENSTRUATION -> "Period in progress • Day $cycleDay"
                currentPhase == CyclePhase.PERIOD_MISSED -> "Period missed • $overdueDays ${if (overdueDays == 1) "day" else "days"} late"
                isOverdue -> "Period overdue by $overdueDays ${if (overdueDays == 1) "day" else "days"}"
                daysDiff == 0 || currentPhase == CyclePhase.PERIOD_PREDICTED -> "Period expected today"
                daysDiff == 1 -> "Next period in 1 day"
                daysDiff > 1 -> "Next period in $daysDiff days"
                else -> "Period overdue by ${-daysDiff} ${if (-daysDiff == 1) "day" else "days"}"
            }

            val displayName = when (currentPhase) {
                CyclePhase.MENSTRUATION -> "Menstrual Phase"
                CyclePhase.FOLLICULAR -> "Follicular Phase"
                CyclePhase.FERTILE_WINDOW -> "Fertile Window"
                CyclePhase.LUTEAL -> "Luteal Phase"
                CyclePhase.LATE_LUTEAL -> "Late Luteal Phase"
                CyclePhase.PERIOD_PREDICTED -> if (isOverdue) "Period Overdue" else "Period Expected"
                CyclePhase.PERIOD_MISSED -> "Period Missed"
            }

            val bannerText = buildCycleStatusBannerText(
                currentPhase = currentPhase,
                isOverdue = isOverdue,
                overdueDays = overdueDays,
                avgCycleLength = avgCycleLength,
                cycles = cycles,
            )

            CalendarState(
                isLoading = false,
                selectedYearMonth = ym,
                selectedDate = selectedDate,
                selectedDayDetail = selectedDetail,
                isEditingSelectedDay = isEditing,
                gridCells = cells,
                currentPhase = currentPhase,
                phaseDisplayName = displayName,
                cycleDay = cycleDay,
                daysUntilNextPeriod = daysDiff,
                periodStatusBadgeText = statusBadge,
                cycleStatusBannerText = bannerText,
                isPeriodOverdue = isOverdue,
                overdueDays = overdueDays,
                cycleLength = avgCycleLength,
                phaseDescription = buildPhaseDescription(currentPhase, isOverdue, overdueDays),
                userName = user?.name ?: ""
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CalendarState()
    )

    fun onAction(action: CalendarAction) {
        when (action) {
            is CalendarAction.ChangeMonth -> selectedYearMonth.value = action.yearMonth
            is CalendarAction.SelectDay -> {
                if (action.day.isCurrentMonth) {
                    isEditingFlow.value = false
                    selectedDateFlow.value = action.day.date ?: selectedYearMonth.value.atDay(action.day.dayNumber)
                }
            }
            CalendarAction.OpenEditorForSelectedDay -> isEditingFlow.value = true
            CalendarAction.CloseEditor -> isEditingFlow.value = false
            CalendarAction.DismissSelectedDay -> {
                isEditingFlow.value = false
                selectedDateFlow.value = null
            }
        }
    }

    private fun calculateCycleDay(cycles: List<Cycle>, targetDate: LocalDate): Int {
        val currentCycle = cycles.firstOrNull { it.isCurrent }
        return if (currentCycle != null) {
            val start = try { LocalDate.parse(currentCycle.startDate) } catch (_: Exception) { targetDate }
            maxOf(ChronoUnit.DAYS.between(start, targetDate).toInt() + 1, 1)
        } else {
            1
        }
    }

    private fun buildCalendarGrid(
        yearMonth: YearMonth,
        today: LocalDate,
        cycles: List<Cycle>,
        logsMap: Map<String, DailyLog>,
        avgCycleLength: Int,
        avgPeriodLength: Int,
    ): List<CalendarGridCell> {
        val list = mutableListOf<CalendarGridCell>()

        val firstDay = yearMonth.atDay(1)
        val startDayOfWeek = firstDay.dayOfWeek.value // 1 = Mon, 7 = Sun
        val leadingCount = startDayOfWeek - 1

        val prevMonth = yearMonth.minusMonths(1)
        val prevMonthLength = prevMonth.lengthOfMonth()

        // Leading days from previous month
        for (i in (prevMonthLength - leadingCount + 1)..prevMonthLength) {
            list.add(CalendarGridCell(dayNumber = i, isCurrentMonth = false))
        }

        // Current month days
        val currentMonthLength = yearMonth.lengthOfMonth()
        for (d in 1..currentMonthLength) {
            val date = yearMonth.atDay(d)
            val dateStr = date.toString()
            val log = logsMap[dateStr]
            val hasDotBelow = log != null && (log.symptoms.isNotEmpty() || log.mood != null)

            val type = deriveDayType(date, today, log, cycles, avgCycleLength, avgPeriodLength)

            list.add(
                CalendarGridCell(
                    dayNumber = d,
                    isCurrentMonth = true,
                    type = type,
                    hasDotBelow = hasDotBelow,
                    date = date,
                )
            )
        }

        // Trailing days from next month
        val totalCells = if (list.size > 35) 42 else 35
        val trailingCount = totalCells - list.size
        for (i in 1..trailingCount) {
            list.add(CalendarGridCell(dayNumber = i, isCurrentMonth = false))
        }

        return list
    }

    internal fun deriveDayType(
        date: LocalDate,
        today: LocalDate,
        log: DailyLog?,
        cycles: List<Cycle>,
        avgCycleLength: Int,
        avgPeriodLength: Int = CycleDefaults.DEFAULT_PERIOD_DURATION,
    ): CalendarDayType {
        // 1. Direct logged flow in Room has highest precedence
        if (log?.flowIntensity != null) {
            return when (log.flowIntensity) {
                FlowIntensityType.HEAVY, FlowIntensityType.MEDIUM -> CalendarDayType.PERIOD_HEAVY
                FlowIntensityType.LIGHT, FlowIntensityType.SPOTTING -> CalendarDayType.PERIOD_LIGHT
                FlowIntensityType.NONE -> CalendarDayType.NORMAL
            }
        }

        // 2. Cycle-based period and fertility calculation
        for (cycle in cycles) {
            val cycleStart = try { LocalDate.parse(cycle.startDate) } catch (_: Exception) { null } ?: continue
            val periodLen = cycle.periodLength ?: avgPeriodLength
            val cLength = maxOf(cycle.cycleLength ?: avgCycleLength, 1)

            // Period days within the cycle
            if (!date.isBefore(cycleStart) && date.isBefore(cycleStart.plusDays(periodLen.toLong()))) {
                return if (cycle.isCurrent && !date.isBefore(today)) {
                    // Future period day on current cycle — unconfirmed prediction
                    CalendarDayType.PERIOD_PREDICTED
                } else {
                    val isFirstOrLast = date.isEqual(cycleStart) || date.isEqual(cycleStart.plusDays(periodLen.toLong() - 1))
                    if (isFirstOrLast) CalendarDayType.PERIOD_LIGHT else CalendarDayType.PERIOD_HEAVY
                }
            }

            // Projected future cycles / missed period window for the current cycle
            if (cycle.isCurrent) {
                val predictedNextStart = cycleStart.plusDays(cLength.toLong())
                val missedThresholdDate = predictedNextStart.plusDays(CycleDefaults.MISSED_PERIOD_THRESHOLD_DAYS.toLong())
                if (!date.isBefore(predictedNextStart)) {
                    val isActualMissedDay =
                        (!today.isBefore(missedThresholdDate) && !date.isBefore(missedThresholdDate) && !date.isAfter(today)) ||
                            (cycle.isMissed && !date.isAfter(today))
                    if (isActualMissedDay) {
                        return CalendarDayType.PERIOD_MISSED
                    }

                    // Project future cycles repeating by avgCycleLength
                    val safeProjectionLength = maxOf(avgCycleLength, 1)
                    val safePeriodLen = avgPeriodLength.coerceIn(1, safeProjectionLength)
                    val daysSinceStart = ChronoUnit.DAYS.between(cycleStart, date).toInt()
                    val projectedCycleDay = (daysSinceStart % safeProjectionLength) + 1
                    val projOvuDay = maxOf(safeProjectionLength - CycleDefaults.DEFAULT_LUTEAL_PHASE_DAYS, safePeriodLen + 1)

                    return when {
                        projectedCycleDay in 1..safePeriodLen -> CalendarDayType.PERIOD_PREDICTED
                        projectedCycleDay == projOvuDay -> CalendarDayType.OVULATION
                        projectedCycleDay == projOvuDay - 1 || projectedCycleDay == projOvuDay - 2 -> CalendarDayType.FERTILE_FILLED
                        projectedCycleDay == projOvuDay - 3 || projectedCycleDay == projOvuDay - 4 || projectedCycleDay == projOvuDay + 1 -> CalendarDayType.FERTILE_OUTLINE
                        else -> CalendarDayType.NORMAL
                    }
                }
            }

            // Ovulation & Fertile window within this cycle (Day N = start + N - 1)
            val ovuDate = if (cycle.ovulationDate != null) {
                try { LocalDate.parse(cycle.ovulationDate) } catch (_: Exception) { null }
            } else {
                val ovuDay = maxOf(cLength - CycleDefaults.DEFAULT_LUTEAL_PHASE_DAYS, periodLen + 1)
                cycleStart.plusDays((ovuDay - 1).toLong())
            }

            if (ovuDate != null) {
                if (date.isEqual(ovuDate)) {
                    return CalendarDayType.OVULATION
                }
                if (date.isEqual(ovuDate.minusDays(1)) || date.isEqual(ovuDate.minusDays(2))) {
                    return CalendarDayType.FERTILE_FILLED
                }
                if (date.isEqual(ovuDate.minusDays(3)) || date.isEqual(ovuDate.minusDays(4)) || date.isEqual(ovuDate.plusDays(1))) {
                    return CalendarDayType.FERTILE_OUTLINE
                }
            }
        }

        return CalendarDayType.NORMAL
    }

    private fun buildCycleStatusBannerText(
        currentPhase: CyclePhase,
        isOverdue: Boolean,
        overdueDays: Int,
        avgCycleLength: Int,
        cycles: List<Cycle>,
    ): String {
        val completedLengths = cycles
            .filter { !it.isCurrent && !it.isMissed && it.cycleLength != null }
            .mapNotNull { it.cycleLength }
            .filter { it in CycleDefaults.MIN_CYCLE_LENGTH..CycleDefaults.MAX_CYCLE_LENGTH }
        val minLen = completedLengths.minOrNull()
        val maxLen = completedLengths.maxOrNull()

        return when {
            currentPhase == CyclePhase.PERIOD_MISSED ->
                "Your period is $overdueDays ${if (overdueDays == 1) "day" else "days"} late. Log flow when bleeding starts or mark as missed."

            isOverdue ->
                "Your period is $overdueDays ${if (overdueDays == 1) "day" else "days"} past your typical $avgCycleLength-day cycle."

            completedLengths.size >= 2 && minLen != null && maxLen != null && (maxLen - minLen) > 4 ->
                "Your cycle length varies ($minLen–$maxLen days, avg $avgCycleLength days)."

            else ->
                "Your average cycle length is steady at $avgCycleLength days."
        }
    }

    private fun buildPhaseDescription(
        phase: CyclePhase,
        isOverdue: Boolean,
        overdueDays: Int
    ): String = when (phase) {
        CyclePhase.MENSTRUATION -> "Estrogen and progesterone are low. Rest and nourish your body."
        CyclePhase.FOLLICULAR -> "Estrogen levels are rising. You might feel an increase in energy and focus today."
        CyclePhase.FERTILE_WINDOW -> "Luteinizing hormone is peaking. Conception probability is highest."
        CyclePhase.LUTEAL -> "Progesterone is high. Prioritize restorative movement and balanced nutrition."
        CyclePhase.LATE_LUTEAL -> "Hormones are declining. Hydration and magnesium can help ease PMS symptoms."
        CyclePhase.PERIOD_PREDICTED -> {
            if (isOverdue) {
                "Your period is $overdueDays ${if (overdueDays == 1) "day" else "days"} past expected. Log your flow as soon as it begins to start your next cycle."
            } else {
                "Your period is predicted to start today. Log your flow to confirm the start of your new cycle."
            }
        }
        CyclePhase.PERIOD_MISSED -> "Your period is $overdueDays ${if (overdueDays == 1) "day" else "days"} late. This can happen from stress, travel, illness, or pregnancy. Log your flow if bleeding starts, or mark this cycle as missed."
    }
}
