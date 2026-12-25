package com.nebulatech.lumi.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.nebulatech.lumi.R
import java.util.Calendar

object LumiNotificationScheduler {

    private const val ID_MORNING_CHECK = 2001
    private const val ID_FERTILITY_ALERT = 2002
    private const val ID_DAILY_REFLECTION = 2003

    fun scheduleAllReminders(context: Context) {
        // 1. Morning Cycle, Period Prediction & Phase Insight Check (7:00 AM)
        scheduleDailyAlarm(
            context = context,
            hour = 7,
            minute = 0,
            requestCode = ID_MORNING_CHECK,
            action = LumiNotificationReceiver.ACTION_MORNING_CHECK,
            title = context.getString(R.string.notif_morning_check_title),
            body = context.getString(R.string.notif_morning_check_body),
            channelId = LumiNotificationChannels.CHANNEL_CYCLE_PREDICTIONS,
        )

        // 2. Fertile & Peak Ovulation Alert (11:00 AM)
        scheduleDailyAlarm(
            context = context,
            hour = 11,
            minute = 0,
            requestCode = ID_FERTILITY_ALERT,
            action = LumiNotificationReceiver.ACTION_FERTILITY_ALERT,
            title = context.getString(R.string.notif_fertility_alert_title),
            body = context.getString(R.string.notif_fertility_alert_body),
            channelId = LumiNotificationChannels.CHANNEL_FERTILITY_ALERTS,
        )

        // 3. Evening Reflection Check (8:30 PM)
        scheduleDailyAlarm(
            context = context,
            hour = 20,
            minute = 30,
            requestCode = ID_DAILY_REFLECTION,
            action = LumiNotificationReceiver.ACTION_DAILY_REFLECTION,
            title = context.getString(R.string.notif_daily_reflection_title),
            body = context.getString(R.string.notif_daily_reflection_body),
            channelId = LumiNotificationChannels.CHANNEL_DAILY_REMINDERS,
        )
    }

    fun rescheduleAlarmForAction(context: Context, action: String) {
        when (action) {
            LumiNotificationReceiver.ACTION_MORNING_CHECK -> scheduleDailyAlarm(
                context = context,
                hour = 7,
                minute = 0,
                requestCode = ID_MORNING_CHECK,
                action = LumiNotificationReceiver.ACTION_MORNING_CHECK,
                title = context.getString(R.string.notif_morning_check_title),
                body = context.getString(R.string.notif_morning_check_body),
                channelId = LumiNotificationChannels.CHANNEL_CYCLE_PREDICTIONS,
                forceNextDay = true,
            )

            LumiNotificationReceiver.ACTION_FERTILITY_ALERT -> scheduleDailyAlarm(
                context = context,
                hour = 11,
                minute = 0,
                requestCode = ID_FERTILITY_ALERT,
                action = LumiNotificationReceiver.ACTION_FERTILITY_ALERT,
                title = context.getString(R.string.notif_fertility_alert_title),
                body = context.getString(R.string.notif_fertility_alert_body),
                channelId = LumiNotificationChannels.CHANNEL_FERTILITY_ALERTS,
                forceNextDay = true,
            )

            LumiNotificationReceiver.ACTION_DAILY_REFLECTION -> scheduleDailyAlarm(
                context = context,
                hour = 20,
                minute = 30,
                requestCode = ID_DAILY_REFLECTION,
                action = LumiNotificationReceiver.ACTION_DAILY_REFLECTION,
                title = context.getString(R.string.notif_daily_reflection_title),
                body = context.getString(R.string.notif_daily_reflection_body),
                channelId = LumiNotificationChannels.CHANNEL_DAILY_REMINDERS,
                forceNextDay = true,
            )
        }
    }

    private fun scheduleDailyAlarm(
        context: Context,
        hour: Int,
        minute: Int,
        requestCode: Int,
        action: String,
        title: String,
        body: String,
        channelId: String,
        forceNextDay: Boolean = false,
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        val intent = Intent(context, LumiNotificationReceiver::class.java).apply {
            this.action = action
            putExtra(LumiNotificationReceiver.EXTRA_TITLE, title)
            putExtra(LumiNotificationReceiver.EXTRA_BODY, body)
            putExtra(LumiNotificationReceiver.EXTRA_CHANNEL_ID, channelId)
            putExtra(LumiNotificationReceiver.EXTRA_NOTIFICATION_ID, requestCode)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (forceNextDay || before(Calendar.getInstance())) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        calendar.timeInMillis,
                        pendingIntent,
                    )
                } else {
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        calendar.timeInMillis,
                        pendingIntent,
                    )
                }
            } else {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    calendar.timeInMillis,
                    pendingIntent,
                )
            }
        } catch (_: SecurityException) {
            alarmManager.set(
                AlarmManager.RTC_WAKEUP,
                calendar.timeInMillis,
                pendingIntent,
            )
        }
    }

    fun cancelAllReminders(context: Context) {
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

    /**
     * Instantly fires a notification into the status bar and in-app Notification Center.
     * Useful for immediate testing and event-driven cycle milestones.
     */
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
