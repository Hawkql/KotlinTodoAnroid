package ru.stefan.todolist.data.json

import android.graphics.Color
import org.json.JSONObject
import ru.stefan.todolist.domain.model.Importance
import ru.stefan.todolist.domain.model.TodoItem
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.util.UUID

private const val KEY_UID = "uid"
private const val KEY_TEXT = "text"
private const val KEY_IMPORTANCE = "importance"
private const val KEY_COLOR = "color"
private const val KEY_DEADLINE = "deadline"
private const val KEY_IS_DONE = "is_done"

private val Importance.jsonValue: String
    get() = when (this) {
        Importance.LOW -> "low"
        Importance.NORMAL -> "normal"
        Importance.HIGH -> "high"
    }

val TodoItem.json: JSONObject
    get() = JSONObject().apply {
        put(KEY_UID, uid.toString())
        put(KEY_TEXT, text)
        if (importance != Importance.NORMAL) put(KEY_IMPORTANCE, importance.jsonValue)
        val argb = color.toArgb()
        if (argb != Color.WHITE) put(KEY_COLOR, argb)
        deadline?.let { put(KEY_DEADLINE, it.toEpochSecond(ZoneOffset.UTC)) }
        put(KEY_IS_DONE, isDone)
    }

fun TodoItem.Companion.parse(json: JSONObject): TodoItem? {
    val text = json.opt(KEY_TEXT) as? String ?: return null

    val uid: UUID? = when (val raw = json.opt(KEY_UID)) {
        null -> null
        is String -> runCatching { UUID.fromString(raw) }.getOrNull() ?: return null
        else -> return null
    }

    val importance = when (val raw = json.opt(KEY_IMPORTANCE)) {
        null -> Importance.NORMAL
        is String -> Importance.entries.find { it.jsonValue == raw } ?: return null
        else -> return null
    }

    val color = when (val raw = json.opt(KEY_COLOR)) {
        null -> TodoItem.DEFAULT_COLOR
        is Int -> Color.valueOf(raw)
        else -> return null
    }

    val deadline = when (val raw = json.opt(KEY_DEADLINE)) {
        null -> null
        is Int, is Long -> runCatching {
            LocalDateTime.ofEpochSecond((raw as Number).toLong(), 0, ZoneOffset.UTC)
        }.getOrNull() ?: return null
        else -> return null
    }

    val isDone = when (val raw = json.opt(KEY_IS_DONE)) {
        null -> false
        is Boolean -> raw
        else -> return null
    }

    return if (uid != null) {
        TodoItem(text, importance, uid, color, deadline, isDone)
    } else {
        TodoItem(text = text, importance = importance, color = color, deadline = deadline, isDone = isDone)
    }
}
