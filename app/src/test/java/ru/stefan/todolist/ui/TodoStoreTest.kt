package ru.stefan.todolist.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import ru.stefan.todolist.data.local.FileStorage
import ru.stefan.todolist.domain.model.Importance
import ru.stefan.todolist.domain.model.TodoItem
import java.io.File

@RunWith(RobolectricTestRunner::class)
class TodoStoreTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private fun file() = File(tmp.root, "todos.json")
    private fun store() = TodoStore(FileStorage(file()).also { it.load() })
    private fun item(text: String) = TodoItem(text = text, importance = Importance.NORMAL)

    @Test
    fun `save updates items and writes file`() {
        val s = store()
        val a = item("a")
        s.save(a)
        assertEquals(listOf(a), s.items)
        assertEquals(listOf(a), store().items)
    }

    @Test
    fun `save of edited item replaces it`() {
        val s = store()
        val a = item("a")
        s.save(a)
        s.save(a.copy(text = "a2", isDone = true))
        assertEquals(1, s.items.size)
        assertTrue(s.items.single().isDone)
    }

    @Test
    fun `delete then restore returns item to its place`() {
        val s = store()
        val (a, b, c) = listOf(item("a"), item("b"), item("c")).onEach(s::save)
        s.delete(b)
        assertEquals(listOf(a, c), s.items)
        s.restore(1, b)
        assertEquals(listOf(a, b, c), s.items)
        assertEquals(listOf(a, b, c), store().items)
    }
}
