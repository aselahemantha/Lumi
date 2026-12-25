package com.nebulatech.lumi.insights

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nebulatech.lumi.core.currentDateFlow
import com.nebulatech.lumi.data.model.Cycle
import com.nebulatech.lumi.data.model.CyclePhase
import com.nebulatech.lumi.data.model.DailyLog
import com.nebulatech.lumi.data.repository.CycleRepository
import com.nebulatech.lumi.data.repository.DailyLogRepository
import com.nebulatech.lumi.data.repository.RoomUserRepository
import com.nebulatech.lumi.data.repository.UserRepository
import com.nebulatech.lumi.insights.components.CycleHistoryItem
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalCoroutinesApi::class)
class InsightsViewModel(
    userRepository: UserRepository,
    cycleRepository: CycleRepository,
    dailyLogRepository: DailyLogRepository,
    dateFlow: Flow<LocalDate> = currentDateFlow(),
) : ViewModel() {

    private val userId = RoomUserRepository.DEFAULT_LOCAL_USER_ID

    val state: StateFlow<InsightsState> = dateFlow.flatMapLatest { today ->
        combine(
            combine(
                userRepository.getCurrentUser(),
                cycleRepository.getAllCycles(userId),
                cycleRepository.getAverageCycleLength(userId),
                cycleRepository.getAveragePeriodLength(userId),
            ) { user, cycles, avgCycleLength, avgPeriodLength ->
                Pair(user to cycles, avgCycleLength to avgPeriodLength)
            },
            combine(
                cycleRepository.getCycleDay(userId, today),
                cycleRepository.getCurrentPhase(userId, today),
                dailyLogRepository.getLogsInRange(userId, today.minusDays(60), today),
            ) { cycleDay, currentPhase, logs -> Triple(cycleDay, currentPhase, logs) },
        ) { (userAndCycles, lengthPair), (cycleDay, currentPhase, logs) ->
            val (user, cycles) = userAndCycles
            val (avgCycleLength, avgPeriodLength) = lengthPair
            val historyItems = buildCycleHistory(cycles, avgCycleLength, today)
            val symptomPoints = buildSymptomPoints(logs, avgCycleLength)
            val insightText = buildDynamicInsight(currentPhase, cycleDay, avgCycleLength, logs)

            InsightsState(
                isLoading = false,
                cycleHistory = historyItems,
                currentCycleDay = cycleDay,
                cycleLength = avgCycleLength,
                periodLength = avgPeriodLength,
                currentPhase = currentPhase,
                loggedSymptomPoints = symptomPoints,
                dynamicInsightText = insightText,
                hasCloudSync = user?.email?.isNotBlank() == true,
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = InsightsState()
    )

    private fun buildCycleHistory(
        cycles: List<Cycle>,
        avgCycleLength: Int,
        today: LocalDate,
    ): List<CycleHistoryItem> {
        if (cycles.isEmpty()) {
            return listOf(
                CycleHistoryItem(
                    month = today.month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH),
                    days = avgCycleLength,
                    status = "Current"
                )
            )
        }

        return cycles.sortedByDescending { it.startDate }.take(6).map { cycle ->
            val date = try { LocalDate.parse(cycle.startDate) } catch (_: Exception) { today }
            val monthStr = date.month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
            val length = cycle.cycleLength ?: avgCycleLength
            val isRegular = abs(length - avgCycleLength) <= 2

            val status = when {
                cycle.isCurrent -> "Active"
                isRegular -> "Regular"
                else -> "Variable"
            }

            CycleHistoryItem(
                month = monthStr,
                days = length,
                status = status
            )
        }
    }

    private fun buildSymptomPoints(logs: List<DailyLog>, avgCycleLength: Int): List<SymptomTrendPoint> {
        val points = mutableListOf<SymptomTrendPoint>()
        for (log in logs) {
            val day = log.cycleDay ?: 1
            val ratio = (day.toFloat() / avgCycleLength.toFloat()).coerceIn(0.05f, 0.95f)
            val phaseName = log.cyclePhase?.name ?: "Luteal"
            for (symptom in log.symptoms) {
                points.add(
                    SymptomTrendPoint(
                        cycleDay = day,
                        dayRatio = ratio,
                        symptomName = symptom.symptomDisplayName,
                        phaseName = phaseName
                    )
                )
            }
        }
        return points
    }

    private fun buildDynamicInsight(
        phase: CyclePhase,
        cycleDay: Int,
        avgCycleLength: Int,
        logs: List<DailyLog>
    ): String {
        val isOverdue = (phase == CyclePhase.PERIOD_PREDICTED || phase == CyclePhase.PERIOD_MISSED || phase == CyclePhase.LATE_LUTEAL) && cycleDay > avgCycleLength
        val overdueDays = if (isOverdue) cycleDay - avgCycleLength else 0

        if (phase == CyclePhase.PERIOD_MISSED) {
            return "Your period is $overdueDays ${if (overdueDays == 1) "day" else "days"} past your expected cycle. It is common for cycles to be delayed or missed occasionally due to stress, illness, rapid routine changes, or pregnancy. You can mark this cycle as missed or log a flow when it begins. If you miss 3 cycles in a row, consider speaking with a healthcare provider."
        }

        if (isOverdue) {
            return "Your period is $overdueDays ${if (overdueDays == 1) "day" else "days"} past your typical $avgCycleLength-day cycle. Variations are completely normal and can be influenced by stress, sleep, or travel. Log your flow as soon as it begins to reset your cycle tracking."
        }

        val allSymptoms = logs.flatMap { it.symptoms }.map { it.symptomDisplayName }
        val topSymptom = allSymptoms.groupBy { it }.maxByOrNull { it.value.size }?.key

        return when {
            topSymptom != null -> {
                "We noticed you frequently log '$topSymptom'. In your ${phase.toDisplayString()} phase, adjusting your hydration and light activity can help bring your body back into balance."
            }
            phase == CyclePhase.MENSTRUATION -> {
                "Estrogen and progesterone are at baseline. Your body is directing energy toward renewal—prioritize iron-rich foods, restorative hydration, and gentle movement."
            }
            phase == CyclePhase.FOLLICULAR -> {
                "Estrogen is rising steadily during your Follicular phase, naturally supporting higher energy and focus—making this a great time for creative projects or intense workouts."
            }
            phase == CyclePhase.FERTILE_WINDOW -> {
                "Luteinizing hormone (LH) is surging. Conception probability peaks over the next 24 to 48 hours with elevated natural vitality."
            }
            phase == CyclePhase.LUTEAL -> {
                "Progesterone is the dominant hormone. You may notice subtle shifts in appetite and energy—swapping high-intensity cardio for calming yoga helps stabilize cortisol."
            }
            phase == CyclePhase.PERIOD_PREDICTED -> {
                "Your period is predicted to start soon. Make sure to log your first flow when it begins so Lumi can accurately start and track your new cycle."
            }
            else -> {
                "Hormones are tapering before your next cycle. Increasing magnesium and restful sleep today can help minimize PMS symptoms and fatigue."
            }
        }
    }

    private fun CyclePhase.toDisplayString(): String = when (this) {
        CyclePhase.MENSTRUATION -> "Menstrual"
        CyclePhase.FOLLICULAR -> "Follicular"
        CyclePhase.FERTILE_WINDOW -> "Fertile Window"
        CyclePhase.LUTEAL -> "Luteal"
        CyclePhase.LATE_LUTEAL -> "Late Luteal"
        CyclePhase.PERIOD_PREDICTED -> "Pre-Period"
        CyclePhase.PERIOD_MISSED -> "Missed Period"
    }
}
