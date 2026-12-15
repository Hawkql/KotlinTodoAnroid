package ru.stefan.todolist.data.local

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import ru.stefan.todolist.domain.model.TodoItem
import java.io.IOException
import java.util.UUID

class TodoCache(
    private val storage: FileStorage,
    private val ioDispatcher: CoroutineDispatcher,
) {
    private val mutex = Mutex()
    private var loaded = false

    suspend fun loadAll(): List<TodoItem> = locked { storage.items }

    suspend fun saveAll(items: List<TodoItem>) = locked {
        storage.items.forEach { storage.remove(it.uid) }
        items.forEach(storage::add)
        persist()
    }

    suspend fun get(uid: UUID): TodoItem? = locked { storage.items.find { it.uid == uid } }

    suspend fun put(item: TodoItem) = locked {
        storage.add(item)
        persist()
    }

    suspend fun insert(index: Int, item: TodoItem) = locked {
        storage.insert(index, item)
        persist()
    }

    suspend fun delete(uid: UUID): Boolean = locked {
        storage.remove(uid).also { removed -> if (removed) persist() }
    }

    private suspend fun <T> locked(block: () -> T): T = withContext(ioDispatcher) {
        mutex.withLock {
            if (!loaded) {
                storage.load()
                loaded = true
            }
            block()
        }
    }

    private fun persist() {
        if (!storage.save()) throw IOException("Не удалось записать кэш дел")
    }
}
