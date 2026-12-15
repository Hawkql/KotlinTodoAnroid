package ru.stefan.todolist.data.repository

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.slf4j.helpers.NOPLogger
import ru.stefan.todolist.data.local.FileStorage
import ru.stefan.todolist.data.local.TodoCache
import ru.stefan.todolist.data.remote.TodoRemoteDataSource
import ru.stefan.todolist.domain.model.Importance
import ru.stefan.todolist.domain.model.TodoItem
import java.io.File
import java.time.Clock
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
class DefaultTodoRepositoryTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private class FakeRemote(var serverItems: List<TodoItem> = emptyList()) : TodoRemoteDataSource {
        val calls = mutableListOf<String>()

        override suspend fun fetchAll(): List<TodoItem> {
            delay(500)
            calls += "fetchAll"
            return serverItems
        }

        override suspend fun upload(item: TodoItem) {
            delay(500)
            calls += "upload ${item.text}"
        }

        override suspend fun delete(uid: UUID) {
            delay(500)
            calls += "delete $uid"
        }
    }

    private fun item(text: String) = TodoItem(text = text, importance = Importance.NORMAL)

    private fun TestScope.appScope() = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))

    private fun TestScope.repository(remote: FakeRemote, externalScope: CoroutineScope) = DefaultTodoRepository(
        cache = TodoCache(
            FileStorage(File(tmp.root, "todos.json"), Clock.systemDefaultZone()),
            StandardTestDispatcher(testScheduler),
        ),
        remote = remote,
        externalScope = externalScope,
        log = NOPLogger.NOP_LOGGER,
    )

    @Test
    fun `flow gives current list and every new version`() = runTest {
        val scope = appScope()
        val repo = repository(FakeRemote(), scope)
        val versions = mutableListOf<List<String>>()
        scope.launch { repo.observeTodos().collect { list -> versions += list.map { it.text } } }
        advanceUntilIdle()

        val a = item("a")
        repo.save(a)
        advanceUntilIdle()
        repo.save(a.copy(text = "a2"))
        advanceUntilIdle()
        repo.delete(a.uid)
        advanceUntilIdle()

        assertEquals(listOf(emptyList(), listOf("a"), listOf("a2"), emptyList<String>()), versions)
        scope.cancel()
    }

    @Test
    fun `commands update cache and call backend`() = runTest {
        val remote = FakeRemote()
        val scope = appScope()
        val repo = repository(remote, scope)
        val a = item("a")

        repo.save(a)
        repo.delete(a.uid)
        advanceUntilIdle()

        assertEquals(listOf("upload a", "delete ${a.uid}"), remote.calls)
        assertTrue(repo.observeTodos().first().isEmpty())
        scope.cancel()
    }

    @Test
    fun `refresh merges items from backend into cache`() = runTest {
        val fromServer = item("с сервера")
        val scope = appScope()
        val repo = repository(FakeRemote(serverItems = listOf(fromServer)), scope)
        val local = item("локальное")
        repo.save(local)

        repo.refreshFromBackend()

        assertEquals(listOf(local, fromServer), repo.observeTodos().first())
        assertEquals(fromServer, repo.getTodo(fromServer.uid))
        scope.cancel()
    }
}
