package ru.stefan.todolist.data.local

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import ru.stefan.todolist.data.local.db.TodoDao
import ru.stefan.todolist.data.local.db.toEntity
import ru.stefan.todolist.data.local.db.toTodoItem
import ru.stefan.todolist.domain.model.TodoItem
import java.util.UUID

class RoomTodoCache(private val dao: TodoDao) : TodoCache {

    override fun observeAll(): Flow<List<TodoItem>> =
        dao.observeAll()
            .map { entities -> entities.map { it.toTodoItem() } }
            .distinctUntilChanged()

    override suspend fun loadAll(): List<TodoItem> = dao.getAll().map { it.toTodoItem() }

    override suspend fun saveAll(items: List<TodoItem>) =
        dao.replaceAll(items.mapIndexed { index, item -> item.toEntity(position = index) })

    override suspend fun get(uid: UUID): TodoItem? = dao.get(uid.toString())?.toTodoItem()

    override suspend fun put(item: TodoItem) = dao.save(item.toEntity(position = 0))

    override suspend fun insert(index: Int, item: TodoItem) = dao.insertAt(index, item.toEntity(position = 0))

    override suspend fun delete(uid: UUID): Boolean = dao.delete(uid.toString()) > 0
}
