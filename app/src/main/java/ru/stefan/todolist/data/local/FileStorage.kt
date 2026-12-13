package ru.stefan.todolist.data.local

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import org.slf4j.LoggerFactory
import ru.stefan.todolist.data.json.json
import ru.stefan.todolist.data.json.parse
import ru.stefan.todolist.domain.model.TodoItem
import java.io.File
import java.io.IOException
import java.time.Clock
import java.time.LocalDateTime
import java.util.UUID

class FileStorage(
    private val file: File,
    private val clock: Clock,
) {
    private val log = LoggerFactory.getLogger(FileStorage::class.java)

    private val _items = LinkedHashMap<UUID, TodoItem>()

    val items: List<TodoItem>
        get() {
            purgeExpired()
            return _items.values.toList()
        }

    fun add(item: TodoItem) {
        val previous = _items.put(item.uid, item)
        if (previous == null) {
            log.info("add: new item {}, total {}", item.uid, _items.size)
        } else {
            log.info("add: replaced item {}", item.uid)
        }
    }

    fun insert(index: Int, item: TodoItem) {
        if (item.uid in _items || index >= _items.size) {
            add(item)
            return
        }
        val entries = _items.values.toMutableList()
        entries.add(index.coerceAtLeast(0), item)
        _items.clear()
        entries.forEach { _items[it.uid] = it }
        log.info("insert: item {} at {}, total {}", item.uid, index, _items.size)
    }

    fun remove(uid: UUID): Boolean {
        val removed = _items.remove(uid) != null
        if (removed) {
            log.info("remove: item {} removed, total {}", uid, _items.size)
        } else {
            log.warn("remove: item {} not found", uid)
        }
        return removed
    }

    fun save(): Boolean {
        purgeExpired()
        log.info("save: start, {} items -> {}", _items.size, file.name)
        val array = JSONArray()
        _items.values.forEach { array.put(it.json) }

        return try {
            file.parentFile?.mkdirs()
            val tmp = File(file.path + ".tmp")
            tmp.writeText(array.toString())
            if (!tmp.renameTo(file)) {
                log.debug("save: rename failed, copying {} over {}", tmp.name, file.name)
                tmp.copyTo(file, overwrite = true)
                tmp.delete()
            }
            log.info("save: done, {} bytes", file.length())
            true
        } catch (e: IOException) {
            log.error("save: failed to write {}", file.path, e)
            false
        }
    }

    fun load(): Boolean {
        _items.clear()
        if (!file.exists()) {
            log.warn("load: file {} does not exist, starting with empty list", file.name)
            return true
        }

        val text = try {
            file.readText()
        } catch (e: IOException) {
            log.error("load: failed to read {}", file.path, e)
            return false
        }

        val array = try {
            JSONArray(text)
        } catch (e: JSONException) {
            log.error("load: file {} is not a JSON array, starting with empty list", file.name, e)
            return false
        }

        var skipped = 0
        for (i in 0 until array.length()) {
            val obj = array.opt(i) as? JSONObject
            val item = obj?.let { TodoItem.parse(it) }
            if (item == null) {
                skipped++
                log.warn("load: record #{} is broken, skipped", i)
                continue
            }
            _items[item.uid] = item
        }
        purgeExpired()
        log.debug("load: {} items restored, {} skipped", _items.size, skipped)
        return true
    }

    private fun purgeExpired() {
        val now = LocalDateTime.now(clock)
        val expired = _items.values.filter { item ->
            val deadline = item.deadline
            !item.isDone && deadline != null && deadline.isBefore(now)
        }
        if (expired.isEmpty()) return
        expired.forEach { _items.remove(it.uid) }
        log.info("purgeExpired: {} expired items removed: {}", expired.size, expired.map { it.uid })
    }
}
