package ru.stefan.todolist.data.local

import android.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import ru.stefan.todolist.domain.model.Importance
import ru.stefan.todolist.domain.model.TodoItem
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
class FileStorageTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private val nowInstant = Instant.parse("2026-12-04T12:00:00Z")
    private val clock = Clock.fixed(nowInstant, ZoneOffset.UTC)
    private val now = LocalDateTime.ofInstant(nowInstant, ZoneOffset.UTC)

    private fun file(): File = File(tmp.root, "todos.json")
    private fun storage(f: File = file()) = FileStorage(f, clock)

    private fun id(name: String): UUID = UUID.nameUUIDFromBytes(name.toByteArray())

    private fun item(name: String, text: String = "дело $name") =
        TodoItem(text = text, importance = Importance.NORMAL, uid = id(name))

    @Test
    fun `save and load keep items and order`() {
        val f = file()
        val a = item("a")
        val b = item("b").copy(importance = Importance.HIGH, color = Color.valueOf(0xFF00FF00.toInt()))
        storage(f).apply { add(a); add(b); save() }

        val loaded = storage(f).apply { load() }
        assertEquals(listOf(a, b), loaded.items)
    }

    @Test
    fun `add with same uid replaces in place`() {
        val s = storage()
        s.add(item("a"))
        s.add(item("b"))
        s.add(item("a").copy(isDone = true))
        assertEquals(listOf(id("a"), id("b")), s.items.map { it.uid })
        assertTrue(s.items.first().isDone)
    }

    @Test
    fun `remove existing and missing uid`() {
        val s = storage()
        s.add(item("a"))
        assertTrue(s.remove(id("a")))
        assertFalse(s.remove(id("a")))
        assertFalse(s.remove(id("nope")))
        assertTrue(s.items.isEmpty())
    }

    @Test
    fun `insert puts item back to its old position`() {
        val s = storage()
        s.add(item("a")); s.add(item("b")); s.add(item("c"))
        val b = s.items[1]
        s.remove(b.uid)
        s.insert(1, b)
        assertEquals(listOf(id("a"), id("b"), id("c")), s.items.map { it.uid })
    }

    @Test
    fun `insert out of range or existing uid behaves like add`() {
        val s = storage()
        s.add(item("a"))
        s.insert(10, item("b"))
        s.insert(0, item("a").copy(isDone = true))
        assertEquals(listOf(id("a"), id("b")), s.items.map { it.uid })
        assertTrue(s.items.first().isDone)
    }

    @Test
    fun `items cannot be changed from outside`() {
        val s = storage()
        s.add(item("a"))
        val snapshot = s.items
        (snapshot as? MutableList<TodoItem>)?.runCatching { clear() }
        assertEquals(1, s.items.size)
    }

    @Test
    fun `load of missing file gives empty list`() {
        val s = storage(File(tmp.root, "absent.json"))
        s.load()
        assertTrue(s.items.isEmpty())
    }

    @Test
    fun `load replaces in memory content`() {
        val f = file()
        storage(f).apply { add(item("a")); save() }
        val s = storage(f)
        s.add(item("unsaved"))
        s.load()
        assertEquals(listOf(id("a")), s.items.map { it.uid })
    }

    @Test
    fun `broken records are skipped`() {
        val f = file()
        f.writeText(
            """[
                {"uid":"${id("ok1")}","text":"первое","is_done":false},
                {"uid":"${id("bad")}","importance":"high"},
                "not an object",
                42,
                {"uid":"${id("bad2")}","text":"x","color":"red"},
                {"uid":"not-a-uuid","text":"x"},
                {"uid":"${id("ok2")}","text":"второе","importance":"low"}
            ]"""
        )
        val s = storage(f).apply { load() }
        assertEquals(listOf(id("ok1"), id("ok2")), s.items.map { it.uid })
    }

    @Test
    fun `completely broken file gives empty list`() {
        val f = file()
        f.writeText("{это не json")
        val s = storage(f)
        assertFalse(s.load())
        assertTrue(s.items.isEmpty())
    }

    @Test
    fun `expired undone items are purged, done items stay`() {
        val past = now.minusSeconds(60)
        val future = now.plusSeconds(60)
        val s = storage()
        s.add(item("expired").copy(deadline = past))
        s.add(item("expiredDone").copy(deadline = past, isDone = true))
        s.add(item("future").copy(deadline = future))
        s.add(item("noDeadline"))
        assertEquals(listOf(id("expiredDone"), id("future"), id("noDeadline")), s.items.map { it.uid })
    }

    @Test
    fun `expired items are purged on load`() {
        val f = file()
        val yesterday = Clock.fixed(nowInstant.minusSeconds(86_400), ZoneOffset.UTC)
        FileStorage(f, yesterday).apply {
            add(item("a").copy(deadline = now.minusSeconds(3_600)))
            add(item("b"))
            save()
        }
        val s = storage(f).apply { load() }
        assertEquals(listOf(id("b")), s.items.map { it.uid })
    }

    @Test
    fun `save to unwritable location does not throw`() {
        val notADir = tmp.newFile("plain-file")
        val s = storage(File(notADir, "todos.json"))
        s.add(item("a"))
        assertFalse(s.save())
        assertEquals(1, s.items.size)
    }
}
