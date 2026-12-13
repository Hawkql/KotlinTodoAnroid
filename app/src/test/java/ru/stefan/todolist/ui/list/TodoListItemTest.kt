package ru.stefan.todolist.ui.list

import android.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import ru.stefan.todolist.domain.model.Importance
import ru.stefan.todolist.domain.model.TodoItem
import ru.stefan.todolist.ui.edit.EditTodoState
import java.time.LocalDate
import java.time.LocalDateTime

@RunWith(RobolectricTestRunner::class)
class TodoListItemTest {

    private val item = TodoItem(
        text = "Сдать ДЗ-5",
        importance = Importance.HIGH,
        color = Color.valueOf(0xFF2196F3.toInt()),
        deadline = LocalDateTime.of(2026, 12, 31, 18, 30),
        isDone = true,
    )

    @Test
    fun `domain item survives round trip through list item`() {
        assertEquals(item, item.toListItem().toTodoItem())
    }

    @Test
    fun `editor state is built from list item`() {
        val state = EditTodoState.from(item.toListItem())
        assertEquals(item.uid, state.uid)
        assertEquals(0xFF2196F3.toInt(), state.colorArgb)
        assertEquals(LocalDate.of(2026, 12, 31), state.deadline)
        assertEquals(true, state.isDone)
    }
}
