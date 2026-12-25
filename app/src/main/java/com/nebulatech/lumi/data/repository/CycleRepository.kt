package com.nebulatech.lumi.data.repository

import com.nebulatech.lumi.core.domain.DataError
import com.nebulatech.lumi.core.domain.EmptyResult
import com.nebulatech.lumi.core.domain.Result
import com.nebulatech.lumi.data.local.dao.CycleDao
import com.nebulatech.lumi.data.local.dao.DailyLogDao
import com.nebulatech.lumi.data.local.dao.UserProfileDao
import com.nebulatech.lumi.data.mapper.toCycle
import com.nebulatech.lumi.data.mapper.toCycleEntity
import com.nebulatech.lumi.data.model.Cycle
import com.nebulatech.lumi.data.model.CycleDefaults
import com.nebulatech.lumi.data.model.CyclePhase
import com.nebulatech.lumi.data.model.FlowIntensityType
import com.nebulatech.lumi.data.model.PastCycleInput
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.UUID
import kotlin.math.roundToInt

interface CycleRepository {
    fun getCurrentCycle(userId: String): Flow<Cycle?>
    fun getAllCycles(userId: String): Flow<List<Cycle>>
    fun getLastNCycles(userId: String, n: Int = 6): Flow<List<Cycle>>
    suspend fun startNewCycle(userId: String, startDate: LocalDate): Result<Cycle, DataError.Local>
    suspend fun seedHistoricalCycles(
        userId: String,
        currentCycleStartDate: LocalDate,
        cycleLength: Int,
        periodDuration: Int,
        numberOfPastCycles: Int = 3
    ): EmptyResult<DataError.Local>
    suspend fun seedManualHistoricalCycles(
        userId: String,
        currentCycleStartDate: LocalDate,
        pastCycles: List<PastCycleInput>,
        currentPeriodDuration: Int
    ): EmptyResult<DataError.Local>
    suspend fun updateCycle(cycle: Cycle): EmptyResult<DataError.Local>
    suspend fun deleteCycle(userId: String, cycleId: String): EmptyResult<DataError.Local>
    suspend fun syncBaselineWithProfile(
        userId: String,
        cycleLength: Int,
        periodDuration: Int,
    ): EmptyResult<DataError.Local>
    suspend fun markCurrentCycleAsMissed(userId: String): EmptyResult<DataError.Local>
    fun getCycleDay(userId: String, targetDate: LocalDate = LocalDate.now()): Flow<Int>
    fun getAverageCycleLength(userId: String): Flow<Int>
    fun getAveragePeriodLength(userId: String): Flow<Int>
    fun getCurrentPhase(userId: String, targetDate: LocalDate = LocalDate.now()): Flow<CyclePhase>
}

