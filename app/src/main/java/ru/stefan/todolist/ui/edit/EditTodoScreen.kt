package ru.stefan.todolist.ui.edit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ru.stefan.todolist.R
import ru.stefan.todolist.domain.model.Importance
import ru.stefan.todolist.ui.components.AppIcons
import ru.stefan.todolist.ui.components.DONE_ALPHA
import ru.stefan.todolist.ui.theme.ToDosTheme
import java.time.LocalDate

private val WideLayoutMinWidth = 600.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditTodoScreen(
    state: EditTodoState,
    onStateChange: (EditTodoState) -> Unit,
    customColor: Color?,
    onOpenColorPicker: () -> Unit,
    onSave: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.edit_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(AppIcons.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    TextButton(onClick = onSave, enabled = state.canSave) {
                        Text(stringResource(R.string.edit_save))
                    }
                },
            )
        },
    ) { innerPadding ->
        EditTodoContent(
            state = state,
            onStateChange = onStateChange,
            customColor = customColor,
            onOpenColorPicker = onOpenColorPicker,
            contentPadding = innerPadding,
        )
    }
}

@Composable
fun EditTodoContent(
    state: EditTodoState,
    onStateChange: (EditTodoState) -> Unit,
    customColor: Color?,
    onOpenColorPicker: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val fade = Modifier.alpha(if (state.isDone) DONE_ALPHA else 1f)

    val textField: @Composable (Modifier) -> Unit = { m ->
        TodoTextField(
            text = state.text,
            onTextChange = { onStateChange(state.copy(text = it)) },
            isDone = state.isDone,
            modifier = m.then(fade),
        )
    }
    val options: @Composable () -> Unit = {
        DeadlineSection(
            deadline = state.deadline,
            onDeadlineChange = { onStateChange(state.copy(deadline = it)) },
            modifier = fade,
        )
        HorizontalDivider()
        DoneRow(isDone = state.isDone, onDoneChange = { onStateChange(state.copy(isDone = it)) })
        HorizontalDivider()
        ColorSection(
            selected = Color(state.colorArgb),
            customColor = customColor,
            onColorSelected = { onStateChange(state.copy(colorArgb = it.toArgb())) },
            onOpenColorPicker = onOpenColorPicker,
            modifier = fade,
        )
        HorizontalDivider()
        ImportanceSelector(
            importance = state.importance,
            onImportanceChange = { onStateChange(state.copy(importance = it)) },
            modifier = fade,
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding)
            .consumeWindowInsets(contentPadding)
            .imePadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        if (maxWidth >= WideLayoutMinWidth) {
            Row(
                modifier = Modifier
                    .widthIn(max = 1000.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(32.dp),
            ) {
                ScrollColumn(Modifier.weight(1f)) { textField(Modifier) }
                ScrollColumn(Modifier.weight(1f)) { options() }
            }
        } else {
            ScrollColumn(
                Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                textField(Modifier)
                options()
            }
        }
    }
}

@Composable
private fun ScrollColumn(modifier: Modifier, content: @Composable () -> Unit) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        content()
    }
}

private val previewState = EditTodoState(
    text = "Купить продукты на неделю: молоко, хлеб, сыр, овощи и что-нибудь к чаю",
    importance = Importance.HIGH,
    colorArgb = PresetColors[3].toArgb(),
    deadline = LocalDate.of(2026, 12, 31),
)

@Composable
private fun PreviewScreen(state: EditTodoState) {
    ToDosTheme(dynamicColor = false) {
        EditTodoScreen(
            state = state,
            onStateChange = {},
            customColor = null,
            onOpenColorPicker = {},
            onSave = {},
            onBack = {},
        )
    }
}

@Preview(name = "Телефон", showSystemUi = true, device = "spec:width=411dp,height=891dp")
@Composable
private fun EditTodoScreenPhonePreview() = PreviewScreen(previewState)

@Preview(name = "Пустое дело", showSystemUi = true, device = "spec:width=411dp,height=891dp")
@Composable
private fun EditTodoScreenEmptyPreview() = PreviewScreen(EditTodoState())

@Preview(name = "Сделано — сереет", showSystemUi = true, device = "spec:width=411dp,height=891dp")
@Composable
private fun EditTodoScreenDonePreview() = PreviewScreen(previewState.copy(isDone = true))

@Preview(name = "Альбомная", showSystemUi = true, device = "spec:width=891dp,height=411dp")
@Composable
private fun EditTodoScreenLandscapePreview() = PreviewScreen(previewState)

@Preview(name = "Планшет", showSystemUi = true, device = "spec:width=1280dp,height=800dp,dpi=240")
@Composable
private fun EditTodoScreenTabletPreview() = PreviewScreen(previewState)
