package ru.stefan.todolist.data.repository

import kotlinx.coroutines.flow.Flow
import ru.stefan.todolist.domain.model.TodoItem
import java.util.UUID

interface TodoRepository {

    fun observeTodos(): Flow<List<TodoItem>>

    suspend fun getTodo(uid: UUID): TodoItem?

    suspend fun save(item: TodoItem)

    suspend fun restore(index: Int, item: TodoItem)

    suspend fun delete(uid: UUID)

    suspend fun refreshFromBackend()
}
