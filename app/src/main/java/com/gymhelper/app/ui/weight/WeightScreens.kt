package com.gymhelper.app.ui.weight

import android.widget.Toast
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gymhelper.app.GymHelperApp
import com.gymhelper.app.R
import com.gymhelper.app.data.WeightDay
import com.gymhelper.app.data.WeightExercise
import com.gymhelper.app.data.WeightProgram
import com.gymhelper.app.settings.WeightUnit
import com.gymhelper.app.ui.components.AppScaffold
import com.gymhelper.app.ui.components.ChipTone
import com.gymhelper.app.ui.components.ConfirmDeleteDialog
import com.gymhelper.app.ui.components.DayExercisesScreen
import com.gymhelper.app.ui.components.DayListItem
import com.gymhelper.app.ui.components.DaysListScreen
import com.gymhelper.app.ui.components.ExerciseRow
import com.gymhelper.app.ui.components.InfoChip
import com.gymhelper.app.ui.components.NextUpRow
import com.gymhelper.app.ui.components.PrimaryPillButton
import com.gymhelper.app.ui.components.ProgramListScreen
import com.gymhelper.app.ui.components.SectionCard
import com.gymhelper.app.ui.components.SessionProgressBar
import com.gymhelper.app.ui.components.TextInputDialog
import com.gymhelper.app.ui.components.WeightExerciseDialog
import com.gymhelper.app.ui.components.appSettings
import com.gymhelper.app.ui.components.repository
import com.gymhelper.app.ui.theme.GymTheme
import com.gymhelper.app.ui.theme.Gutter
import com.gymhelper.app.ui.theme.PillShape
import com.gymhelper.app.ui.theme.SessionColors
import com.gymhelper.app.util.ListCopyFormatter
import com.gymhelper.app.util.ListImportParser
import com.gymhelper.app.util.WeightUnits
import com.gymhelper.app.weight.SavedSetInfo
import com.gymhelper.app.weight.WeightSessionViewModel
import com.gymhelper.app.weight.WeightSessionViewModelFactory
import com.gymhelper.app.weight.formatWeight
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun WeightProgramsScreen(
    onBack: () -> Unit,
    onOpenProgram: (Long) -> Unit,
) {
    val repository = repository()
    val scope = rememberCoroutineScope()
    val programs by repository.observeWeightProgramSummaries().collectAsState(initial = emptyList())

    ProgramListScreen(
        title = stringResource(R.string.weight_programs_title),
        icon = Icons.Default.FitnessCenter,
        programs = programs,
        onBack = onBack,
        onOpenProgram = onOpenProgram,
        onCreate = { name -> scope.launch { repository.createWeightProgram(name) } },
        onRename = { id, name -> scope.launch { repository.updateWeightProgram(WeightProgram(id = id, name = name)) } },
        onDelete = { id -> scope.launch { repository.deleteWeightProgram(id) } },
    )
}

@Composable
fun WeightProgramDetailScreen(
    programId: Long,
    onBack: () -> Unit,
    onEditDay: (Long) -> Unit,
    onStartSession: (Long) -> Unit,
) {
    val context = LocalContext.current
    val repository = repository()
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val days by repository.observeWeightDays(programId).collectAsState(initial = emptyList())
    val exercises by repository.observeWeightProgramExercises(programId).collectAsState(initial = emptyList())
    var program by remember { mutableStateOf<WeightProgram?>(null) }
    val copiedText = stringResource(R.string.toast_copied)

    LaunchedEffect(programId) {
        program = repository.getWeightProgram(programId)
    }

    val byDay = exercises.groupBy { it.dayId }
    val items = days.map { day ->
        val dayExercises = byDay[day.id].orEmpty()
        val sets = dayExercises.sumOf { it.sets }
        DayListItem(
            day = day,
            id = day.id,
            name = day.name,
            summary = listOf(
                pluralStringResource(R.plurals.count_exercises, dayExercises.size, dayExercises.size),
                pluralStringResource(R.plurals.count_sets, sets, sets),
            ).joinToString(" · "),
            chips = dayExercises.take(3).map { it.name } +
                if (dayExercises.size > 3) listOf("+${dayExercises.size - 3}") else emptyList(),
        )
    }

    DaysListScreen(
        programName = program?.name,
        days = items,
        onBack = onBack,
        onReorder = { ordered -> scope.launch { repository.reorderWeightDays(ordered) } },
        onStart = onStartSession,
        onEdit = onEditDay,
        onCopy = { day: WeightDay ->
            scope.launch {
                val text = ListCopyFormatter.formatWeightDay(day, repository.getWeightExercises(day.id))
                clipboard.setText(AnnotatedString(text))
                Toast.makeText(context, copiedText, Toast.LENGTH_SHORT).show()
            }
        },
        onDelete = { id -> scope.launch { repository.deleteWeightDay(id) } },
        onCreateDay = { name -> scope.launch { repository.createWeightDay(programId, name) } },
        onRenameProgram = { name ->
            scope.launch {
                val updated = WeightProgram(id = programId, name = name)
                repository.updateWeightProgram(updated)
                program = updated
            }
        },
        onImport = { text ->
            val parsed = ListImportParser.parseWeightDays(text)
            scope.launch {
                repository.importWeightDays(programId, parsed)
                val message = context.resources.getQuantityString(R.plurals.toast_imported_days, parsed.size, parsed.size)
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            }
        },
    )
}

