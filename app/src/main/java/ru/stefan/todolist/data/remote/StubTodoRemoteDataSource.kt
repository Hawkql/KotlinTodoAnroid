package ru.stefan.todolist.data.remote

import kotlinx.coroutines.delay
import org.slf4j.Logger
import ru.stefan.todolist.domain.model.TodoItem
import java.util.UUID

class StubTodoRemoteDataSource(
    private val delayMillis: Long,
    private val log: Logger,
) : TodoRemoteDataSource {

    override suspend fun fetchAll(): List<TodoItem> {
        log.info("fetchAll: GET /list")
        delay(delayMillis)
        log.info("fetchAll: done, 0 items (stub)")
        return emptyList()
    }

    override suspend fun upload(item: TodoItem) {
        log.info("upload: PUT /list/{} text=\"{}\" done={}", item.uid, item.text, item.isDone)
        delay(delayMillis)
        log.info("upload: {} done", item.uid)
    }

    override suspend fun delete(uid: UUID) {
        log.info("delete: DELETE /list/{}", uid)
        delay(delayMillis)
        log.info("delete: {} done", uid)
    }
}
