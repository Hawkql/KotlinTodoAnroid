package ru.stefan.todolist.data.local

import kotlinx.coroutines.flow.Flow
import ru.stefan.todolist.domain.model.TodoItem
import java.util.UUID

interface TodoCache {

    fun observeAll(): Flow<List<TodoItem>>

    suspend fun loadAll(): List<TodoItem>

    suspend fun saveAll(items: List<TodoItem>)

    suspend fun get(uid: UUID): TodoItem?

    suspend fun put(item: TodoItem)

    suspend fun insert(index: Int, item: TodoItem)

    suspend fun delete(uid: UUID): Boolean
}
