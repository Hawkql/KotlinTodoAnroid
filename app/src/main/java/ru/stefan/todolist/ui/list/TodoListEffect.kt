package ru.stefan.todolist.ui.list

import java.util.UUID

sealed interface TodoListEffect {
    val requestId: Long

    data class Load(override val requestId: Long) : TodoListEffect

    data class Save(override val requestId: Long, val item: TodoListItem) : TodoListEffect

    data class Delete(override val requestId: Long, val uid: UUID) : TodoListEffect

    data class Restore(override val requestId: Long, val index: Int, val item: TodoListItem) : TodoListEffect
}

data class TodoListUpdate(
    val state: TodoListState,
    val effects: List<TodoListEffect> = emptyList(),
)
