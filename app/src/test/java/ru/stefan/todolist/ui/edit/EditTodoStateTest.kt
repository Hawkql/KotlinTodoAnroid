package ru.stefan.todolist.ui.edit

import android.graphics.Color
import androidx.compose.runtime.saveable.SaverScope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import ru.stefan.todolist.domain.model.Importance
import ru.stefan.todolist.domain.model.TodoItem
import java.time.LocalDate
import java.time.LocalDateTime

@RunWith(RobolectricTestRunner::class)
class EditTodoStateTest {

    private val filled = EditTodoState(
        text = "  Сдать ДЗ-3  ",
        importance = Importance.HIGH,
        colorArgb = 0xFF2196F3.toInt(),
        deadline = LocalDate.of(2026, 12, 31),
        isDone = true,
    )

    @Test
    fun `new state has defaults of TodoItem`() {
        val state = EditTodoState()
        assertEquals("", state.text)
        assertEquals(Importance.NORMAL, state.importance)
        assertEquals(Color.WHITE, state.colorArgb)
        assertNull(state.deadline)
        assertFalse(state.isDone)
    }

    @Test
    fun `cannot save blank text`() {
        assertFalse(EditTodoState(text = "   ").canSave)
        assertTrue(EditTodoState(text = "a").canSave)
    }

    @Test
    fun `toItem trims text and puts deadline at end of day`() {
        val item = filled.toItem()
        assertEquals("Сдать ДЗ-3", item.text)
        assertEquals(filled.uid, item.uid)
        assertEquals(Importance.HIGH, item.importance)
        assertEquals(filled.colorArgb, item.color.toArgb())
        assertEquals(LocalDateTime.of(2026, 12, 31, 23, 59), item.deadline)
        assertTrue(item.isDone)
    }

    @Test
    fun `from item and back keeps item`() {
        val item = TodoItem(
            text = "Позвонить",
            importance = Importance.LOW,
            color = Color.valueOf(0xFFFF9800.toInt()),
            deadline = LocalDateTime.of(2027, 1, 10, 23, 59),
            isDone = false,
        )
        assertEquals(item, EditTodoState.from(item).toItem())
    }

    @Test
    fun `saver survives save and restore`() {
        val scope = SaverScope { true }
        for (state in listOf(filled, EditTodoState())) {
            val saved = with(EditTodoState.Saver) { scope.save(state) }!!
            assertEquals(state, EditTodoState.Saver.restore(saved))
        }
    }

    @Test
    fun `date picker millis convert to the same local date`() {
        val date = LocalDate.of(2026, 3, 29)
        assertEquals(date, date.toUtcMillis().toLocalDate())
    }
}
