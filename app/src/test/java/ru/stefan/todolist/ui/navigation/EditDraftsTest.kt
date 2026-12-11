package ru.stefan.todolist.ui.navigation

import androidx.compose.runtime.saveable.SaverScope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import ru.stefan.todolist.domain.model.Importance
import ru.stefan.todolist.ui.edit.EditTodoState
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
class EditDraftsTest {

    private val scope = SaverScope { true }

    @Test
    fun `new todo and existing todo drafts are kept separately`() {
        val drafts = EditDrafts()
        val newDraft = EditTodoState(text = "новое")
        val editDraft = EditTodoState(text = "правка")
        drafts.put(null, newDraft)
        drafts.put("id-1", editDraft)

        assertEquals(newDraft, drafts[null])
        assertEquals(editDraft, drafts["id-1"])
        assertNull(drafts["id-2"])
    }

    @Test
    fun `remove forgets draft`() {
        val drafts = EditDrafts()
        drafts.put(null, EditTodoState(text = "черновик"))
        drafts.remove(null)
        assertNull(drafts[null])
    }

    @Test
    fun `drafts survive save and restore`() {
        val drafts = EditDrafts()
        val newDraft = EditTodoState(text = "новое", importance = Importance.HIGH, deadline = LocalDate.of(2026, 12, 31))
        val editDraft = EditTodoState(text = "правка", isDone = true)
        drafts.put(null, newDraft)
        drafts.put("id-1", editDraft)

        val saved = with(EditDrafts.Saver) { scope.save(drafts) }!!
        val restored = EditDrafts.Saver.restore(saved)!!

        assertEquals(newDraft, restored[null])
        assertEquals(editDraft, restored["id-1"])
    }
}
