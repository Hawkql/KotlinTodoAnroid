package ru.stefan.todolist.data.json

import android.graphics.Color
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import ru.stefan.todolist.domain.model.Importance
import ru.stefan.todolist.domain.model.TodoItem
import java.time.LocalDateTime
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
class TodoItemJsonTest {
    private val uid = UUID.fromString("123e4567-e89b-12d3-a456-426614174000")

    private val full = TodoItem(
        text = "Купить молоко",
        importance = Importance.HIGH,
        uid = uid,
        color = Color.valueOf(0xFF3366CC.toInt()),
        deadline = LocalDateTime.of(2027, 3, 15, 18, 30, 45),
        isDone = true,
    )

    @Test
    fun `round trip with all fields`() {
        assertEquals(full, TodoItem.parse(full.json))
    }

    @Test
    fun `round trip with defaults`() {
        val item = TodoItem(text = "Просто дело", importance = Importance.NORMAL)
        assertEquals(item, TodoItem.parse(item.json))
    }

    @Test
    fun `round trip through string`() {
        val restored = TodoItem.parse(JSONObject(full.json.toString()))
        assertEquals(full, restored)
    }

    @Test
    fun `each importance survives round trip`() {
        Importance.entries.forEach { importance ->
            val item = TodoItem(text = "x", importance = importance)
            assertEquals(item, TodoItem.parse(item.json))
        }
    }

    @Test
    fun `default values are not written`() {
        val json = TodoItem(text = "x", importance = Importance.NORMAL).json
        assertFalse(json.has("color"))
        assertFalse(json.has("importance"))
        assertFalse(json.has("deadline"))
    }

    @Test
    fun `only primitives are written`() {
        val json = full.json
        assertEquals(uid.toString(), json.get("uid"))
        assertEquals(0xFF3366CC.toInt(), json.get("color"))
        assertTrue(json.get("deadline") is Long)
        assertEquals("high", json.get("importance"))
    }

    @Test
    fun `missing optional fields get defaults`() {
        val item = TodoItem.parse(JSONObject("""{"text":"x"}"""))
        assertNotNull(item)
        item ?: return
        assertEquals(Importance.NORMAL, item.importance)
        assertEquals(Color.valueOf(Color.WHITE), item.color)
        assertNull(item.deadline)
        assertFalse(item.isDone)
        assertNotNull(item.uid)
    }

    @Test
    fun `missing text returns null`() {
        assertNull(TodoItem.parse(JSONObject("""{"uid":"$uid"}""")))
    }

    @Test
    fun `broken fields return null instead of throwing`() {
        listOf(
            """{"text":42}""",
            """{"text":null}""",
            """{"text":"x","importance":"urgent"}""",
            """{"text":"x","importance":2}""",
            """{"text":"x","color":"red"}""",
            """{"text":"x","color":1.5}""",
            """{"text":"x","deadline":"tomorrow"}""",
            """{"text":"x","deadline":9223372036854775807}""",
            """{"text":"x","is_done":"yes"}""",
            """{"text":"x","uid":""}""",
            """{"text":"x","uid":"not-a-uuid"}""",
            """{"text":"x","uid":7}""",
        ).forEach { raw ->
            assertNull(raw, TodoItem.parse(JSONObject(raw)))
        }
    }

    @Test
    fun `copy creates new item and keeps original`() {
        val undone = full.copy(isDone = false)
        assertFalse(undone.isDone)
        assertTrue(full.isDone)
    }
}