@Composable
fun WeightDayEditScreen(
    dayId: Long,
    onBack: () -> Unit,
    onStartSession: (Long) -> Unit,
) {
    val repository = repository()
    val scope = rememberCoroutineScope()
    val unit = appSettings().weightUnit
    var day by remember { mutableStateOf<WeightDay?>(null) }
    var renameDay by remember { mutableStateOf(false) }
    val exercises by repository.observeWeightExercises(dayId).collectAsState(initial = emptyList())
    var showAddExercise by remember { mutableStateOf(false) }
    var editingExercise by remember { mutableStateOf<WeightExercise?>(null) }
    var deletingExercise by remember { mutableStateOf<WeightExercise?>(null) }

    LaunchedEffect(dayId) {
        day = repository.getWeightDay(dayId)
    }

    val current = day
    DayExercisesScreen(
        title = current?.name ?: stringResource(R.string.edit_day_title),
        exercises = exercises,
        key = { it.id },
        onBack = onBack,
        onRename = if (current != null) ({ renameDay = true }) else null,
        onAdd = { showAddExercise = true },
        onReorder = { ordered ->
            scope.launch {
                repository.reorderWeightExercises(
                    dayId,
                    ordered.mapIndexed { index, exercise -> exercise.copy(sortOrder = index) },
                )
            }
        },
        startLabel = stringResource(R.string.start_day, current?.name.orEmpty()),
        onStart = if (current != null && exercises.isNotEmpty()) ({ onStartSession(dayId) }) else null,
        row = { exercise ->
            ExerciseRow(
                name = exercise.name,
                onClick = { editingExercise = exercise },
                onEdit = { editingExercise = exercise },
                onDelete = { deletingExercise = exercise },
            ) {
                InfoChip(stringResource(R.string.chip_sets_reps, exercise.sets, exercise.reps), tone = ChipTone.Secondary, mono = true)
                exercise.lastWeightKg?.let { kg ->
                    InfoChip(
                        stringResource(R.string.chip_last_weight, WeightUnits.format(kg, unit), WeightUnits.label(unit)),
                        mono = true,
                    )
                }
            }
        },
    )

    if (renameDay && day != null) {
        TextInputDialog(
            title = stringResource(R.string.dialog_rename_day),
            confirmLabel = stringResource(R.string.action_save),
            initialValue = day!!.name,
            onDismiss = { renameDay = false },
            onConfirm = { name ->
                scope.launch {
                    val updated = day!!.copy(name = name)
                    repository.updateWeightDay(updated)
                    day = updated
                    renameDay = false
                }
            },
        )
    }

    if (showAddExercise) {
        WeightExerciseDialog(
            title = stringResource(R.string.dialog_new_exercise),
            onDismiss = { showAddExercise = false },
            onConfirm = { name, sets, reps ->
                scope.launch {
                    repository.addWeightExercise(dayId, name, sets, reps, exercises.size)
                    showAddExercise = false
                }
            },
        )
    }

    editingExercise?.let { exercise ->
        WeightExerciseDialog(
            title = stringResource(R.string.dialog_edit_exercise),
            initialName = exercise.name,
            initialSets = exercise.sets,
            initialReps = exercise.reps,
            onDismiss = { editingExercise = null },
            onConfirm = { name, sets, reps ->
                scope.launch {
                    repository.updateWeightExercise(exercise.copy(name = name, sets = sets, reps = reps))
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
                scope.launch { repository.deleteWeightExercise(exercise.id) }
                deletingExercise = null
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WeightSessionScreen(
    dayId: Long,
    onBack: () -> Unit,
    onFinished: (sessionId: Long) -> Unit,
) {
    val context = LocalContext.current
    val viewModel: WeightSessionViewModel = viewModel(
        factory = WeightSessionViewModelFactory(context.applicationContext as GymHelperApp, dayId),
    )
    val state by viewModel.state.collectAsState()
    val exercise = state.currentExercise
    val unit = state.weightUnit
    val unitLabel = WeightUnits.label(unit)
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val haptics = LocalHapticFeedback.current

    val lastSaved = state.lastSaved
    // Keep the last value so the banner can still render while fading out.
    var fadingBannerInfo by remember { mutableStateOf<SavedSetInfo?>(null) }
    val bannerInfo = lastSaved ?: fadingBannerInfo
    LaunchedEffect(lastSaved?.id) {
        if (lastSaved == null) return@LaunchedEffect
        fadingBannerInfo = lastSaved
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        delay(2000)
        viewModel.clearSavedIndicator(lastSaved.id)
    }

    // Once the finished workout is saved, show its summary.
    LaunchedEffect(state.savedSessionId) {
        state.savedSessionId?.let(onFinished)
    }

    val hideKeyboard: () -> Unit = {
        focusManager.clearFocus()
        keyboard?.hide()
    }
    val submitSet = {
        hideKeyboard()
        viewModel.completeSet()
    }

    AppScaffold(
        title = state.dayName.ifBlank { stringResource(R.string.workout_default_title) },
        titleStyle = MaterialTheme.typography.titleLarge,
        onBack = onBack,
        showBackground = false,
        actions = {
            if (exercise != null && !state.finished) {
                InfoChip(
                    stringResource(R.string.exercise_chip, state.exerciseIndex + 1, state.exercises.size),
                    mono = true,
                    pill = true,
                    modifier = Modifier.padding(end = Gutter.sm),
                )
            }
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).imePadding()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = Gutter.md, vertical = Gutter.lg),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Gutter.md, Alignment.CenterVertically),
            ) {
                if (state.finished) {
                    Text(stringResource(R.string.saving), style = MaterialTheme.typography.headlineMedium)
                } else if (exercise == null) {
                    Text(
                        stringResource(R.string.no_exercises_in_day),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    PrimaryPillButton(text = stringResource(R.string.action_back), onClick = onBack, fillWidth = false)
                } else {
                    SetDashes(done = state.setNumber - 1, total = exercise.sets)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            stringResource(R.string.set_of, state.setNumber, exercise.sets),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            exercise.name,
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = Gutter.xs),
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(Gutter.sm, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(Gutter.sm),
                    ) {
                        InfoChip(
                            pluralStringResource(R.plurals.target_reps, exercise.reps, exercise.reps),
                            tone = ChipTone.Secondary,
                            pill = true,
                        )
                        exercise.lastWeightKg?.let { kg ->
                            InfoChip(
                                stringResource(R.string.last_time_weight, WeightUnits.format(kg, unit), unitLabel),
                                pill = true,
                            )
                        }
                    }
                    WeightCard(
                        input = state.weightInput,
                        unit = unit,
                        onInputChange = viewModel::onWeightChange,
                        onStep = viewModel::stepWeight,
                        onDone = hideKeyboard,
                    )
                    val next = state.nextExercise
                    when {
                        state.isLastSetOfExercise && next != null -> NextUpRow(
                            icon = Icons.AutoMirrored.Filled.ArrowForward,
                            text = stringResource(R.string.last_set_next, next.name),
                            emphasized = true,
                        )
                        next != null -> NextUpRow(
                            icon = Icons.AutoMirrored.Filled.ArrowForward,
                            text = stringResource(R.string.next_item, next.name),
                        )
                        else -> NextUpRow(icon = Icons.Default.Flag, text = stringResource(R.string.last_exercise))
                    }
                }
                // Fixed-height slot so the banner doesn't shift the layout.
                Box(modifier = Modifier.height(32.dp), contentAlignment = Alignment.Center) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = lastSaved != null,
                        enter = fadeIn(),
                        exit = fadeOut(),
                    ) {
                        bannerInfo?.let { info ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SessionColors.go)
                                Text(
                                    stringResource(R.string.set_saved, info.setNumber, WeightUnits.format(info.weightKg, unit), unitLabel),
                                    color = SessionColors.go,
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.padding(start = Gutter.sm),
                                )
                            }
                        }
                    }
                }
            }
            if (exercise != null && !state.finished) {
                val weightKg = state.inputWeightKg
                PrimaryPillButton(
                    text = if (weightKg != null) {
                        stringResource(R.string.complete_set_weight, WeightUnits.format(weightKg, unit), unitLabel)
                    } else {
                        stringResource(R.string.complete_set)
                    },
                    icon = Icons.Default.Check,
                    onClick = submitSet,
                    enabled = weightKg != null,
                    modifier = Modifier.padding(horizontal = Gutter.md, vertical = Gutter.md),
                )
            }
            SessionProgressBar(progress = state.progress, modifier = Modifier.navigationBarsPadding())
        }
    }
}

