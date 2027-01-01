package com.gymhelper.app.ui.interval

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gymhelper.app.GymHelperApp
import com.gymhelper.app.R
import com.gymhelper.app.data.IntervalDay
import com.gymhelper.app.data.IntervalExercise
import com.gymhelper.app.data.IntervalProgram
import com.gymhelper.app.interval.IntervalPhase
import com.gymhelper.app.interval.IntervalPhaseKind
import com.gymhelper.app.interval.IntervalSessionState
import com.gymhelper.app.interval.IntervalSessionViewModel
import com.gymhelper.app.interval.IntervalSessionViewModelFactory
import com.gymhelper.app.interval.estimateIntervalSeconds
import com.gymhelper.app.interval.estimateMinutes
import com.gymhelper.app.ui.components.AppScaffold
import com.gymhelper.app.ui.components.ChipButton
import com.gymhelper.app.ui.components.ChipTone
import com.gymhelper.app.ui.components.ConfirmDeleteDialog
import com.gymhelper.app.ui.components.CountdownRing
import com.gymhelper.app.ui.components.DayExercisesScreen
import com.gymhelper.app.ui.components.DayListItem
import com.gymhelper.app.ui.components.DaysListScreen
import com.gymhelper.app.ui.components.ExerciseRow
import com.gymhelper.app.ui.components.HoldToStopButton
import com.gymhelper.app.ui.components.InfoChip
import com.gymhelper.app.ui.components.IntervalExerciseDialog
import com.gymhelper.app.ui.components.KeepScreenOnEffect
import com.gymhelper.app.ui.components.NextUpRow
import com.gymhelper.app.ui.components.NumberFieldSpec
import com.gymhelper.app.ui.components.NumberInputDialog
import com.gymhelper.app.ui.components.PrimaryPillButton
import com.gymhelper.app.ui.components.ProgramListScreen
import com.gymhelper.app.ui.components.SectionCard
import com.gymhelper.app.ui.components.SessionProgressBar
import com.gymhelper.app.ui.components.TextInputDialog
import com.gymhelper.app.ui.components.TonalPillButton
import com.gymhelper.app.ui.components.color
import com.gymhelper.app.ui.components.repository
import com.gymhelper.app.ui.components.timerLevel
import com.gymhelper.app.ui.theme.GymTheme
import com.gymhelper.app.ui.theme.Gutter
import com.gymhelper.app.ui.theme.PillShape
import com.gymhelper.app.ui.theme.SessionColors
import com.gymhelper.app.util.ListCopyFormatter
import com.gymhelper.app.util.ListImportParser
import com.gymhelper.app.util.formatSecondsAsMmSs
import kotlinx.coroutines.launch

@Composable
fun IntervalProgramsScreen(
    onBack: () -> Unit,
    onOpenProgram: (Long) -> Unit,
) {
    val repository = repository()
    val scope = rememberCoroutineScope()
    val programs by repository.observeIntervalProgramSummaries().collectAsState(initial = emptyList())

    ProgramListScreen(
        title = stringResource(R.string.interval_programs_title),
        icon = Icons.Default.Timer,
        programs = programs,
        onBack = onBack,
        onOpenProgram = onOpenProgram,
        onCreate = { name -> scope.launch { repository.createIntervalProgram(name) } },
        onRename = { id, name -> scope.launch { repository.updateIntervalProgram(IntervalProgram(id = id, name = name)) } },
        onDelete = { id -> scope.launch { repository.deleteIntervalProgram(id) } },
    )
}

