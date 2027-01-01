package com.gymhelper.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gymhelper.app.R
import com.gymhelper.app.data.GymRepository
import com.gymhelper.app.data.ProgramSummary
import com.gymhelper.app.history.TrainedDay
import com.gymhelper.app.history.TrainingKind
import com.gymhelper.app.history.mergeTrainedDays
import com.gymhelper.app.history.nextDayAfter
import com.gymhelper.app.interval.estimateIntervalSeconds
import com.gymhelper.app.interval.estimateMinutes
import com.gymhelper.app.settings.AppLanguages
import com.gymhelper.app.ui.components.BackgroundStyle
import com.gymhelper.app.ui.components.ChipTone
import com.gymhelper.app.ui.components.IconTile
import com.gymhelper.app.ui.components.InfoChip
import com.gymhelper.app.ui.components.PrimaryPillButton
import com.gymhelper.app.ui.components.RoundIconButton
import com.gymhelper.app.ui.components.ScreenBackground
import com.gymhelper.app.ui.components.SectionCard
import com.gymhelper.app.ui.components.SectionLabel
import com.gymhelper.app.ui.components.currentLocale
import com.gymhelper.app.ui.components.repository
import com.gymhelper.app.ui.settings.LanguagePickerDialog
import com.gymhelper.app.ui.theme.Gutter
import com.gymhelper.app.ui.theme.PillShape
import com.gymhelper.app.util.formatShortDate
import kotlinx.coroutines.flow.first

/** What the Quick start card offers: the day after the last one trained. */
private data class QuickStart(
    val kind: TrainingKind,
    val dayId: Long,
    val dayName: String,
    val rounds: Int = 0,
    val exerciseCount: Int,
    val setCount: Int = 0,
    val minutes: Int? = null,
)

@Composable
fun HomeScreen(
    onIntervalTraining: () -> Unit,
    onWeightTraining: () -> Unit,
    onHistory: () -> Unit,
    onSettings: () -> Unit,
    onStartInterval: (dayId: Long) -> Unit,
    onStartWeight: (dayId: Long) -> Unit,
) {
    val repository = repository()
    val intervalSessions by repository.observeIntervalSessionSummaries().collectAsState(initial = null)
    val weightSessions by repository.observeWeightSessionSummaries().collectAsState(initial = null)
    val intervalPrograms by repository.observeIntervalProgramSummaries().collectAsState(initial = emptyList())
    val weightPrograms by repository.observeWeightProgramSummaries().collectAsState(initial = emptyList())
    var showLanguages by remember { mutableStateOf(false) }

    val trained = remember(intervalSessions, weightSessions) {
        mergeTrainedDays(
            interval = intervalSessions.orEmpty().map {
                TrainedDay(TrainingKind.INTERVAL, it.dayId, it.dayName, it.completedAtEpochMs)
            },
            weight = weightSessions.orEmpty().map {
                TrainedDay(TrainingKind.WEIGHT, it.dayId, it.dayName, it.completedAtEpochMs)
            },
        )
    }
    var quickStart by remember { mutableStateOf<QuickStart?>(null) }
    // Programs are keys too, so edits to days (added, renamed, deleted) refresh the card.
    LaunchedEffect(trained, intervalPrograms, weightPrograms) {
        quickStart = findQuickStart(repository, trained)
    }

    ScreenBackground(style = BackgroundStyle.Gradient) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            // The header stays on top and the cards sit at the bottom, over the photo;
            // on small screens everything scrolls.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight)
                    .padding(Gutter.md),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                HomeHeader(onLanguage = { showLanguages = true }, onSettings = onSettings)
                Column(
                    modifier = Modifier.padding(top = Gutter.xl * 2),
                    verticalArrangement = Arrangement.spacedBy(Gutter.sm + 4.dp),
                ) {
                    quickStart?.let { start ->
                        QuickStartCard(
                            start = start,
                            onStart = {
                                when (start.kind) {
                                    TrainingKind.INTERVAL -> onStartInterval(start.dayId)
                                    TrainingKind.WEIGHT -> onStartWeight(start.dayId)
                                }
                            },
                        )
                    }
                    ModeCard(
                        icon = Icons.Default.Timer,
                        iconOnSecondary = true,
                        title = stringResource(R.string.interval_training),
                        summary = programsSummary(intervalPrograms),
                        onClick = onIntervalTraining,
                    )
                    ModeCard(
                        icon = Icons.Default.FitnessCenter,
                        iconOnSecondary = false,
                        title = stringResource(R.string.weight_training),
                        summary = programsSummary(weightPrograms),
                        onClick = onWeightTraining,
                    )
                    HistoryRow(last = trained.firstOrNull(), onClick = onHistory)
                }
            }
        }
    }

    if (showLanguages) {
        LanguagePickerDialog(onDismiss = { showLanguages = false })
    }
}

