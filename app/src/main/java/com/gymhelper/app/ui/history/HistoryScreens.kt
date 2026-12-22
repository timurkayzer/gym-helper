package com.gymhelper.app.ui.history

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.gymhelper.app.GymHelperApp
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
import com.gymhelper.app.ui.components.AppScaffold
import com.gymhelper.app.ui.components.ScreenPadding
import com.gymhelper.app.ui.theme.SessionPauseYellow
import com.gymhelper.app.ui.theme.TrendDownRed
import com.gymhelper.app.ui.theme.TrendUpGreen
import com.gymhelper.app.util.formatDateTime
import com.gymhelper.app.util.formatDurationMs
import com.gymhelper.app.util.formatLongDate
import com.gymhelper.app.util.formatSecondsAsMmSs
import com.gymhelper.app.util.formatTimeOfDay
import com.gymhelper.app.util.formatWeightDelta
import com.gymhelper.app.weight.formatWeight

// ---------- History list ----------

@Composable
fun HistoryScreen(
    onBack: () -> Unit,
    onOpenWeight: (Long) -> Unit,
    onOpenInterval: (Long) -> Unit,
) {
    val repository = (LocalContext.current.applicationContext as GymHelperApp).repository
    val weight by repository.observeWeightSessionSummaries().collectAsState(initial = null)
    val interval by repository.observeIntervalSessionSummaries().collectAsState(initial = null)
    var filter by rememberSaveable { mutableStateOf(HistoryFilter.ALL) }

    AppScaffold(title = "History", onBack = onBack) { padding ->
        ScreenPadding(padding) {
            Column(modifier = Modifier.fillMaxSize()) {
                TabRow(
                    selectedTabIndex = filter.ordinal,
                    containerColor = Color.Transparent,
                ) {
                    HistoryFilter.entries.forEach { option ->
                        Tab(
                            selected = filter == option,
                            onClick = { filter = option },
                            text = {
                                Text(
                                    when (option) {
                                        HistoryFilter.ALL -> "All"
                                        HistoryFilter.INTERVAL -> "Interval"
                                        HistoryFilter.WEIGHT -> "Weight"
                                    },
                                )
                            },
                        )
                    }
                }
                val weightList = weight
                val intervalList = interval
                if (weightList == null || intervalList == null) return@Column
                val entries = mergeHistory(weightList, intervalList, filter)
                if (entries.isEmpty()) {
                    Text(
                        "No trainings yet. Finished workouts show up here.",
                        modifier = Modifier.padding(16.dp),
                    )
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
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
}

@Composable
private fun HistoryEntryCard(entry: HistoryEntry, onClick: () -> Unit) {
    val (icon, kindLabel, programName, dayName, details) = when (entry) {
        is HistoryEntry.Weight -> with(entry.summary) {
            HistoryCardText(
                icon = Icons.Default.FitnessCenter,
                kind = "Weight",
                programName = programName,
                dayName = dayName,
                details = "${plural(exerciseCount, "exercise")} · ${plural(setCount, "set")}",
            )
        }
        is HistoryEntry.Interval -> with(entry.summary) {
            HistoryCardText(
                icon = Icons.Default.Timer,
                kind = "Interval",
                programName = programName,
                dayName = dayName,
                details = buildString {
                    append(plural(exerciseCount, "exercise"))
                    append(" · ")
                    append(formatDurationMs(completedAtEpochMs - startedAtEpochMs))
                    if (stoppedEarly) append(" · stopped early")
                },
            )
        }
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                icon,
                contentDescription = kindLabel,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp),
            )
            Column(modifier = Modifier.padding(start = 16.dp).weight(1f)) {
                Text(
                    formatDateTime(entry.completedAtEpochMs),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    dayName.ifBlank { "$kindLabel training" },
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    listOf(kindLabel, programName).filter { it.isNotBlank() }.joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    details,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
    }
}

private data class HistoryCardText(
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val kind: String,
    val programName: String,
    val dayName: String,
    val details: String,
)

private fun plural(count: Int, word: String) = "$count $word" + if (count == 1) "" else "s"

// ---------- Shared detail parts ----------

@Composable
private fun DetailHeader(
    completedAtEpochMs: Long,
    kind: String,
    programName: String,
    dayName: String,
    facts: List<Pair<String, String>>,
    badge: String? = null,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                "${formatLongDate(completedAtEpochMs)} · ${formatTimeOfDay(completedAtEpochMs)}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                dayName.ifBlank { kind },
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(top = 4.dp),
            )
            Text(
                listOf(kind, programName).filter { it.isNotBlank() }.joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (badge != null) {
                Text(
                    badge,
                    style = MaterialTheme.typography.labelLarge,
                    color = TrendDownRed,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            if (facts.isNotEmpty()) {
                Row(
                    modifier = Modifier.padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    facts.forEach { (label, value) ->
                        Column {
                            Text(value, style = MaterialTheme.typography.titleMedium)
                            Text(
                                label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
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
        if (loaded) Text("This training was not found.") else CircularProgressIndicator()
    }
}

// ---------- Weight details ----------

@Composable
fun WeightHistoryDetailScreen(sessionId: Long, onBack: () -> Unit) {
    val repository = (LocalContext.current.applicationContext as GymHelperApp).repository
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

    AppScaffold(title = "Training details", onBack = onBack) { padding ->
        ScreenPadding(padding) {
            val d = detail ?: return@ScreenPadding LoadingOrMissing(loaded)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                DetailHeader(
                    completedAtEpochMs = d.session.completedAtEpochMs,
                    kind = "Weight training",
                    programName = d.session.programName,
                    dayName = d.session.dayName,
                    facts = buildList {
                        d.durationMs?.let { add("Duration" to formatDurationMs(it)) }
                        add("Exercises" to d.exercises.size.toString())
                        add("Sets" to d.setCount.toString())
                    },
                )
                Card(modifier = Modifier.fillMaxWidth()) {
                    WeightTable(d, modifier = Modifier.padding(vertical = 12.dp))
                }
                Text(
                    "Top: heaviest set, compared with the last time you did the exercise.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private val SetColumnWidth = 52.dp
private val TopColumnWidth = 72.dp
private val MinNameWidth = 116.dp

/** Exercises as rows, sets as columns, plus the top weight with its change since last time. */
@Composable
private fun WeightTable(detail: WeightSessionDetail, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val horizontalPadding = 12.dp
        val fixed = SetColumnWidth * detail.maxSets + TopColumnWidth + horizontalPadding * 2
        val nameWidth = maxOf(MinNameWidth, maxWidth - fixed)
        Column(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = horizontalPadding),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                HeaderCell("Exercise", nameWidth, TextAlign.Start)
                (1..detail.maxSets).forEach { HeaderCell("Set $it", SetColumnWidth) }
                HeaderCell("Top", TopColumnWidth)
            }
            detail.exercises.forEach { row ->
                HorizontalDivider(
                    modifier = Modifier
                        .padding(vertical = 8.dp)
                        .width(nameWidth + SetColumnWidth * detail.maxSets + TopColumnWidth),
                )
                WeightTableRow(row, detail.maxSets, nameWidth)
            }
        }
    }
}

@Composable
private fun HeaderCell(text: String, width: Dp, align: TextAlign = TextAlign.Center) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = align,
        modifier = Modifier.width(width),
    )
}

@Composable
private fun WeightTableRow(row: WeightExerciseRow, maxSets: Int, nameWidth: Dp) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.width(nameWidth).padding(end = 8.dp)) {
            Text(row.name, style = MaterialTheme.typography.titleSmall)
            row.reps?.let {
                Text(
                    "$it reps",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        (0 until maxSets).forEach { index ->
            val weight = row.weightsBySet.getOrNull(index)
            Text(
                weight?.let { formatWeight(it) } ?: "–",
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color = if (weight == null) MaterialTheme.colorScheme.onSurfaceVariant else Color.Unspecified,
                modifier = Modifier.width(SetColumnWidth),
            )
        }
        val trendColor = when (row.trend) {
            WeightTrend.UP -> TrendUpGreen
            WeightTrend.DOWN -> TrendDownRed
            WeightTrend.SAME, WeightTrend.NONE -> MaterialTheme.colorScheme.onSurface
        }
        Column(
            modifier = Modifier.width(TopColumnWidth),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                "${formatWeight(row.topWeight)} kg",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = trendColor,
            )
            val delta = row.delta
            Text(
                when {
                    delta == null -> "first time"
                    row.trend == WeightTrend.SAME -> "same"
                    else -> formatWeightDelta(delta)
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
    val repository = (LocalContext.current.applicationContext as GymHelperApp).repository
    var detail by remember { mutableStateOf<IntervalSessionDetail?>(null) }
    var loaded by remember { mutableStateOf(false) }
    LaunchedEffect(sessionId) {
        val session = repository.getIntervalSession(sessionId)
        if (session != null) {
            detail = buildIntervalSessionDetail(session, repository.getIntervalSessionPhases(sessionId))
        }
        loaded = true
    }

    AppScaffold(title = "Training details", onBack = onBack) { padding ->
        ScreenPadding(padding) {
            val d = detail ?: return@ScreenPadding LoadingOrMissing(loaded)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                DetailHeader(
                    completedAtEpochMs = d.session.completedAtEpochMs,
                    kind = "Interval training",
                    programName = d.session.programName,
                    dayName = d.session.dayName,
                    badge = if (d.session.stoppedEarly) "Stopped early" else null,
                    facts = buildList {
                        add("Total time" to formatDurationMs(d.totalMs))
                        add("Exercises" to d.exerciseCount.toString())
                        if (d.pausedMs > 0 || d.pauseCount > 0) add("Paused" to formatDurationMs(d.pausedMs))
                    },
                )
                if (d.rows.isNotEmpty()) {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            d.rows.forEachIndexed { index, row ->
                                if (d.rounds > 1 && (index == 0 || d.rows[index - 1].round != row.round)) {
                                    Text(
                                        "Round ${row.round}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(top = if (index == 0) 0.dp else 12.dp, bottom = 4.dp),
                                    )
                                }
                                if (row.isRest) RestRow(row) else ExerciseRow(row)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun timeText(row: IntervalDetailRow): String =
    if (row.cutShort) {
        "${formatSecondsAsMmSs(row.activeSeconds)} of ${formatSecondsAsMmSs(row.plannedSeconds)}"
    } else {
        formatSecondsAsMmSs(row.activeSeconds)
    }

@Composable
private fun ExerciseRow(row: IntervalDetailRow) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                row.label,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            Text(timeText(row), style = MaterialTheme.typography.titleMedium)
        }
        PauseNote(row, MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun RestRow(row: IntervalDetailRow) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
    Column(modifier = Modifier.fillMaxWidth().padding(start = 12.dp, top = 2.dp, bottom = 2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (row.kind == IntervalPhaseKind.REST_BETWEEN_ROUNDS) "Round rest" else "Rest",
                style = MaterialTheme.typography.bodySmall,
                color = muted,
                modifier = Modifier.weight(1f),
            )
            Text(timeText(row), style = MaterialTheme.typography.bodySmall, color = muted)
        }
        PauseNote(row, MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun PauseNote(row: IntervalDetailRow, style: androidx.compose.ui.text.TextStyle) {
    if (row.pauseCount == 0 && row.pausedMs == 0L) return
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
        Icon(
            Icons.Default.Pause,
            contentDescription = null,
            tint = SessionPauseYellow,
            modifier = Modifier.size(14.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text(
            buildString {
                append("Paused ")
                if (row.pauseCount > 1) append("${row.pauseCount}× · ")
                append(formatDurationMs(row.pausedMs))
            },
            style = style,
            color = SessionPauseYellow,
        )
    }
}
