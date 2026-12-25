package com.nebulatech.lumi.profile

import com.nebulatech.lumi.core.domain.DataError
import com.nebulatech.lumi.core.domain.EmptyResult
import com.nebulatech.lumi.core.domain.Result
import com.nebulatech.lumi.data.local.entity.NotificationSettingEntity
import com.nebulatech.lumi.data.model.BbtReading
import com.nebulatech.lumi.data.model.BbtSource
import com.nebulatech.lumi.data.model.Cycle
import com.nebulatech.lumi.data.model.CyclePhase
import com.nebulatech.lumi.data.model.DailyLog
import com.nebulatech.lumi.data.model.FlowIntensityType
import com.nebulatech.lumi.data.model.LhIntensityType
import com.nebulatech.lumi.data.model.LhTest
import com.nebulatech.lumi.data.model.MoodType
import com.nebulatech.lumi.data.model.PastCycleInput
import com.nebulatech.lumi.data.model.PrimaryGoal
import com.nebulatech.lumi.data.model.User
import com.nebulatech.lumi.data.model.UserProfile
import com.nebulatech.lumi.data.repository.BbtRepository
import com.nebulatech.lumi.data.repository.CycleRepository
import com.nebulatech.lumi.data.repository.DailyLogRepository
import com.nebulatech.lumi.data.repository.LhTestRepository
import com.nebulatech.lumi.data.repository.NotificationRepository
import com.nebulatech.lumi.data.repository.UserRepository
import com.nebulatech.lumi.notifications.LumiNotificationItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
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
class ProfileViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var userRepo: FakeUserRepo
    private lateinit var notifRepo: FakeNotifRepo
    private lateinit var cycleRepo: FakeCycleRepo
    private lateinit var vm: ProfileViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        userRepo = FakeUserRepo()
        notifRepo = FakeNotifRepo()
        cycleRepo = FakeCycleRepo()
        vm = ProfileViewModel(
            userRepository = userRepo,
            notificationRepository = notifRepo,
            cycleRepository = cycleRepo,
            dailyLogRepository = FakeLogRepo(),
            bbtRepository = FakeBbtRepo(),
            lhTestRepository = FakeLhRepo(),
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `UpdateHealthProfile saves profile and syncs baseline cycles`() = runTest {
        vm.onAction(ProfileAction.UpdateHealthProfile(31, 6, PrimaryGoal.OPTIMIZE_FERTILITY))
        advanceUntilIdle()

        assertEquals(31, userRepo.savedProfile?.cycleLength)
        assertEquals(6, userRepo.savedProfile?.periodDuration)
        assertEquals(PrimaryGoal.OPTIMIZE_FERTILITY, userRepo.savedProfile?.primaryGoal)
        assertEquals(31 to 6, cycleRepo.syncedBaseline)
    }

    @Test
    fun `ExportHealthSummaryCsv emits CSV event and LogoutAndClearData clears data`() = runTest {
        vm.onAction(ProfileAction.ExportHealthSummaryCsv)
        advanceUntilIdle()

        val exportEvent = vm.events.first()
        assertTrue(exportEvent is ProfileEvent.ShareCsvExport)
        assertTrue((exportEvent as ProfileEvent.ShareCsvExport).csvContent.contains("LUMI HEALTH & CYCLE SUMMARY"))

        vm.onAction(ProfileAction.LogoutAndClearData)
        val logoutEvent = vm.events.first()
        assertEquals(ProfileEvent.LoggedOutAndAppClosed, logoutEvent)
        assertTrue(userRepo.cleared)
    }

    private class FakeUserRepo : UserRepository {
        var savedProfile: UserProfile? = null
        var cleared = false
        override fun getCurrentUser(): Flow<User?> = flowOf(User(id = "local-user-default", name = "Maya", createdAt = "2026-10-01T00:00:00Z", updatedAt = "2026-10-01T00:00:00Z"))
        override suspend fun getOrCreateUser(name: String): Result<User, DataError.Local> = Result.Error(DataError.Local.UNKNOWN)
        override suspend fun getUserProfile(userId: String): Result<UserProfile?, DataError.Local> = Result.Success(savedProfile)
        override fun getUserProfileFlow(userId: String): Flow<UserProfile?> = flowOf(savedProfile)
        override suspend fun saveUserProfile(profile: UserProfile): EmptyResult<DataError.Local> {
            savedProfile = profile
            return Result.Success(Unit)
        }
        override suspend fun updateEmailAndAuth(userId: String, email: String, supabaseUid: String): EmptyResult<DataError.Local> = Result.Success(Unit)
        override suspend fun updateUserName(userId: String, name: String): EmptyResult<DataError.Local> = Result.Success(Unit)
        override suspend fun clearAllData(): EmptyResult<DataError.Local> {
            cleared = true
            return Result.Success(Unit)
        }
    }

    private class FakeNotifRepo : NotificationRepository {
        override fun getNotificationsFlow(userId: String): Flow<List<LumiNotificationItem>> = flowOf(emptyList())
        override suspend fun addNotification(userId: String, item: LumiNotificationItem): EmptyResult<DataError.Local> = Result.Success(Unit)
        override suspend fun clearAll(userId: String): EmptyResult<DataError.Local> = Result.Success(Unit)
        override suspend fun deleteNotification(id: String): EmptyResult<DataError.Local> = Result.Success(Unit)
        override fun getSettingsFlow(userId: String): Flow<List<NotificationSettingEntity>> = flowOf(emptyList())
        override suspend fun updateSetting(userId: String, type: String, isEnabled: Boolean): EmptyResult<DataError.Local> = Result.Success(Unit)
        override suspend fun updateSettingTime(userId: String, type: String, hour: Int, minute: Int): EmptyResult<DataError.Local> = Result.Success(Unit)
        override suspend fun toggleAllSettings(userId: String, isEnabled: Boolean): EmptyResult<DataError.Local> = Result.Success(Unit)
    }

    private class FakeCycleRepo : CycleRepository {
        var syncedBaseline: Pair<Int, Int>? = null
        override fun getCurrentCycle(userId: String): Flow<Cycle?> = flowOf(null)
        override fun getAllCycles(userId: String): Flow<List<Cycle>> = flowOf(emptyList())
        override fun getLastNCycles(userId: String, n: Int): Flow<List<Cycle>> = flowOf(emptyList())
        override suspend fun startNewCycle(userId: String, startDate: LocalDate): Result<Cycle, DataError.Local> = Result.Error(DataError.Local.UNKNOWN)
        override suspend fun seedHistoricalCycles(userId: String, currentCycleStartDate: LocalDate, cycleLength: Int, periodDuration: Int, numberOfPastCycles: Int): EmptyResult<DataError.Local> = Result.Success(Unit)
        override suspend fun seedManualHistoricalCycles(userId: String, currentCycleStartDate: LocalDate, pastCycles: List<PastCycleInput>, currentPeriodDuration: Int): EmptyResult<DataError.Local> = Result.Success(Unit)
        override suspend fun updateCycle(cycle: Cycle): EmptyResult<DataError.Local> = Result.Success(Unit)
        override suspend fun deleteCycle(userId: String, cycleId: String): EmptyResult<DataError.Local> = Result.Success(Unit)
        override suspend fun syncBaselineWithProfile(userId: String, cycleLength: Int, periodDuration: Int): EmptyResult<DataError.Local> {
            syncedBaseline = cycleLength to periodDuration
            return Result.Success(Unit)
        }
        override suspend fun markCurrentCycleAsMissed(userId: String): EmptyResult<DataError.Local> = Result.Success(Unit)
        override fun getCycleDay(userId: String, targetDate: LocalDate): Flow<Int> = flowOf(1)
        override fun getAverageCycleLength(userId: String): Flow<Int> = flowOf(28)
        override fun getAveragePeriodLength(userId: String): Flow<Int> = flowOf(5)
        override fun getCurrentPhase(userId: String, targetDate: LocalDate): Flow<CyclePhase> = flowOf(CyclePhase.FOLLICULAR)
    }

    private class FakeLogRepo : DailyLogRepository {
        override fun getLogForDate(userId: String, date: LocalDate): Flow<DailyLog?> = flowOf(null)
        override suspend fun getOrCreateLogForDate(userId: String, date: LocalDate, cycleId: String?, cycleDay: Int?, cyclePhase: CyclePhase?): Result<DailyLog, DataError.Local> = Result.Error(DataError.Local.UNKNOWN)
        override suspend fun saveFlowLog(userId: String, date: LocalDate, flowIntensity: FlowIntensityType?, mood: MoodType?, symptoms: Set<String>, cycleId: String?, cycleDay: Int?, cyclePhase: CyclePhase?, notes: String?, updateNotes: Boolean): EmptyResult<DataError.Local> = Result.Success(Unit)
        override fun getLogsInRange(userId: String, fromDate: LocalDate, toDate: LocalDate): Flow<List<DailyLog>> = flowOf(emptyList())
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
