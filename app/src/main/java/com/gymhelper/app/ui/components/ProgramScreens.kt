package com.gymhelper.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentPasteGo
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gymhelper.app.R
import com.gymhelper.app.data.ProgramSummary
import com.gymhelper.app.ui.theme.Gutter
import com.gymhelper.app.util.formatShortDate

// Screens shared by interval and weight training: the program list, the days list and
// the frame of a day's exercise list. The kind-specific screens supply data and actions.

private val ListBottomSpace = 96.dp // room for the floating button

/** A program list: intro line, program cards with a ⋮ menu, and a "New program" button. */
@Composable
fun ProgramListScreen(
    title: String,
    icon: ImageVector,
    programs: List<ProgramSummary>,
    onBack: () -> Unit,
    onOpenProgram: (Long) -> Unit,
    onCreate: (String) -> Unit,
    onRename: (id: Long, name: String) -> Unit,
    onDelete: (Long) -> Unit,
) {
    var showAdd by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf<ProgramSummary?>(null) }
    var deleting by remember { mutableStateOf<ProgramSummary?>(null) }
    val locale = currentLocale()

    AppScaffold(
        title = title,
        onBack = onBack,
        floatingActionButton = {
            GymFab(
                text = stringResource(R.string.action_new_program),
                icon = Icons.Default.Add,
                onClick = { showAdd = true },
                modifier = Modifier.navigationBarsPadding(),
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = Gutter.md, end = Gutter.md, top = Gutter.md, bottom = ListBottomSpace),
            verticalArrangement = Arrangement.spacedBy(Gutter.md),
        ) {
            item {
                Text(
                    stringResource(if (programs.isEmpty()) R.string.programs_empty else R.string.programs_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(programs, key = { it.id }) { program ->
                SectionCard(onClick = { onOpenProgram(program.id) }, contentPadding = PaddingValues(start = Gutter.md, top = Gutter.md, bottom = Gutter.md)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Gutter.md),
                    ) {
                        IconTile(icon = icon)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                program.name,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                listOf(
                                    pluralStringResource(R.plurals.count_days, program.dayCount, program.dayCount),
                                    program.dayNameList.joinToString(", "),
                                ).filter { it.isNotBlank() }.joinToString(" · "),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                program.lastTrainedAtEpochMs
                                    ?.let { stringResource(R.string.last_trained, formatShortDate(it, locale = locale)) }
                                    ?: stringResource(R.string.not_trained_yet),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (program.lastTrainedAtEpochMs != null) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.padding(top = Gutter.xs),
                            )
                        }
                        OverflowMenu(
                            items = listOf(
                                stringResource(R.string.action_rename) to { renaming = program },
                                stringResource(R.string.action_delete) to { deleting = program },
                            ),
                        )
                    }
                }
            }
        }
    }

    if (showAdd) {
        TextInputDialog(
            title = stringResource(R.string.dialog_new_program),
            confirmLabel = stringResource(R.string.action_create),
            onDismiss = { showAdd = false },
            onConfirm = { name ->
                onCreate(name)
                showAdd = false
            },
        )
    }
    renaming?.let { program ->
        TextInputDialog(
            title = stringResource(R.string.dialog_rename_program),
            confirmLabel = stringResource(R.string.action_save),
            initialValue = program.name,
            onDismiss = { renaming = null },
            onConfirm = { name ->
                onRename(program.id, name)
                renaming = null
            },
        )
    }
    deleting?.let { program ->
        ConfirmDeleteDialog(
            name = program.name,
            message = stringResource(R.string.dialog_delete_program_message),
            onDismiss = { deleting = null },
            onConfirm = {
                onDelete(program.id)
                deleting = null
            },
        )
    }
}

/** What a days list needs to know about one day. */
data class DayListItem<T>(
    val day: T,
    val id: Long,
    val name: String,
    val summary: String,
    val chips: List<String>,
)

