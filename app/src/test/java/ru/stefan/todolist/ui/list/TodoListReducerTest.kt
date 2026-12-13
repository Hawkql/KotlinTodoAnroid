package ru.stefan.todolist.ui.list

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.stefan.todolist.domain.model.Importance
import java.util.UUID

class TodoListReducerTest {

    private fun item(name: String, isDone: Boolean = false) = TodoListItem(
        uid = UUID.nameUUIDFromBytes(name.toByteArray()),
        text = name,
        importance = Importance.NORMAL,
        colorArgb = -1,
        deadline = null,
        isDone = isDone,
    )

    private val a = item("a")
    private val b = item("b")
    private val c = item("c")

    @Test
    fun `toggle done updates item and asks service to save it`() {
        val state = TodoListState(items = listOf(a, b), lastRequestId = 5)

        val update = TodoListReducer.reduce(state, TodoListAction.ToggleDone(b.uid, isDone = true))

        val done = b.copy(isDone = true)
        assertEquals(TodoListState(items = listOf(a, done), lastRequestId = 6), update.state)
        assertEquals(listOf(TodoListEffect.Save(6, done)), update.effects)
    }

    @Test
    fun `delete then undo returns item to its place`() {
        val state = TodoListState(items = listOf(a, b, c))

        val deleted = TodoListReducer.reduce(state, TodoListAction.Delete(b.uid))
        assertEquals(listOf(a, c), deleted.state.items)
        assertEquals(DeletedItem(b, 1), deleted.state.lastDeleted)
        assertEquals(listOf(TodoListEffect.Delete(1, b.uid)), deleted.effects)

        val undone = TodoListReducer.reduce(deleted.state, TodoListAction.UndoDelete)
        assertEquals(listOf(a, b, c), undone.state.items)
        assertNull(undone.state.lastDeleted)
        assertEquals(listOf(TodoListEffect.Restore(2, 1, b)), undone.effects)
    }

    @Test
    fun `answer of an older request is ignored`() {
        val state = TodoListState(items = listOf(a), isLoading = true, lastRequestId = 2)

        val stale = TodoListReducer.reduce(state, TodoListAction.ItemsLoaded(1, listOf(b)))
        assertEquals(state, stale.state)

        val fresh = TodoListReducer.reduce(state, TodoListAction.ItemsLoaded(2, listOf(c)))
        assertEquals(listOf(c), fresh.state.items)
        assertFalse(fresh.state.isLoading)
    }

    @Test
    fun `failed save shows error and reloads list`() {
        val state = TodoListState(items = listOf(a), lastRequestId = 3)

        val update = TodoListReducer.reduce(state, TodoListAction.RequestFailed(3, TodoListError.SAVE))

        assertEquals(TodoListError.SAVE, update.state.error)
        assertTrue(update.state.isLoading)
        assertEquals(listOf(TodoListEffect.Load(4)), update.effects)
    }

    @Test
    fun `failed load shows error without retry loop`() {
        val state = TodoListState(isLoading = true, lastRequestId = 1)

        val update = TodoListReducer.reduce(state, TodoListAction.RequestFailed(1, TodoListError.LOAD))

        assertEquals(TodoListState(error = TodoListError.LOAD, lastRequestId = 1), update.state)
        assertTrue(update.effects.isEmpty())
    }

    @Test
    fun `dismissing old snackbar does not forget newer deletion`() {
        val state = TodoListState(lastDeleted = DeletedItem(b, 0))

        val update = TodoListReducer.reduce(state, TodoListAction.UndoDismissed(a.uid))

        assertEquals(state, update.state)
    }
}
