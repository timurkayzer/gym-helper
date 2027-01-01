package com.gymhelper.app.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.gymhelper.app.R
import com.gymhelper.app.history.HistoryEntry
import com.gymhelper.app.history.HistoryFilter
import com.gymhelper.app.history.IntervalDetailRow
import com.gymhelper.app.history.IntervalSessionDetail
import com.gymhelper.app.history.WeightExerciseRow
import com.gymhelper.app.history.WeightSessionDetail
import com.gymhelper.app.history.WeightTrend
import com.gymhelper.app.history.buildIntervalSessionDetail
import com.gymhelper.app.history.buildWeightSessionDetail
import com.gymhelper.app.history.mergeHistory
import com.gymhelper.app.interval.IntervalPhaseKind
import com.gymhelper.app.settings.WeightUnit
import com.gymhelper.app.ui.components.AppScaffold
import com.gymhelper.app.ui.components.ChipTone
import com.gymhelper.app.ui.components.IconTile
import com.gymhelper.app.ui.components.InfoChip
import com.gymhelper.app.ui.components.SectionCard
import com.gymhelper.app.ui.components.SegmentedToggle
import com.gymhelper.app.ui.components.appSettings
import com.gymhelper.app.ui.components.currentLocale
import com.gymhelper.app.ui.components.repository
import com.gymhelper.app.ui.theme.GymTheme
import com.gymhelper.app.ui.theme.Gutter
import com.gymhelper.app.ui.theme.SessionColors
import com.gymhelper.app.util.WeightUnits
import com.gymhelper.app.util.formatDateTime
import com.gymhelper.app.util.formatDurationMs
import com.gymhelper.app.util.formatLongDate
import com.gymhelper.app.util.formatSecondsAsMmSs
import com.gymhelper.app.util.formatTimeOfDay

// ---------- History list ----------

