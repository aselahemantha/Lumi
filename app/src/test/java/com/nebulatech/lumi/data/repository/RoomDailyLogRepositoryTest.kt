package com.nebulatech.lumi.data.repository

import com.nebulatech.lumi.data.local.dao.DailyLogDao
import com.nebulatech.lumi.data.local.dao.DailySymptomDao
import com.nebulatech.lumi.data.local.dao.SymptomFrequency
import com.nebulatech.lumi.data.local.entity.DailyLogEntity
import com.nebulatech.lumi.data.local.entity.DailySymptomEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class RoomDailyLogRepositoryTest {

    @Test
    fun `getLogsInRange populates associated symptoms and updates reactively`() = runBlocking {
        val logDao = FakeDailyLogDao()
        val symptomDao = FakeDailySymptomDao()
        val repo = RoomDailyLogRepository(logDao, symptomDao)

        val userId = "user-1"
        val date1 = LocalDate.of(2026, 12, 1)
        val date2 = LocalDate.of(2026, 12, 2)

        logDao.insertOrUpdate(
            DailyLogEntity(
                id = "log-1",
                userId = userId,
                logDate = date1.toString(),
                createdAt = "2026-12-01T08:00:00Z",
                updatedAt = "2026-12-01T08:00:00Z",
            ),
        )
        logDao.insertOrUpdate(
            DailyLogEntity(
                id = "log-2",
                userId = userId,
                logDate = date2.toString(),
                createdAt = "2026-12-02T08:00:00Z",
                updatedAt = "2026-12-02T08:00:00Z",
            ),
        )
        symptomDao.insertAll(
            listOf(
                DailySymptomEntity(
                    id = "sym-1",
                    dailyLogId = "log-1",
                    userId = userId,
                    logDate = date1.toString(),
                    symptomKey = "CRAMPS",
                    symptomDisplayName = "Cramps",
                    createdAt = "2026-12-01T08:00:00Z",
                ),
                DailySymptomEntity(
                    id = "sym-2",
                    dailyLogId = "log-1",
                    userId = userId,
                    logDate = date1.toString(),
                    symptomKey = "BLOATING",
                    symptomDisplayName = "Bloating",
                    createdAt = "2026-12-01T08:00:00Z",
                ),
            ),
        )

        val result = repo.getLogsInRange(userId, date1, date2).first()
        assertEquals(2, result.size)
        val log1 = result.first { it.id == "log-1" }
        val log2 = result.first { it.id == "log-2" }
        assertEquals(listOf("Cramps", "Bloating"), log1.symptoms.map { it.symptomDisplayName })
        assertTrue(log2.symptoms.isEmpty())

        // Adding a symptom to log-2 is reflected immediately
        symptomDao.insert(
            DailySymptomEntity(
                id = "sym-3",
                dailyLogId = "log-2",
                userId = userId,
                logDate = date2.toString(),
                symptomKey = "HEADACHE",
                symptomDisplayName = "Headache",
                createdAt = "2026-12-02T09:00:00Z",
            ),
        )
        val updated = repo.getLogsInRange(userId, date1, date2).first()
        assertEquals(listOf("Headache"), updated.first { it.id == "log-2" }.symptoms.map { it.symptomDisplayName })
    }

    private class FakeDailyLogDao : DailyLogDao {
        private val items = MutableStateFlow<List<DailyLogEntity>>(emptyList())

        override suspend fun insertOrUpdate(log: DailyLogEntity) {
            items.value = items.value.filterNot { it.id == log.id } + log
        }

        override suspend fun getLogForDate(userId: String, date: String): DailyLogEntity? =
            items.value.firstOrNull { it.userId == userId && it.logDate == date }

        override fun getLogForDateFlow(userId: String, date: String): Flow<DailyLogEntity?> =
            items.map { list -> list.firstOrNull { it.userId == userId && it.logDate == date } }

        override fun getLogsInRangeFlow(userId: String, from: String, to: String): Flow<List<DailyLogEntity>> =
            items.map { list ->
                list.filter { it.userId == userId && it.logDate in from..to }.sortedBy { it.logDate }
            }

        override suspend fun getLogsInRange(userId: String, from: String, to: String): List<DailyLogEntity> =
            items.value.filter { it.userId == userId && it.logDate in from..to }.sortedBy { it.logDate }

        override fun getLogsForCycleFlow(cycleId: String): Flow<List<DailyLogEntity>> =
            items.map { list -> list.filter { it.cycleId == cycleId } }

        override suspend fun getLogsForCycle(cycleId: String): List<DailyLogEntity> =
            items.value.filter { it.cycleId == cycleId }

        override suspend fun deleteLog(logId: String): Int {
            val before = items.value.size
            items.value = items.value.filterNot { it.id == logId }
            return before - items.value.size
        }
    }

    private class FakeDailySymptomDao : DailySymptomDao {
        private val items = MutableStateFlow<List<DailySymptomEntity>>(emptyList())

        override suspend fun insertAll(symptoms: List<DailySymptomEntity>) {
            val ids = symptoms.map { it.id }.toSet()
            items.value = items.value.filterNot { it.id in ids } + symptoms
        }

        override suspend fun insert(symptom: DailySymptomEntity) {
            items.value = items.value.filterNot { it.id == symptom.id } + symptom
        }

        override fun getSymptomsForLogFlow(dailyLogId: String): Flow<List<DailySymptomEntity>> =
            items.map { list -> list.filter { it.dailyLogId == dailyLogId } }

        override suspend fun getSymptomsForLog(dailyLogId: String): List<DailySymptomEntity> =
            items.value.filter { it.dailyLogId == dailyLogId }

        override fun getSymptomsInRangeFlow(userId: String, from: String, to: String): Flow<List<DailySymptomEntity>> =
            items.map { list ->
                list.filter { it.userId == userId && it.logDate in from..to }.sortedBy { it.logDate }
            }

        override suspend fun getSymptomsInRange(userId: String, from: String, to: String): List<DailySymptomEntity> =
            items.value.filter { it.userId == userId && it.logDate in from..to }.sortedBy { it.logDate }

        override suspend fun getSymptomFrequency(userId: String, from: String, to: String): List<SymptomFrequency> =
            emptyList()

        override suspend fun deleteSymptomsForLog(dailyLogId: String): Int {
            val before = items.value.size
            items.value = items.value.filterNot { it.dailyLogId == dailyLogId }
            return before - items.value.size
        }
    }
}
