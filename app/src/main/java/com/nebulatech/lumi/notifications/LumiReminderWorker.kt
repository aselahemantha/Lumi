package com.nebulatech.lumi.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.nebulatech.lumi.data.repository.NotificationRepository
import com.nebulatech.lumi.data.repository.RoomUserRepository
import kotlinx.coroutines.flow.first
import org.koin.java.KoinJavaComponent.getKoin

/**
 * Reboot-safe, battery-friendly WorkManager worker that evaluates and delivers
 * daily cycle reminders and schedules the next day's run at the user's chosen time.
 */
class LumiReminderWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val action = inputData.getString(KEY_ACTION) ?: return Result.success()
        val reminderType = inputData.getString(KEY_REMINDER_TYPE) ?: return Result.success()

        return try {
            LumiNotificationReceiver.evaluateAndDispatch(applicationContext, action)

            // Re-enqueue tomorrow's check using the latest configured hour/minute in Room
            val notifRepo = runCatching { getKoin().get<NotificationRepository>() }.getOrNull()
            val setting = notifRepo?.getSettingsFlow(RoomUserRepository.DEFAULT_LOCAL_USER_ID)
                ?.first()
                ?.firstOrNull { it.reminderType == reminderType }
            val (defaultHour, defaultMinute) = LumiNotificationScheduler.defaultTimeForType(reminderType)
            val hour = setting?.reminderHour ?: defaultHour
            val minute = setting?.reminderMinute ?: defaultMinute

            LumiNotificationScheduler.scheduleReminder(
                context = applicationContext,
                reminderType = reminderType,
                hour = hour,
                minute = minute,
                forceNextDay = true,
            )
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {
        const val KEY_ACTION = "key_action"
        const val KEY_REMINDER_TYPE = "key_reminder_type"
    }
}