@Composable
fun IntervalProgramDetailScreen(
    programId: Long,
    onBack: () -> Unit,
    onEditDay: (Long) -> Unit,
    onStartSession: (Long) -> Unit,
) {
    val context = LocalContext.current
    val repository = repository()
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val days by repository.observeIntervalDays(programId).collectAsState(initial = emptyList())
    val exercises by repository.observeIntervalProgramExercises(programId).collectAsState(initial = emptyList())
    var program by remember { mutableStateOf<IntervalProgram?>(null) }
    val copiedText = stringResource(R.string.toast_copied)

    LaunchedEffect(programId) {
        program = repository.getIntervalProgram(programId)
    }

    val byDay = exercises.groupBy { it.dayId }
    val items = days.map { day ->
        val dayExercises = byDay[day.id].orEmpty()
        val minutes = estimateMinutes(estimateIntervalSeconds(day, dayExercises))
        DayListItem(
            day = day,
            id = day.id,
            name = day.name,
            summary = buildList {
                add(pluralStringResource(R.plurals.count_exercises, dayExercises.size, dayExercises.size))
                if (minutes > 0) add(stringResource(R.string.approx_minutes, minutes))
            }.joinToString(" · "),
            chips = intervalDayChips(day),
        )
    }

    DaysListScreen(
        programName = program?.name,
        days = items,
        onBack = onBack,
        onReorder = { ordered -> scope.launch { repository.reorderIntervalDays(ordered) } },
        onStart = onStartSession,
        onEdit = onEditDay,
        onCopy = { day ->
            scope.launch {
                val text = ListCopyFormatter.formatIntervalDay(day, repository.getIntervalExercises(day.id))
                clipboard.setText(AnnotatedString(text))
                Toast.makeText(context, copiedText, Toast.LENGTH_SHORT).show()
            }
        },
        onDelete = { id -> scope.launch { repository.deleteIntervalDay(id) } },
        onCreateDay = { name -> scope.launch { repository.createIntervalDay(programId, name) } },
        onRenameProgram = { name ->
            scope.launch {
                val updated = IntervalProgram(id = programId, name = name)
                repository.updateIntervalProgram(updated)
                program = updated
            }
        },
        onImport = { text ->
            val parsed = ListImportParser.parseIntervalDays(text)
            scope.launch {
                repository.importIntervalDays(programId, parsed)
                val message = context.resources.getQuantityString(R.plurals.toast_imported_days, parsed.size, parsed.size)
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            }
        },
    )
}

@Composable
private fun intervalDayChips(day: IntervalDay): List<String> = listOf(
    pluralStringResource(R.plurals.count_rounds, day.rounds, day.rounds),
    stringResource(R.string.chip_work, day.roundSeconds),
    stringResource(R.string.chip_rest, day.restBetweenExercisesSeconds),
    stringResource(R.string.chip_round_rest, day.restBetweenRoundsSeconds),
)

