package com.nebulatech.lumi.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.nebulatech.lumi.R
import com.nebulatech.lumi.data.repository.NotificationRepository
import com.nebulatech.lumi.data.repository.RoomUserRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.java.KoinJavaComponent.getKoin
import java.util.Calendar
import java.util.concurrent.TimeUnit

object LumiNotificationScheduler {

    private const val WORK_TAG = "lumi_reminders"
    private const val ID_MORNING_CHECK = 2001
    private const val ID_FERTILITY_ALERT = 2002
    private const val ID_DAILY_REFLECTION = 2003

    fun defaultTimeForType(reminderType: String): Pair<Int, Int> = when (reminderType) {
        "FERTILE_WINDOW" -> 11 to 0
        "DAILY_LOG" -> 20 to 30
        "BBT_REMINDER", "PERIOD_START", "PHASE_INSIGHT" -> 7 to 0
        else -> 7 to 0
    }

    fun actionForType(reminderType: String): String = when (reminderType) {
        "PERIOD_START" -> LumiNotificationReceiver.ACTION_PERIOD_ALERT
        "PHASE_INSIGHT" -> LumiNotificationReceiver.ACTION_PHASE_INSIGHT
        "BBT_REMINDER" -> LumiNotificationReceiver.ACTION_MORNING_BBT
        "FERTILE_WINDOW" -> LumiNotificationReceiver.ACTION_FERTILITY_ALERT
        "DAILY_LOG" -> LumiNotificationReceiver.ACTION_DAILY_REFLECTION
        else -> LumiNotificationReceiver.ACTION_MORNING_CHECK
    }

    /**
     * Schedules all reminder types using WorkManager (survives reboots without USE_EXACT_ALARM),
     * reading each reminder's custom hour/minute from Room if available.
     */
    fun scheduleAllReminders(context: Context) {
        val appContext = context.applicationContext
        // Schedule defaults immediately so reminders exist even before Room responds
        listOf("PERIOD_START", "PHASE_INSIGHT", "BBT_REMINDER", "FERTILE_WINDOW", "DAILY_LOG").forEach { type ->
            val (h, m) = defaultTimeForType(type)
            scheduleReminder(appContext, type, h, m, forceNextDay = false)
        }

        // Refine schedules using persisted custom reminder times
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                val notifRepo = getKoin().get<NotificationRepository>()
                val settings = notifRepo.getSettingsFlow(RoomUserRepository.DEFAULT_LOCAL_USER_ID).first()
                settings.forEach { setting ->
                    val (defH, defM) = defaultTimeForType(setting.reminderType)
                    val hour = setting.reminderHour ?: defH
                    val minute = setting.reminderMinute ?: defM
                    scheduleReminder(appContext, setting.reminderType, hour, minute, forceNextDay = false)
                }
            }
        }
    }

    fun scheduleReminder(
        context: Context,
        reminderType: String,
        hour: Int,
        minute: Int,
        forceNextDay: Boolean = false,
    ) {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (forceNextDay || !after(now)) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        val delayMs = (target.timeInMillis - now.timeInMillis).coerceAtLeast(1_000L)

        val input = Data.Builder()
            .putString(LumiReminderWorker.KEY_REMINDER_TYPE, reminderType)
            .putString(LumiReminderWorker.KEY_ACTION, actionForType(reminderType))
            .build()

        val request = OneTimeWorkRequestBuilder<LumiReminderWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setInputData(input)
            .addTag(WORK_TAG)
            .build()

        WorkManager.getInstance(context.applicationContext)
            .enqueueUniqueWork(
                "lumi_reminder_$reminderType",
                ExistingWorkPolicy.REPLACE,
                request,
            )
    }

    fun rescheduleAlarmForAction(context: Context, action: String) {
        val type = when (action) {
            LumiNotificationReceiver.ACTION_MORNING_CHECK,
            LumiNotificationReceiver.ACTION_PERIOD_ALERT,
            -> "PERIOD_START"
            LumiNotificationReceiver.ACTION_PHASE_INSIGHT -> "PHASE_INSIGHT"
            LumiNotificationReceiver.ACTION_MORNING_BBT -> "BBT_REMINDER"
            LumiNotificationReceiver.ACTION_FERTILITY_ALERT -> "FERTILE_WINDOW"
            LumiNotificationReceiver.ACTION_DAILY_REFLECTION -> "DAILY_LOG"
            else -> return
        }
        val (h, m) = defaultTimeForType(type)
        scheduleReminder(context, type, h, m, forceNextDay = true)
    }

    fun cancelAllReminders(context: Context) {
        WorkManager.getInstance(context.applicationContext).cancelAllWorkByTag(WORK_TAG)

        // Also clear any legacy AlarmManager pending intents from earlier releases
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val targets = listOf(
            ID_MORNING_CHECK to LumiNotificationReceiver.ACTION_MORNING_CHECK,
            ID_FERTILITY_ALERT to LumiNotificationReceiver.ACTION_FERTILITY_ALERT,
            ID_DAILY_REFLECTION to LumiNotificationReceiver.ACTION_DAILY_REFLECTION,
        )
        targets.forEach { (requestCode, action) ->
            val intent = Intent(context, LumiNotificationReceiver::class.java).apply {
                this.action = action
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    fun triggerNotificationNow(
        context: Context,
        title: String = context.getString(R.string.notif_instant_title),
        body: String = context.getString(R.string.notif_instant_body),
        channelId: String = LumiNotificationChannels.CHANNEL_CYCLE_PREDICTIONS,
        notificationId: Int = 3001,
    ) {
        val intent = Intent(context, LumiNotificationReceiver::class.java).apply {
            action = LumiNotificationReceiver.ACTION_TEST_NOTIFICATION
            putExtra(LumiNotificationReceiver.EXTRA_TITLE, title)
            putExtra(LumiNotificationReceiver.EXTRA_BODY, body)
            putExtra(LumiNotificationReceiver.EXTRA_CHANNEL_ID, channelId)
            putExtra(LumiNotificationReceiver.EXTRA_NOTIFICATION_ID, notificationId)
        }
        context.sendBroadcast(intent)
    }
}
