package com.gymhelper.app.settings

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SettingsRepositoryTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().commit()
    }

    private fun repository() = SettingsRepository(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE))

    @Test
    fun `defaults follow the phone and use kilograms`() {
        assertEquals(AppSettings(ThemeMode.SYSTEM, WeightUnit.KG), repository().settings.value)
    }

    @Test
    fun `choices are kept across restarts`() {
        repository().apply {
            setThemeMode(ThemeMode.DARK)
            setWeightUnit(WeightUnit.LB)
        }
        assertEquals(AppSettings(ThemeMode.DARK, WeightUnit.LB), repository().settings.value)
    }

    @Test
    fun `changes are published right away`() {
        val repo = repository()
        repo.setThemeMode(ThemeMode.LIGHT)
        assertEquals(ThemeMode.LIGHT, repo.settings.value.themeMode)
    }

    @Test
    fun `unknown stored values fall back to the defaults`() {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("theme_mode", "PURPLE")
            .putString("weight_unit", "STONE")
            .commit()
        assertEquals(AppSettings(), repository().settings.value)
    }

    @Test
    fun `theme choices map to night modes`() {
        assertEquals(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM, ThemeMode.SYSTEM.nightMode)
        assertEquals(AppCompatDelegate.MODE_NIGHT_NO, ThemeMode.LIGHT.nightMode)
        assertEquals(AppCompatDelegate.MODE_NIGHT_YES, ThemeMode.DARK.nightMode)
    }

    @Test
    fun `every translated language is offered`() {
        assertEquals(listOf("en", "de", "ru", "es", "fr"), AppLanguages.codes)
        assertEquals("", AppLanguages.supported.first().tag)
    }

    private companion object {
        const val PREFS = "settings_test"
    }
}
