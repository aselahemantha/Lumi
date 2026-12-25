package com.nebulatech.lumi.logging

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nebulatech.lumi.data.analysis.OvulationDetector
import com.nebulatech.lumi.data.model.BbtSource
import com.nebulatech.lumi.data.model.CyclePhase
import com.nebulatech.lumi.data.model.DailyLog
import com.nebulatech.lumi.data.model.FlowIntensityType
import com.nebulatech.lumi.data.model.LhIntensityType
import com.nebulatech.lumi.data.model.MoodType
import com.nebulatech.lumi.data.repository.BbtRepository
import com.nebulatech.lumi.data.repository.CustomSymptomRepository
import com.nebulatech.lumi.data.repository.CycleRepository
import com.nebulatech.lumi.data.repository.DailyLogRepository
import com.nebulatech.lumi.data.repository.LhTestRepository
import com.nebulatech.lumi.data.repository.RoomUserRepository
import com.nebulatech.lumi.core.domain.Result
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

class LoggingViewModel(
    private val dailyLogRepository: DailyLogRepository,
    private val bbtRepository: BbtRepository,
    private val lhTestRepository: LhTestRepository,
    private val cycleRepository: CycleRepository,
    private val customSymptomRepository: CustomSymptomRepository,
) : ViewModel() {

    private val userId = RoomUserRepository.DEFAULT_LOCAL_USER_ID

    private val _state = MutableStateFlow(LoggingState())
    val state = _state.asStateFlow()

    val customSymptomNames: StateFlow<List<String>> = customSymptomRepository
        .getCustomSymptoms(userId)
        .map { list -> list.map { it.name } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    private val _events = Channel<LoggingEvent>()
    val events = _events.receiveAsFlow()

    fun addCustomSymptom(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            customSymptomRepository.addCustomSymptom(userId, trimmed)
        }
    }

    fun observeLogForDate(date: LocalDate): Flow<DailyLog?> =
        dailyLogRepository.getLogForDate(userId, date)

    fun saveQuickSymptoms(symptoms: Set<String>, logDate: LocalDate = LocalDate.now()) {
        viewModelScope.launch {
            _state.update { it.copy(isSaving = true) }
            try {
                val existing = dailyLogRepository.getLogForDate(userId, logDate).first()
                val currentCycleId = existing?.cycleId ?: cycleRepository.getCurrentCycle(userId).first()?.id
                val cycleDay = existing?.cycleDay ?: cycleRepository.getCycleDay(userId, logDate).first()
                val cyclePhase = existing?.cyclePhase ?: cycleRepository.getCurrentPhase(userId, logDate).first()

                val result = dailyLogRepository.saveFlowLog(
                    userId = userId,
                    date = logDate,
                    flowIntensity = existing?.flowIntensity,
                    mood = existing?.mood,
                    symptoms = symptoms,
                    cycleId = currentCycleId,
                    cycleDay = cycleDay,
                    cyclePhase = cyclePhase,
                )
                when (result) {
                    is Result.Success -> _events.send(LoggingEvent.FlowSaved)
                    is Result.Error -> _events.send(LoggingEvent.SaveError("Failed to save symptoms"))
                }
            } catch (e: Exception) {
                _events.send(LoggingEvent.SaveError(e.message ?: "Unknown error"))
            } finally {
                _state.update { it.copy(isSaving = false) }
            }
        }
    }

    fun onAction(action: LoggingAction) {
        when (action) {
            is LoggingAction.SaveFlowLog -> saveFlowLog(action)
            is LoggingAction.SaveBbt -> saveBbt(action)
            is LoggingAction.SaveLhTest -> saveLhTest(action)
        }
    }

    private fun saveFlowLog(action: LoggingAction.SaveFlowLog) {
        viewModelScope.launch {
            _state.update { it.copy(isSaving = true) }
            try {
                val today = LocalDate.now()
                val targetDate = action.logDate
                val phaseOnTarget = cycleRepository.getCurrentPhase(userId, targetDate).first()
                val cycleDayOnTarget = cycleRepository.getCycleDay(userId, targetDate).first()
                val phaseToday = cycleRepository.getCurrentPhase(userId, today).first()
                val avgCycleLength = cycleRepository.getAverageCycleLength(userId).first()
                val avgPeriodLength = cycleRepository.getAveragePeriodLength(userId).first()
                val existingCurrentCycle = cycleRepository.getCurrentCycle(userId).first()
                val existingCycleStart = existingCurrentCycle?.startDate?.let {
                    runCatching { LocalDate.parse(it) }.getOrNull()
                }
                val isAfterCurrentCycleStart = existingCycleStart == null || targetDate.isAfter(existingCycleStart)

                val isPeriodDueOrMissed =
                    phaseOnTarget == CyclePhase.PERIOD_PREDICTED ||
                    phaseOnTarget == CyclePhase.PERIOD_MISSED ||
                    phaseToday == CyclePhase.PERIOD_PREDICTED ||
                    phaseToday == CyclePhase.PERIOD_MISSED

                // If user confirms period / saves log while period is predicted or missed without
                // picking a specific flow or other details, default to MEDIUM flow so the period is logged.
                val effectiveFlow = if (
                    action.flow == null &&
                    isPeriodDueOrMissed &&
                    action.symptoms.isEmpty() &&
                    action.mood == null
                ) {
                    FlowIntensity.MEDIUM
                } else {
                    action.flow
                }

                // If period is predicted/overdue/late luteal (on targetDate or today after initial period window)
                // and user logs flow strictly after the current cycle start, auto-start a new cycle on targetDate.
                val shouldStartNewCycle = effectiveFlow != null && isAfterCurrentCycleStart && (
                    phaseOnTarget == CyclePhase.PERIOD_PREDICTED ||
                    phaseOnTarget == CyclePhase.PERIOD_MISSED ||
                    phaseOnTarget == CyclePhase.LATE_LUTEAL ||
                    cycleDayOnTarget >= avgCycleLength ||
                    (isPeriodDueOrMissed && cycleDayOnTarget > avgPeriodLength)
                )
                val currentCycleId: String?
                if (shouldStartNewCycle) {
                    val newCycleResult = cycleRepository.startNewCycle(userId, targetDate)
                    currentCycleId = (newCycleResult as? Result.Success)?.data?.id
                } else {
                    currentCycleId = existingCurrentCycle?.id
                }

                // Re-read after potentially starting new cycle (cycleDay will now be 1)
                val updatedCycleDay = cycleRepository.getCycleDay(userId, targetDate).first()
                val updatedPhase = cycleRepository.getCurrentPhase(userId, targetDate).first()

                val result = dailyLogRepository.saveFlowLog(
                    userId = userId,
                    date = targetDate,
                    flowIntensity = effectiveFlow?.toDomainType(),
                    mood = action.mood?.toDomainType(),
                    symptoms = action.symptoms,
                    cycleId = currentCycleId,
                    cycleDay = updatedCycleDay,
                    cyclePhase = updatedPhase,
                    notes = action.notes,
                    updateNotes = action.updateNotes,
                )
                when (result) {
                    is Result.Success -> _events.send(LoggingEvent.FlowSaved)
                    is Result.Error -> _events.send(LoggingEvent.SaveError("Failed to save log"))
                }
            } catch (e: Exception) {
                _events.send(LoggingEvent.SaveError(e.message ?: "Unknown error"))
            } finally {
                _state.update { it.copy(isSaving = false) }
            }
        }
    }

    private fun saveBbt(action: LoggingAction.SaveBbt) {
        viewModelScope.launch {
            _state.update { it.copy(isSaving = true) }
            try {
                val temp = action.temperatureStr.toDoubleOrNull()
                val validRange = if (action.temperatureUnit.equals("C", ignoreCase = true)) {
                    35.0..42.0
                } else {
                    95.0..107.6
                }
                if (temp == null || temp !in validRange) {
                    val rangeLabel = if (action.temperatureUnit.equals("C", ignoreCase = true)) {
                        "35.0–42.0°C"
                    } else {
                        "95.0–107.6°F"
                    }
                    _events.send(LoggingEvent.SaveError("Please enter a valid temperature ($rangeLabel)"))
                    return@launch
                }

                val today = LocalDate.now()
                val currentCycle = cycleRepository.getCurrentCycle(userId).first()
                val cycleDay = cycleRepository.getCycleDay(userId, today).first()

                val result = bbtRepository.saveBbtReading(
                    userId = userId,
                    date = today,
                    temperature = temp,
                    temperatureUnit = action.temperatureUnit,
                    readingTime = action.readingTime,
                    cycleId = currentCycle?.id,
                    cycleDay = cycleDay,
                    disturbedSleep = action.disturbedSleep,
                    feverIllness = action.feverIllness,
                    source = BbtSource.MANUAL
                )
                when (result) {
                    is Result.Success -> {
                        refineCurrentCycleOvulation()
                        _events.send(LoggingEvent.BbtSaved)
                    }
                    is Result.Error -> _events.send(LoggingEvent.SaveError("Failed to save BBT"))
                }
            } catch (e: Exception) {
                _events.send(LoggingEvent.SaveError(e.message ?: "Unknown error"))
            } finally {
                _state.update { it.copy(isSaving = false) }
            }
        }
    }

    private fun saveLhTest(action: LoggingAction.SaveLhTest) {
        viewModelScope.launch {
            _state.update { it.copy(isSaving = true) }
            try {
                val today = LocalDate.now()
                val currentCycle = cycleRepository.getCurrentCycle(userId).first()
                val cycleDay = cycleRepository.getCycleDay(userId, today).first()

                val result = lhTestRepository.saveLhTest(
                    userId = userId,
                    date = today,
                    intensity = action.intensity.toDomainType(),
                    testBrand = action.brand?.takeIf { it.isNotBlank() },
                    photoLocalPath = action.photoLocalPath,
                    cycleId = currentCycle?.id,
                    cycleDay = cycleDay
                )
                when (result) {
                    is Result.Success -> {
                        refineCurrentCycleOvulation()
                        _events.send(LoggingEvent.LhSaved)
                    }
                    is Result.Error -> _events.send(LoggingEvent.SaveError("Failed to save LH test"))
                }
            } catch (e: Exception) {
                _events.send(LoggingEvent.SaveError(e.message ?: "Unknown error"))
            } finally {
                _state.update { it.copy(isSaving = false) }
            }
        }
    }

    private suspend fun refineCurrentCycleOvulation() {
        val currentCycle = cycleRepository.getCurrentCycle(userId).first() ?: return
        val cycleStart = runCatching { LocalDate.parse(currentCycle.startDate) }.getOrNull() ?: return
        val today = LocalDate.now()
        val bbtReadings = bbtRepository.getBbtInRange(userId, cycleStart, today).first()
        val lhTests = lhTestRepository.getLhTestsInRange(userId, cycleStart, today).first()
        val confirmation = OvulationDetector.detect(cycleStart, bbtReadings, lhTests) ?: return
        val newOvulationStr = confirmation.ovulationDate.toString()
        if (currentCycle.ovulationDate != newOvulationStr) {
            cycleRepository.updateCycle(currentCycle.copy(ovulationDate = newOvulationStr))
        }
    }

    // ── Enum Mappers ──────────────────────────────────────────────────────────

    private fun FlowIntensity.toDomainType(): FlowIntensityType = when (this) {
        FlowIntensity.SPOTTING -> FlowIntensityType.SPOTTING
        FlowIntensity.LIGHT -> FlowIntensityType.LIGHT
        FlowIntensity.MEDIUM -> FlowIntensityType.MEDIUM
        FlowIntensity.HEAVY -> FlowIntensityType.HEAVY
    }

    private fun MoodItem.toDomainType(): MoodType = when (this) {
        MoodItem.CALM -> MoodType.CALM
        MoodItem.ENERGETIC -> MoodType.ENERGETIC
        MoodItem.SENSITIVE -> MoodType.SENSITIVE
        MoodItem.TIRED -> MoodType.TIRED
    }

    private fun LHIntensity.toDomainType(): LhIntensityType = when (this) {
        LHIntensity.LOW -> LhIntensityType.LOW
        LHIntensity.HIGH -> LhIntensityType.HIGH
        LHIntensity.PEAK -> LhIntensityType.PEAK
    }
}
