package ru.stefan.todolist.data.remote

import com.google.gson.JsonParser
import org.json.JSONObject
import ru.stefan.todolist.data.json.json
import ru.stefan.todolist.data.json.parse
import ru.stefan.todolist.data.remote.api.StorageObject
import ru.stefan.todolist.domain.model.TodoItem
import java.time.Clock
import java.util.UUID

class StorageObjectMapper(
    private val deviceId: String,
    private val clock: Clock,
) {

    fun toStorageObject(item: TodoItem): StorageObject {
        val now = clock.instant().epochSecond
        return StorageObject(
            id = item.uid.toString(),
            payload = JsonParser.parseString(item.json.toString()),
            createdAt = now,
            changedAt = now,
            lastUpdatedBy = deviceId,
        )
    }

    fun toTodoItem(obj: StorageObject): TodoItem? {
        val uid = runCatching { UUID.fromString(obj.id) }.getOrNull() ?: return null
        if (!obj.payload.isJsonObject) return null
        val item = runCatching { TodoItem.parse(JSONObject(obj.payload.toString())) }.getOrNull() ?: return null
        return item.copy(uid = uid)
    }
}
