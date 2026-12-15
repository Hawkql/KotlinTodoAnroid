package ru.stefan.todolist.ui.list

import android.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import ru.stefan.todolist.domain.model.Importance
import ru.stefan.todolist.domain.model.TodoItem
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
}
