package com.nebulatech.lumi.data.repository

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Grain
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.ui.graphics.Color
import com.nebulatech.lumi.core.domain.DataError
import com.nebulatech.lumi.core.domain.EmptyResult
import com.nebulatech.lumi.core.domain.Result
import com.nebulatech.lumi.data.local.dao.AppNotificationDao
import com.nebulatech.lumi.data.local.dao.NotificationSettingDao
import com.nebulatech.lumi.data.local.entity.AppNotificationEntity
import com.nebulatech.lumi.data.local.entity.NotificationSettingEntity
import com.nebulatech.lumi.notifications.LumiNotificationItem
import com.nebulatech.lumi.notifications.NotificationCategory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID
import com.nebulatech.lumi.ui.theme.PrimaryContainer
import com.nebulatech.lumi.ui.theme.PrimaryDark
import com.nebulatech.lumi.ui.theme.RoseAccent
import com.nebulatech.lumi.ui.theme.RoseTintLight
import com.nebulatech.lumi.ui.theme.SurfaceContainer
import com.nebulatech.lumi.ui.theme.WarningAmber
import com.nebulatech.lumi.ui.theme.WarningBgLight

interface NotificationRepository {
    fun getNotificationsFlow(userId: String): Flow<List<LumiNotificationItem>>
    suspend fun addNotification(userId: String, item: LumiNotificationItem): EmptyResult<DataError.Local>
    suspend fun clearAll(userId: String): EmptyResult<DataError.Local>
    suspend fun deleteNotification(id: String): EmptyResult<DataError.Local>
    fun getSettingsFlow(userId: String): Flow<List<NotificationSettingEntity>>
    suspend fun updateSetting(userId: String, type: String, isEnabled: Boolean): EmptyResult<DataError.Local>
    suspend fun updateSettingTime(userId: String, type: String, hour: Int, minute: Int): EmptyResult<DataError.Local>
    suspend fun toggleAllSettings(userId: String, isEnabled: Boolean): EmptyResult<DataError.Local>
}

