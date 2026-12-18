package ru.stefan.todolist.data.repository

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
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

    private val outbox = Channel<BackendCall>(Channel.UNLIMITED)

    init {
        externalScope.launch {
            for (call in outbox) send(call)
        }
    }

    override fun observeTodos(): Flow<List<TodoItem>> = cache.observeAll()

    override suspend fun getTodo(uid: UUID): TodoItem? = cache.get(uid)

    override suspend fun save(item: TodoItem) {
        val isNew = cache.get(item.uid) == null
        cache.put(item)
        if (isNew) {
            sendToBackend("create ${item.uid}") { remote.create(item) }
        } else {
            sendToBackend("update ${item.uid}") { remote.update(item) }
        }
    }

    override suspend fun restore(index: Int, item: TodoItem) {
        cache.insert(index, item)
        sendToBackend("create ${item.uid}") { remote.create(item) }
    }

    override suspend fun delete(uid: UUID) {
        if (cache.delete(uid)) {
            sendToBackend("delete $uid") { remote.delete(uid) }
        }
    }

    override suspend fun refreshFromBackend() {
        cache.saveAll(remote.fetchAll())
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