/** Newest trained day whose day still exists → the next day in its program. */
private suspend fun findQuickStart(repository: GymRepository, trained: List<TrainedDay>): QuickStart? {
    // Sessions of deleted days are skipped; a handful of lookups at most in practice.
    for (last in trained.distinctBy { it.kind to it.dayId }.take(20)) {
        when (last.kind) {
            TrainingKind.INTERVAL -> {
                val programId = repository.getIntervalDay(last.dayId)?.programId ?: continue
                val days = repository.observeIntervalDays(programId).first()
                val nextId = nextDayAfter(days.map { it.id }, last.dayId) ?: continue
                val day = days.first { it.id == nextId }
                val exercises = repository.getIntervalExercises(day.id)
                return QuickStart(
                    kind = TrainingKind.INTERVAL,
                    dayId = day.id,
                    dayName = day.name,
                    rounds = day.rounds,
                    exerciseCount = exercises.size,
                    minutes = estimateMinutes(estimateIntervalSeconds(day, exercises)).takeIf { it > 0 },
                )
            }
            TrainingKind.WEIGHT -> {
                val programId = repository.getWeightDay(last.dayId)?.programId ?: continue
                val days = repository.observeWeightDays(programId).first()
                val nextId = nextDayAfter(days.map { it.id }, last.dayId) ?: continue
                val day = days.first { it.id == nextId }
                val exercises = repository.getWeightExercises(day.id)
                return QuickStart(
                    kind = TrainingKind.WEIGHT,
                    dayId = day.id,
                    dayName = day.name,
                    exerciseCount = exercises.size,
                    setCount = exercises.sumOf { it.sets },
                )
            }
        }
    }
    return null
}

@Composable
private fun HomeHeader(onLanguage: () -> Unit, onSettings: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Gutter.sm),
    ) {
        IconTile(
            icon = Icons.Default.FitnessCenter,
            size = 40.dp,
            iconSize = 22.dp,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shape = MaterialTheme.shapes.medium,
        )
        Text(
            stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
            maxLines = 1,
        )
        val tag = AppLanguages.selectedTag().ifEmpty { com.gymhelper.app.ui.components.currentLocale().language }
        Row(
            modifier = Modifier
                .heightIn(min = 36.dp)
                .clip(PillShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.9f))
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f), PillShape)
                .clickable(onClick = onLanguage)
                .padding(horizontal = Gutter.sm + 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Gutter.xs),
        ) {
            Icon(
                Icons.Default.Language,
                contentDescription = stringResource(R.string.cd_change_language),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
            Text(tag.uppercase(), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        }
        RoundIconButton(
            icon = Icons.Default.Settings,
            contentDescription = stringResource(R.string.cd_settings),
            onClick = onSettings,
            size = 36.dp,
        )
    }
}

@Composable
private fun QuickStartCard(start: QuickStart, onStart: () -> Unit) {
    SectionCard(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.95f),
        verticalSpacing = Gutter.sm,
    ) {
        SectionLabel(stringResource(R.string.home_quick_start))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    start.dayName,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    quickStartDetails(start),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            start.minutes?.let {
                InfoChip(
                    stringResource(R.string.approx_minutes_short, it),
                    tone = ChipTone.Secondary,
                    mono = true,
                    pill = true,
                )
            }
        }
        Spacer(Modifier.height(Gutter.xs))
        PrimaryPillButton(
            text = stringResource(R.string.home_start_day_now, start.dayName),
            icon = Icons.Default.PlayArrow,
            onClick = onStart,
            height = 48.dp,
        )
    }
}

@Composable
private fun quickStartDetails(start: QuickStart): String {
    val exercises = pluralStringResource(R.plurals.count_exercises, start.exerciseCount, start.exerciseCount)
    return when (start.kind) {
        TrainingKind.INTERVAL -> listOf(
            stringResource(R.string.kind_interval),
            pluralStringResource(R.plurals.count_rounds, start.rounds, start.rounds),
            exercises,
        )
        TrainingKind.WEIGHT -> listOf(
            stringResource(R.string.kind_weight),
            exercises,
            pluralStringResource(R.plurals.count_sets, start.setCount, start.setCount),
        )
    }.joinToString(" · ")
}

/** "Low volume · Push, Pull" for one program, "2 programs · A, B" for several. */
@Composable
private fun programsSummary(programs: List<ProgramSummary>): String = when (programs.size) {
    0 -> stringResource(R.string.home_no_programs)
    1 -> listOf(programs[0].name, programs[0].dayNameList.joinToString(", "))
        .filter { it.isNotBlank() }
        .joinToString(" · ")
    else -> pluralStringResource(R.plurals.count_programs, programs.size, programs.size) +
        " · " + programs.joinToString(", ") { it.name }
}

@Composable
private fun ModeCard(
    icon: ImageVector,
    iconOnSecondary: Boolean,
    title: String,
    summary: String,
    onClick: () -> Unit,
) {
    SectionCard(
        onClick = onClick,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.95f),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Gutter.md),
        ) {
            if (iconOnSecondary) {
                IconTile(icon = icon)
            } else {
                IconTile(
                    icon = icon,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    contentColor = MaterialTheme.colorScheme.primary,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                Text(
                    summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun HistoryRow(last: TrainedDay?, onClick: () -> Unit) {
    val locale = currentLocale()
    SectionCard(
        onClick = onClick,
        containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.9f),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = Gutter.md, vertical = Gutter.sm + 4.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Gutter.md),
        ) {
            Icon(Icons.Default.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(
                stringResource(R.string.home_history),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                Text(
                    if (last == null) {
                        stringResource(R.string.home_no_workouts_yet)
                    } else {
                        stringResource(R.string.home_last_workout, last.dayName, formatShortDate(last.completedAtEpochMs, locale = locale))
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