class RoomCycleRepository(
    private val cycleDao: CycleDao,
    private val userProfileDao: UserProfileDao,
    private val dailyLogDao: DailyLogDao
) : CycleRepository {

    override fun getCurrentCycle(userId: String): Flow<Cycle?> {
        return cycleDao.getCurrentCycleFlow(userId).map { it?.toCycle() }
    }

    override fun getAllCycles(userId: String): Flow<List<Cycle>> {
        return cycleDao.getAllCyclesFlow(userId).map { list -> list.map { it.toCycle() } }
    }

    override fun getLastNCycles(userId: String, n: Int): Flow<List<Cycle>> {
        return cycleDao.getLastNCyclesFlow(userId, n).map { list -> list.map { it.toCycle() } }
    }

    override suspend fun startNewCycle(userId: String, startDate: LocalDate): Result<Cycle, DataError.Local> {
        return try {
            val now = Instant.now().toString()
            val currentCycle = cycleDao.getCurrentCycle(userId)
            
            if (currentCycle != null) {
                val cycleStartDate = LocalDate.parse(currentCycle.startDate)
                if (startDate.isEqual(cycleStartDate)) {
                    return Result.Success(currentCycle.toCycle())
                }
                if (startDate.isBefore(cycleStartDate)) {
                    return Result.Error(DataError.Local.UNKNOWN)
                }
                val cycleLength = ChronoUnit.DAYS.between(cycleStartDate, startDate).toInt()
                val prevEndDate = startDate.minusDays(1).toString()

                // Calculate actual flow days logged during the cycle being closed
                val flowLogs = dailyLogDao.getLogsForCycle(currentCycle.id)
                    .filter { it.flowIntensity != null && it.flowIntensity != FlowIntensityType.NONE.name }
                val actualFlowDays = flowLogs.map { it.logDate }.distinct().size

                val userProfile = userProfileDao.getProfile(userId)
                val periodLengthToSave = when {
                    actualFlowDays > 0 -> actualFlowDays
                    currentCycle.periodLength != null && currentCycle.periodLength > 0 -> currentCycle.periodLength
                    userProfile?.periodDuration != null && userProfile.periodDuration > 0 -> userProfile.periodDuration
                    else -> CycleDefaults.DEFAULT_PERIOD_DURATION
                }

                val isMissedCycle = currentCycle.isMissed ||
                    cycleLength >= (userProfile?.cycleLength ?: CycleDefaults.DEFAULT_CYCLE_LENGTH) + CycleDefaults.MISSED_PERIOD_THRESHOLD_DAYS

                cycleDao.closeCycle(
                    cycleId = currentCycle.id,
                    endDate = prevEndDate,
                    cycleLength = maxOf(cycleLength, 1),
                    periodLength = periodLengthToSave,
                    isRegular = !isMissedCycle,
                    isMissed = isMissedCycle,
                    updatedAt = now
                )
            } else {
                cycleDao.markAllNotCurrent(userId, now)
            }

            val cycleCount = cycleDao.getAllCycles(userId).size
            val defaultPeriodLength = userProfileDao.getProfile(userId)?.periodDuration ?: CycleDefaults.DEFAULT_PERIOD_DURATION
            val newCycle = Cycle(
                id = UUID.randomUUID().toString(),
                userId = userId,
                cycleNumber = cycleCount + 1,
                startDate = startDate.toString(),
                endDate = null,
                cycleLength = null,
                periodLength = defaultPeriodLength,
                ovulationDate = null,
                isCurrent = true,
                isRegular = null,
                notes = null,
                createdAt = now,
                updatedAt = now
            )
            cycleDao.insertOrUpdate(newCycle.toCycleEntity())
            Result.Success(newCycle)
        } catch (e: Exception) {
            e.printStackTrace()
            Result.Error(DataError.Local.UNKNOWN)
        }
    }

    override suspend fun seedHistoricalCycles(
        userId: String,
        currentCycleStartDate: LocalDate,
        cycleLength: Int,
        periodDuration: Int,
        numberOfPastCycles: Int
    ): EmptyResult<DataError.Local> {
        return try {
            val now = Instant.now().toString()
            val safeCycleLength = if (cycleLength in CycleDefaults.MIN_CYCLE_LENGTH..CycleDefaults.MAX_CYCLE_LENGTH) cycleLength else CycleDefaults.DEFAULT_CYCLE_LENGTH
            val safePeriodLength = if (periodDuration in CycleDefaults.MIN_PERIOD_DURATION..CycleDefaults.MAX_PERIOD_DURATION) periodDuration else CycleDefaults.DEFAULT_PERIOD_DURATION

            // Generate past completed cycles backwards
            for (i in numberOfPastCycles downTo 1) {
                val cycleNum = numberOfPastCycles - i + 1
                val cycleStart = currentCycleStartDate.minusDays((safeCycleLength * i).toLong())
                val cycleEnd = currentCycleStartDate.minusDays((safeCycleLength * (i - 1) + 1).toLong())
                val ovulationDay = maxOf(safeCycleLength - CycleDefaults.DEFAULT_LUTEAL_PHASE_DAYS, safePeriodLength + 1)
                val ovulationDate = cycleStart.plusDays((ovulationDay - 1).toLong()).toString()

                val historicalCycle = Cycle(
                    id = UUID.randomUUID().toString(),
                    userId = userId,
                    cycleNumber = cycleNum,
                    startDate = cycleStart.toString(),
                    endDate = cycleEnd.toString(),
                    cycleLength = safeCycleLength,
                    periodLength = safePeriodLength,
                    ovulationDate = ovulationDate,
                    isCurrent = false,
                    isRegular = true,
                    notes = HISTORICAL_BASELINE_NOTE,
                    createdAt = now,
                    updatedAt = now
                )
                cycleDao.insertOrUpdate(historicalCycle.toCycleEntity())
            }

            // Create current active cycle with correct cycleNumber
            val currentCycle = Cycle(
                id = UUID.randomUUID().toString(),
                userId = userId,
                cycleNumber = numberOfPastCycles + 1,
                startDate = currentCycleStartDate.toString(),
                endDate = null,
                cycleLength = null,
                periodLength = safePeriodLength,
                ovulationDate = null,
                isCurrent = true,
                isRegular = true,
                notes = null,
                createdAt = now,
                updatedAt = now
            )
            cycleDao.markAllNotCurrent(userId, now)
            cycleDao.insertOrUpdate(currentCycle.toCycleEntity())

            Result.Success(Unit)
        } catch (e: Exception) {
            e.printStackTrace()
            Result.Error(DataError.Local.UNKNOWN)
        }
    }

    override suspend fun seedManualHistoricalCycles(
        userId: String,
        currentCycleStartDate: LocalDate,
        pastCycles: List<PastCycleInput>,
        currentPeriodDuration: Int
    ): EmptyResult<DataError.Local> {
        return try {
            val now = Instant.now().toString()
            cycleDao.markAllNotCurrent(userId, now)

            val totalPast = pastCycles.size
            for (i in 0 until totalPast) {
                val c = pastCycles[totalPast - 1 - i]
                val cycleNum = i + 1
                val cycleStart = c.startDate
                val cycleEnd = cycleStart.plusDays((c.cycleLength - 1).toLong())
                val ovulationDay = maxOf(c.cycleLength - CycleDefaults.DEFAULT_LUTEAL_PHASE_DAYS, c.periodDuration + 1)
                val ovulationDate = cycleStart.plusDays((ovulationDay - 1).toLong()).toString()

                val historicalCycle = Cycle(
                    id = UUID.randomUUID().toString(),
                    userId = userId,
                    cycleNumber = cycleNum,
                    startDate = cycleStart.toString(),
                    endDate = cycleEnd.toString(),
                    cycleLength = c.cycleLength,
                    periodLength = c.periodDuration,
                    ovulationDate = ovulationDate,
                    isCurrent = false,
                    isRegular = true,
                    notes = "Manual historical cycle entry",
                    createdAt = now,
                    updatedAt = now
                )
                cycleDao.insertOrUpdate(historicalCycle.toCycleEntity())
            }

            val currentCycle = Cycle(
                id = UUID.randomUUID().toString(),
                userId = userId,
                cycleNumber = totalPast + 1,
                startDate = currentCycleStartDate.toString(),
                endDate = null,
                cycleLength = null,
                periodLength = currentPeriodDuration,
                ovulationDate = null,
                isCurrent = true,
                isRegular = true,
                notes = null,
                createdAt = now,
                updatedAt = now
            )
            cycleDao.insertOrUpdate(currentCycle.toCycleEntity())

            Result.Success(Unit)
        } catch (e: Exception) {
            e.printStackTrace()
            Result.Error(DataError.Local.UNKNOWN)
        }
    }

    override suspend fun updateCycle(cycle: Cycle): EmptyResult<DataError.Local> {
        return try {
            cycleDao.insertOrUpdate(cycle.copy(updatedAt = Instant.now().toString()).toCycleEntity())
            Result.Success(Unit)
        } catch (e: Exception) {
            e.printStackTrace()
            Result.Error(DataError.Local.UNKNOWN)
        }
    }

    override suspend fun deleteCycle(userId: String, cycleId: String): EmptyResult<DataError.Local> {
        return try {
            val target = cycleDao.getCycleById(cycleId) ?: return Result.Error(DataError.Local.NOT_FOUND)
            cycleDao.deleteCycle(cycleId)
            if (target.isCurrent) {
                val now = Instant.now().toString()
                val latestRemaining = cycleDao.getAllCycles(userId).maxByOrNull { it.startDate }
                if (latestRemaining != null) {
                    cycleDao.insertOrUpdate(
                        latestRemaining.copy(
                            endDate = null,
                            cycleLength = null,
                            isCurrent = true,
                            updatedAt = now,
                        ),
                    )
                }
            }
            Result.Success(Unit)
        } catch (e: Exception) {
            e.printStackTrace()
            Result.Error(DataError.Local.UNKNOWN)
        }
    }

    override suspend fun syncBaselineWithProfile(
        userId: String,
        cycleLength: Int,
        periodDuration: Int,
    ): EmptyResult<DataError.Local> {
        return try {
            val now = Instant.now().toString()
            val safeCycle = cycleLength.coerceIn(CycleDefaults.MIN_CYCLE_LENGTH, CycleDefaults.MAX_CYCLE_LENGTH)
            val safePeriod = periodDuration.coerceIn(CycleDefaults.MIN_PERIOD_DURATION, CycleDefaults.MAX_PERIOD_DURATION)
            val allCycles = cycleDao.getAllCycles(userId)

            allCycles.forEach { cycle ->
                when {
                    !cycle.isCurrent && cycle.notes == HISTORICAL_BASELINE_NOTE -> {
                        val start = runCatching { LocalDate.parse(cycle.startDate) }.getOrNull()
                        val ovulationDay = maxOf(safeCycle - CycleDefaults.DEFAULT_LUTEAL_PHASE_DAYS, safePeriod + 1)
                        val newOvulationDate = start?.plusDays((ovulationDay - 1).toLong())?.toString()
                            ?: cycle.ovulationDate
                        cycleDao.insertOrUpdate(
                            cycle.copy(
                                cycleLength = safeCycle,
                                periodLength = safePeriod,
                                ovulationDate = newOvulationDate,
                                updatedAt = now,
                            ),
                        )
                    }

                    cycle.isCurrent -> {
                        cycleDao.insertOrUpdate(
                            cycle.copy(
                                periodLength = safePeriod,
                                updatedAt = now,
                            ),
                        )
                    }
                }
            }
            Result.Success(Unit)
        } catch (e: Exception) {
            e.printStackTrace()
            Result.Error(DataError.Local.UNKNOWN)
        }
    }

    override suspend fun markCurrentCycleAsMissed(userId: String): EmptyResult<DataError.Local> {
        return try {
            val currentCycle = cycleDao.getCurrentCycle(userId)
            if (currentCycle != null) {
                val now = Instant.now().toString()
                cycleDao.markCycleAsMissed(currentCycle.id, now)
                Result.Success(Unit)
            } else {
                Result.Error(DataError.Local.NOT_FOUND)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Result.Error(DataError.Local.UNKNOWN)
        }
    }

    override fun getCycleDay(userId: String, targetDate: LocalDate): Flow<Int> {
        return getCurrentCycle(userId).map { cycle ->
            if (cycle != null) {
                val startDate = LocalDate.parse(cycle.startDate)
                val days = ChronoUnit.DAYS.between(startDate, targetDate).toInt() + 1
                maxOf(days, 1)
            } else {
                1
            }
        }
    }

    override fun getAverageCycleLength(userId: String): Flow<Int> {
        return combine(
            getLastNCycles(userId, 12),
            userProfileDao.getProfileFlow(userId)
        ) { recentCycles, profile ->
            val completedCycles = recentCycles.filter {
                !it.isCurrent && !it.isMissed && it.cycleLength != null &&
                    it.cycleLength in CycleDefaults.MIN_CYCLE_LENGTH..CycleDefaults.MAX_CYCLE_LENGTH
            }
            if (completedCycles.isNotEmpty()) {
                completedCycles.mapNotNull { it.cycleLength }.average().roundToInt()
            } else {
                profile?.cycleLength ?: CycleDefaults.DEFAULT_CYCLE_LENGTH
            }
        }
    }

    override fun getAveragePeriodLength(userId: String): Flow<Int> {
        return combine(
            getLastNCycles(userId, 12),
            userProfileDao.getProfileFlow(userId)
        ) { recentCycles, profile ->
            val completedPeriods = recentCycles.filter { !it.isCurrent && !it.isMissed && it.periodLength != null && it.periodLength > 0 }
            if (completedPeriods.isNotEmpty()) {
                completedPeriods.mapNotNull { it.periodLength }.average().roundToInt()
            } else {
                profile?.periodDuration ?: CycleDefaults.DEFAULT_PERIOD_DURATION
            }
        }
    }

    override fun getCurrentPhase(userId: String, targetDate: LocalDate): Flow<CyclePhase> {
        return combine(
            getCycleDay(userId, targetDate),
            getAverageCycleLength(userId),
            getAveragePeriodLength(userId)
        ) { cycleDay, cycleLength, periodLength ->
            calculatePhase(cycleDay, cycleLength, periodLength)
        }
    }

    companion object {
        const val HISTORICAL_BASELINE_NOTE = "Historical baseline cycle"

        fun calculatePhase(
            cycleDay: Int,
            cycleLength: Int,
            periodLength: Int,
            missedThresholdDays: Int = CycleDefaults.MISSED_PERIOD_THRESHOLD_DAYS
        ): CyclePhase {
            val ovulationDay = cycleLength - CycleDefaults.DEFAULT_LUTEAL_PHASE_DAYS
            val fertileStart = maxOf(ovulationDay - 3, periodLength + 1)
            val fertileEnd = ovulationDay + 1
            val lateLutealStart = maxOf(cycleLength - 6, fertileEnd + 1)
            val missedStart = cycleLength + missedThresholdDays

            return when {
                cycleDay >= missedStart -> CyclePhase.PERIOD_MISSED
                cycleDay >= cycleLength -> CyclePhase.PERIOD_PREDICTED  // At or past expected cycle end — period due but not yet confirmed
                cycleDay in 1..periodLength -> CyclePhase.MENSTRUATION
                cycleDay in (periodLength + 1) until fertileStart -> CyclePhase.FOLLICULAR
                cycleDay in fertileStart..fertileEnd -> CyclePhase.FERTILE_WINDOW
                cycleDay in (fertileEnd + 1) until lateLutealStart -> CyclePhase.LUTEAL
                else -> CyclePhase.LATE_LUTEAL
            }
        }
    }
}
