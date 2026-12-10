package com.bdaycal.app

import android.app.Application
import com.bdaycal.app.data.AppDatabase
import com.bdaycal.app.data.SettingsStore
import com.bdaycal.app.reminders.Notifications
import com.bdaycal.app.reminders.ReminderScheduler

class BdayApp : Application() {
    val database: AppDatabase by lazy { AppDatabase.open(this) }
    val settings: SettingsStore by lazy { SettingsStore(this) }

    override fun onCreate() {
        super.onCreate()
        Notifications.createChannels(this)
        ReminderScheduler.schedule(this)
    }
}
