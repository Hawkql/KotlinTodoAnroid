package ru.stefan.todolist.data.repository

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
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
    private val outbox = Channel<BackendCall>(Channel.UNLIMITED)

    init {
        externalScope.launch {
            for (call in outbox) send(call)
        }
    }

    override fun observeTodos(): Flow<List<TodoItem>> =
        todos.onStart { ensureLoaded() }.filterNotNull()

    override suspend fun getTodo(uid: UUID): TodoItem? = cache.get(uid)

    override suspend fun save(item: TodoItem) {
        val isNew = cache.get(item.uid) == null
        cache.put(item)
        publish()
        if (isNew) {
            sendToBackend("create ${item.uid}") { remote.create(item) }
        } else {
            sendToBackend("update ${item.uid}") { remote.update(item) }
        }
    }

    override suspend fun restore(index: Int, item: TodoItem) {
        cache.insert(index, item)
        publish()
        sendToBackend("create ${item.uid}") { remote.create(item) }
    }

    override suspend fun delete(uid: UUID) {
        if (cache.delete(uid)) {
            publish()
            sendToBackend("delete $uid") { remote.delete(uid) }
        }
    }

    override suspend fun refreshFromBackend() {
        cache.saveAll(remote.fetchAll())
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
        outbox.trySend(BackendCall(what, call))
    }

    private suspend fun send(call: BackendCall) {
        try {
            call.run()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            log.error("backend call failed: {}", call.what, e)
        }
    }

    private class BackendCall(val what: String, val run: suspend () -> Unit)
}
