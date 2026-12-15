package ru.stefan.todolist.ui.list

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import org.slf4j.Logger
import ru.stefan.todolist.data.repository.TodoRepository
import java.util.UUID
import kotlin.coroutines.cancellation.CancellationException

class RepositoryTodoListService(
    private val repository: TodoRepository,
    private val log: Logger,
) : TodoListService {

    override fun observeItems(): Flow<TodoListAction> =
        repository.observeTodos()
            .map<_, TodoListAction> { items -> TodoListAction.ItemsChanged(items.map { it.toListItem() }) }
            .catch { e ->
                log.error("observeItems failed", e)
                emit(TodoListAction.LoadFailed)
            }

    override suspend fun refresh(requestId: Long): TodoListAction {
        val failure = attempt("refresh #$requestId") { repository.refreshFromBackend() }
        return if (failure == null) {
            TodoListAction.RefreshFinished(requestId)
        } else {
            TodoListAction.RefreshFailed(requestId)
        }
    }

    override suspend fun save(item: TodoListItem): TodoListAction? =
        attempt("save ${item.uid}") { repository.save(item.toTodoItem()) }

    override suspend fun delete(uid: UUID): TodoListAction? =
        attempt("delete $uid") { repository.delete(uid) }

    override suspend fun restore(index: Int, item: TodoListItem): TodoListAction? =
        attempt("restore ${item.uid}") { repository.restore(index, item.toTodoItem()) }

    private suspend fun attempt(what: String, command: suspend () -> Unit): TodoListAction? =
        try {
            command()
            null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            log.error("{} failed", what, e)
            TodoListAction.CommandFailed
        }
}
