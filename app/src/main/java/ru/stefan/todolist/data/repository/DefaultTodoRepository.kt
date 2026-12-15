package ru.stefan.todolist.data.repository

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.slf4j.Logger
import ru.stefan.todolist.data.local.TodoCache
import ru.stefan.todolist.data.remote.TodoRemoteDataSource
import ru.stefan.todolist.domain.model.TodoItem
import java.util.UUID
import kotlin.coroutines.cancellation.CancellationException

class DefaultTodoRepository(
    private val cache: TodoCache,
    private val remote: TodoRemoteDataSource,
    private val externalScope: CoroutineScope,
    private val log: Logger,
) : TodoRepository {

    private val todos = MutableStateFlow<List<TodoItem>?>(null)
    private val loadMutex = Mutex()

    override fun observeTodos(): Flow<List<TodoItem>> =
        todos.onStart { ensureLoaded() }.filterNotNull()

    override suspend fun getTodo(uid: UUID): TodoItem? = cache.get(uid)

    override suspend fun save(item: TodoItem) {
        cache.put(item)
        publish()
        sendToBackend("upload ${item.uid}") { remote.upload(item) }
    }

    override suspend fun restore(index: Int, item: TodoItem) {
        cache.insert(index, item)
        publish()
        sendToBackend("upload ${item.uid}") { remote.upload(item) }
    }

    override suspend fun delete(uid: UUID) {
        if (cache.delete(uid)) {
            publish()
            sendToBackend("delete $uid") { remote.delete(uid) }
        }
    }

    override suspend fun refreshFromBackend() {
        val remoteItems = remote.fetchAll()
        if (remoteItems.isNotEmpty()) {
            val merged = (cache.loadAll() + remoteItems).associateBy { it.uid }.values.toList()
            cache.saveAll(merged)
        }
        publish()
    }

    private suspend fun ensureLoaded() {
        if (todos.value != null) return
        loadMutex.withLock {
            if (todos.value == null) todos.value = cache.loadAll()
        }
    }

    private suspend fun publish() {
        todos.value = cache.loadAll()
    }

    private fun sendToBackend(what: String, call: suspend () -> Unit) {
        externalScope.launch {
            try {
                call()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                log.error("backend call failed: {}", what, e)
            }
        }
    }
}
