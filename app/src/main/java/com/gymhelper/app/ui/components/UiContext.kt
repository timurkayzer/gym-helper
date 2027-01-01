package com.gymhelper.app.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import com.gymhelper.app.GymHelperApp
import com.gymhelper.app.data.GymRepository
import com.gymhelper.app.settings.AppSettings
import com.gymhelper.app.settings.SettingsRepository
import java.util.Locale

/** The language the screen is shown in, for dates and numbers. */
@Composable
fun currentLocale(): Locale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()

@Composable
fun gymApp(): GymHelperApp = LocalContext.current.applicationContext as GymHelperApp

@Composable
fun repository(): GymRepository = gymApp().repository

@Composable
fun settingsRepository(): SettingsRepository = gymApp().settings

/** The current preferences; recomposes when they change. */
@Composable
fun appSettings(): AppSettings {
    val settings by gymApp().settings.settings.collectAsState()
    return settings
}
