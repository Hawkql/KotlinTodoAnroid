package ru.stefan.todolist.ui.list

import ru.stefan.todolist.ui.list.TodoListAction.CommandFailed
import ru.stefan.todolist.ui.list.TodoListAction.Delete
import ru.stefan.todolist.ui.list.TodoListAction.ErrorShown
import ru.stefan.todolist.ui.list.TodoListAction.ItemsChanged
import ru.stefan.todolist.ui.list.TodoListAction.LoadFailed
import ru.stefan.todolist.ui.list.TodoListAction.Refresh
import ru.stefan.todolist.ui.list.TodoListAction.RefreshFailed
import ru.stefan.todolist.ui.list.TodoListAction.RefreshFinished
import ru.stefan.todolist.ui.list.TodoListAction.ToggleDone
import ru.stefan.todolist.ui.list.TodoListAction.UndoDelete
import ru.stefan.todolist.ui.list.TodoListAction.UndoDismissed

typealias TodoListReduce = (TodoListState, TodoListAction) -> TodoListUpdate

object TodoListReducer {

    fun reduce(state: TodoListState, action: TodoListAction): TodoListUpdate = when (action) {
        is Refresh -> {
            val id = state.lastRefreshId + 1
            TodoListUpdate(
                state.copy(isLoading = true, lastRefreshId = id),
                listOf(TodoListEffect.Refresh(id)),
            )
        }

        is ToggleDone -> {
            val item = state.items.find { it.uid == action.uid }
            if (item == null || item.isDone == action.isDone) {
                TodoListUpdate(state)
            } else {
                TodoListUpdate(state, listOf(TodoListEffect.Save(item.copy(isDone = action.isDone))))
            }
        }

        is Delete -> {
            val index = state.items.indexOfFirst { it.uid == action.uid }
            if (index < 0) {
                TodoListUpdate(state)
            } else {
                TodoListUpdate(
                    state.copy(lastDeleted = DeletedItem(state.items[index], index)),
                    listOf(TodoListEffect.Delete(action.uid)),
                )
            }
        }

        is UndoDelete -> {
            val deleted = state.lastDeleted
            if (deleted == null) {
                TodoListUpdate(state)
            } else {
                TodoListUpdate(
                    state.copy(lastDeleted = null),
                    listOf(TodoListEffect.Restore(deleted.index, deleted.item)),
                )
            }
        }

        is UndoDismissed -> TodoListUpdate(
            if (state.lastDeleted?.item?.uid == action.uid) state.copy(lastDeleted = null) else state,
        )

        is ErrorShown -> TodoListUpdate(state.copy(error = null))

        is ItemsChanged -> TodoListUpdate(state.copy(items = action.items))

        is RefreshFinished -> TodoListUpdate(
            if (action.requestId < state.lastRefreshId) state else state.copy(isLoading = false),
        )

        is RefreshFailed -> TodoListUpdate(
            if (action.requestId < state.lastRefreshId) {
                state
            } else {
                state.copy(isLoading = false, error = TodoListError.LOAD)
            },
        )

        is LoadFailed -> TodoListUpdate(state.copy(isLoading = false, error = TodoListError.LOAD))

        is CommandFailed -> TodoListUpdate(state.copy(error = TodoListError.SAVE))
    }
}
