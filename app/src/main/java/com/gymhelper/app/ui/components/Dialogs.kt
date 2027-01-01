package com.gymhelper.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.gymhelper.app.R
import com.gymhelper.app.ui.theme.Gutter

private val DialogShape = RoundedCornerShape(24.dp)

/** Every dialog in the app: raised surface, 24 dp corners, Cancel on the left. */
@Composable
fun GymDialog(
    title: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    confirmEnabled: Boolean = true,
    destructive: Boolean = false,
    content: (@Composable () -> Unit)? = null,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = DialogShape,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text(title, style = MaterialTheme.typography.headlineMedium) },
        text = content,
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = confirmEnabled) {
                Text(
                    confirmLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), style = MaterialTheme.typography.labelLarge)
            }
        },
    )
}

@Composable
fun TextInputDialog(
    title: String,
    confirmLabel: String,
    initialValue: String = "",
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var value by remember { mutableStateOf(initialValue) }
    GymDialog(
        title = title,
        confirmLabel = confirmLabel,
        onDismiss = onDismiss,
        onConfirm = { if (value.isNotBlank()) onConfirm(value.trim()) },
        confirmEnabled = value.isNotBlank(),
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = { value = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )
    }
}

/** Asks before deleting; [message] says what else goes and that History stays. */
@Composable
fun ConfirmDeleteDialog(
    name: String,
    message: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    GymDialog(
        title = stringResource(R.string.dialog_delete_title, name),
        confirmLabel = stringResource(R.string.action_delete),
        onDismiss = onDismiss,
        onConfirm = onConfirm,
        destructive = true,
    ) {
        Text(message, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun NumberInputDialog(
    title: String,
    fields: List<NumberFieldSpec>,
    onDismiss: () -> Unit,
    onConfirm: (Map<String, Int>) -> Unit,
) {
    val fieldStates = remember(fields) {
        fields.map { mutableStateOf(it.initial.toString()) }
    }
    GymDialog(
        title = title,
        confirmLabel = stringResource(R.string.action_save),
        onDismiss = onDismiss,
        onConfirm = {
            val parsed = fields.mapIndexedNotNull { index, field ->
                val number = fieldStates[index].value.trim().toIntOrNull()
                if (number == null || number < field.min) null else field.key to number
            }.toMap()
            if (parsed.size == fields.size) {
                onConfirm(parsed)
            }
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Gutter.sm)) {
            fields.forEachIndexed { index, field ->
                NumberField(
                    value = fieldStates[index].value,
                    onValueChange = { fieldStates[index].value = it },
                    label = field.label,
                    isLast = index == fields.lastIndex,
                )
            }
        }
    }
}

data class NumberFieldSpec(
    val key: String,
    val label: String,
    val initial: Int,
    val min: Int = 0,
)

@Composable
private fun NumberField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    isLast: Boolean,
    placeholder: String? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it) } },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Number,
            imeAction = if (isLast) ImeAction.Done else ImeAction.Next,
        ),
    )
}

@Composable
private fun NameField(value: String, onValueChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(stringResource(R.string.field_exercise_name)) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Next,
        ),
    )
}

@Composable
fun IntervalExerciseDialog(
    title: String,
    defaultRoundSeconds: Int,
    initialName: String = "",
    initialCustomDuration: Int? = null,
    onDismiss: () -> Unit,
    onConfirm: (name: String, customDurationSeconds: Int?) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var customDuration by remember {
        mutableStateOf(initialCustomDuration?.toString() ?: "")
    }

    GymDialog(
        title = title,
        confirmLabel = stringResource(R.string.action_save),
        onDismiss = onDismiss,
        confirmEnabled = name.isNotBlank(),
        onConfirm = {
            val duration = customDuration.trim().takeIf { it.isNotEmpty() }?.toIntOrNull()
            if (name.isNotBlank() && (customDuration.isBlank() || (duration != null && duration > 0))) {
                onConfirm(name.trim(), duration)
            }
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Gutter.sm)) {
            NameField(name) { name = it }
            NumberField(
                value = customDuration,
                onValueChange = { customDuration = it },
                label = stringResource(R.string.field_custom_duration),
                placeholder = stringResource(R.string.field_custom_duration_placeholder, defaultRoundSeconds),
                isLast = true,
            )
        }
    }
}

@Composable
fun WeightExerciseDialog(
    title: String,
    initialName: String = "",
    initialSets: Int = 3,
    initialReps: Int = 10,
    onDismiss: () -> Unit,
    onConfirm: (name: String, sets: Int, reps: Int) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var sets by remember { mutableStateOf(initialSets.toString()) }
    var reps by remember { mutableStateOf(initialReps.toString()) }

    GymDialog(
        title = title,
        confirmLabel = stringResource(R.string.action_save),
        onDismiss = onDismiss,
        confirmEnabled = name.isNotBlank(),
        onConfirm = {
            val s = sets.trim().toIntOrNull()
            val r = reps.trim().toIntOrNull()
            if (name.isNotBlank() && s != null && s > 0 && r != null && r > 0) {
                onConfirm(name.trim(), s, r)
            }
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Gutter.sm)) {
            NameField(name) { name = it }
            NumberField(sets, { sets = it }, stringResource(R.string.field_sets), isLast = false)
            NumberField(reps, { reps = it }, stringResource(R.string.field_reps), isLast = true)
        }
    }
}

@Composable
fun ImportDaysDialog(
    hint: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var value by remember { mutableStateOf("") }
    GymDialog(
        title = stringResource(R.string.dialog_import_days),
        confirmLabel = stringResource(R.string.action_import),
        onDismiss = onDismiss,
        onConfirm = { if (value.isNotBlank()) onConfirm(value) },
        confirmEnabled = value.isNotBlank(),
    ) {
        Column {
            Text(hint, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Gutter.sm),
                shape = MaterialTheme.shapes.medium,
                textStyle = com.gymhelper.app.ui.theme.GymTheme.mono.medium,
                minLines = 6,
                maxLines = 12,
            )
        }
    }
}
