package ru.stefan.todolist.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.slf4j.LoggerFactory
import ru.stefan.todolist.data.local.FileStorage
import ru.stefan.todolist.domain.model.TodoItem

class TodoStore(private val storage: FileStorage) {

    private val log = LoggerFactory.getLogger(TodoStore::class.java)

    var items: List<TodoItem> by mutableStateOf(storage.items)
        private set

    fun save(item: TodoItem) {
        log.info("save: {} importance={} done={}", item.uid, item.importance, item.isDone)
        storage.add(item)
        commit()
    }

    fun delete(item: TodoItem) {
        log.info("delete: {}", item.uid)
        if (storage.remove(item.uid)) commit()
    }

    fun restore(index: Int, item: TodoItem) {
        log.info("restore: {} at {}", item.uid, index)
        storage.insert(index, item)
        commit()
    }

    private fun commit() {
        storage.save()
        items = storage.items
    }
}
