package ru.stefan.todolist.ui.list

import kotlinx.coroutines.flow.Flow
import java.util.UUID

interface TodoListService {

    fun observeItems(): Flow<TodoListAction>

    suspend fun refresh(requestId: Long): TodoListAction

    suspend fun save(item: TodoListItem): TodoListAction?

    suspend fun delete(uid: UUID): TodoListAction?

    suspend fun restore(index: Int, item: TodoListItem): TodoListAction?
}
