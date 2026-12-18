package ru.stefan.todolist.data.repository

import androidx.room.Room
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
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.slf4j.helpers.NOPLogger
import ru.stefan.todolist.data.local.RoomTodoCache
import ru.stefan.todolist.data.local.db.TodoDatabase
import ru.stefan.todolist.data.remote.TodoRemoteDataSource
import ru.stefan.todolist.domain.model.Importance
import ru.stefan.todolist.domain.model.TodoItem
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
class DefaultTodoRepositoryTest {
    private var db: TodoDatabase? = null

    @After
    fun tearDown() {
        db?.close()
    }

    private class FakeRemote(var serverItems: List<TodoItem> = emptyList()) : TodoRemoteDataSource {
        val calls = mutableListOf<String>()

        override suspend fun fetchAll(): List<TodoItem> {
            delay(500)
            calls += "fetchAll"
            return serverItems
        }

        override suspend fun create(item: TodoItem) {
            delay(1000)
            calls += "create ${item.text}"
        }

        override suspend fun update(item: TodoItem) {
            delay(500)
            calls += "update ${item.text}"
        }

        override suspend fun delete(uid: UUID) {
            delay(100)
            calls += "delete $uid"
        }
    }

    private fun item(text: String) = TodoItem(text = text, importance = Importance.NORMAL)

    private fun TestScope.appScope() = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))

    private fun TestScope.database(): TodoDatabase =
        Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), TodoDatabase::class.java)
            .setQueryCoroutineContext(StandardTestDispatcher(testScheduler))
            .build()
            .also { db = it }

    private fun TestScope.repository(remote: TodoRemoteDataSource, externalScope: CoroutineScope) = DefaultTodoRepository(
        cache = RoomTodoCache(database().todoDao()),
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
    fun `commands call matching backend method strictly in order`() = runTest {
        val remote = FakeRemote()
        val scope = appScope()
        val repo = repository(remote, scope)
        val a = item("a")

        repo.save(a)
        repo.save(a.copy(text = "a2"))
        repo.delete(a.uid)
        repo.restore(0, a)
        advanceUntilIdle()

        assertEquals(listOf("create a", "update a2", "delete ${a.uid}", "create a"), remote.calls)
        assertEquals(listOf(a), repo.observeTodos().first())
        scope.cancel()
    }

    @Test
    fun `failed backend call does not stop the queue`() = runTest {
        val remote = object : TodoRemoteDataSource {
            val calls = mutableListOf<String>()
            override suspend fun fetchAll(): List<TodoItem> = emptyList()
            override suspend fun create(item: TodoItem) {
                calls += "create ${item.text}"
                if (item.text == "bad") error("500")
            }
            override suspend fun update(item: TodoItem) = Unit
            override suspend fun delete(uid: UUID) = Unit
        }
        val scope = appScope()
        val repo = repository(remote, scope)

        repo.save(item("bad"))
        repo.save(item("good"))
        advanceUntilIdle()

        assertEquals(listOf("create bad", "create good"), remote.calls)
        assertEquals(listOf("bad", "good"), repo.observeTodos().first().map { it.text })
        scope.cancel()
    }

    @Test
    fun `refresh replaces cache with list from backend`() = runTest {
        val fromServer = item("с сервера")
        val scope = appScope()
        val repo = repository(FakeRemote(serverItems = listOf(fromServer)), scope)
        val local = item("локальное")
        repo.save(local)

        repo.refreshFromBackend()

        assertEquals(listOf(fromServer), repo.observeTodos().first())
        assertEquals(fromServer, repo.getTodo(fromServer.uid))
        scope.cancel()
    }
}
