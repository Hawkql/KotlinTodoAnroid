package ru.stefan.todolist.domain.model

import android.graphics.Color
import java.time.LocalDateTime
import java.util.UUID

data class TodoItem(
    val text: String,
    val importance: Importance,
    val uid: UUID = UUID.randomUUID(),
    val color: Color = DEFAULT_COLOR,
    val deadline: LocalDateTime? = null,
    val isDone: Boolean = false,
) {
    companion object {
        val DEFAULT_COLOR: Color = Color.valueOf(Color.WHITE)
    }
}
