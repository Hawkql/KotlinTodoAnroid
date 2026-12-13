package ru.stefan.todolist.ui.list

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.slf4j.LoggerFactory
import ru.stefan.todolist.data.local.FileStorage
import java.util.UUID
import kotlin.coroutines.cancellation.CancellationException

class FileTodoListService(
    private val storage: FileStorage,
    private val ioDispatcher: CoroutineDispatcher,
) : TodoListService {

    private val log = LoggerFactory.getLogger(FileTodoListService::class.java)
    private val mutex = Mutex()

    override suspend fun load(requestId: Long): TodoListAction =
        perform(requestId, TodoListError.LOAD) { storage.load() }

    override suspend fun save(requestId: Long, item: TodoListItem): TodoListAction =
        perform(requestId, TodoListError.SAVE) {
            storage.add(item.toTodoItem())
            storage.save()
        }

    override suspend fun delete(requestId: Long, uid: UUID): TodoListAction =
        perform(requestId, TodoListError.SAVE) {
            storage.remove(uid)
            storage.save()
        }

    override suspend fun restore(requestId: Long, index: Int, item: TodoListItem): TodoListAction =
        perform(requestId, TodoListError.SAVE) {
            storage.insert(index, item.toTodoItem())
            storage.save()
        }

    private suspend fun perform(
        requestId: Long,
        error: TodoListError,
        operation: () -> Boolean,
    ): TodoListAction = withContext(ioDispatcher) {
        mutex.withLock {
            try {
                if (operation()) {
                    TodoListAction.ItemsLoaded(requestId, storage.items.map { it.toListItem() })
                } else {
                    log.warn("request #{} failed: {}", requestId, error)
                    TodoListAction.RequestFailed(requestId, error)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                log.error("request #{} crashed", requestId, e)
                TodoListAction.RequestFailed(requestId, error)
            }
        }
    }
}
