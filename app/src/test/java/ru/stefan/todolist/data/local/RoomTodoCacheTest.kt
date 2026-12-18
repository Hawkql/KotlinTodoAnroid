package ru.stefan.todolist.data.local

import androidx.room.Room
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import ru.stefan.todolist.data.local.db.TodoDatabase
import ru.stefan.todolist.domain.model.Importance
import ru.stefan.todolist.domain.model.TodoItem
import java.time.LocalDateTime

@RunWith(RobolectricTestRunner::class)
class RoomTodoCacheTest {

    private var db: TodoDatabase? = null

    private fun TestScope.cache(): TodoCache {
        val database = Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), TodoDatabase::class.java)
            .setQueryCoroutineContext(StandardTestDispatcher(testScheduler))
            .build()
        db = database
        return RoomTodoCache(database.todoDao())
    }

    @After
    fun tearDown() {
        db?.close()
    }

    private fun item(text: String) = TodoItem(text = text, importance = Importance.NORMAL)

    @Test
    fun `put, get, update and delete by uid`() = runTest {
        val cache = cache()
        val a = TodoItem(
            text = "a",
            importance = Importance.HIGH,
            deadline = LocalDateTime.of(2026, 12, 31, 0, 0),
        )

        cache.put(a)
        assertEquals(a, cache.get(a.uid))

        val changed = a.copy(text = "a2", isDone = true)
        cache.put(changed)
        assertEquals(changed, cache.get(a.uid))
        assertEquals(listOf(changed), cache.loadAll())

        assertTrue(cache.delete(a.uid))
        assertNull(cache.get(a.uid))
        assertFalse(cache.delete(a.uid))
    }

    @Test
    fun `saveAll replaces list and keeps order`() = runTest {
        val cache = cache()
        cache.put(item("old"))
        val newList = listOf(item("a"), item("b"), item("c"))

        cache.saveAll(newList)

        assertEquals(newList, cache.loadAll())
    }

    @Test
    fun `update keeps position, new item goes to the end`() = runTest {
        val cache = cache()
        val (a, b, c) = listOf(item("a"), item("b"), item("c"))
        cache.put(a)
        cache.put(b)

        cache.put(a.copy(text = "a2"))
        cache.put(c)

        assertEquals(listOf("a2", "b", "c"), cache.loadAll().map { it.text })
    }

    @Test
    fun `insert puts item at position`() = runTest {
        val cache = cache()
        val (a, b, c) = listOf(item("a"), item("b"), item("c"))
        cache.saveAll(listOf(a, c))

        cache.insert(1, b)
        cache.insert(10, item("d"))

        assertEquals(listOf("a", "b", "c", "d"), cache.loadAll().map { it.text })
    }

    @Test
    fun `flow emits current list and every change`() = runTest {
        val cache = cache()
        val versions = mutableListOf<List<String>>()
        val job = launch { cache.observeAll().collect { list -> versions += list.map { it.text } } }
        advanceUntilIdle()

        val a = item("a")
        cache.put(a)
        advanceUntilIdle()
        cache.put(a.copy(text = "a2"))
        advanceUntilIdle()
        cache.delete(a.uid)
        advanceUntilIdle()

        assertEquals(listOf(emptyList(), listOf("a"), listOf("a2"), emptyList<String>()), versions)
        assertEquals(emptyList<TodoItem>(), cache.observeAll().first())
        job.cancel()
    }
}