/** One dash per set; sets done and the current one are green. */
@Composable
private fun SetDashes(done: Int, total: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(Gutter.xs + 2.dp)) {
        repeat(total.coerceAtMost(12)) { index ->
            Box(
                modifier = Modifier
                    .width(32.dp)
                    .height(8.dp)
                    .clip(PillShape)
                    .background(
                        if (index <= done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                    ),
            )
        }
    }
}

/** The weight card: −/+ steppers around a big number that can be tapped to type. */
@Composable
private fun WeightCard(
    input: String,
    unit: WeightUnit,
    onInputChange: (String) -> Unit,
    onStep: (Int) -> Unit,
    onDone: () -> Unit,
) {
    val step = formatWeight(WeightUnits.step(unit))
    val numberStyle = GymTheme.mono.large.copy(
        fontSize = 44.sp,
        textAlign = TextAlign.Center,
        color = MaterialTheme.colorScheme.onSurface,
    )
    // The field is exactly as wide as the number (plus room for the cursor), so the
    // number and its unit stay centred between the steppers.
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val numberWidth = remember(input, numberStyle, density) {
        with(density) { measurer.measure(input.ifEmpty { "0" }, numberStyle).size.width.toDp() } + 4.dp
    }
    SectionCard(modifier = Modifier.widthIn(max = 480.dp), verticalSpacing = Gutter.sm + 4.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.weight_field_label, WeightUnits.label(unit)),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            Text(
                stringResource(R.string.tap_number_to_type),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Gutter.sm)) {
            StepButton("−$step") { onStep(-1) }
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.Bottom,
            ) {
                BasicTextField(
                    value = input,
                    onValueChange = { text -> onInputChange(text.filter { it.isDigit() || it == '.' || it == ',' }.take(7)) },
                    singleLine = true,
                    textStyle = numberStyle,
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onDone() }),
                    modifier = Modifier.width(numberWidth),
                    decorationBox = { field ->
                        Box(contentAlignment = Alignment.Center) {
                            if (input.isEmpty()) {
                                Text("0", style = GymTheme.mono.large.copy(fontSize = 44.sp), color = MaterialTheme.colorScheme.outline)
                            }
                            field()
                        }
                    },
                )
                Text(
                    WeightUnits.label(unit),
                    style = GymTheme.mono.medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = Gutter.xs, bottom = Gutter.sm),
                )
            }
            StepButton("+$step") { onStep(1) }
        }
    }
}

@Composable
private fun StepButton(label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.size(width = 64.dp, height = 56.dp),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, style = GymTheme.mono.title)
        }
    }
}
