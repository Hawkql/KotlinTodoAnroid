package ru.stefan.todolist.ui.list

import java.util.UUID

sealed interface TodoListAction {

    data object Refresh : TodoListAction

    data class ToggleDone(val uid: UUID, val isDone: Boolean) : TodoListAction

    data class Delete(val uid: UUID) : TodoListAction

    data object UndoDelete : TodoListAction

    data class UndoDismissed(val uid: UUID) : TodoListAction

    data object ErrorShown : TodoListAction

    data class ItemsChanged(val items: List<TodoListItem>) : TodoListAction

    data class RefreshFinished(val requestId: Long) : TodoListAction

    data class RefreshFailed(val requestId: Long) : TodoListAction

    data object LoadFailed : TodoListAction

    data object CommandFailed : TodoListAction
}
