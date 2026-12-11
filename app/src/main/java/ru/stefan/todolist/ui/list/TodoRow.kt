package ru.stefan.todolist.ui.list

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxDefaults
import androidx.compose.material3.SwipeToDismissBoxState
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import ru.stefan.todolist.R
import ru.stefan.todolist.domain.model.Importance
import ru.stefan.todolist.domain.model.TodoItem
import ru.stefan.todolist.ui.components.AppIcons
import ru.stefan.todolist.ui.components.DONE_ALPHA
import ru.stefan.todolist.ui.theme.ToDosTheme
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun TodoRow(
    item: TodoItem,
    onClick: () -> Unit,
    onDoneChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick)
            .padding(start = 4.dp, end = 16.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Checkbox(checked = item.isDone, onCheckedChange = onDoneChange)
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(top = 12.dp, bottom = 8.dp)
                .alpha(if (item.isDone) DONE_ALPHA else 1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            TodoText(item)
            item.deadline?.let { deadline ->
                val locale = LocalConfiguration.current.locales[0]
                val formatter = remember(locale) {
                    DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
                }
                Text(
                    text = stringResource(R.string.list_deadline, deadline.format(formatter)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        ColorDot(
            color = Color(item.color.toArgb()),
            modifier = Modifier.padding(top = 16.dp),
        )
    }
}

@Composable
private fun TodoText(item: TodoItem) {
    val marker = when (item.importance) {
        Importance.HIGH -> "‼ " to MaterialTheme.colorScheme.error
        Importance.LOW -> "↓ " to MaterialTheme.colorScheme.onSurfaceVariant
        Importance.NORMAL -> null
    }
    val text = buildAnnotatedString {
        marker?.let { (symbol, color) ->
            withStyle(SpanStyle(color = color, fontWeight = FontWeight.Bold)) { append(symbol) }
        }
        append(item.text)
    }
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge,
        textDecoration = if (item.isDone) TextDecoration.LineThrough else null,
    )
}

@Composable
private fun ColorDot(color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(16.dp)
            .background(color, CircleShape)
            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
    )
}

@Composable
fun SwipeToDeleteBox(
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val positionalThreshold = SwipeToDismissBoxDefaults.positionalThreshold
    val state = remember { SwipeToDismissBoxState(SwipeToDismissBoxValue.Settled, positionalThreshold) }
    val scope = rememberCoroutineScope()
    val deleteLabel = stringResource(R.string.list_delete)

    SwipeToDismissBox(
        state = state,
        enableDismissFromStartToEnd = false,
        modifier = modifier.semantics {
            customActions = listOf(CustomAccessibilityAction(deleteLabel) { onDelete(); true })
        },
        backgroundContent = {
            DeleteBackground(
                isOpen = state.settledValue == SwipeToDismissBoxValue.EndToStart,
                onDelete = onDelete,
                onCancel = { scope.launch { state.reset() } },
            )
        },
    ) {
        content()
    }
}

@Composable
private fun DeleteBackground(isOpen: Boolean, onDelete: () -> Unit, onCancel: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.errorContainer)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isOpen) {
            TextButton(onClick = onCancel) {
                Text(stringResource(R.string.dialog_cancel), color = MaterialTheme.colorScheme.onErrorContainer)
            }
        }
        Spacer(Modifier.weight(1f))
        Button(
            onClick = onDelete,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError,
            ),
        ) {
            Icon(AppIcons.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.list_delete))
        }
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun TodoRowsPreview() {
    ToDosTheme(dynamicColor = false) {
        Column {
            previewItems.forEach { TodoRow(it, onClick = {}, onDoneChange = {}) }
        }
    }
}

@Preview(name = "Сдвинута свайпом", showBackground = true, widthDp = 360, heightDp = 56)
@Composable
private fun DeleteBackgroundPreview() {
    ToDosTheme(dynamicColor = false) {
        DeleteBackground(isOpen = true, onDelete = {}, onCancel = {})
    }
}
