package ru.stefan.todolist.data.local.db

import android.graphics.Color
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import ru.stefan.todolist.domain.model.Importance
import ru.stefan.todolist.domain.model.TodoItem
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.util.UUID

@Entity(tableName = "todos")
data class TodoEntity(
    @PrimaryKey val uid: String,
    val text: String,
    val importance: String,
    val color: Int,
    val deadline: Long?,
    @ColumnInfo(name = "is_done") val isDone: Boolean,
    val position: Int,
)

fun TodoItem.toEntity(position: Int) = TodoEntity(
    uid = uid.toString(),
    text = text,
    importance = importance.name,
    color = color.toArgb(),
    deadline = deadline?.toEpochSecond(ZoneOffset.UTC),
    isDone = isDone,
    position = position,
)

fun TodoEntity.toTodoItem() = TodoItem(
    text = text,
    importance = Importance.valueOf(importance),
    uid = UUID.fromString(uid),
    color = Color.valueOf(color),
    deadline = deadline?.let { LocalDateTime.ofEpochSecond(it, 0, ZoneOffset.UTC) },
    isDone = isDone,
)
