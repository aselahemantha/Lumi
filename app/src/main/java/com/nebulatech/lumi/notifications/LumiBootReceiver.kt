package com.nebulatech.lumi.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Re-registers Lumi's daily reminder alarms after device reboot, app update,
 * or system clock/timezone changes.
 */
class LumiBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (
            action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED
        ) {
            LumiNotificationChannels.createChannels(context)
            LumiNotificationScheduler.scheduleAllReminders(context)
        }
    }
}
