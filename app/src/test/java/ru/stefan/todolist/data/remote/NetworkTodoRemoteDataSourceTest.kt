package ru.stefan.todolist.data.remote

import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.slf4j.helpers.NOPLogger
import ru.stefan.todolist.data.remote.api.TodoApiFactory
import ru.stefan.todolist.domain.model.Importance
import ru.stefan.todolist.domain.model.TodoItem
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
class NetworkTodoRemoteDataSourceTest {

    private val server = MockWebServer()
    private lateinit var remote: NetworkTodoRemoteDataSource

    private val item = TodoItem(text = "Купить молоко", importance = Importance.NORMAL)

    @Before
    fun setUp() {
        server.start()
        remote = NetworkTodoRemoteDataSource(
            api = TodoApiFactory.create(
                baseUrl = server.url("/todo/").toString(),
                token = "secret",
                log = NOPLogger.NOP_LOGGER,
            ),
            mapper = StorageObjectMapper("test-device", Clock.fixed(Instant.EPOCH, ZoneOffset.UTC)),
            log = NOPLogger.NOP_LOGGER,
        )
    }

    @After
    fun tearDown() {
        server.close()
    }

    private fun ok(body: String) = MockResponse.Builder().code(200).body(body).build()

    private fun error(code: Int, message: String) =
        MockResponse.Builder().code(code).body("""{"errors":["$message"]}""").build()

    private fun list(revision: Long, objects: String = "") = ok("""{"status":"ok","objects":[$objects],"revision":$revision}""")

    private fun one(revision: Long) = ok(
        """{"status":"ok","revision":$revision,"object":{"id":"${item.uid}","payload":{"text":"x"},""" +
            """"created_at":0,"changed_at":0,"last_updated_by":"test-device"}}""",
    )

    @Test
    fun `fetchAll sends bearer token and maps objects`() = runTest {
        server.enqueue(
            list(
                revision = 42,
                objects = """{"id":"${item.uid}","payload":{"text":"Купить молоко"},""" +
                    """"created_at":0,"changed_at":0,"last_updated_by":"web"},""" +
                    """{"id":"broken","payload":1,"created_at":0,"changed_at":0,"last_updated_by":"web"}""",
            ),
        )

        val items = remote.fetchAll()

        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertEquals("/todo/objects", request.url.encodedPath)
        assertEquals("Bearer secret", request.headers["Authorization"])
        assertNull(request.headers["X-Last-Known-Revision"])
        assertEquals(listOf(item), items)
    }

    @Test
    fun `mutations carry last known revision and update it from response`() = runTest {
        server.enqueue(list(revision = 5))
        server.enqueue(one(revision = 6))
        server.enqueue(one(revision = 7))
        server.enqueue(one(revision = 8))

        remote.fetchAll()
        remote.create(item)
        remote.update(item)
        remote.delete(item.uid)

        server.takeRequest()
        val create = server.takeRequest()
        val update = server.takeRequest()
        val delete = server.takeRequest()
        assertEquals("POST /todo/objects 5", create.summary())
        assertEquals("PUT /todo/objects/${item.uid} 6", update.summary())
        assertEquals("DELETE /todo/objects/${item.uid} 7", delete.summary())
        assertEquals("Bearer secret", delete.headers["Authorization"])
    }

    @Test
    fun `without known revision the list is loaded first`() = runTest {
        server.enqueue(list(revision = 10))
        server.enqueue(one(revision = 11))

        remote.create(item)

        assertEquals("GET", server.takeRequest().method)
        assertEquals("POST /todo/objects 10", server.takeRequest().summary())
    }

    @Test
    fun `unsynchronizedData reloads revision and repeats the operation`() = runTest {
        server.enqueue(list(revision = 5))
        server.enqueue(error(400, "unsynchronizedData"))
        server.enqueue(list(revision = 9))
        server.enqueue(one(revision = 10))
        server.enqueue(one(revision = 11))

        remote.fetchAll()
        remote.create(item)
        remote.update(item)

        server.takeRequest()
        assertEquals("POST /todo/objects 5", server.takeRequest().summary())
        assertEquals("GET", server.takeRequest().method)
        assertEquals("POST /todo/objects 9", server.takeRequest().summary())
        assertEquals("PUT /todo/objects/${item.uid} 10", server.takeRequest().summary())
    }

    @Test
    fun `update of unknown object creates it`() = runTest {
        server.enqueue(list(revision = 1))
        server.enqueue(error(404, "Item not found"))
        server.enqueue(one(revision = 2))

        remote.fetchAll()
        remote.update(item)

        server.takeRequest()
        assertEquals("PUT /todo/objects/${item.uid} 1", server.takeRequest().summary())
        assertEquals("POST /todo/objects 1", server.takeRequest().summary())
    }

    @Test(expected = retrofit2.HttpException::class)
    fun `other errors go up to repository`() = runTest {
        server.enqueue(error(401, "Unauthorized"))

        remote.fetchAll()
    }

    private fun mockwebserver3.RecordedRequest.summary() =
        "$method ${url.encodedPath} ${headers["X-Last-Known-Revision"]}"
}
