package com.christech.airtouch

import android.app.Application
import com.christech.airtouch.settings.SettingsRepository

class AirTouchApplication : Application() {
    lateinit var settingsRepository: SettingsRepository
        private set

    override fun onCreate() {
        super.onCreate()
        settingsRepository = SettingsRepository(this)
    }
}
