package ru.stefan.todolist.data.remote

import ru.stefan.todolist.domain.model.TodoItem
import java.util.UUID

interface TodoRemoteDataSource {

    suspend fun fetchAll(): List<TodoItem>

    suspend fun create(item: TodoItem)

    suspend fun update(item: TodoItem)

    suspend fun delete(uid: UUID)
}
