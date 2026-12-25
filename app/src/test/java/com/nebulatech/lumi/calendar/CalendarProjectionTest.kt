package com.nebulatech.lumi.calendar

import com.nebulatech.lumi.calendar.components.CalendarDayType
import com.nebulatech.lumi.calendar.components.CalendarGridCell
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
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

@OptIn(ExperimentalCoroutinesApi::class)
class CalendarProjectionTest {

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
    fun `future months project predicted period and ovulation instead of PERIOD_MISSED`() {
        val today = LocalDate.of(2026, 12, 10)
        val currentCycleStart = LocalDate.of(2026, 12, 1)
        val cycles = listOf(
            Cycle(
                id = "c-1",
                userId = "local-user-default",
                cycleNumber = 1,
                startDate = currentCycleStart.toString(),
                endDate = null,
                cycleLength = null,
                periodLength = 5,
                isCurrent = true,
                createdAt = "now",
                updatedAt = "now",
            ),
        )
        val vm = CalendarViewModel(
            userRepository = FakeUserRepo(),
            cycleRepository = FakeCycleRepo(cycles, avgCycle = 28, avgPeriod = 5),
            dailyLogRepository = FakeLogRepo(),
            bbtRepository = FakeBbtRepo(),
            lhTestRepository = FakeLhRepo(),
            dateFlow = flowOf(today),
        )

        // Check a date well into February 2027 (no days in the future should be PERIOD_MISSED)
        val futureDate = LocalDate.of(2027, 2, 15)
        val futureType = vm.deriveDayType(
            date = futureDate,
            today = today,
            log = null,
            cycles = cycles,
            avgCycleLength = 28,
            avgPeriodLength = 5,
        )
        assertNotEquals(CalendarDayType.PERIOD_MISSED, futureType)

        // Cycle 2 starts Dec 29 (Dec 1 + 28 days) -> predicted period
        assertEquals(
            CalendarDayType.PERIOD_PREDICTED,
            vm.deriveDayType(LocalDate.of(2026, 12, 29), today, null, cycles, 28, 5),
        )
        // Cycle 2 day 14 = Dec 29 + 13 = Jan 11 -> ovulation
        assertEquals(
            CalendarDayType.OVULATION,
            vm.deriveDayType(LocalDate.of(2027, 1, 11), today, null, cycles, 28, 5),
        )
    }

    @Test
    fun `cycle status banner reports irregular cycle variation instead of always steady`() = runTest {
        val today = LocalDate.of(2026, 12, 10)
        val cycles = listOf(
            Cycle(
                id = "c-1",
                userId = "local-user-default",
                cycleNumber = 1,
                startDate = "2026-10-01",
                endDate = "2026-10-25",
                cycleLength = 25,
                periodLength = 5,
                isCurrent = false,
                createdAt = "now",
                updatedAt = "now",
            ),
            Cycle(
                id = "c-2",
                userId = "local-user-default",
                cycleNumber = 2,
                startDate = "2026-10-26",
                endDate = "2026-11-30",
                cycleLength = 35,
                periodLength = 5,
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
                periodLength = 5,
                isCurrent = true,
                createdAt = "now",
                updatedAt = "now",
            ),
        )
        val vm = CalendarViewModel(
            userRepository = FakeUserRepo(),
            cycleRepository = FakeCycleRepo(cycles, avgCycle = 30, avgPeriod = 5),
            dailyLogRepository = FakeLogRepo(),
            bbtRepository = FakeBbtRepo(),
            lhTestRepository = FakeLhRepo(),
            dateFlow = flowOf(today),
        )

        val job = launch { vm.state.collect {} }
        vm.onAction(CalendarAction.ChangeMonth(YearMonth.of(2026, 12)))
        advanceUntilIdle()

        assertTrue(vm.state.value.cycleStatusBannerText.contains("varies"))
        assertTrue(vm.state.value.cycleStatusBannerText.contains("25–35"))
        job.cancel()
    }

