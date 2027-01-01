package com.gymhelper.app

import android.app.Application
import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import com.gymhelper.app.data.AppDatabase
import com.gymhelper.app.data.GymRepository
import com.gymhelper.app.settings.SettingsRepository
import com.gymhelper.app.settings.nightMode

class GymHelperApp : Application() {
    lateinit var repository: GymRepository
        private set

    lateinit var settings: SettingsRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val db = AppDatabase.get(this)
        repository = GymRepository(db.intervalDao(), db.weightDao())
        settings = SettingsRepository(getSharedPreferences("settings", Context.MODE_PRIVATE))
        // Apply the saved Light/Dark choice before the first screen is drawn.
        AppCompatDelegate.setDefaultNightMode(settings.settings.value.themeMode.nightMode)
    }
}
