package ru.stefan.todolist.data.remote

import com.google.gson.JsonParser
import com.google.gson.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import ru.stefan.todolist.data.remote.api.StorageObject
import ru.stefan.todolist.domain.model.Importance
import ru.stefan.todolist.domain.model.TodoItem
import java.time.Clock
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
class StorageObjectMapperTest {

    private val clock = Clock.fixed(Instant.ofEpochSecond(1_700_000_000), ZoneOffset.UTC)
    private val mapper = StorageObjectMapper(deviceId = "test-device", clock = clock)

    @Test
    fun `item goes to storage object and back unchanged`() {
        val item = TodoItem(
            text = "Купить молоко",
            importance = Importance.HIGH,
            deadline = LocalDateTime.of(2026, 12, 31, 0, 0),
            isDone = true,
        )

        val obj = mapper.toStorageObject(item)

        assertEquals(item.uid.toString(), obj.id)
        assertEquals(1_700_000_000L, obj.createdAt)
        assertEquals(1_700_000_000L, obj.changedAt)
        assertEquals("test-device", obj.lastUpdatedBy)
        assertEquals("Купить молоко", obj.payload.asJsonObject["text"].asString)
        assertEquals(item, mapper.toTodoItem(obj))
    }

    @Test
    fun `id of storage object wins over payload`() {
        val id = UUID.randomUUID()
        val obj = StorageObject(
            id = id.toString(),
            payload = JsonParser.parseString("""{"text":"с другого устройства"}"""),
            createdAt = 0,
            changedAt = 0,
            lastUpdatedBy = "web",
        )

        val item = mapper.toTodoItem(obj)

        assertEquals(id, item?.uid)
        assertEquals("с другого устройства", item?.text)
    }

    @Test
    fun `foreign payload is skipped`() {
        val notObject = StorageObject(UUID.randomUUID().toString(), JsonPrimitive(42), 0, 0, "web")
        val noText = StorageObject(UUID.randomUUID().toString(), JsonParser.parseString("""{"title":"x"}"""), 0, 0, "web")
        val badId = StorageObject("not-a-uuid", JsonParser.parseString("""{"text":"x"}"""), 0, 0, "web")

        assertNull(mapper.toTodoItem(notObject))
        assertNull(mapper.toTodoItem(noText))
        assertNull(mapper.toTodoItem(badId))
    }
}