    @Test
    fun `selectDay dismissSelectedDay changeMonth and symptom-only dot work correctly`() = runTest {
        val today = LocalDate.of(2026, 12, 10)
        val symptomOnlyLog = DailyLog(
            id = "log-sym",
            userId = "local-user-default",
            logDate = "2026-12-08",
            symptoms = listOf(
                DailySymptom(
                    id = "s-1",
                    dailyLogId = "log-sym",
                    userId = "local-user-default",
                    logDate = "2026-12-08",
                    symptomKey = "CRAMPS",
                    symptomDisplayName = "Cramps",
                    createdAt = "now",
                ),
            ),
            createdAt = "now",
            updatedAt = "now",
        )
        val cycles = listOf(
            Cycle(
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
            ),
        )
        val vm = CalendarViewModel(
            userRepository = FakeUserRepo(),
            cycleRepository = FakeCycleRepo(cycles, avgCycle = 28, avgPeriod = 5),
            dailyLogRepository = FakeLogRepo(listOf(symptomOnlyLog)),
            bbtRepository = FakeBbtRepo(),
            lhTestRepository = FakeLhRepo(),
            dateFlow = flowOf(today),
        )

        val job = launch { vm.state.collect {} }
        vm.onAction(CalendarAction.ChangeMonth(YearMonth.of(2026, 12)))
        advanceUntilIdle()

        val dec8 = vm.state.value.gridCells.first { it.isCurrentMonth && it.dayNumber == 8 }
        assertTrue(dec8.hasDotBelow)

        vm.onAction(CalendarAction.SelectDay(dec8))
        advanceUntilIdle()
        assertEquals(LocalDate.of(2026, 12, 8), vm.state.value.selectedDate)

        vm.onAction(CalendarAction.DismissSelectedDay)
        advanceUntilIdle()
        assertNull(vm.state.value.selectedDate)

        vm.onAction(CalendarAction.ChangeMonth(YearMonth.of(2027, 1)))
        advanceUntilIdle()
        assertEquals(YearMonth.of(2027, 1), vm.state.value.selectedYearMonth)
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
        override fun getCycleDay(userId: String, targetDate: LocalDate): Flow<Int> = flowOf(10)
        override fun getAverageCycleLength(userId: String): Flow<Int> = flowOf(avgCycle)
        override fun getAveragePeriodLength(userId: String): Flow<Int> = flowOf(avgPeriod)
        override fun getCurrentPhase(userId: String, targetDate: LocalDate): Flow<CyclePhase> = flowOf(CyclePhase.FOLLICULAR)
    }

    private class FakeLogRepo(private val logs: List<DailyLog> = emptyList()) : DailyLogRepository {
        override fun getLogForDate(userId: String, date: LocalDate): Flow<DailyLog?> = flowOf(logs.firstOrNull { it.logDate == date.toString() })
        override suspend fun getOrCreateLogForDate(userId: String, date: LocalDate, cycleId: String?, cycleDay: Int?, cyclePhase: CyclePhase?): Result<DailyLog, DataError.Local> = Result.Error(DataError.Local.UNKNOWN)
        override suspend fun saveFlowLog(userId: String, date: LocalDate, flowIntensity: FlowIntensityType?, mood: MoodType?, symptoms: Set<String>, cycleId: String?, cycleDay: Int?, cyclePhase: CyclePhase?, notes: String?, updateNotes: Boolean): EmptyResult<DataError.Local> = Result.Success(Unit)
        override fun getLogsInRange(userId: String, fromDate: LocalDate, toDate: LocalDate): Flow<List<DailyLog>> = flowOf(logs)
        override suspend fun getSymptomFrequency(userId: String, days: Int): Result<Map<String, Int>, DataError.Local> = Result.Success(emptyMap())
    }

    private class FakeBbtRepo : BbtRepository {
        override fun getBbtForDate(userId: String, date: LocalDate): Flow<BbtReading?> = flowOf(null)
        override fun getBbtForCycle(cycleId: String): Flow<List<BbtReading>> = flowOf(emptyList())
        override fun getBbtInRange(userId: String, fromDate: LocalDate, toDate: LocalDate): Flow<List<BbtReading>> = flowOf(emptyList())
        override suspend fun saveBbtReading(userId: String, date: LocalDate, temperature: Double, temperatureUnit: String, readingTime: String?, cycleId: String?, cycleDay: Int?, disturbedSleep: Boolean, feverIllness: Boolean, source: BbtSource): Result<BbtReading, DataError.Local> = Result.Error(DataError.Local.UNKNOWN)
    }

    private class FakeLhRepo : LhTestRepository {
        override fun getLhTestForDate(userId: String, date: LocalDate): Flow<LhTest?> = flowOf(null)
        override fun getLhTestsForCycle(cycleId: String): Flow<List<LhTest>> = flowOf(emptyList())
        override fun getLhTestsInRange(userId: String, fromDate: LocalDate, toDate: LocalDate): Flow<List<LhTest>> = flowOf(emptyList())
        override suspend fun saveLhTest(userId: String, date: LocalDate, intensity: LhIntensityType, testBrand: String?, photoLocalPath: String?, cycleId: String?, cycleDay: Int?): Result<LhTest, DataError.Local> = Result.Error(DataError.Local.UNKNOWN)
    }
}
