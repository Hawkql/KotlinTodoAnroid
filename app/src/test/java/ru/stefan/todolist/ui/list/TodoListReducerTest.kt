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
    fun `toggle done asks repository to save, list waits for the flow`() {
        val state = TodoListState(items = listOf(a, b))

        val update = TodoListReducer.reduce(state, TodoListAction.ToggleDone(b.uid, isDone = true))

        assertEquals(state, update.state)
        assertEquals(listOf(TodoListEffect.Save(b.copy(isDone = true))), update.effects)
    }

    @Test
    fun `new list from repository replaces items`() {
        val state = TodoListState(items = listOf(a), isLoading = true)

        val update = TodoListReducer.reduce(state, TodoListAction.ItemsChanged(listOf(a, b)))

        assertEquals(listOf(a, b), update.state.items)
        assertTrue(update.state.isLoading)
        assertTrue(update.effects.isEmpty())
    }

    @Test
    fun `delete remembers position, undo restores it`() {
        val state = TodoListState(items = listOf(a, b, c))

        val deleted = TodoListReducer.reduce(state, TodoListAction.Delete(b.uid))
        assertEquals(DeletedItem(b, 1), deleted.state.lastDeleted)
        assertEquals(listOf(TodoListEffect.Delete(b.uid)), deleted.effects)

        val undone = TodoListReducer.reduce(deleted.state, TodoListAction.UndoDelete)
        assertNull(undone.state.lastDeleted)
        assertEquals(listOf(TodoListEffect.Restore(1, b)), undone.effects)
    }

    @Test
    fun `refresh shows loading and finishes only on its own answer`() {
        val first = TodoListReducer.reduce(TodoListState(), TodoListAction.Refresh)
        assertTrue(first.state.isLoading)
        assertEquals(listOf(TodoListEffect.Refresh(1)), first.effects)

        val second = TodoListReducer.reduce(first.state, TodoListAction.Refresh)
        val staleFinish = TodoListReducer.reduce(second.state, TodoListAction.RefreshFinished(1))
        assertTrue(staleFinish.state.isLoading)

        val finish = TodoListReducer.reduce(second.state, TodoListAction.RefreshFinished(2))
        assertFalse(finish.state.isLoading)
    }

    @Test
    fun `failure of an older refresh is ignored`() {
        val state = TodoListState(isLoading = true, lastRefreshId = 2)

        val update = TodoListReducer.reduce(state, TodoListAction.RefreshFailed(1))

        assertEquals(state, update.state)
    }

    @Test
    fun `failed command shows error, items stay`() {
        val state = TodoListState(items = listOf(a))

        val update = TodoListReducer.reduce(state, TodoListAction.CommandFailed)

        assertEquals(TodoListState(items = listOf(a), error = TodoListError.SAVE), update.state)
    }
}
