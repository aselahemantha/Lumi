package com.nebulatech.lumi.data.repository

import com.nebulatech.lumi.core.domain.DataError
import com.nebulatech.lumi.core.domain.EmptyResult
import com.nebulatech.lumi.core.domain.Result
import com.nebulatech.lumi.data.local.dao.CustomSymptomDao
import com.nebulatech.lumi.data.mapper.toCustomSymptom
import com.nebulatech.lumi.data.mapper.toCustomSymptomEntity
import com.nebulatech.lumi.data.model.CustomSymptom
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.util.UUID

interface CustomSymptomRepository {
    fun getCustomSymptoms(userId: String): Flow<List<CustomSymptom>>
    suspend fun addCustomSymptom(userId: String, name: String): EmptyResult<DataError.Local>
}

class RoomCustomSymptomRepository(
    private val customSymptomDao: CustomSymptomDao,
) : CustomSymptomRepository {

    override fun getCustomSymptoms(userId: String): Flow<List<CustomSymptom>> =
        customSymptomDao.getActiveCustomSymptomsFlow(userId)
            .map { list -> list.map { it.toCustomSymptom() } }

    override suspend fun addCustomSymptom(userId: String, name: String): EmptyResult<DataError.Local> {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return Result.Error(DataError.Local.UNKNOWN)
        return try {
            val existing = customSymptomDao.getActiveCustomSymptoms(userId)
            if (existing.any { it.name.equals(trimmed, ignoreCase = true) }) {
                return Result.Success(Unit)
            }
            val symptom = CustomSymptom(
                id = UUID.randomUUID().toString(),
                userId = userId,
                name = trimmed,
                sortOrder = existing.size,
                isActive = true,
                createdAt = Instant.now().toString(),
                isSynced = false,
            )
            customSymptomDao.insertOrUpdate(symptom.toCustomSymptomEntity())
            Result.Success(Unit)
        } catch (e: Exception) {
            e.printStackTrace()
            Result.Error(DataError.Local.UNKNOWN)
        }
    }
}