@Composable
fun HistoryScreen(
    onBack: () -> Unit,
    onOpenWeight: (Long) -> Unit,
    onOpenInterval: (Long) -> Unit,
) {
    val repository = repository()
    val weight by repository.observeWeightSessionSummaries().collectAsState(initial = null)
    val interval by repository.observeIntervalSessionSummaries().collectAsState(initial = null)
    var filter by rememberSaveable { mutableStateOf(HistoryFilter.ALL) }

    AppScaffold(title = stringResource(R.string.history_title), onBack = onBack) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            SegmentedToggle(
                options = HistoryFilter.entries.map { option ->
                    stringResource(
                        when (option) {
                            HistoryFilter.ALL -> R.string.history_tab_all
                            HistoryFilter.INTERVAL -> R.string.kind_interval
                            HistoryFilter.WEIGHT -> R.string.kind_weight
                        },
                    ) to null
                },
                selectedIndex = filter.ordinal,
                onSelect = { filter = HistoryFilter.entries[it] },
                modifier = Modifier.padding(Gutter.md),
            )
            val weightList = weight
            val intervalList = interval
            if (weightList == null || intervalList == null) return@Column
            val entries = mergeHistory(weightList, intervalList, filter)
            if (entries.isEmpty()) {
                Text(
                    stringResource(R.string.history_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = Gutter.md),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = Gutter.md, end = Gutter.md, bottom = Gutter.xl),
                    verticalArrangement = Arrangement.spacedBy(Gutter.sm + 4.dp),
                ) {
                    items(entries, key = { it.javaClass.simpleName + it.id }) { entry ->
                        HistoryEntryCard(
                            entry = entry,
                            onClick = {
                                when (entry) {
                                    is HistoryEntry.Weight -> onOpenWeight(entry.id)
                                    is HistoryEntry.Interval -> onOpenInterval(entry.id)
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HistoryEntryCard(entry: HistoryEntry, onClick: () -> Unit) {
    val locale = currentLocale()
    val icon: ImageVector
    val kind: String
    val programName: String
    val dayName: String
    val chips: List<String>
    var stoppedEarly = false
    when (entry) {
        is HistoryEntry.Weight -> with(entry.summary) {
            icon = Icons.Default.FitnessCenter
            kind = stringResource(R.string.kind_weight)
            programName = this.programName
            dayName = this.dayName
            chips = listOf(
                pluralStringResource(R.plurals.count_exercises, exerciseCount, exerciseCount),
                pluralStringResource(R.plurals.count_sets, setCount, setCount),
            ) + listOfNotNull(startedAtEpochMs?.let { formatDurationMs(completedAtEpochMs - it) })
        }
        is HistoryEntry.Interval -> with(entry.summary) {
            icon = Icons.Default.Timer
            kind = stringResource(R.string.kind_interval)
            programName = this.programName
            dayName = this.dayName
            chips = listOf(
                pluralStringResource(R.plurals.count_exercises, exerciseCount, exerciseCount),
                formatDurationMs(completedAtEpochMs - startedAtEpochMs),
            )
            stoppedEarly = this.stoppedEarly
        }
    }
    SectionCard(onClick = onClick, verticalSpacing = Gutter.sm) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Gutter.md)) {
            IconTile(icon = icon, size = 44.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    formatDateTime(entry.completedAtEpochMs, locale = locale),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    dayName.ifBlank { kind },
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    listOf(kind, programName).filter { it.isNotBlank() }.joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Gutter.sm), verticalArrangement = Arrangement.spacedBy(Gutter.sm)) {
            chips.forEach { InfoChip(it, mono = it.firstOrNull()?.isDigit() == true && it.contains(':')) }
            if (stoppedEarly) StoppedEarlyChip()
        }
    }
}

@Composable
private fun StoppedEarlyChip() {
    Text(
        stringResource(R.string.stopped_early),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onErrorContainer,
        modifier = Modifier
            .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f), MaterialTheme.shapes.small)
            .padding(horizontal = Gutter.sm, vertical = Gutter.xs),
    )
}

// ---------- Shared detail parts ----------

@Composable
private fun DetailHeader(
    completedAtEpochMs: Long,
    kind: String,
    programName: String,
    dayName: String,
    facts: List<Pair<String, String>>,
    stoppedEarly: Boolean = false,
) {
    val locale = currentLocale()
    SectionCard(verticalSpacing = Gutter.xs) {
        Text(
            "${formatLongDate(completedAtEpochMs, locale = locale)} · ${formatTimeOfDay(completedAtEpochMs)}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            dayName.ifBlank { kind },
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            listOf(kind, programName).filter { it.isNotBlank() }.joinToString(" · "),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (stoppedEarly) {
            Spacer(Modifier.size(Gutter.xs))
            StoppedEarlyChip()
        }
        if (facts.isNotEmpty()) {
            Row(
                modifier = Modifier.padding(top = Gutter.sm),
                horizontalArrangement = Arrangement.spacedBy(Gutter.sm),
            ) {
                facts.forEach { (label, value) ->
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.shapes.medium)
                            .padding(Gutter.sm + 4.dp),
                    ) {
                        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        Text(value, style = GymTheme.mono.title, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }
    }
}

@Composable
private fun LoadingOrMissing(loaded: Boolean) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (loaded) {
            Text(stringResource(R.string.training_not_found), color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            CircularProgressIndicator()
        }
    }
}

@Composable
private fun DetailScaffold(onBack: () -> Unit, content: @Composable () -> Unit) {
    AppScaffold(title = stringResource(R.string.training_details_title), onBack = onBack) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(Gutter.md),
            verticalArrangement = Arrangement.spacedBy(Gutter.md),
        ) {
            content()
        }
    }
}

// ---------- Weight details ----------

@Composable
fun WeightHistoryDetailScreen(sessionId: Long, onBack: () -> Unit) {
    val repository = repository()
    val unit = appSettings().weightUnit
    var detail by remember { mutableStateOf<WeightSessionDetail?>(null) }
    var loaded by remember { mutableStateOf(false) }
    LaunchedEffect(sessionId) {
        val session = repository.getWeightSession(sessionId)
        if (session != null) {
            val sets = repository.getWeightSessionSets(sessionId)
            detail = buildWeightSessionDetail(session, sets, repository.previousTopWeights(session, sets))
        }
        loaded = true
    }

    val d = detail
    if (d == null) {
        AppScaffold(title = stringResource(R.string.training_details_title), onBack = onBack) { padding ->
            Column(Modifier.padding(padding)) { LoadingOrMissing(loaded) }
        }
        return
    }
    DetailScaffold(onBack = onBack) {
        DetailHeader(
            completedAtEpochMs = d.session.completedAtEpochMs,
            kind = stringResource(R.string.weight_training),
            programName = d.session.programName,
            dayName = d.session.dayName,
            facts = buildList {
                d.durationMs?.let { add(stringResource(R.string.fact_duration) to formatDurationMs(it)) }
                add(stringResource(R.string.fact_exercises) to d.exercises.size.toString())
                add(stringResource(R.string.fact_sets) to d.setCount.toString())
            },
        )
        SectionCard(contentPadding = PaddingValues(vertical = Gutter.sm + 4.dp)) {
            WeightTable(d, unit)
        }
        Text(
            stringResource(R.string.top_weight_note),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private val SetColumnWidth = 56.dp
private val TopColumnWidth = 84.dp
private val MinNameWidth = 116.dp

/** Exercises as rows, sets as columns, plus the top weight with its change since last time. */
@Composable
private fun WeightTable(detail: WeightSessionDetail, unit: WeightUnit) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val horizontalPadding = Gutter.sm + 4.dp
        val fixed = SetColumnWidth * detail.maxSets + TopColumnWidth + horizontalPadding * 2
        val nameWidth = maxOf(MinNameWidth, maxWidth - fixed)
        Column(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = horizontalPadding),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                HeaderCell(stringResource(R.string.table_exercise), nameWidth, TextAlign.Start)
                (1..detail.maxSets).forEach { HeaderCell(stringResource(R.string.table_set, it), SetColumnWidth) }
                HeaderCell(stringResource(R.string.table_top), TopColumnWidth)
            }
            detail.exercises.forEach { row ->
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    modifier = Modifier
                        .padding(vertical = Gutter.sm)
                        .width(nameWidth + SetColumnWidth * detail.maxSets + TopColumnWidth),
                )
                WeightTableRow(row, detail.maxSets, nameWidth, unit)
            }
        }
    }
}