@Composable
fun IntervalDayEditScreen(
    dayId: Long,
    onBack: () -> Unit,
    onStartSession: (Long) -> Unit,
) {
    val repository = repository()
    val scope = rememberCoroutineScope()
    var day by remember { mutableStateOf<IntervalDay?>(null) }
    var renameDay by remember { mutableStateOf(false) }
    val exercises by repository.observeIntervalExercises(dayId).collectAsState(initial = emptyList())
    var showAddExercise by remember { mutableStateOf(false) }
    var showTiming by remember { mutableStateOf(false) }
    var editingExercise by remember { mutableStateOf<IntervalExercise?>(null) }
    var deletingExercise by remember { mutableStateOf<IntervalExercise?>(null) }

    LaunchedEffect(dayId) {
        day = repository.getIntervalDay(dayId)
    }

    val current = day
    val minutes = current?.let { estimateMinutes(estimateIntervalSeconds(it, exercises)) } ?: 0
    val dayName = current?.name.orEmpty()
    val startLabel = if (minutes > 0) {
        stringResource(R.string.start_day_minutes, dayName, minutes)
    } else {
        stringResource(R.string.start_day, dayName)
    }
    // Computed here, not inside the row lambda, for the same miscompile as below.
    val defaultChip: String? = current?.roundSeconds
        ?.let { stringResource(R.string.chip_default_duration, formatSecondsAsMmSs(it)) }
    // Typed explicitly: an inferred `current?.let { { ... } }` lambda miscompiles (ClassCastException).
    val timerHeader: (@Composable () -> Unit)? = if (current != null) {
        { TimerSettingsCard(current, onEdit = { showTiming = true }) }
    } else {
        null
    }
    DayExercisesScreen(
        title = current?.name ?: stringResource(R.string.edit_day_title),
        exercises = exercises,
        key = { it.id },
        onBack = onBack,
        onRename = if (current != null) ({ renameDay = true }) else null,
        onAdd = { showAddExercise = true },
        onReorder = { ordered ->
            scope.launch {
                repository.reorderIntervalExercises(
                    dayId,
                    ordered.mapIndexed { index, exercise -> exercise.copy(sortOrder = index) },
                )
            }
        },
        startLabel = startLabel,
        onStart = if (current != null && exercises.isNotEmpty()) ({ onStartSession(dayId) }) else null,
        header = timerHeader,
        row = { exercise ->
            ExerciseRow(
                name = exercise.name,
                onClick = { editingExercise = exercise },
                onEdit = { editingExercise = exercise },
                onDelete = { deletingExercise = exercise },
            ) {
                val custom = exercise.durationSeconds
                if (custom != null) {
                    InfoChip(formatSecondsAsMmSs(custom), tone = ChipTone.Secondary, mono = true)
                } else if (defaultChip != null) {
                    InfoChip(defaultChip, mono = true)
                }
            }
        },
    )

    val defaultRound = day?.roundSeconds ?: 30
    if (renameDay && day != null) {
        TextInputDialog(
            title = stringResource(R.string.dialog_rename_day),
            confirmLabel = stringResource(R.string.action_save),
            initialValue = day!!.name,
            onDismiss = { renameDay = false },
            onConfirm = { name ->
                scope.launch {
                    val updated = day!!.copy(name = name)
                    repository.updateIntervalDay(updated)
                    day = updated
                    renameDay = false
                }
            },
        )
    }

    if (showAddExercise) {
        IntervalExerciseDialog(
            title = stringResource(R.string.dialog_new_exercise),
            defaultRoundSeconds = defaultRound,
            onDismiss = { showAddExercise = false },
            onConfirm = { name, duration ->
                scope.launch {
                    repository.addIntervalExercise(dayId, name, exercises.size, duration)
                    showAddExercise = false
                }
            },
        )
    }

    editingExercise?.let { exercise ->
        IntervalExerciseDialog(
            title = stringResource(R.string.dialog_edit_exercise),
            defaultRoundSeconds = defaultRound,
            initialName = exercise.name,
            initialCustomDuration = exercise.durationSeconds,
            onDismiss = { editingExercise = null },
            onConfirm = { name, duration ->
                scope.launch {
                    repository.updateIntervalExercise(exercise.copy(name = name, durationSeconds = duration))
                    editingExercise = null
                }
            },
        )
    }

    deletingExercise?.let { exercise ->
        ConfirmDeleteDialog(
            name = exercise.name,
            message = stringResource(R.string.dialog_delete_exercise_message),
            onDismiss = { deletingExercise = null },
            onConfirm = {
                scope.launch { repository.deleteIntervalExercise(exercise.id) }
                deletingExercise = null
            },
        )
    }

    if (showTiming && day != null) {
        NumberInputDialog(
            title = stringResource(R.string.timer_settings),
            fields = listOf(
                NumberFieldSpec("round", stringResource(R.string.field_default_work_seconds), day!!.roundSeconds, min = 1),
                NumberFieldSpec("restEx", stringResource(R.string.field_rest_seconds), day!!.restBetweenExercisesSeconds, min = 0),
                NumberFieldSpec("restRound", stringResource(R.string.field_round_rest_seconds), day!!.restBetweenRoundsSeconds, min = 0),
                NumberFieldSpec("rounds", stringResource(R.string.field_rounds), day!!.rounds, min = 1),
            ),
            onDismiss = { showTiming = false },
            onConfirm = { values ->
                scope.launch {
                    val updated = day!!.copy(
                        roundSeconds = values["round"]!!,
                        restBetweenExercisesSeconds = values["restEx"]!!,
                        restBetweenRoundsSeconds = values["restRound"]!!,
                        rounds = values["rounds"]!!,
                    )
                    repository.updateIntervalDay(updated)
                    day = updated
                    showTiming = false
                }
            },
        )
    }
}

/** "Timer settings" with its 2×2 grid; any tile or Edit opens the timing dialog. */
@Composable
private fun TimerSettingsCard(day: IntervalDay, onEdit: () -> Unit) {
    SectionCard(verticalSpacing = Gutter.sm + 4.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.timer_settings),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            ChipButton(
                text = stringResource(R.string.action_edit),
                icon = Icons.Default.Tune,
                onClick = onEdit,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.primary,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Gutter.sm)) {
            TimerTile(stringResource(R.string.timer_default_work), formatSecondsAsMmSs(day.roundSeconds), onEdit, Modifier.weight(1f))
            TimerTile(stringResource(R.string.timer_rest), formatSecondsAsMmSs(day.restBetweenExercisesSeconds), onEdit, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Gutter.sm)) {
            TimerTile(stringResource(R.string.timer_round_rest), formatSecondsAsMmSs(day.restBetweenRoundsSeconds), onEdit, Modifier.weight(1f))
            TimerTile(stringResource(R.string.timer_rounds), day.rounds.toString(), onEdit, Modifier.weight(1f), highlight = true)
        }
    }
}

