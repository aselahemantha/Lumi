package com.nebulatech.lumi.logging

import com.nebulatech.lumi.core.domain.DataError
import com.nebulatech.lumi.core.domain.EmptyResult
import com.nebulatech.lumi.core.domain.Result
import com.nebulatech.lumi.data.model.BbtReading
import com.nebulatech.lumi.data.model.BbtSource
import com.nebulatech.lumi.data.model.CustomSymptom
import com.nebulatech.lumi.data.model.Cycle
import com.nebulatech.lumi.data.model.CyclePhase
import com.nebulatech.lumi.data.model.DailyLog
import com.nebulatech.lumi.data.model.DailySymptom
import com.nebulatech.lumi.data.model.FlowIntensityType
import com.nebulatech.lumi.data.model.LhIntensityType
import com.nebulatech.lumi.data.model.LhTest
import com.nebulatech.lumi.data.model.MoodType
import com.nebulatech.lumi.data.model.PastCycleInput
import com.nebulatech.lumi.data.repository.BbtRepository
import com.nebulatech.lumi.data.repository.CustomSymptomRepository
import com.nebulatech.lumi.data.repository.CycleRepository
import com.nebulatech.lumi.data.repository.DailyLogRepository
import com.nebulatech.lumi.data.repository.LhTestRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class LoggingViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var fakeDailyLogRepository: FakeDailyLogRepository
    private lateinit var fakeBbtRepository: FakeBbtRepository
    private lateinit var fakeLhTestRepository: FakeLhTestRepository
    private lateinit var fakeCycleRepository: FakeCycleRepository
    private lateinit var fakeCustomSymptomRepository: FakeCustomSymptomRepository
    private lateinit var viewModel: LoggingViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeDailyLogRepository = FakeDailyLogRepository()
        fakeBbtRepository = FakeBbtRepository()
        fakeLhTestRepository = FakeLhTestRepository()
        fakeCycleRepository = FakeCycleRepository()
        fakeCustomSymptomRepository = FakeCustomSymptomRepository()

        viewModel = LoggingViewModel(
            dailyLogRepository = fakeDailyLogRepository,
            bbtRepository = fakeBbtRepository,
            lhTestRepository = fakeLhTestRepository,
            cycleRepository = fakeCycleRepository,
            customSymptomRepository = fakeCustomSymptomRepository,
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `saveFlowLog with custom past date saves to database on that date and starts new cycle on that date when period due`() = runTest {
        val customLogDate = LocalDate.of(2026, 8, 20)
        fakeCycleRepository.currentPhase = CyclePhase.PERIOD_PREDICTED
        fakeCycleRepository.cycleDay = 29
        fakeCycleRepository.avgCycleLength = 28

        viewModel.onAction(
            LoggingAction.SaveFlowLog(
                flow = FlowIntensity.MEDIUM,
                mood = MoodItem.CALM,
                symptoms = setOf("Cramps", "Bloating"),
                logDate = customLogDate
            )
        )

        advanceUntilIdle()

        // 1. Verify that a new cycle was started on the exact custom date chosen by user
        assertEquals(customLogDate, fakeCycleRepository.startedCycleDate)

        // 2. Verify flow log was saved with the custom date
        assertNotNull(fakeDailyLogRepository.savedFlowLogRecord)
        assertEquals(customLogDate, fakeDailyLogRepository.savedFlowLogRecord?.date)
        assertEquals(FlowIntensityType.MEDIUM, fakeDailyLogRepository.savedFlowLogRecord?.flowIntensity)
        assertEquals(MoodType.CALM, fakeDailyLogRepository.savedFlowLogRecord?.mood)
        assertEquals(setOf("Cramps", "Bloating"), fakeDailyLogRepository.savedFlowLogRecord?.symptoms)
    }

    @Test
    fun `saveFlowLog during mid cycle saves log on custom date without starting new cycle`() = runTest {
        val customLogDate = LocalDate.of(2026, 8, 15)
        fakeCycleRepository.currentPhase = CyclePhase.FOLLICULAR
        fakeCycleRepository.cycleDay = 10
        fakeCycleRepository.avgCycleLength = 28

        viewModel.onAction(
            LoggingAction.SaveFlowLog(
                flow = FlowIntensity.LIGHT,
                mood = MoodItem.ENERGETIC,
                symptoms = setOf("Headache"),
                logDate = customLogDate
            )
        )

        advanceUntilIdle()

        // 1. Verify startNewCycle was NOT called
        assertEquals(null, fakeCycleRepository.startedCycleDate)

        // 2. Verify flow log was saved on the custom date
        assertEquals(customLogDate, fakeDailyLogRepository.savedFlowLogRecord?.date)
        assertEquals(FlowIntensityType.LIGHT, fakeDailyLogRepository.savedFlowLogRecord?.flowIntensity)
    }

    @Test
    fun `saveFlowLog when period is missed defaults to medium flow and starts new cycle if no flow selected`() = runTest {
        val logDate = LocalDate.of(2026, 11, 2)
        fakeCycleRepository.currentPhase = CyclePhase.PERIOD_MISSED
        fakeCycleRepository.cycleDay = 39
        fakeCycleRepository.avgCycleLength = 28

        viewModel.onAction(
            LoggingAction.SaveFlowLog(
                flow = null,
                mood = null,
                symptoms = emptySet(),
                logDate = logDate
            )
        )

        advanceUntilIdle()

        assertEquals(logDate, fakeCycleRepository.startedCycleDate)
        assertNotNull(fakeDailyLogRepository.savedFlowLogRecord)
        assertEquals(FlowIntensityType.MEDIUM, fakeDailyLogRepository.savedFlowLogRecord?.flowIntensity)
    }

    @Test
    fun `saveBbt rejects out-of-range temperature and saves valid temperature with readingTime`() = runTest {
        viewModel.onAction(
            LoggingAction.SaveBbt(
                temperatureStr = "999.0",
                temperatureUnit = "F",
                disturbedSleep = false,
                feverIllness = false,
                readingTime = "07:15",
            ),
        )
        advanceUntilIdle()
        assertEquals(null, fakeBbtRepository.savedTemperature)

        viewModel.onAction(
            LoggingAction.SaveBbt(
                temperatureStr = ".",
                temperatureUnit = "C",
                disturbedSleep = false,
                feverIllness = false,
                readingTime = "07:15",
            ),
        )
        advanceUntilIdle()
        assertEquals(null, fakeBbtRepository.savedTemperature)

        viewModel.onAction(
            LoggingAction.SaveBbt(
                temperatureStr = "36.7",
                temperatureUnit = "C",
                disturbedSleep = false,
                feverIllness = false,
                readingTime = "07:15",
            ),
        )
        advanceUntilIdle()
        assertEquals(36.7, fakeBbtRepository.savedTemperature)
        assertEquals("07:15", fakeBbtRepository.savedReadingTime)
    }

    @Test
    fun `saveQuickSymptoms preserves existing flow and mood while updating symptoms`() = runTest {
        val logDate = LocalDate.of(2026, 12, 20)
        fakeDailyLogRepository.existingLog = DailyLog(
            id = "existing-1",
            userId = "local-user-default",
            cycleId = "cycle-1",
            logDate = logDate.toString(),
            cycleDay = 24,
            cyclePhase = CyclePhase.LATE_LUTEAL,
            flowIntensity = FlowIntensityType.SPOTTING,
            mood = MoodType.TIRED,
            symptoms = listOf(
                DailySymptom(
                    id = "s-1",
                    dailyLogId = "existing-1",
                    userId = "local-user-default",
                    logDate = logDate.toString(),
                    symptomKey = "ENERGY",
                    symptomDisplayName = "Energy",
                    createdAt = "now",
                ),
            ),
            createdAt = "now",
            updatedAt = "now",
        )

        viewModel.saveQuickSymptoms(setOf("Energy", "Mood", "Cravings"), logDate)
        advanceUntilIdle()

        val saved = fakeDailyLogRepository.savedFlowLogRecord
        assertNotNull(saved)
        assertEquals(FlowIntensityType.SPOTTING, saved?.flowIntensity)
        assertEquals(MoodType.TIRED, saved?.mood)
        assertEquals(setOf("Energy", "Mood", "Cravings"), saved?.symptoms)
    }

    @Test
    fun `addCustomSymptom trims whitespace and persists custom symptom`() = runTest {
        viewModel.addCustomSymptom("  Brain fog  ")
        advanceUntilIdle()
        assertEquals(listOf("Brain fog"), fakeCustomSymptomRepository.addedNames)
    }

    // ── Test Fakes ────────────────────────────────────────────────────────────

    private class FakeDailyLogRepository : DailyLogRepository {
        data class SavedFlowRecord(
            val userId: String,
            val date: LocalDate,
            val flowIntensity: FlowIntensityType?,
            val mood: MoodType?,
            val symptoms: Set<String>,
            val cycleId: String?,
            val cycleDay: Int?,
            val cyclePhase: CyclePhase?
        )

        var savedFlowLogRecord: SavedFlowRecord? = null
        var existingLog: DailyLog? = null

        override fun getLogForDate(userId: String, date: LocalDate): Flow<DailyLog?> = flowOf(existingLog)

        override suspend fun getOrCreateLogForDate(
            userId: String,
            date: LocalDate,
            cycleId: String?,
            cycleDay: Int?,
            cyclePhase: CyclePhase?
        ): Result<DailyLog, DataError.Local> = Result.Error(DataError.Local.UNKNOWN)

        override suspend fun saveFlowLog(
            userId: String,
            date: LocalDate,
            flowIntensity: FlowIntensityType?,
            mood: MoodType?,
            symptoms: Set<String>,
            cycleId: String?,
            cycleDay: Int?,
            cyclePhase: CyclePhase?,
            notes: String?,
            updateNotes: Boolean,
        ): EmptyResult<DataError.Local> {
            savedFlowLogRecord = SavedFlowRecord(
                userId, date, flowIntensity, mood, symptoms, cycleId, cycleDay, cyclePhase
            )
            return Result.Success(Unit)
        }

        override fun getLogsInRange(
            userId: String,
            fromDate: LocalDate,
            toDate: LocalDate
        ): Flow<List<DailyLog>> = flowOf(emptyList())

        override suspend fun getSymptomFrequency(
            userId: String,
            days: Int
        ): Result<Map<String, Int>, DataError.Local> = Result.Success(emptyMap())
    }

    private class FakeCycleRepository : CycleRepository {
        var startedCycleDate: LocalDate? = null
        var currentPhase: CyclePhase = CyclePhase.FOLLICULAR
        var cycleDay: Int = 1
        var avgCycleLength: Int = 28

        override fun getCurrentCycle(userId: String): Flow<Cycle?> = flowOf(
            Cycle(
                id = "cycle-1",
                userId = userId,
                cycleNumber = 1,
                startDate = "2026-08-01",
                endDate = null,
                cycleLength = null,
                periodLength = 5,
                ovulationDate = null,
                isCurrent = true,
                isRegular = true,
                notes = null,
                createdAt = "now",
                updatedAt = "now"
            )
        )

        override fun getAllCycles(userId: String): Flow<List<Cycle>> = flowOf(emptyList())
        override fun getLastNCycles(userId: String, n: Int): Flow<List<Cycle>> = flowOf(emptyList())

        override suspend fun startNewCycle(
            userId: String,
            startDate: LocalDate
        ): Result<Cycle, DataError.Local> {
            startedCycleDate = startDate
            return Result.Success(
                Cycle(
                    id = "cycle-new",
                    userId = userId,
                    cycleNumber = 2,
                    startDate = startDate.toString(),
                    endDate = null,
                    cycleLength = null,
                    periodLength = 5,
                    ovulationDate = null,
                    isCurrent = true,
                    isRegular = true,
                    notes = null,
                    createdAt = "now",
                    updatedAt = "now"
                )
            )
        }

        override suspend fun seedHistoricalCycles(
            userId: String,
            currentCycleStartDate: LocalDate,
            cycleLength: Int,
            periodDuration: Int,
            numberOfPastCycles: Int
        ): EmptyResult<DataError.Local> = Result.Success(Unit)

        override suspend fun seedManualHistoricalCycles(
            userId: String,
            currentCycleStartDate: LocalDate,
            pastCycles: List<PastCycleInput>,
            currentPeriodDuration: Int
        ): EmptyResult<DataError.Local> = Result.Success(Unit)

        override suspend fun updateCycle(cycle: Cycle): EmptyResult<DataError.Local> = Result.Success(Unit)
        override suspend fun deleteCycle(userId: String, cycleId: String): EmptyResult<DataError.Local> = Result.Success(Unit)
        override suspend fun syncBaselineWithProfile(
            userId: String,
            cycleLength: Int,
            periodDuration: Int,
        ): EmptyResult<DataError.Local> = Result.Success(Unit)
        override suspend fun markCurrentCycleAsMissed(userId: String): EmptyResult<DataError.Local> = Result.Success(Unit)
        override fun getCycleDay(userId: String, targetDate: LocalDate): Flow<Int> = flowOf(cycleDay)
        override fun getAverageCycleLength(userId: String): Flow<Int> = flowOf(avgCycleLength)
        override fun getAveragePeriodLength(userId: String): Flow<Int> = flowOf(5)
        override fun getCurrentPhase(userId: String, targetDate: LocalDate): Flow<CyclePhase> = flowOf(currentPhase)
    }

    private class FakeBbtRepository : BbtRepository {
        var savedTemperature: Double? = null
        var savedReadingTime: String? = null

        override fun getBbtForDate(userId: String, date: LocalDate): Flow<BbtReading?> = flowOf(null)
        override fun getBbtForCycle(cycleId: String): Flow<List<BbtReading>> = flowOf(emptyList())
        override fun getBbtInRange(userId: String, fromDate: LocalDate, toDate: LocalDate): Flow<List<BbtReading>> = flowOf(emptyList())
        override suspend fun saveBbtReading(
            userId: String,
            date: LocalDate,
            temperature: Double,
            temperatureUnit: String,
            readingTime: String?,
            cycleId: String?,
            cycleDay: Int?,
            disturbedSleep: Boolean,
            feverIllness: Boolean,
            source: BbtSource
        ): Result<BbtReading, DataError.Local> {
            savedTemperature = temperature
            savedReadingTime = readingTime
            return Result.Success(
                BbtReading(
                    id = "bbt-1",
                    userId = userId,
                    readingDate = date.toString(),
                    readingTime = readingTime,
                    temperature = temperature,
                    temperatureUnit = temperatureUnit,
                    disturbedSleep = disturbedSleep,
                    feverIllness = feverIllness,
                    source = source,
                    createdAt = "now",
                    updatedAt = "now",
                ),
            )
        }
    }

    private class FakeLhTestRepository : LhTestRepository {
        override fun getLhTestForDate(userId: String, date: LocalDate): Flow<LhTest?> = flowOf(null)
        override fun getLhTestsForCycle(cycleId: String): Flow<List<LhTest>> = flowOf(emptyList())
        override fun getLhTestsInRange(userId: String, fromDate: LocalDate, toDate: LocalDate): Flow<List<LhTest>> = flowOf(emptyList())
        override suspend fun saveLhTest(
            userId: String,
            date: LocalDate,
            intensity: LhIntensityType,
            testBrand: String?,
            photoLocalPath: String?,
            cycleId: String?,
            cycleDay: Int?
        ): Result<LhTest, DataError.Local> = Result.Error(DataError.Local.UNKNOWN)
    }

    private class FakeCustomSymptomRepository : CustomSymptomRepository {
        val addedNames = mutableListOf<String>()
        override fun getCustomSymptoms(userId: String): Flow<List<CustomSymptom>> = flowOf(emptyList())
        override suspend fun addCustomSymptom(userId: String, name: String): EmptyResult<DataError.Local> {
            addedNames.add(name)
            return Result.Success(Unit)
        }
    }
}