/**
 * A program's days: Import and Rename in the top bar, reorderable day cards with
 * Start and Edit, and a "New day" button. Dialogs for all of these live here.
 */
@Composable
fun <T> DaysListScreen(
    programName: String?,
    days: List<DayListItem<T>>,
    onBack: () -> Unit,
    onReorder: (List<T>) -> Unit,
    onStart: (Long) -> Unit,
    onEdit: (Long) -> Unit,
    onCopy: (T) -> Unit,
    onDelete: (Long) -> Unit,
    onCreateDay: (String) -> Unit,
    onRenameProgram: (String) -> Unit,
    onImport: (String) -> Unit,
) {
    var showAddDay by remember { mutableStateOf(false) }
    var renameProgram by remember { mutableStateOf(false) }
    var showImport by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<DayListItem<T>?>(null) }

    AppScaffold(
        title = programName ?: stringResource(R.string.program_default_title),
        onBack = onBack,
        actions = {
            ChipButton(
                text = stringResource(R.string.action_import),
                icon = Icons.Default.ContentPasteGo,
                onClick = { showImport = true },
            )
            RoundIconButton(
                icon = Icons.Default.Edit,
                contentDescription = stringResource(R.string.action_rename),
                onClick = { renameProgram = true },
                size = 40.dp,
            )
        },
        floatingActionButton = {
            GymFab(
                text = stringResource(R.string.action_new_day),
                icon = Icons.Default.Add,
                onClick = { showAddDay = true },
                modifier = Modifier.navigationBarsPadding(),
            )
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            Text(
                if (days.isEmpty()) {
                    stringResource(R.string.days_empty)
                } else {
                    pluralStringResource(R.plurals.workout_days_reorder, days.size, days.size)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = Gutter.md, end = Gutter.md, top = Gutter.md, bottom = Gutter.sm),
            )
            ReorderableExerciseList(
                items = days,
                key = { it.id },
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = ListBottomSpace),
                onReorder = { ordered -> onReorder(ordered.map { it.day }) },
                itemContent = { item, dragModifier ->
                    DayCard(
                        item = item,
                        modifier = dragModifier.padding(horizontal = Gutter.md, vertical = Gutter.sm),
                        onStart = { onStart(item.id) },
                        onEdit = { onEdit(item.id) },
                        onCopy = { onCopy(item.day) },
                        onDelete = { deleting = item },
                    )
                },
            )
        }
    }

    if (showImport) {
        ImportDaysDialog(
            hint = stringResource(R.string.import_hint),
            onDismiss = { showImport = false },
            onConfirm = { text ->
                onImport(text)
                showImport = false
            },
        )
    }
    if (showAddDay) {
        TextInputDialog(
            title = stringResource(R.string.dialog_new_day),
            confirmLabel = stringResource(R.string.action_create),
            onDismiss = { showAddDay = false },
            onConfirm = { name ->
                onCreateDay(name)
                showAddDay = false
            },
        )
    }
    if (renameProgram && programName != null) {
        TextInputDialog(
            title = stringResource(R.string.dialog_rename_program),
            confirmLabel = stringResource(R.string.action_save),
            initialValue = programName,
            onDismiss = { renameProgram = false },
            onConfirm = { name ->
                onRenameProgram(name)
                renameProgram = false
            },
        )
    }
    deleting?.let { item ->
        ConfirmDeleteDialog(
            name = item.name,
            message = stringResource(R.string.dialog_delete_day_message),
            onDismiss = { deleting = null },
            onConfirm = {
                onDelete(item.id)
                deleting = null
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> DayCard(
    item: DayListItem<T>,
    modifier: Modifier,
    onStart: () -> Unit,
    onEdit: () -> Unit,
    onCopy: () -> Unit,
    onDelete: () -> Unit,
) {
    SectionCard(modifier = modifier, contentPadding = PaddingValues(Gutter.md), verticalSpacing = Gutter.sm) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Default.DragIndicator,
                contentDescription = stringResource(R.string.cd_drag_to_reorder),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = Gutter.sm),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    item.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(item.summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            OverflowMenu(
                items = listOf(
                    stringResource(R.string.action_copy_list) to onCopy,
                    stringResource(R.string.action_delete) to onDelete,
                ),
            )
        }
        if (item.chips.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Gutter.sm),
                verticalArrangement = Arrangement.spacedBy(Gutter.sm),
            ) {
                item.chips.forEach { InfoChip(it) }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Gutter.sm), modifier = Modifier.padding(top = Gutter.xs)) {
            PrimaryPillButton(
                text = stringResource(R.string.action_start),
                icon = Icons.Default.PlayArrow,
                onClick = onStart,
                height = 44.dp,
                modifier = Modifier.weight(1f),
            )
            TonalPillButton(
                text = stringResource(R.string.action_edit),
                icon = Icons.Default.Edit,
                onClick = onEdit,
                height = 44.dp,
            )
        }
    }
}

