package ru.stefan.todolist.data.local

import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import ru.stefan.todolist.domain.model.Importance
import ru.stefan.todolist.domain.model.TodoItem
import java.io.File
import java.time.Clock

@RunWith(RobolectricTestRunner::class)
class TodoCacheTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private fun file() = File(tmp.root, "todos.json")

    private fun TestScope.cache(f: File = file()) =
        TodoCache(FileStorage(f, Clock.systemDefaultZone()), StandardTestDispatcher(testScheduler))

    private fun item(text: String) = TodoItem(text = text, importance = Importance.NORMAL)

    @Test
    fun `put, get and delete by uid`() = runTest {
        val cache = cache()
        val a = item("a")

        cache.put(a)
        assertEquals(a, cache.get(a.uid))

        assertTrue(cache.delete(a.uid))
        assertNull(cache.get(a.uid))
        assertFalse(cache.delete(a.uid))
    }

    @Test
    fun `saveAll replaces list and survives restart`() = runTest {
        val cache = cache()
        cache.put(item("old"))
        val newList = listOf(item("a"), item("b"))

        cache.saveAll(newList)

        assertEquals(newList, cache.loadAll())
        assertEquals(newList, cache().loadAll())
    }

    @Test
    fun `insert puts item at position`() = runTest {
        val cache = cache()
        val (a, b, c) = listOf(item("a"), item("b"), item("c"))
        cache.saveAll(listOf(a, c))

        cache.insert(1, b)

        assertEquals(listOf(a, b, c), cache.loadAll())
    }
}
