package com.nebulatech.lumi

import android.app.Application
import com.nebulatech.lumi.calendar.CalendarViewModel
import com.nebulatech.lumi.core.AppPreferences
import com.nebulatech.lumi.di.analyticsModule
import com.nebulatech.lumi.di.databaseModule
import com.nebulatech.lumi.home.HomeViewModel
import com.nebulatech.lumi.insights.InsightsViewModel
import com.nebulatech.lumi.logging.LoggingViewModel
import com.nebulatech.lumi.notifications.LumiNotificationChannels
import com.nebulatech.lumi.notifications.LumiNotificationScheduler
import com.nebulatech.lumi.notifications.NotificationCenterViewModel
import com.nebulatech.lumi.onboarding.OnboardingViewModel
import com.nebulatech.lumi.profile.ProfileViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val appModule = module {
    viewModelOf(::AppViewModel)
    viewModelOf(::OnboardingViewModel)
    viewModel { HomeViewModel(get(), get(), get(), get(), get()) }
    viewModelOf(::LoggingViewModel)
    viewModel { ProfileViewModel(get(), get(), get(), get(), get(), get(), get(), androidContext()) }
    viewModel { CalendarViewModel(get(), get(), get(), get(), get()) }
    viewModel { InsightsViewModel(get(), get(), get()) }
    viewModelOf(::NotificationCenterViewModel)
}

class LumiApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppPreferences.init(this)
        startKoin {
            androidContext(this@LumiApp)
            modules(
                appModule,
                databaseModule,
                analyticsModule
            )
        }

        // Initialize Android Notification Channels across all categories
        LumiNotificationChannels.createChannels(this)

        // Schedule reboot-safe WorkManager reminders using configured times
        LumiNotificationScheduler.scheduleAllReminders(this)
    }
}
