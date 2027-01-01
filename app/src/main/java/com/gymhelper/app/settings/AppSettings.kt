package com.gymhelper.app.settings

import android.content.SharedPreferences
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** SYSTEM follows the phone until the user picks Light or Dark in Settings. */
enum class ThemeMode { SYSTEM, LIGHT, DARK }

enum class WeightUnit { KG, LB }

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val weightUnit: WeightUnit = WeightUnit.KG,
)

/** The AppCompat night mode for a theme choice. */
val ThemeMode.nightMode: Int
    get() = when (this) {
        ThemeMode.SYSTEM -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
        ThemeMode.LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
        ThemeMode.DARK -> AppCompatDelegate.MODE_NIGHT_YES
    }

/**
 * App preferences, kept in SharedPreferences (not in the workout database).
 * The language is stored by AppCompat itself; see [AppLanguages].
 */
class SettingsRepository(private val prefs: SharedPreferences) {

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private fun load() = AppSettings(
        themeMode = enumOrDefault(prefs.getString(KEY_THEME, null), ThemeMode.SYSTEM),
        weightUnit = enumOrDefault(prefs.getString(KEY_UNIT, null), WeightUnit.KG),
    )

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME, mode.name).apply()
        _settings.update { it.copy(themeMode = mode) }
    }

    fun setWeightUnit(unit: WeightUnit) {
        prefs.edit().putString(KEY_UNIT, unit.name).apply()
        _settings.update { it.copy(weightUnit = unit) }
    }

    private companion object {
        const val KEY_THEME = "theme_mode"
        const val KEY_UNIT = "weight_unit"

        inline fun <reified T : Enum<T>> enumOrDefault(name: String?, default: T): T =
            enumValues<T>().firstOrNull { it.name == name } ?: default
    }
}

/** A language the app is translated into. An empty [tag] means "follow the phone". */
data class AppLanguage(val tag: String, val nativeName: String?)

object AppLanguages {
    val supported = listOf(
        AppLanguage("", null),
        AppLanguage("en", "English"),
        AppLanguage("de", "Deutsch"),
        AppLanguage("ru", "Русский"),
        AppLanguage("es", "Español"),
        AppLanguage("fr", "Français"),
    )

    /** Translated language codes, for the Home chip. */
    val codes = supported.map { it.tag }.filter { it.isNotEmpty() }

    /** The language chosen in the app, or "" when it follows the phone. */
    fun selectedTag(): String =
        AppCompatDelegate.getApplicationLocales()[0]?.language.orEmpty()

    /** Switches the app language; AppCompat saves it and recreates the screen. */
    fun select(tag: String) {
        AppCompatDelegate.setApplicationLocales(
            if (tag.isEmpty()) LocaleListCompat.getEmptyLocaleList() else LocaleListCompat.forLanguageTags(tag),
        )
    }
}
