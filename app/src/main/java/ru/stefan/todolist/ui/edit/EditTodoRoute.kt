package ru.stefan.todolist.ui.edit

import androidx.activity.compose.BackHandler
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.launch
import ru.stefan.todolist.R
import ru.stefan.todolist.domain.model.TodoItem
import ru.stefan.todolist.ui.colorpicker.ColorPickerScreen

private val DefaultCustomColor = Color(0xFF00897B)

@Composable
fun EditTodoRoute(
    initialState: EditTodoState,
    onSave: (TodoItem) -> Unit,
) {
    var state by rememberSaveable(stateSaver = EditTodoState.Saver) { mutableStateOf(initialState) }
    var customColorArgb by rememberSaveable {
        mutableStateOf(initialState.colorArgb.takeIf { argb -> PresetColors.none { it.toArgb() == argb } })
    }
    var colorPickerOpen by rememberSaveable { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val savedMessage = stringResource(R.string.edit_saved)

    if (colorPickerOpen) {
        BackHandler { colorPickerOpen = false }
        ColorPickerScreen(
            initialColor = Color(customColorArgb ?: DefaultCustomColor.toArgb()),
            onDone = { color ->
                customColorArgb = color.toArgb()
                state = state.copy(colorArgb = color.toArgb())
                colorPickerOpen = false
            },
            onCancel = { colorPickerOpen = false },
        )
    } else {
        EditTodoScreen(
            state = state,
            onStateChange = { state = it },
            customColor = customColorArgb?.let { Color(it) },
            onOpenColorPicker = { colorPickerOpen = true },
            onSave = {
                onSave(state.toItem())
                scope.launch { snackbarHostState.showSnackbar(savedMessage) }
            },
            snackbarHostState = snackbarHostState,
        )
    }
}
