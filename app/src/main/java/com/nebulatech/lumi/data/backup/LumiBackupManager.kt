package com.nebulatech.lumi.data.backup

import androidx.room.withTransaction
import com.nebulatech.lumi.data.local.database.LumiDatabase
import com.nebulatech.lumi.data.local.entity.BbtReadingEntity
import com.nebulatech.lumi.data.local.entity.CustomSymptomEntity
import com.nebulatech.lumi.data.local.entity.CycleEntity
import com.nebulatech.lumi.data.local.entity.DailyLogEntity
import com.nebulatech.lumi.data.local.entity.DailySymptomEntity
import com.nebulatech.lumi.data.local.entity.HealthConditionEntity
import com.nebulatech.lumi.data.local.entity.LhTestEntity
import com.nebulatech.lumi.data.local.entity.UserEntity
import com.nebulatech.lumi.data.local.entity.UserProfileEntity
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.security.SecureRandom
import java.time.Instant
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

@Serializable
data class BackupUser(
    val id: String,
    val name: String,
    val email: String? = null,
    val isPremium: Boolean = false,
    val memberSince: String? = null,
    val createdAt: String,
    val updatedAt: String,
)

@Serializable
data class BackupProfile(
    val id: String,
    val userId: String,
    val age: Int? = null,
    val weight: Double? = null,
    val weightUnit: String = "KG",
    val cycleLength: Int = 28,
    val periodDuration: Int = 5,
    val primaryGoal: String = "TRACK_CYCLE",
    val notificationsEnabled: Boolean = true,
    val trackingStartedDate: String,
    val updatedAt: String,
)

@Serializable
data class BackupHealthCondition(
    val id: String,
    val userId: String,
    val condition: String,
    val createdAt: String,
)

@Serializable
data class BackupCycle(
    val id: String,
    val userId: String,
    val cycleNumber: Int,
    val startDate: String,
    val endDate: String? = null,
    val cycleLength: Int? = null,
    val periodLength: Int? = null,
    val ovulationDate: String? = null,
    val isCurrent: Boolean = true,
    val isRegular: Boolean? = null,
    val isMissed: Boolean = false,
    val notes: String? = null,
    val createdAt: String,
    val updatedAt: String,
)

@Serializable
data class BackupDailyLog(
    val id: String,
    val userId: String,
    val cycleId: String? = null,
    val logDate: String,
    val cycleDay: Int? = null,
    val cyclePhase: String? = null,
    val flowIntensity: String? = null,
    val mood: String? = null,
    val notes: String? = null,
    val createdAt: String,
    val updatedAt: String,
)

@Serializable
data class BackupDailySymptom(
    val id: String,
    val dailyLogId: String,
    val userId: String,
    val logDate: String,
    val cycleId: String? = null,
    val cycleDay: Int? = null,
    val symptomKey: String,
    val symptomDisplayName: String,
    val isCustom: Boolean = false,
    val customSymptomId: String? = null,
    val createdAt: String,
)

@Serializable
data class BackupBbtReading(
    val id: String,
    val userId: String,
    val cycleId: String? = null,
    val dailyLogId: String? = null,
    val readingDate: String,
    val readingTime: String? = null,
    val temperature: Double,
    val temperatureUnit: String = "F",
    val cycleDay: Int? = null,
    val disturbedSleep: Boolean = false,
    val feverIllness: Boolean = false,
    val source: String = "MANUAL",
    val createdAt: String,
    val updatedAt: String,
)

@Serializable
data class BackupLhTest(
    val id: String,
    val userId: String,
    val cycleId: String? = null,
    val dailyLogId: String? = null,
    val testDate: String,
    val cycleDay: Int? = null,
    val intensity: String,
    val testBrand: String? = null,
    val createdAt: String,
    val updatedAt: String,
)

@Serializable
data class BackupCustomSymptom(
    val id: String,
    val userId: String,
    val name: String,
    val iconName: String? = null,
    val category: String? = null,
    val sortOrder: Int = 0,
    val isActive: Boolean = true,
    val createdAt: String,
)

