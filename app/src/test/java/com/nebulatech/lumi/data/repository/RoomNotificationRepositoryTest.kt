package com.nebulatech.lumi.data.repository

import com.nebulatech.lumi.data.local.dao.AppNotificationDao
import com.nebulatech.lumi.data.local.dao.NotificationSettingDao
import com.nebulatech.lumi.data.local.entity.AppNotificationEntity
import com.nebulatech.lumi.data.local.entity.NotificationSettingEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RoomNotificationRepositoryTest {

    @Test
    fun `toggleAllSettings preserves user granular preferences across off and on`() = runBlocking {
        val settingDao = FakeNotificationSettingDao()
        val repo = RoomNotificationRepository(FakeAppNotificationDao(), settingDao)
        val userId = "user-1"

        // User explicitly enables DAILY_LOG and BBT_REMINDER
        repo.updateSetting(userId, "DAILY_LOG", true)
        repo.updateSetting(userId, "BBT_REMINDER", true)
        repo.updateSetting(userId, "PHASE_INSIGHT", true)

        // Toggle master off then back on
        repo.toggleAllSettings(userId, false)
        repo.toggleAllSettings(userId, true)

        val settings = repo.getSettingsFlow(userId).first().associate { it.reminderType to it.isEnabled }
        assertEquals(true, settings["DAILY_LOG"])
        assertEquals(true, settings["BBT_REMINDER"])
        assertEquals(true, settings["PHASE_INSIGHT"])
        // Missing defaults were seeded
        assertTrue(settings.containsKey("PERIOD_START"))
        assertTrue(settings.containsKey("FERTILE_WINDOW"))
    }

    private class FakeAppNotificationDao : AppNotificationDao {
        private val items = MutableStateFlow<List<AppNotificationEntity>>(emptyList())
        override suspend fun insertOrUpdate(notification: AppNotificationEntity) {
            items.value = items.value.filterNot { it.id == notification.id } + notification
        }
        override suspend fun insertAll(notifications: List<AppNotificationEntity>) {
            notifications.forEach { insertOrUpdate(it) }
        }
        override fun getAllNotificationsFlow(userId: String): Flow<List<AppNotificationEntity>> =
            items.map { list -> list.filter { it.userId == userId } }
        override suspend fun clearAllNotifications(userId: String): Int {
            val before = items.value.size
            items.value = items.value.filterNot { it.userId == userId }
            return before - items.value.size
        }
        override suspend fun deleteNotification(id: String): Int {
            val before = items.value.size
            items.value = items.value.filterNot { it.id == id }
            return before - items.value.size
        }
    }

    private class FakeNotificationSettingDao : NotificationSettingDao {
        private val items = MutableStateFlow<List<NotificationSettingEntity>>(emptyList())

        override suspend fun insertOrUpdate(setting: NotificationSettingEntity) {
            items.value = items.value.filterNot { it.userId == setting.userId && it.reminderType == setting.reminderType } + setting
        }

        override suspend fun insertAll(settings: List<NotificationSettingEntity>) {
            settings.forEach { insertOrUpdate(it) }
        }

        override fun getAllSettingsFlow(userId: String): Flow<List<NotificationSettingEntity>> =
            items.map { list -> list.filter { it.userId == userId } }

        override suspend fun getAllSettings(userId: String): List<NotificationSettingEntity> =
            items.value.filter { it.userId == userId }

        override suspend fun getSettingByType(userId: String, type: String): NotificationSettingEntity? =
            items.value.firstOrNull { it.userId == userId && it.reminderType == type }

        override suspend fun toggleSetting(userId: String, type: String, isEnabled: Boolean, updatedAt: String): Int {
            val existing = getSettingByType(userId, type) ?: return 0
            insertOrUpdate(existing.copy(isEnabled = isEnabled, updatedAt = updatedAt))
            return 1
        }

        override suspend fun deleteSettingsForUser(userId: String): Int {
            val before = items.value.size
            items.value = items.value.filterNot { it.userId == userId }
            return before - items.value.size
        }
    }
}
