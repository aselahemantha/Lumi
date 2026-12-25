package com.nebulatech.lumi.home

import com.nebulatech.lumi.core.domain.DataError
import com.nebulatech.lumi.core.domain.EmptyResult
import com.nebulatech.lumi.core.domain.Result
import com.nebulatech.lumi.data.model.BbtReading
import com.nebulatech.lumi.data.model.BbtSource
import com.nebulatech.lumi.data.model.Cycle
import com.nebulatech.lumi.data.model.CyclePhase
import com.nebulatech.lumi.data.model.DailyLog
import com.nebulatech.lumi.data.model.DailySymptom
import com.nebulatech.lumi.data.model.FlowIntensityType
import com.nebulatech.lumi.data.model.LhIntensityType
import com.nebulatech.lumi.data.model.LhTest
import com.nebulatech.lumi.data.model.MoodType
import com.nebulatech.lumi.data.model.PastCycleInput
import com.nebulatech.lumi.data.model.User
import com.nebulatech.lumi.data.model.UserProfile
import com.nebulatech.lumi.data.repository.BbtRepository
import com.nebulatech.lumi.data.repository.CycleRepository
import com.nebulatech.lumi.data.repository.DailyLogRepository
import com.nebulatech.lumi.data.repository.LhTestRepository
import com.nebulatech.lumi.data.repository.UserRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `maps phases to expected layout types and normalizes mixed BBT units`() = runTest {
        val today = LocalDate.of(2026, 12, 14)
        val cycle = Cycle(
            id = "c-1",
            userId = "local-user-default",
            cycleNumber = 1,
            startDate = "2026-12-01",
            endDate = null,
            cycleLength = null,
            periodLength = 5,
            isCurrent = true,
            createdAt = "now",
            updatedAt = "now",
        )
        val bbtReadings = listOf(
            BbtReading(
                id = "b-1",
                userId = "local-user-default",
                cycleId = "c-1",
                readingDate = "2026-12-13",
                temperature = 97.7,
                temperatureUnit = "F",
                cycleDay = 13,
                createdAt = "now",
                updatedAt = "now",
            ),
            BbtReading(
                id = "b-2",
                userId = "local-user-default",
                cycleId = "c-1",
                readingDate = "2026-12-14",
                temperature = 36.8,
                temperatureUnit = "C",
                cycleDay = 14,
                createdAt = "now",
                updatedAt = "now",
            ),
        )
        val todayLog = DailyLog(
            id = "l-1",
            userId = "local-user-default",
            logDate = "2026-12-14",
            symptoms = listOf(
                DailySymptom(
                    id = "s-1",
                    dailyLogId = "l-1",
                    userId = "local-user-default",
                    logDate = "2026-12-14",
                    symptomKey = "CRAMPS",
                    symptomDisplayName = "Cramps",
                    createdAt = "now",
                ),
            ),
            createdAt = "now",
            updatedAt = "now",
        )

        val fertilityVm = HomeViewModel(
            userRepository = FakeUserRepo(),
            cycleRepository = FakeCycleRepo(cycle, CyclePhase.FERTILE_WINDOW, cycleDay = 14),
            dailyLogRepository = FakeDailyLogRepo(todayLog, listOf(todayLog)),
            bbtRepository = FakeBbtRepo(bbtReadings),
            lhTestRepository = FakeLhRepo(),
            dateFlow = flowOf(today),
        )
        val job = launch { fertilityVm.state.collect {} }
        advanceUntilIdle()

        val state = fertilityVm.state.value
        assertEquals(HomeLayoutType.FERTILITY_DASHBOARD, state.layoutType)
        assertEquals("Cramps", state.mostFrequentSymptom)
        assertEquals(setOf("Cramps"), state.todaysSymptomNames)
        // Both points normalized to preferred display unit ("F" by default)
        assertTrue(state.bbtChartPoints.all { it.unit == "F" })
        assertEquals(97.7f, state.bbtChartPoints.first().temperature, 0.05f)
        assertEquals(98.2f, state.bbtChartPoints.last().temperature, 0.1f)
        job.cancel()

        val lateLutealRepo = FakeCycleRepo(cycle, CyclePhase.LATE_LUTEAL, cycleDay = 25)
        val lateLutealVm = HomeViewModel(
            userRepository = FakeUserRepo(),
            cycleRepository = lateLutealRepo,
            dailyLogRepository = FakeDailyLogRepo(null, emptyList()),
            bbtRepository = FakeBbtRepo(emptyList()),
            lhTestRepository = FakeLhRepo(),
            dateFlow = flowOf(today),
        )
        val job2 = launch { lateLutealVm.state.collect {} }
        advanceUntilIdle()
        assertEquals(HomeLayoutType.SYMPTOM_GRID, lateLutealVm.state.value.layoutType)

        lateLutealVm.onAction(HomeAction.MarkPeriodAsMissed)
        advanceUntilIdle()
        assertTrue(lateLutealRepo.markedMissed)
        job2.cancel()
    }

    private class FakeUserRepo : UserRepository {
        override fun getCurrentUser(): Flow<User?> = flowOf(User(id = "local-user-default", name = "Maya", createdAt = "now", updatedAt = "now"))
        override suspend fun getOrCreateUser(name: String): Result<User, DataError.Local> = Result.Error(DataError.Local.UNKNOWN)
        override suspend fun getUserProfile(userId: String): Result<UserProfile?, DataError.Local> = Result.Success(null)
        override fun getUserProfileFlow(userId: String): Flow<UserProfile?> = flowOf(null)
        override suspend fun saveUserProfile(profile: UserProfile): EmptyResult<DataError.Local> = Result.Success(Unit)
        override suspend fun updateEmailAndAuth(userId: String, email: String, supabaseUid: String): EmptyResult<DataError.Local> = Result.Success(Unit)
        override suspend fun updateUserName(userId: String, name: String): EmptyResult<DataError.Local> = Result.Success(Unit)
        override suspend fun clearAllData(): EmptyResult<DataError.Local> = Result.Success(Unit)
    }

    private class FakeCycleRepo(
        private val cycle: Cycle?,
        private val phase: CyclePhase,
        private val cycleDay: Int,
    ) : CycleRepository {
        var markedMissed = false
        override fun getCurrentCycle(userId: String): Flow<Cycle?> = flowOf(cycle)
        override fun getAllCycles(userId: String): Flow<List<Cycle>> = flowOf(listOfNotNull(cycle))
        override fun getLastNCycles(userId: String, n: Int): Flow<List<Cycle>> = flowOf(listOfNotNull(cycle))
        override suspend fun startNewCycle(userId: String, startDate: LocalDate): Result<Cycle, DataError.Local> = Result.Error(DataError.Local.UNKNOWN)
        override suspend fun seedHistoricalCycles(userId: String, currentCycleStartDate: LocalDate, cycleLength: Int, periodDuration: Int, numberOfPastCycles: Int): EmptyResult<DataError.Local> = Result.Success(Unit)
        override suspend fun seedManualHistoricalCycles(userId: String, currentCycleStartDate: LocalDate, pastCycles: List<PastCycleInput>, currentPeriodDuration: Int): EmptyResult<DataError.Local> = Result.Success(Unit)
        override suspend fun updateCycle(cycle: Cycle): EmptyResult<DataError.Local> = Result.Success(Unit)
        override suspend fun deleteCycle(userId: String, cycleId: String): EmptyResult<DataError.Local> = Result.Success(Unit)
        override suspend fun syncBaselineWithProfile(userId: String, cycleLength: Int, periodDuration: Int): EmptyResult<DataError.Local> = Result.Success(Unit)
        override suspend fun markCurrentCycleAsMissed(userId: String): EmptyResult<DataError.Local> {
            markedMissed = true
            return Result.Success(Unit)
        }
        override fun getCycleDay(userId: String, targetDate: LocalDate): Flow<Int> = flowOf(cycleDay)
        override fun getAverageCycleLength(userId: String): Flow<Int> = flowOf(28)
        override fun getAveragePeriodLength(userId: String): Flow<Int> = flowOf(5)
        override fun getCurrentPhase(userId: String, targetDate: LocalDate): Flow<CyclePhase> = flowOf(phase)
    }

    private class FakeDailyLogRepo(
        private val todayLog: DailyLog?,
        private val rangeLogs: List<DailyLog>,
    ) : DailyLogRepository {
        override fun getLogForDate(userId: String, date: LocalDate): Flow<DailyLog?> = flowOf(todayLog)
        override suspend fun getOrCreateLogForDate(userId: String, date: LocalDate, cycleId: String?, cycleDay: Int?, cyclePhase: CyclePhase?): Result<DailyLog, DataError.Local> = Result.Error(DataError.Local.UNKNOWN)
        override suspend fun saveFlowLog(userId: String, date: LocalDate, flowIntensity: FlowIntensityType?, mood: MoodType?, symptoms: Set<String>, cycleId: String?, cycleDay: Int?, cyclePhase: CyclePhase?, notes: String?, updateNotes: Boolean): EmptyResult<DataError.Local> = Result.Success(Unit)
        override fun getLogsInRange(userId: String, fromDate: LocalDate, toDate: LocalDate): Flow<List<DailyLog>> = flowOf(rangeLogs)
        override suspend fun getSymptomFrequency(userId: String, days: Int): Result<Map<String, Int>, DataError.Local> = Result.Success(emptyMap())
    }

    private class FakeBbtRepo(private val readings: List<BbtReading>) : BbtRepository {
        override fun getBbtForDate(userId: String, date: LocalDate): Flow<BbtReading?> = flowOf(readings.firstOrNull { it.readingDate == date.toString() })
        override fun getBbtForCycle(cycleId: String): Flow<List<BbtReading>> = flowOf(readings)
        override fun getBbtInRange(userId: String, fromDate: LocalDate, toDate: LocalDate): Flow<List<BbtReading>> = flowOf(readings)
        override suspend fun saveBbtReading(userId: String, date: LocalDate, temperature: Double, temperatureUnit: String, readingTime: String?, cycleId: String?, cycleDay: Int?, disturbedSleep: Boolean, feverIllness: Boolean, source: BbtSource): Result<BbtReading, DataError.Local> = Result.Error(DataError.Local.UNKNOWN)
    }

    private class FakeLhRepo : LhTestRepository {
        override fun getLhTestForDate(userId: String, date: LocalDate): Flow<LhTest?> = flowOf(null)
        override fun getLhTestsForCycle(cycleId: String): Flow<List<LhTest>> = flowOf(emptyList())
        override fun getLhTestsInRange(userId: String, fromDate: LocalDate, toDate: LocalDate): Flow<List<LhTest>> = flowOf(emptyList())
        override suspend fun saveLhTest(userId: String, date: LocalDate, intensity: LhIntensityType, testBrand: String?, photoLocalPath: String?, cycleId: String?, cycleDay: Int?): Result<LhTest, DataError.Local> = Result.Error(DataError.Local.UNKNOWN)
    }
}
