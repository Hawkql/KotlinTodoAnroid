package ru.stefan.todolist.ui.edit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import ru.stefan.todolist.domain.model.TodoItem

private val DefaultCustomColor = Color(0xFF00897B)

@Composable
fun EditTodoRoute(
    initialState: EditTodoState,
    onDraftChange: (EditTodoState) -> Unit,
    pickedColorArgb: Int?,
    onPickedColorConsumed: () -> Unit,
    onOpenColorPicker: (initialColor: Color) -> Unit,
    onSave: (TodoItem) -> Unit,
    onBack: () -> Unit,
) {
    var state by rememberSaveable(stateSaver = EditTodoState.Saver) { mutableStateOf(initialState) }
    var customColorArgb by rememberSaveable {
        mutableStateOf(initialState.colorArgb.takeIf { argb -> PresetColors.none { it.toArgb() == argb } })
    }

    fun update(newState: EditTodoState) {
        state = newState
        onDraftChange(newState)
    }

    LaunchedEffect(pickedColorArgb) {
        if (pickedColorArgb != null) {
            customColorArgb = pickedColorArgb
            update(state.copy(colorArgb = pickedColorArgb))
            onPickedColorConsumed()
        }
    }

    EditTodoScreen(
        state = state,
        onStateChange = { update(it) },
        customColor = customColorArgb?.let { Color(it) },
        onOpenColorPicker = { onOpenColorPicker(Color(customColorArgb ?: DefaultCustomColor.toArgb())) },
        onSave = { onSave(state.toItem()) },
        onBack = onBack,
    )
}
