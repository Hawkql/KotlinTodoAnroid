package ru.stefan.todolist.ui.edit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ru.stefan.todolist.R
import ru.stefan.todolist.domain.model.Importance
import ru.stefan.todolist.ui.theme.ToDosTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun TodoTextField(
    text: String,
    onTextChange: (String) -> Unit,
    isDone: Boolean,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = text,
        onValueChange = onTextChange,
        label = { Text(stringResource(R.string.edit_text_label)) },
        minLines = 3,
        textStyle = MaterialTheme.typography.bodyLarge.copy(
            textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
        ),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
fun DeadlineSection(
    deadline: LocalDate?,
    onDeadlineChange: (LocalDate?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showDialog by rememberSaveable { mutableStateOf(false) }
    val locale = LocalConfiguration.current.locales[0]
    val formatter = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale) }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = if (deadline == null) {
                stringResource(R.string.edit_deadline_none)
            } else {
                stringResource(R.string.edit_deadline_value, deadline.format(formatter))
            },
            style = MaterialTheme.typography.titleMedium,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { showDialog = true }) {
                Text(stringResource(R.string.edit_deadline_pick))
            }
            if (deadline != null) {
                TextButton(onClick = { onDeadlineChange(null) }) {
                    Text(stringResource(R.string.edit_deadline_clear))
                }
            }
        }
    }

    if (showDialog) {
        DeadlineDatePickerDialog(
            initial = deadline,
            onConfirm = {
                onDeadlineChange(it)
                showDialog = false
            },
            onDismiss = { showDialog = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeadlineDatePickerDialog(
    initial: LocalDate?,
    onConfirm: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
    today: LocalDate = LocalDate.now(),
) {
    val state = rememberDatePickerState(
        initialSelectedDateMillis = (initial ?: today).toUtcMillis(),
        selectableDates = remember(today) { FromDate(today) },
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = { state.selectedDateMillis?.let { onConfirm(it.toLocalDate()) } },
                enabled = state.selectedDateMillis != null,
            ) { Text(stringResource(R.string.dialog_ok)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.dialog_cancel)) }
        },
    ) {
        DatePicker(state = state)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
private class FromDate(private val first: LocalDate) : SelectableDates {
    override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis >= first.toUtcMillis()

    override fun isSelectableYear(year: Int): Boolean = year >= first.year
}

internal fun LocalDate.toUtcMillis(): Long = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

internal fun Long.toLocalDate(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()

@Composable
fun DoneRow(
    isDone: Boolean,
    onDoneChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .toggleable(value = isDone, role = Role.Checkbox, onValueChange = onDoneChange)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = isDone, onCheckedChange = null)
        Text(
            text = stringResource(R.string.edit_done),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(start = 12.dp),
        )
    }
}

@Composable
fun ImportanceSelector(
    importance: Importance,
    onImportanceChange: (Importance) -> Unit,
    modifier: Modifier = Modifier,
) {
    val options = Importance.entries
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.edit_importance_title), style = MaterialTheme.typography.titleMedium)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            options.forEachIndexed { index, option ->
                SegmentedButton(
                    selected = option == importance,
                    onClick = { onImportanceChange(option) },
                    shape = SegmentedButtonDefaults.itemShape(index, options.size),
                ) {
                    Text(
                        text = stringResource(option.labelRes),
                        color = if (option == Importance.HIGH) MaterialTheme.colorScheme.error else Color.Unspecified,
                    )
                }
            }
        }
    }
}

private val Importance.labelRes: Int
    get() = when (this) {
        Importance.LOW -> R.string.importance_low
        Importance.NORMAL -> R.string.importance_normal
        Importance.HIGH -> R.string.importance_high
    }

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun TodoTextFieldPreview() {
    ToDosTheme(dynamicColor = false) {
        TodoTextField(
            text = "Очень длинный текст дела, который не помещается в одну строку и поэтому поле растёт вниз",
            onTextChange = {},
            isDone = false,
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun TodoTextFieldEmptyPreview() {
    ToDosTheme(dynamicColor = false) {
        TodoTextField(text = "", onTextChange = {}, isDone = false, modifier = Modifier.padding(16.dp))
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun DeadlineSectionPreview() {
    ToDosTheme(dynamicColor = false) {
        DeadlineSection(deadline = LocalDate.of(2026, 12, 31), onDeadlineChange = {}, modifier = Modifier.padding(16.dp))
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun DoneRowPreview() {
    ToDosTheme(dynamicColor = false) {
        DoneRow(isDone = true, onDoneChange = {}, modifier = Modifier.padding(16.dp))
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun ImportanceSelectorPreview() {
    ToDosTheme(dynamicColor = false) {
        ImportanceSelector(importance = Importance.HIGH, onImportanceChange = {}, modifier = Modifier.padding(16.dp))
    }
}