class RoomNotificationRepository(
    private val appNotificationDao: AppNotificationDao,
    private val notificationSettingDao: NotificationSettingDao,
) : NotificationRepository {

    override fun getNotificationsFlow(userId: String): Flow<List<LumiNotificationItem>> =
        appNotificationDao.getAllNotificationsFlow(userId).map { list ->
            list.map { entity ->
                val category = runCatching { NotificationCategory.valueOf(entity.category) }
                    .getOrDefault(NotificationCategory.DAILY_REFLECTION)
                val (badgeIcon, badgeBg, badgeTint) = when (category) {
                    NotificationCategory.PERIOD_PREDICTION ->
                        Triple(Icons.Outlined.WaterDrop, RoseTintLight, PrimaryContainer)

                    NotificationCategory.FERTILITY_INSIGHT ->
                        Triple(Icons.Outlined.Spa, RoseTintLight, RoseAccent)

                    NotificationCategory.PEAK_VITALITY ->
                        Triple(Icons.Outlined.AutoAwesome, WarningBgLight, WarningAmber)

                    NotificationCategory.PHASE_INSIGHT ->
                        Triple(Icons.Outlined.Grain, SurfaceContainer, PrimaryDark)

                    else -> Triple(null, Color.Transparent, Color.Transparent)
                }

                LumiNotificationItem(
                    id = entity.id,
                    category = category,
                    title = entity.title,
                    body = entity.body,
                    timeText = formatRelativeTime(entity.createdAt, fallback = entity.timeText),
                    badgeIcon = badgeIcon,
                    badgeBgColor = badgeBg,
                    badgeIconColor = badgeTint,
                )
            }
        }

    override suspend fun addNotification(userId: String, item: LumiNotificationItem): EmptyResult<DataError.Local> =
        try {
            val entity = AppNotificationEntity(
                id = item.id.ifBlank { UUID.randomUUID().toString() },
                userId = userId,
                category = item.category.name,
                title = item.title,
                body = item.body,
                timeText = item.timeText,
                isRead = false,
                createdAt = Instant.now().toString(),
            )
            appNotificationDao.insertOrUpdate(entity)
            Result.Success(Unit)
        } catch (e: Exception) {
            e.printStackTrace()
            Result.Error(DataError.Local.UNKNOWN)
        }

    override suspend fun clearAll(userId: String): EmptyResult<DataError.Local> =
        try {
            appNotificationDao.clearAllNotifications(userId)
            Result.Success(Unit)
        } catch (e: Exception) {
            e.printStackTrace()
            Result.Error(DataError.Local.UNKNOWN)
        }

    override suspend fun deleteNotification(id: String): EmptyResult<DataError.Local> =
        try {
            appNotificationDao.deleteNotification(id)
            Result.Success(Unit)
        } catch (e: Exception) {
            e.printStackTrace()
            Result.Error(DataError.Local.UNKNOWN)
        }

    override fun getSettingsFlow(userId: String): Flow<List<NotificationSettingEntity>> =
        notificationSettingDao.getAllSettingsFlow(userId)

    override suspend fun updateSetting(userId: String, type: String, isEnabled: Boolean): EmptyResult<DataError.Local> =
        try {
            val now = Instant.now().toString()
            val existing = notificationSettingDao.getSettingByType(userId, type)
            if (existing != null) {
                notificationSettingDao.toggleSetting(userId, type, isEnabled, now)
            } else {
                val newSetting = NotificationSettingEntity(
                    id = UUID.randomUUID().toString(),
                    userId = userId,
                    reminderType = type,
                    isEnabled = isEnabled,
                    reminderHour = null,
                    reminderMinute = null,
                    daysBefore = null,
                    updatedAt = now,
                )
                notificationSettingDao.insertOrUpdate(newSetting)
            }
            Result.Success(Unit)
        } catch (e: Exception) {
            e.printStackTrace()
            Result.Error(DataError.Local.UNKNOWN)
        }

    override suspend fun updateSettingTime(
        userId: String,
        type: String,
        hour: Int,
        minute: Int,
    ): EmptyResult<DataError.Local> =
        try {
            val now = Instant.now().toString()
            val safeHour = hour.coerceIn(0, 23)
            val safeMinute = minute.coerceIn(0, 59)
            val existing = notificationSettingDao.getSettingByType(userId, type)
            val entity = existing?.copy(
                reminderHour = safeHour,
                reminderMinute = safeMinute,
                updatedAt = now,
            ) ?: NotificationSettingEntity(
                id = UUID.randomUUID().toString(),
                userId = userId,
                reminderType = type,
                isEnabled = true,
                reminderHour = safeHour,
                reminderMinute = safeMinute,
                daysBefore = if (type == "PERIOD_START") 2 else null,
                updatedAt = now,
            )
            notificationSettingDao.insertOrUpdate(entity)
            Result.Success(Unit)
        } catch (e: Exception) {
            e.printStackTrace()
            Result.Error(DataError.Local.UNKNOWN)
        }

    override suspend fun toggleAllSettings(userId: String, isEnabled: Boolean): EmptyResult<DataError.Local> {
        return try {
            if (!isEnabled) {
                // Keep granular reminder choices intact while master notificationsEnabled pauses delivery
                return Result.Success(Unit)
            }
            val now = Instant.now().toString()
            val existingTypes = notificationSettingDao.getAllSettings(userId)
                .map { it.reminderType }
                .toSet()
            val defaultSettings = listOf(
                Triple("DAILY_LOG", false, Pair(20, 30)),
                Triple("BBT_REMINDER", false, Pair(7, 0)),
                Triple("PERIOD_START", true, Pair(7, 0)),
                Triple("FERTILE_WINDOW", true, Pair(11, 0)),
                Triple("PHASE_INSIGHT", false, Pair(7, 0)),
            )
            val missingEntities = defaultSettings
                .filterNot { (type, _, _) -> type in existingTypes }
                .map { (type, enabled, time) ->
                    NotificationSettingEntity(
                        id = UUID.randomUUID().toString(),
                        userId = userId,
                        reminderType = type,
                        isEnabled = enabled,
                        reminderHour = time.first,
                        reminderMinute = time.second,
                        daysBefore = if (type == "PERIOD_START") 2 else null,
                        updatedAt = now,
                    )
                }
            if (missingEntities.isNotEmpty()) {
                notificationSettingDao.insertAll(missingEntities)
            }
            Result.Success(Unit)
        } catch (e: Exception) {
            e.printStackTrace()
            Result.Error(DataError.Local.UNKNOWN)
        }
    }

    companion object {
        internal fun formatRelativeTime(
            createdAtIso: String,
            now: Instant = Instant.now(),
            zoneId: ZoneId = ZoneId.systemDefault(),
            fallback: String = createdAtIso,
        ): String {
            val created = runCatching { Instant.parse(createdAtIso) }.getOrNull() ?: return fallback
            val duration = Duration.between(created, now)
            val minutes = duration.toMinutes()
            val hours = duration.toHours()
            val days = duration.toDays()

            return when {
                minutes < 1 -> "Just now"
                minutes < 60 -> "${minutes}m ago"
                hours < 24 -> "${hours}h ago"
                days == 1L -> "Yesterday"
                days < 7 -> "${days}d ago"
                else -> created.atZone(zoneId)
                    .toLocalDate()
                    .format(DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH))
            }
        }
    }
}
