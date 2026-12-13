package ru.stefan.todolist.ui.list

import java.util.UUID

interface TodoListService {

    suspend fun load(requestId: Long): TodoListAction

    suspend fun save(requestId: Long, item: TodoListItem): TodoListAction

    suspend fun delete(requestId: Long, uid: UUID): TodoListAction

    suspend fun restore(requestId: Long, index: Int, item: TodoListItem): TodoListAction
}
