package ru.stefan.todolist.ui.list

data class TodoListState(
    val items: List<TodoListItem> = emptyList(),
    val isLoading: Boolean = false,
    val error: TodoListError? = null,
    val lastDeleted: DeletedItem? = null,
    val lastRefreshId: Long = 0,
)

data class DeletedItem(val item: TodoListItem, val index: Int)

enum class TodoListError { LOAD, SAVE }
