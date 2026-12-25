package com.nebulatech.lumi.insights

import com.nebulatech.lumi.core.domain.DataError
import com.nebulatech.lumi.core.domain.EmptyResult
import com.nebulatech.lumi.core.domain.Result
import com.nebulatech.lumi.data.model.Cycle
import com.nebulatech.lumi.data.model.CyclePhase
import com.nebulatech.lumi.data.model.DailyLog
import com.nebulatech.lumi.data.model.DailySymptom
import com.nebulatech.lumi.data.model.FlowIntensityType
import com.nebulatech.lumi.data.model.MoodType
import com.nebulatech.lumi.data.model.PastCycleInput
import com.nebulatech.lumi.data.model.User
import com.nebulatech.lumi.data.model.UserProfile
import com.nebulatech.lumi.data.repository.CycleRepository
import com.nebulatech.lumi.data.repository.DailyLogRepository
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
class InsightsViewModelTest {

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
    fun `builds cycle history statuses symptom points periodLength and top-symptom insight`() = runTest {
        val today = LocalDate.of(2026, 12, 10)
        val cycles = listOf(
            Cycle(
                id = "c-1",
                userId = "local-user-default",
                cycleNumber = 1,
                startDate = "2026-10-01",
                endDate = "2026-10-28",
                cycleLength = 28,
                periodLength = 4,
                isCurrent = false,
                createdAt = "now",
                updatedAt = "now",
            ),
            Cycle(
                id = "c-2",
                userId = "local-user-default",
                cycleNumber = 2,
                startDate = "2026-10-29",
                endDate = "2026-11-30",
                cycleLength = 33,
                periodLength = 4,
                isCurrent = false,
                createdAt = "now",
                updatedAt = "now",
            ),
            Cycle(
                id = "c-3",
                userId = "local-user-default",
                cycleNumber = 3,
                startDate = "2026-12-01",
                endDate = null,
                cycleLength = null,
                periodLength = 4,
                isCurrent = true,
                createdAt = "now",
                updatedAt = "now",
            ),
        )
        val logs = listOf(
            DailyLog(
                id = "l-1",
                userId = "local-user-default",
                logDate = "2026-12-02",
                cycleDay = 2,
                cyclePhase = CyclePhase.MENSTRUATION,
                symptoms = listOf(
                    DailySymptom(
                        id = "s-1",
                        dailyLogId = "l-1",
                        userId = "local-user-default",
                        logDate = "2026-12-02",
                        symptomKey = "HEADACHE",
                        symptomDisplayName = "Headache",
                        createdAt = "now",
                    ),
                ),
                createdAt = "now",
                updatedAt = "now",
            ),
        )

        val vm = InsightsViewModel(
            userRepository = FakeUserRepo(),
            cycleRepository = FakeCycleRepo(cycles, avgCycle = 29, avgPeriod = 4, cycleDay = 10, phase = CyclePhase.FOLLICULAR),
            dailyLogRepository = FakeLogRepo(logs),
            dateFlow = flowOf(today),
        )

        val job = launch { vm.state.collect {} }
        advanceUntilIdle()

        val state = vm.state.value
        assertEquals(29, state.cycleLength)
        assertEquals(4, state.periodLength)
        assertEquals(listOf("Active", "Variable", "Regular"), state.cycleHistory.map { it.status })
        assertEquals(1, state.loggedSymptomPoints.size)
        assertEquals("Headache", state.loggedSymptomPoints.first().symptomName)
        assertTrue(state.dynamicInsightText.contains("Headache"))
        job.cancel()
    }

    @Test
    fun `dynamic insight reports missed period guidance`() = runTest {
        val today = LocalDate.of(2026, 12, 20)
        val vm = InsightsViewModel(
            userRepository = FakeUserRepo(),
            cycleRepository = FakeCycleRepo(emptyList(), avgCycle = 28, avgPeriod = 5, cycleDay = 40, phase = CyclePhase.PERIOD_MISSED),
            dailyLogRepository = FakeLogRepo(emptyList()),
            dateFlow = flowOf(today),
        )

        val job = launch { vm.state.collect {} }
        advanceUntilIdle()
        assertTrue(vm.state.value.dynamicInsightText.contains("12 days past your expected cycle"))
        job.cancel()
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
        private val cycles: List<Cycle>,
        private val avgCycle: Int,
        private val avgPeriod: Int,
        private val cycleDay: Int,
        private val phase: CyclePhase,
    ) : CycleRepository {
        override fun getCurrentCycle(userId: String): Flow<Cycle?> = flowOf(cycles.firstOrNull { it.isCurrent })
        override fun getAllCycles(userId: String): Flow<List<Cycle>> = flowOf(cycles)
        override fun getLastNCycles(userId: String, n: Int): Flow<List<Cycle>> = flowOf(cycles.take(n))
        override suspend fun startNewCycle(userId: String, startDate: LocalDate): Result<Cycle, DataError.Local> = Result.Error(DataError.Local.UNKNOWN)
        override suspend fun seedHistoricalCycles(userId: String, currentCycleStartDate: LocalDate, cycleLength: Int, periodDuration: Int, numberOfPastCycles: Int): EmptyResult<DataError.Local> = Result.Success(Unit)
        override suspend fun seedManualHistoricalCycles(userId: String, currentCycleStartDate: LocalDate, pastCycles: List<PastCycleInput>, currentPeriodDuration: Int): EmptyResult<DataError.Local> = Result.Success(Unit)
        override suspend fun updateCycle(cycle: Cycle): EmptyResult<DataError.Local> = Result.Success(Unit)
        override suspend fun deleteCycle(userId: String, cycleId: String): EmptyResult<DataError.Local> = Result.Success(Unit)
        override suspend fun syncBaselineWithProfile(userId: String, cycleLength: Int, periodDuration: Int): EmptyResult<DataError.Local> = Result.Success(Unit)
        override suspend fun markCurrentCycleAsMissed(userId: String): EmptyResult<DataError.Local> = Result.Success(Unit)
        override fun getCycleDay(userId: String, targetDate: LocalDate): Flow<Int> = flowOf(cycleDay)
        override fun getAverageCycleLength(userId: String): Flow<Int> = flowOf(avgCycle)
        override fun getAveragePeriodLength(userId: String): Flow<Int> = flowOf(avgPeriod)
        override fun getCurrentPhase(userId: String, targetDate: LocalDate): Flow<CyclePhase> = flowOf(phase)
    }

    private class FakeLogRepo(private val logs: List<DailyLog>) : DailyLogRepository {
        override fun getLogForDate(userId: String, date: LocalDate): Flow<DailyLog?> = flowOf(null)
        override suspend fun getOrCreateLogForDate(userId: String, date: LocalDate, cycleId: String?, cycleDay: Int?, cyclePhase: CyclePhase?): Result<DailyLog, DataError.Local> = Result.Error(DataError.Local.UNKNOWN)
        override suspend fun saveFlowLog(userId: String, date: LocalDate, flowIntensity: FlowIntensityType?, mood: MoodType?, symptoms: Set<String>, cycleId: String?, cycleDay: Int?, cyclePhase: CyclePhase?, notes: String?, updateNotes: Boolean): EmptyResult<DataError.Local> = Result.Success(Unit)
        override fun getLogsInRange(userId: String, fromDate: LocalDate, toDate: LocalDate): Flow<List<DailyLog>> = flowOf(logs)
        override suspend fun getSymptomFrequency(userId: String, days: Int): Result<Map<String, Int>, DataError.Local> = Result.Success(emptyMap())
    }
}
