package ru.stefan.todolist.ui.edit

import android.graphics.Color
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import ru.stefan.todolist.domain.model.Importance
import ru.stefan.todolist.domain.model.TodoItem
import ru.stefan.todolist.ui.list.TodoListItem
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

data class EditTodoState(
    val uid: UUID = UUID.randomUUID(),
    val text: String = "",
    val importance: Importance = Importance.NORMAL,
    val colorArgb: Int = Color.WHITE,
    val deadline: LocalDate? = null,
    val isDone: Boolean = false,
) {
    val canSave: Boolean
        get() = text.isNotBlank()

    fun toItem(): TodoItem = TodoItem(
        text = text.trim(),
        importance = importance,
        uid = uid,
        color = Color.valueOf(colorArgb),
        deadline = deadline?.atTime(DEADLINE_TIME),
        isDone = isDone,
    )

    companion object {
        val DEADLINE_TIME: LocalTime = LocalTime.of(23, 59)

        fun from(item: TodoItem) = EditTodoState(
            uid = item.uid,
            text = item.text,
            importance = item.importance,
            colorArgb = item.color.toArgb(),
            deadline = item.deadline?.toLocalDate(),
            isDone = item.isDone,
        )

        fun from(item: TodoListItem) = EditTodoState(
            uid = item.uid,
            text = item.text,
            importance = item.importance,
            colorArgb = item.colorArgb,
            deadline = item.deadline?.toLocalDate(),
            isDone = item.isDone,
        )

        val Saver: Saver<EditTodoState, Any> = listSaver(
            save = {
                listOf(
                    it.uid.toString(),
                    it.text,
                    it.importance.name,
                    it.colorArgb,
                    it.deadline?.toEpochDay(),
                    it.isDone,
                )
            },
            restore = {
                EditTodoState(
                    uid = UUID.fromString(it[0] as String),
                    text = it[1] as String,
                    importance = Importance.valueOf(it[2] as String),
                    colorArgb = it[3] as Int,
                    deadline = (it[4] as Long?)?.let(LocalDate::ofEpochDay),
                    isDone = it[5] as Boolean,
                )
            },
        )
    }
}
