package ru.stefan.todolist.ui.list

import android.graphics.Color
import ru.stefan.todolist.domain.model.Importance
import ru.stefan.todolist.domain.model.TodoItem
import java.time.LocalDateTime
import java.util.UUID

data class TodoListItem(
    val uid: UUID,
    val text: String,
    val importance: Importance,
    val colorArgb: Int,
    val deadline: LocalDateTime?,
    val isDone: Boolean,
)

fun TodoItem.toListItem(): TodoListItem = TodoListItem(
    uid = uid,
    text = text,
    importance = importance,
    colorArgb = color.toArgb(),
    deadline = deadline,
    isDone = isDone,
)

fun TodoListItem.toTodoItem(): TodoItem = TodoItem(
    text = text,
    importance = importance,
    uid = uid,
    color = Color.valueOf(colorArgb),
    deadline = deadline,
    isDone = isDone,
)