@Composable
private fun HeaderCell(text: String, width: Dp, align: TextAlign = TextAlign.Center) {
    Text(
        text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = align,
        maxLines = 1,
        modifier = Modifier.width(width),
    )
}

@Composable
private fun WeightTableRow(row: WeightExerciseRow, maxSets: Int, nameWidth: Dp, unit: WeightUnit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.width(nameWidth).padding(end = Gutter.sm)) {
            Text(row.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            row.reps?.let {
                Text(
                    pluralStringResource(R.plurals.count_reps, it, it),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        (0 until maxSets).forEach { index ->
            val weight = row.weightsBySet.getOrNull(index)
            Text(
                weight?.let { WeightUnits.format(it, unit) } ?: "–",
                style = GymTheme.mono.medium,
                textAlign = TextAlign.Center,
                color = if (weight == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.width(SetColumnWidth),
            )
        }
        val trendColor = when (row.trend) {
            WeightTrend.UP -> SessionColors.go
            WeightTrend.DOWN -> SessionColors.stop
            WeightTrend.SAME, WeightTrend.NONE -> MaterialTheme.colorScheme.onSurface
        }
        Column(
            modifier = Modifier.width(TopColumnWidth),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                "${WeightUnits.format(row.topWeight, unit)} ${WeightUnits.label(unit)}",
                style = GymTheme.mono.medium,
                color = trendColor,
                maxLines = 1,
            )
            val delta = row.delta
            Text(
                when {
                    delta == null -> stringResource(R.string.trend_first_time)
                    row.trend == WeightTrend.SAME -> stringResource(R.string.trend_same)
                    else -> WeightUnits.formatDelta(delta, unit)
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (row.trend == WeightTrend.UP || row.trend == WeightTrend.DOWN) {
                    trendColor
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
    }
}

// ---------- Interval details ----------

@Composable
fun IntervalHistoryDetailScreen(sessionId: Long, onBack: () -> Unit) {
    val repository = repository()
    var detail by remember { mutableStateOf<IntervalSessionDetail?>(null) }
    var loaded by remember { mutableStateOf(false) }
    LaunchedEffect(sessionId) {
        val session = repository.getIntervalSession(sessionId)
        if (session != null) {
            detail = buildIntervalSessionDetail(session, repository.getIntervalSessionPhases(sessionId))
        }
        loaded = true
    }

    val d = detail
    if (d == null) {
        AppScaffold(title = stringResource(R.string.training_details_title), onBack = onBack) { padding ->
            Column(Modifier.padding(padding)) { LoadingOrMissing(loaded) }
        }
        return
    }
    DetailScaffold(onBack = onBack) {
        DetailHeader(
            completedAtEpochMs = d.session.completedAtEpochMs,
            kind = stringResource(R.string.interval_training),
            programName = d.session.programName,
            dayName = d.session.dayName,
            stoppedEarly = d.session.stoppedEarly,
            facts = buildList {
                add(stringResource(R.string.fact_total_time) to formatDurationMs(d.totalMs))
                add(stringResource(R.string.fact_exercises) to d.exerciseCount.toString())
                if (d.pausedMs > 0 || d.pauseCount > 0) add(stringResource(R.string.fact_paused) to formatDurationMs(d.pausedMs))
            },
        )
        if (d.rows.isNotEmpty()) {
            SectionCard(verticalSpacing = 0.dp) {
                d.rows.forEachIndexed { index, row ->
                    if (d.rounds > 1 && (index == 0 || d.rows[index - 1].round != row.round)) {
                        Text(
                            stringResource(R.string.round_header, row.round).uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = if (index == 0) 0.dp else Gutter.md, bottom = Gutter.xs),
                        )
                    }
                    if (row.isRest) RestRow(row) else IntervalExerciseRow(row)
                }
            }
        }
    }
}

@Composable
private fun timeText(row: IntervalDetailRow): String =
    if (row.cutShort) {
        stringResource(R.string.time_of, formatSecondsAsMmSs(row.activeSeconds), formatSecondsAsMmSs(row.plannedSeconds))
    } else {
        formatSecondsAsMmSs(row.activeSeconds)
    }

@Composable
private fun IntervalExerciseRow(row: IntervalDetailRow) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = Gutter.xs + 2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                row.label,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            InfoChip(timeText(row), tone = if (row.cutShort) ChipTone.Neutral else ChipTone.Secondary, mono = true)
        }
        PauseNote(row, MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun RestRow(row: IntervalDetailRow) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
    Column(modifier = Modifier.fillMaxWidth().padding(start = Gutter.sm + 4.dp, top = 2.dp, bottom = 2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(if (row.kind == IntervalPhaseKind.REST_BETWEEN_ROUNDS) R.string.phase_round_rest else R.string.phase_rest),
                style = MaterialTheme.typography.bodyMedium,
                color = muted,
                modifier = Modifier.weight(1f),
            )
            Text(timeText(row), style = GymTheme.mono.small, color = muted)
        }
        PauseNote(row, MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun PauseNote(row: IntervalDetailRow, style: TextStyle) {
    if (row.pauseCount == 0 && row.pausedMs == 0L) return
    val color = SessionColors.caution
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
        Icon(Icons.Default.Pause, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(Gutter.xs))
        Text(
            if (row.pauseCount > 1) {
                stringResource(R.string.paused_note_times, row.pauseCount, formatDurationMs(row.pausedMs))
            } else {
                stringResource(R.string.paused_note, formatDurationMs(row.pausedMs))
            },
            style = style,
            color = color,
        )
    }
}
