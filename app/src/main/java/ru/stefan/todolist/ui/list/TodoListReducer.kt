package ru.stefan.todolist.ui.list

import ru.stefan.todolist.ui.list.TodoListAction.Delete
import ru.stefan.todolist.ui.list.TodoListAction.ErrorShown
import ru.stefan.todolist.ui.list.TodoListAction.ItemsLoaded
import ru.stefan.todolist.ui.list.TodoListAction.Refresh
import ru.stefan.todolist.ui.list.TodoListAction.RequestFailed
import ru.stefan.todolist.ui.list.TodoListAction.Save
import ru.stefan.todolist.ui.list.TodoListAction.ToggleDone
import ru.stefan.todolist.ui.list.TodoListAction.UndoDelete
import ru.stefan.todolist.ui.list.TodoListAction.UndoDismissed

typealias TodoListReduce = (TodoListState, TodoListAction) -> TodoListUpdate

object TodoListReducer {

    fun reduce(state: TodoListState, action: TodoListAction): TodoListUpdate = when (action) {
        is Refresh -> withRequest(state.copy(isLoading = true)) { id -> TodoListEffect.Load(id) }

        is ToggleDone -> {
            val item = state.items.find { it.uid == action.uid }
            if (item == null || item.isDone == action.isDone) {
                TodoListUpdate(state)
            } else {
                val updated = item.copy(isDone = action.isDone)
                withRequest(state.copy(items = state.items.replace(updated))) { id -> TodoListEffect.Save(id, updated) }
            }
        }

        is Save -> {
            val exists = state.items.any { it.uid == action.item.uid }
            val items = if (exists) state.items.replace(action.item) else state.items + action.item
            withRequest(state.copy(items = items)) { id -> TodoListEffect.Save(id, action.item) }
        }

        is Delete -> {
            val index = state.items.indexOfFirst { it.uid == action.uid }
            if (index < 0) {
                TodoListUpdate(state)
            } else {
                val item = state.items[index]
                withRequest(
                    state.copy(
                        items = state.items - item,
                        lastDeleted = DeletedItem(item, index),
                    ),
                ) { id -> TodoListEffect.Delete(id, item.uid) }
            }
        }

        is UndoDelete -> {
            val deleted = state.lastDeleted
            if (deleted == null) {
                TodoListUpdate(state)
            } else {
                val index = deleted.index.coerceAtMost(state.items.size)
                val items = state.items.toMutableList().apply { add(index, deleted.item) }
                withRequest(state.copy(items = items, lastDeleted = null)) { id ->
                    TodoListEffect.Restore(id, index, deleted.item)
                }
            }
        }

        is UndoDismissed -> TodoListUpdate(
            if (state.lastDeleted?.item?.uid == action.uid) state.copy(lastDeleted = null) else state,
        )

        is ErrorShown -> TodoListUpdate(state.copy(error = null))

        is ItemsLoaded -> TodoListUpdate(
            if (action.requestId < state.lastRequestId) {
                state
            } else {
                state.copy(items = action.items, isLoading = false)
            },
        )

        is RequestFailed -> if (action.requestId < state.lastRequestId) {
            TodoListUpdate(state)
        } else {
            when (action.error) {
                TodoListError.SAVE ->
                    withRequest(state.copy(error = action.error, isLoading = true)) { id -> TodoListEffect.Load(id) }
                TodoListError.LOAD -> TodoListUpdate(state.copy(error = action.error, isLoading = false))
            }
        }
    }

    private fun withRequest(state: TodoListState, effect: (Long) -> TodoListEffect): TodoListUpdate {
        val id = state.lastRequestId + 1
        return TodoListUpdate(state.copy(lastRequestId = id), listOf(effect(id)))
    }

    private fun List<TodoListItem>.replace(item: TodoListItem): List<TodoListItem> =
        map { if (it.uid == item.uid) item else it }
}