@Composable
private fun TimerTile(label: String, value: String, onClick: () -> Unit, modifier: Modifier, highlight: Boolean = false) {
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(onClick = onClick)
            .padding(Gutter.sm + 4.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        Text(
            value,
            style = GymTheme.mono.title,
            color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
fun IntervalSessionScreen(
    dayId: Long,
    onBack: () -> Unit,
    onFinished: (sessionId: Long) -> Unit,
) {
    val context = LocalContext.current
    val viewModel: IntervalSessionViewModel = viewModel(
        factory = IntervalSessionViewModelFactory(context.applicationContext as GymHelperApp, dayId),
    )
    val state by viewModel.state.collectAsState()
    val phase = state.currentPhase

    KeepScreenOnEffect()

    val leaveSession = {
        viewModel.abandon()
        onBack()
    }

    BackHandler(enabled = state.blockNavigationBack) {
        // Ignore system back while training is in progress.
    }
    BackHandler(enabled = !state.blockNavigationBack) {
        leaveSession()
    }

    // Once the finished (or stopped) workout is saved, show its summary.
    LaunchedEffect(state.savedSessionId) {
        state.savedSessionId?.let(onFinished)
    }

    val ticking = state.isRunning && !state.isPaused
    val ringFraction = remember { Animatable(1f) }
    LaunchedEffect(state.currentPhaseIndex, state.secondsRemaining, ticking) {
        val duration = phase?.durationSeconds ?: 0
        if (duration <= 0) {
            ringFraction.snapTo(0f)
            return@LaunchedEffect
        }
        ringFraction.snapTo(state.secondsRemaining.toFloat() / duration)
        if (ticking) {
            ringFraction.animateTo(
                targetValue = ((state.secondsRemaining - 1).coerceAtLeast(0)).toFloat() / duration,
                animationSpec = tween(durationMillis = 1000, easing = LinearEasing),
            )
        }
    }

    AppScaffold(
        title = stringResource(R.string.interval_session_title),
        titleStyle = MaterialTheme.typography.titleLarge,
        backEnabled = !state.blockNavigationBack,
        backLocked = state.blockNavigationBack,
        onBack = leaveSession,
        showBackground = false,
        actions = {
            if (state.totalRounds > 0 && !state.isFinished) {
                InfoChip(
                    stringResource(
                        R.string.round_chip,
                        state.roundNumber,
                        state.totalRounds,
                        state.exerciseNumberInRound,
                        state.exercisesPerRound,
                    ),
                    mono = true,
                    pill = true,
                    modifier = Modifier.padding(end = Gutter.sm),
                )
            }
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = Gutter.lg, vertical = Gutter.md),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                when {
                    state.isFinished && !state.sessionStarted -> Text(
                        stringResource(R.string.no_exercises_in_day),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    state.isFinished -> Text(
                        stringResource(R.string.saving),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    phase != null -> {
                        PhaseBadge(phase.kind)
                        Text(
                            phaseTitle(phase),
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = Gutter.md, bottom = Gutter.lg),
                        )
                        val color = timerLevel(state.phaseFraction).color()
                        CountdownRing(
                            fraction = ringFraction.value,
                            color = color,
                            modifier = Modifier.size(256.dp),
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = formatSecondsAsMmSs(state.secondsRemaining),
                                    style = GymTheme.mono.timer.copy(fontSize = 64.sp, lineHeight = 68.sp),
                                    color = color,
                                )
                                Text(
                                    stringResource(
                                        if (phase.kind == IntervalPhaseKind.EXERCISE) R.string.of_work else R.string.of_rest,
                                        formatSecondsAsMmSs(phase.durationSeconds),
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Spacer(Modifier.height(Gutter.lg))
                        NextUpRow(
                            icon = Icons.Default.SkipNext,
                            text = nextUpText(state),
                            trailing = remainingText(state.remainingSeconds),
                            modifier = Modifier.widthIn(max = 480.dp),
                        )
                    }
                }
            }
            SessionControls(
                state = state,
                onStart = viewModel::start,
                onPause = viewModel::pause,
                onResume = viewModel::resume,
                onContinue = viewModel::skipToNextPhase,
                onStop = viewModel::stop,
                onDone = onBack,
            )
            SessionProgressBar(progress = state.overallProgress, modifier = Modifier.navigationBarsPadding())
        }
    }
}

@Composable
private fun PhaseBadge(kind: IntervalPhaseKind) {
    val exercise = kind == IntervalPhaseKind.EXERCISE
    InfoChip(
        text = phaseKindName(kind).uppercase(),
        tone = if (exercise) ChipTone.Secondary else ChipTone.Neutral,
        pill = true,
        icon = if (exercise) Icons.Default.Bolt else Icons.Default.HourglassBottom,
    )
}

@Composable
private fun phaseKindName(kind: IntervalPhaseKind): String = stringResource(
    when (kind) {
        IntervalPhaseKind.EXERCISE -> R.string.phase_exercise
        IntervalPhaseKind.REST_BETWEEN_EXERCISES -> R.string.phase_rest
        IntervalPhaseKind.REST_BETWEEN_ROUNDS -> R.string.phase_round_rest
        IntervalPhaseKind.FINISHED -> R.string.phase_finished
    },
)

/** The exercise's name; rests are named by kind (their stored labels are English). */
@Composable
private fun phaseTitle(phase: IntervalPhase): String =
    if (phase.kind == IntervalPhaseKind.EXERCISE) phase.label else phaseKindName(phase.kind)

/** "Next: Rest 0:45 → Boxing", "Next: Boxing" or "Last one, then you're done". */
@Composable
private fun nextUpText(state: IntervalSessionState): String {
    val next = state.nextPhase ?: return stringResource(R.string.next_finish)
    if (next.kind == IntervalPhaseKind.EXERCISE) return stringResource(R.string.next_item, next.label)
    val restText = phaseKindName(next.kind)
    val nextExercise = state.nextExerciseName
    return if (nextExercise != null) {
        stringResource(R.string.next_rest_then, restText, formatSecondsAsMmSs(next.durationSeconds), nextExercise)
    } else {
        stringResource(R.string.next_item, "$restText ${formatSecondsAsMmSs(next.durationSeconds)}")
    }
}

@Composable
private fun remainingText(seconds: Int): String =
    if (seconds < 60) stringResource(R.string.under_a_minute_left) else stringResource(R.string.minutes_left, estimateMinutes(seconds))

@Composable
private fun SessionControls(
    state: IntervalSessionState,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onContinue: () -> Unit,
    onStop: () -> Unit,
    onDone: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Gutter.md, vertical = Gutter.md),
        verticalArrangement = Arrangement.spacedBy(Gutter.sm + 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        when {
            state.isFinished && !state.sessionStarted -> PrimaryPillButton(
                text = stringResource(R.string.action_done),
                onClick = onDone,
            )
            state.isFinished -> Unit
            !state.sessionStarted -> PrimaryPillButton(
                text = stringResource(R.string.action_start),
                icon = Icons.Default.PlayArrow,
                onClick = onStart,
            )
            state.isPaused -> PrimaryPillButton(
                text = stringResource(R.string.action_resume),
                icon = Icons.Default.PlayArrow,
                onClick = onResume,
            )
            else -> PrimaryPillButton(
                text = stringResource(R.string.action_pause),
                icon = Icons.Default.Pause,
                onClick = onPause,
                containerColor = SessionColors.caution,
                contentColor = androidx.compose.ui.graphics.Color.Black,
            )
        }
        if (state.sessionStarted && !state.isFinished) {
            Row(horizontalArrangement = Arrangement.spacedBy(Gutter.sm + 4.dp)) {
                TonalPillButton(
                    text = stringResource(R.string.action_continue),
                    icon = Icons.Default.FastForward,
                    onClick = onContinue,
                    enabled = state.canSkipPhase,
                    modifier = Modifier.weight(1f),
                )
                HoldToStopButton(onStop = onStop, modifier = Modifier.weight(1f).clip(PillShape))
            }
        }
    }
}
