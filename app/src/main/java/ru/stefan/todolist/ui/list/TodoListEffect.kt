package ru.stefan.todolist.ui.list

import java.util.UUID

sealed interface TodoListEffect {

    data class Refresh(val requestId: Long) : TodoListEffect

    data class Save(val item: TodoListItem) : TodoListEffect

    data class Delete(val uid: UUID) : TodoListEffect

    data class Restore(val index: Int, val item: TodoListItem) : TodoListEffect
}

data class TodoListUpdate(
    val state: TodoListState,
    val effects: List<TodoListEffect> = emptyList(),
)
