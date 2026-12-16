package ru.stefan.todolist.data.remote

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.slf4j.Logger
import retrofit2.HttpException
import ru.stefan.todolist.data.remote.api.ObjectResponse
import ru.stefan.todolist.data.remote.api.TodoApi
import ru.stefan.todolist.domain.model.TodoItem
import java.util.UUID

class NetworkTodoRemoteDataSource(
    private val api: TodoApi,
    private val mapper: StorageObjectMapper,
    private val log: Logger,
) : TodoRemoteDataSource {

    private val mutex = Mutex()
    private var revision: Long? = null

    override suspend fun fetchAll(): List<TodoItem> = mutex.withLock {
        val response = api.getAll()
        revision = response.revision
        val items = response.objects.mapNotNull { obj ->
            mapper.toTodoItem(obj).also { if (it == null) log.warn("skip broken object {}", obj.id) }
        }
        log.info("fetchAll: {} items, revision {}", items.size, response.revision)
        items
    }

    override suspend fun create(item: TodoItem) = mutate("create ${item.uid}") { rev ->
        api.create(rev, mapper.toStorageObject(item))
    }

    override suspend fun update(item: TodoItem) = mutate("update ${item.uid}") { rev ->
        try {
            api.update(item.uid.toString(), rev, mapper.toStorageObject(item))
        } catch (e: HttpException) {
            if (e.code() != HTTP_NOT_FOUND) throw e
            log.warn("update {}: not on server, creating", item.uid)
            api.create(rev, mapper.toStorageObject(item))
        }
    }

    override suspend fun delete(uid: UUID) = mutate("delete $uid") { rev ->
        try {
            api.delete(uid.toString(), rev)
        } catch (e: HttpException) {
            if (e.code() != HTTP_NOT_FOUND) throw e
            log.warn("delete {}: already gone", uid)
            null
        }
    }

    private suspend fun mutate(what: String, call: suspend (revision: Long) -> ObjectResponse?) {
        mutex.withLock {
            val response = try {
                call(knownRevision())
            } catch (e: HttpException) {
                if (!e.isUnsynchronized()) throw e
                log.warn("{}: revision {} is stale, reloading", what, revision)
                revision = null
                call(knownRevision())
            }
            if (response != null) revision = response.revision
            log.info("{}: ok, revision {}", what, revision)
        }
    }

    private suspend fun knownRevision(): Long =
        revision ?: api.getAll().revision.also { revision = it }

    private fun HttpException.isUnsynchronized(): Boolean =
        code() == HTTP_BAD_REQUEST &&
            response()?.errorBody()?.string()?.contains(UNSYNCHRONIZED) == true

    private companion object {
        const val HTTP_BAD_REQUEST = 400
        const val HTTP_NOT_FOUND = 404
        const val UNSYNCHRONIZED = "unsynchronizedData"
    }
}