@Serializable
data class LumiBackupPayload(
    val version: Int = 1,
    val exportedAt: String = Instant.now().toString(),
    val user: BackupUser? = null,
    val profile: BackupProfile? = null,
    val conditions: List<BackupHealthCondition> = emptyList(),
    val cycles: List<BackupCycle> = emptyList(),
    val dailyLogs: List<BackupDailyLog> = emptyList(),
    val dailySymptoms: List<BackupDailySymptom> = emptyList(),
    val bbtReadings: List<BackupBbtReading> = emptyList(),
    val lhTests: List<BackupLhTest> = emptyList(),
    val customSymptoms: List<BackupCustomSymptom> = emptyList(),
)

/**
 * Creates and restores passphrase-protected encrypted `.lumi` backup archives using
 * PBKDF2-HMAC-SHA256 (120,000 iterations) + AES-256-GCM.
 *
 * File format: "LUMI1" (5 bytes) | salt (16 bytes) | IV (12 bytes) | AES-GCM ciphertext+tag
 */
object LumiBackupManager {

    private val MAGIC = "LUMI1".toByteArray(Charsets.US_ASCII)
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val KEY_BITS = 256
    private const val TAG_BITS = 128
    private const val PBKDF2_ITERATIONS = 120_000
    private const val MIN_PASSPHRASE_LENGTH = 6

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encryptBackup(payload: LumiBackupPayload, passphrase: String): ByteArray {
        require(passphrase.length >= MIN_PASSPHRASE_LENGTH) {
            "Backup passphrase must be at least $MIN_PASSPHRASE_LENGTH characters"
        }
        val plaintext = json.encodeToString(payload).toByteArray(Charsets.UTF_8)
        val salt = ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) }
        val key = deriveKey(passphrase, salt)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plaintext)

        return ByteArray(MAGIC.size + salt.size + iv.size + ciphertext.size).apply {
            var offset = 0
            System.arraycopy(MAGIC, 0, this, offset, MAGIC.size)
            offset += MAGIC.size
            System.arraycopy(salt, 0, this, offset, salt.size)
            offset += salt.size
            System.arraycopy(iv, 0, this, offset, iv.size)
            offset += iv.size
            System.arraycopy(ciphertext, 0, this, offset, ciphertext.size)
        }
    }

    fun decryptBackup(data: ByteArray, passphrase: String): LumiBackupPayload {
        val headerSize = MAGIC.size + SALT_BYTES + IV_BYTES
        require(data.size > headerSize) { "Invalid or truncated .lumi backup file" }
        val magicBytes = data.copyOfRange(0, MAGIC.size)
        require(magicBytes.contentEquals(MAGIC)) { "File is not a valid Lumi backup" }

        val salt = data.copyOfRange(MAGIC.size, MAGIC.size + SALT_BYTES)
        val iv = data.copyOfRange(MAGIC.size + SALT_BYTES, headerSize)
        val ciphertext = data.copyOfRange(headerSize, data.size)

        val key = deriveKey(passphrase, salt)
        val plaintext = try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
            cipher.doFinal(ciphertext)
        } catch (_: Exception) {
            throw IllegalArgumentException("Incorrect passphrase or corrupted backup file")
        }

        return runCatching {
            json.decodeFromString<LumiBackupPayload>(String(plaintext, Charsets.UTF_8))
        }.getOrElse {
            throw IllegalArgumentException("Backup file contents could not be parsed")
        }
    }

    suspend fun snapshotFromDatabase(database: LumiDatabase, userId: String): LumiBackupPayload {
        val user = database.userDao().getUserById(userId) ?: database.userDao().getFirstUser()
        val effectiveUserId = user?.id ?: userId
        val profile = database.userProfileDao().getProfile(effectiveUserId)
        val conditions = database.healthConditionDao().getConditions(effectiveUserId)
        val cycles = database.cycleDao().getAllCycles(effectiveUserId)
        val logs = database.dailyLogDao().getLogsInRange(effectiveUserId, "1970-01-01", "2100-12-31")
        val symptoms = database.dailySymptomDao().getSymptomsInRange(effectiveUserId, "1970-01-01", "2100-12-31")
        val bbtReadings = database.bbtReadingDao().getBbtInRangeFlow(effectiveUserId, "1970-01-01", "2100-12-31").first()
        val lhTests = database.lhTestDao().getLhTestsInRangeFlow(effectiveUserId, "1970-01-01", "2100-12-31").first()
        val customSymptoms = database.customSymptomDao().getActiveCustomSymptoms(effectiveUserId)

        return LumiBackupPayload(
            user = user?.let {
                BackupUser(it.id, it.name, it.email, it.isPremium, it.memberSince, it.createdAt, it.updatedAt)
            },
            profile = profile?.let {
                BackupProfile(
                    it.id,
                    it.userId,
                    it.age,
                    it.weight,
                    it.weightUnit,
                    it.cycleLength,
                    it.periodDuration,
                    it.primaryGoal,
                    it.notificationsEnabled,
                    it.trackingStartedDate,
                    it.updatedAt,
                )
            },
            conditions = conditions.map { BackupHealthCondition(it.id, it.userId, it.condition, it.createdAt) },
            cycles = cycles.map {
                BackupCycle(
                    it.id,
                    it.userId,
                    it.cycleNumber,
                    it.startDate,
                    it.endDate,
                    it.cycleLength,
                    it.periodLength,
                    it.ovulationDate,
                    it.isCurrent,
                    it.isRegular,
                    it.isMissed,
                    it.notes,
                    it.createdAt,
                    it.updatedAt,
                )
            },
            dailyLogs = logs.map {
                BackupDailyLog(
                    it.id,
                    it.userId,
                    it.cycleId,
                    it.logDate,
                    it.cycleDay,
                    it.cyclePhase,
                    it.flowIntensity,
                    it.mood,
                    it.notes,
                    it.createdAt,
                    it.updatedAt,
                )
            },
            dailySymptoms = symptoms.map {
                BackupDailySymptom(
                    it.id,
                    it.dailyLogId,
                    it.userId,
                    it.logDate,
                    it.cycleId,
                    it.cycleDay,
                    it.symptomKey,
                    it.symptomDisplayName,
                    it.isCustom,
                    it.customSymptomId,
                    it.createdAt,
                )
            },
            bbtReadings = bbtReadings.map {
                BackupBbtReading(
                    it.id,
                    it.userId,
                    it.cycleId,
                    it.dailyLogId,
                    it.readingDate,
                    it.readingTime,
                    it.temperature,
                    it.temperatureUnit,
                    it.cycleDay,
                    it.disturbedSleep,
                    it.feverIllness,
                    it.source,
                    it.createdAt,
                    it.updatedAt,
                )
            },
            lhTests = lhTests.map {
                BackupLhTest(
                    it.id,
                    it.userId,
                    it.cycleId,
                    it.dailyLogId,
                    it.testDate,
                    it.cycleDay,
                    it.intensity,
                    it.testBrand,
                    it.createdAt,
                    it.updatedAt,
                )
            },
            customSymptoms = customSymptoms.map {
                BackupCustomSymptom(
                    it.id,
                    it.userId,
                    it.name,
                    it.iconName,
                    it.category,
                    it.sortOrder,
                    it.isActive,
                    it.createdAt,
                )
            },
        )
    }

    suspend fun restoreToDatabase(database: LumiDatabase, payload: LumiBackupPayload) {
        val user = payload.user ?: throw IllegalArgumentException("Backup is missing user record")
        database.withTransaction {
            database.clearAllTables()
            database.userDao().insertOrUpdate(
                UserEntity(
                    id = user.id,
                    name = user.name,
                    email = user.email,
                    isPremium = user.isPremium,
                    memberSince = user.memberSince ?: user.createdAt,
                    createdAt = user.createdAt,
                    updatedAt = user.updatedAt,
                ),
            )
            payload.profile?.let { p ->
                database.userProfileDao().insertOrUpdate(
                    UserProfileEntity(
                        id = p.id,
                        userId = p.userId,
                        age = p.age,
                        weight = p.weight,
                        weightUnit = p.weightUnit,
                        cycleLength = p.cycleLength,
                        periodDuration = p.periodDuration,
                        primaryGoal = p.primaryGoal,
                        notificationsEnabled = p.notificationsEnabled,
                        trackingStartedDate = p.trackingStartedDate,
                        updatedAt = p.updatedAt,
                    ),
                )
            }
            if (payload.conditions.isNotEmpty()) {
                database.healthConditionDao().insertAll(
                    payload.conditions.map {
                        HealthConditionEntity(
                            id = it.id,
                            userId = it.userId,
                            condition = it.condition,
                            createdAt = it.createdAt,
                        )
                    },
                )
            }
            payload.cycles.forEach { c ->
                database.cycleDao().insertOrUpdate(
                    CycleEntity(
                        id = c.id,
                        userId = c.userId,
                        cycleNumber = c.cycleNumber,
                        startDate = c.startDate,
                        endDate = c.endDate,
                        cycleLength = c.cycleLength,
                        periodLength = c.periodLength,
                        ovulationDate = c.ovulationDate,
                        isCurrent = c.isCurrent,
                        isRegular = c.isRegular,
                        isMissed = c.isMissed,
                        notes = c.notes,
                        createdAt = c.createdAt,
                        updatedAt = c.updatedAt,
                    ),
                )
            }
            payload.dailyLogs.forEach { l ->
                database.dailyLogDao().insertOrUpdate(
                    DailyLogEntity(
                        id = l.id,
                        userId = l.userId,
                        cycleId = l.cycleId,
                        logDate = l.logDate,
                        cycleDay = l.cycleDay,
                        cyclePhase = l.cyclePhase,
                        flowIntensity = l.flowIntensity,
                        mood = l.mood,
                        notes = l.notes,
                        createdAt = l.createdAt,
                        updatedAt = l.updatedAt,
                    ),
                )
            }
            if (payload.dailySymptoms.isNotEmpty()) {
                database.dailySymptomDao().insertAll(
                    payload.dailySymptoms.map {
                        DailySymptomEntity(
                            id = it.id,
                            dailyLogId = it.dailyLogId,
                            userId = it.userId,
                            logDate = it.logDate,
                            cycleId = it.cycleId,
                            cycleDay = it.cycleDay,
                            symptomKey = it.symptomKey,
                            symptomDisplayName = it.symptomDisplayName,
                            isCustom = it.isCustom,
                            customSymptomId = it.customSymptomId,
                            createdAt = it.createdAt,
                        )
                    },
                )
            }
            payload.bbtReadings.forEach { b ->
                database.bbtReadingDao().insertOrUpdate(
                    BbtReadingEntity(
                        id = b.id,
                        userId = b.userId,
                        cycleId = b.cycleId,
                        dailyLogId = b.dailyLogId,
                        readingDate = b.readingDate,
                        readingTime = b.readingTime,
                        temperature = b.temperature,
                        temperatureUnit = b.temperatureUnit,
                        cycleDay = b.cycleDay,
                        disturbedSleep = b.disturbedSleep,
                        feverIllness = b.feverIllness,
                        source = b.source,
                        createdAt = b.createdAt,
                        updatedAt = b.updatedAt,
                    ),
                )
            }
            payload.lhTests.forEach { lh ->
                database.lhTestDao().insertOrUpdate(
                    LhTestEntity(
                        id = lh.id,
                        userId = lh.userId,
                        cycleId = lh.cycleId,
                        dailyLogId = lh.dailyLogId,
                        testDate = lh.testDate,
                        cycleDay = lh.cycleDay,
                        intensity = lh.intensity,
                        testBrand = lh.testBrand,
                        createdAt = lh.createdAt,
                        updatedAt = lh.updatedAt,
                    ),
                )
            }
            payload.customSymptoms.forEach { cs ->
                database.customSymptomDao().insertOrUpdate(
                    CustomSymptomEntity(
                        id = cs.id,
                        userId = cs.userId,
                        name = cs.name,
                        iconName = cs.iconName,
                        category = cs.category,
                        sortOrder = cs.sortOrder,
                        isActive = cs.isActive,
                        createdAt = cs.createdAt,
                    ),
                )
            }
        }
    }

    private fun deriveKey(passphrase: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val keyBytes = factory.generateSecret(spec).encoded
        spec.clearPassword()
        return SecretKeySpec(keyBytes, "AES")
    }
}
