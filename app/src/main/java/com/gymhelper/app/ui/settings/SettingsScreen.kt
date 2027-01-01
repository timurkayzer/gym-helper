package com.gymhelper.app.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.appcompat.app.AppCompatDelegate
import com.gymhelper.app.R
import com.gymhelper.app.settings.AppLanguages
import com.gymhelper.app.settings.ThemeMode
import com.gymhelper.app.settings.WeightUnit
import com.gymhelper.app.settings.nightMode
import com.gymhelper.app.ui.components.AppScaffold
import com.gymhelper.app.ui.components.IconTile
import com.gymhelper.app.ui.components.SectionCard
import com.gymhelper.app.ui.components.SectionLabel
import com.gymhelper.app.ui.components.SegmentedToggle
import com.gymhelper.app.ui.components.appSettings
import com.gymhelper.app.ui.components.settingsRepository
import com.gymhelper.app.ui.theme.Gutter
import com.gymhelper.app.util.WeightUnits

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val settingsRepo = settingsRepository()
    val settings = appSettings()
    var showLanguages by remember { mutableStateOf(false) }
    val systemDark = isSystemInDarkTheme()

    AppScaffold(
        title = stringResource(R.string.settings_title),
        onBack = onBack,
        showBackground = false,
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(Gutter.md),
            verticalArrangement = Arrangement.spacedBy(Gutter.md),
        ) {
            SectionLabel(stringResource(R.string.settings_preferences), modifier = Modifier.padding(start = Gutter.xs))

            SectionCard(onClick = { showLanguages = true }) {
                SettingHeader(
                    icon = Icons.Default.Language,
                    title = stringResource(R.string.settings_language),
                    subtitle = languageName(AppLanguages.selectedTag()),
                    chevron = true,
                )
            }

            SectionCard {
                SettingHeader(
                    icon = Icons.Default.Scale,
                    title = stringResource(R.string.settings_units),
                    subtitle = stringResource(R.string.settings_units_subtitle),
                )
                SegmentedToggle(
                    options = WeightUnit.entries.map { WeightUnits.label(it) to null },
                    selectedIndex = settings.weightUnit.ordinal,
                    selectedIcon = Icons.Default.Check,
                    onSelect = { settingsRepo.setWeightUnit(WeightUnit.entries[it]) },
                )
            }

            SectionCard {
                SettingHeader(
                    icon = Icons.Default.DarkMode,
                    title = stringResource(R.string.settings_theme),
                    subtitle = stringResource(R.string.settings_theme_subtitle),
                )
                // Until a choice is made the phone's theme is used, and shown as selected.
                val dark = when (settings.themeMode) {
                    ThemeMode.LIGHT -> false
                    ThemeMode.DARK -> true
                    ThemeMode.SYSTEM -> systemDark
                }
                SegmentedToggle(
                    options = listOf(
                        stringResource(R.string.theme_light) to Icons.Default.LightMode,
                        stringResource(R.string.theme_dark) to Icons.Default.DarkMode,
                    ),
                    selectedIndex = if (dark) 1 else 0,
                    onSelect = { index ->
                        val mode = if (index == 1) ThemeMode.DARK else ThemeMode.LIGHT
                        settingsRepo.setThemeMode(mode)
                        AppCompatDelegate.setDefaultNightMode(mode.nightMode)
                    },
                )
            }
        }
    }

    if (showLanguages) {
        LanguagePickerDialog(onDismiss = { showLanguages = false })
    }
}

@Composable
private fun SettingHeader(
    icon: ImageVector,
    title: String,
    subtitle: String,
    chevron: Boolean = false,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Gutter.md),
    ) {
        IconTile(
            icon = icon,
            size = 40.dp,
            iconSize = 22.dp,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.primary,
            shape = MaterialTheme.shapes.medium,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (chevron) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** The name of a language in that language, or "System default". */
@Composable
fun languageName(tag: String): String =
    AppLanguages.supported.firstOrNull { it.tag == tag }?.nativeName
        ?: stringResource(R.string.settings_language_system)

/** Lists the app's languages; picking one switches the app right away. */
@Composable
fun LanguagePickerDialog(onDismiss: () -> Unit) {
    val selected = AppLanguages.selectedTag()
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text(stringResource(R.string.settings_language), style = MaterialTheme.typography.headlineMedium) },
        text = {
            Column {
                AppLanguages.supported.forEach { language ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.medium)
                            .clickable {
                                onDismiss()
                                if (language.tag != selected) AppLanguages.select(language.tag)
                            }
                            .padding(vertical = Gutter.xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = language.tag == selected, onClick = null, modifier = Modifier.padding(Gutter.sm))
                        Text(languageName(language.tag), style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}
