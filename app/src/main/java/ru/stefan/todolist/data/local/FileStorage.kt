package ru.stefan.todolist.data.local

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import ru.stefan.todolist.data.json.json
import ru.stefan.todolist.data.json.parse
import ru.stefan.todolist.domain.model.TodoItem
import java.io.File
import java.time.Clock
import java.time.LocalDateTime
import java.util.UUID

class FileStorage(
    private val file: File,
    private val clock: Clock = Clock.systemDefaultZone(),
) {
    private val _items = LinkedHashMap<UUID, TodoItem>()

    val items: List<TodoItem>
        get() {
            purgeExpired()
            return _items.values.toList()
        }

    fun add(item: TodoItem) {
        _items[item.uid] = item
    }

    fun remove(uid: UUID): Boolean = _items.remove(uid) != null

    fun save() {
        purgeExpired()
        val array = JSONArray()
        _items.values.forEach { array.put(it.json) }

        file.parentFile?.mkdirs()
        val tmp = File(file.path + ".tmp")
        tmp.writeText(array.toString())
        if (!tmp.renameTo(file)) {
            tmp.copyTo(file, overwrite = true)
            tmp.delete()
        }
    }

    fun load() {
        _items.clear()
        if (!file.exists()) return

        val array = try {
            JSONArray(file.readText())
        } catch (e: JSONException) {
            return
        }

        for (i in 0 until array.length()) {
            val obj = array.opt(i) as? JSONObject ?: continue
            val item = TodoItem.parse(obj) ?: continue
            _items[item.uid] = item
        }
        purgeExpired()
    }

    private fun purgeExpired() {
        val now = LocalDateTime.now(clock)
        _items.values.removeAll { item ->
            val deadline = item.deadline
            !item.isDone && deadline != null && deadline.isBefore(now)
        }
    }
}
