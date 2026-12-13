package ru.stefan.todolist.ui.list

import java.util.UUID

sealed interface TodoListAction {

    data object Refresh : TodoListAction

    data class ToggleDone(val uid: UUID, val isDone: Boolean) : TodoListAction

    data class Save(val item: TodoListItem) : TodoListAction

    data class Delete(val uid: UUID) : TodoListAction

    data object UndoDelete : TodoListAction

    data class UndoDismissed(val uid: UUID) : TodoListAction

    data object ErrorShown : TodoListAction

    data class ItemsLoaded(val requestId: Long, val items: List<TodoListItem>) : TodoListAction

    data class RequestFailed(val requestId: Long, val error: TodoListError) : TodoListAction
}