/**
 * A day's exercise list: optional [header] (the interval timer card), the
 * "Exercises (n)" row with an Add button, reorderable rows and a bottom Start pill.
 */
@Composable
fun <T> DayExercisesScreen(
    title: String,
    exercises: List<T>,
    key: (T) -> Long,
    onBack: () -> Unit,
    onRename: (() -> Unit)?,
    onAdd: () -> Unit,
    onReorder: (List<T>) -> Unit,
    startLabel: String,
    onStart: (() -> Unit)?,
    header: (@Composable () -> Unit)? = null,
    row: @Composable (T) -> Unit,
) {
    AppScaffold(
        title = title,
        onBack = onBack,
        actions = {
            if (onRename != null) {
                RoundIconButton(
                    icon = Icons.Default.Edit,
                    contentDescription = stringResource(R.string.action_rename),
                    onClick = onRename,
                    size = 40.dp,
                )
            }
        },
        bottomBar = {
            if (onStart != null) {
                Box(modifier = Modifier.navigationBarsPadding().padding(Gutter.md)) {
                    PrimaryPillButton(text = startLabel, icon = Icons.Default.PlayArrow, onClick = onStart)
                }
            }
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            header?.let {
                Box(modifier = Modifier.padding(start = Gutter.md, end = Gutter.md, top = Gutter.md)) { it() }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Gutter.md, vertical = Gutter.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.exercises_header, exercises.size),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        stringResource(if (exercises.isEmpty()) R.string.exercises_empty else R.string.long_press_to_reorder),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                ChipButton(
                    text = stringResource(R.string.action_add),
                    icon = Icons.Default.Add,
                    onClick = onAdd,
                )
            }
            ReorderableExerciseList(
                items = exercises,
                key = key,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = Gutter.md),
                onReorder = onReorder,
                itemContent = { exercise, dragModifier ->
                    Box(modifier = dragModifier.padding(horizontal = Gutter.md, vertical = Gutter.xs)) {
                        row(exercise)
                    }
                },
            )
        }
    }
}

/** One exercise in a day: drag handle, name, chips, ⋮ menu (Edit, Delete). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExerciseRow(
    name: String,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    chips: @Composable () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
    ) {
        Row(
            modifier = Modifier.padding(start = Gutter.sm + 4.dp, top = Gutter.sm, bottom = Gutter.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Default.DragIndicator,
                contentDescription = stringResource(R.string.cd_drag_to_reorder),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.size(Gutter.sm + 4.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Gutter.xs)) {
                Text(
                    name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Gutter.xs), verticalArrangement = Arrangement.spacedBy(Gutter.xs)) {
                    chips()
                }
            }
            OverflowMenu(
                items = listOf(
                    stringResource(R.string.action_edit) to onEdit,
                    stringResource(R.string.action_delete) to onDelete,
                ),
            )
        }
    }
    Spacer(Modifier.height(0.dp))
}
