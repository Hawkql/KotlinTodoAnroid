package ru.stefan.todolist.ui.list

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.slf4j.helpers.NOPLogger
import ru.stefan.todolist.domain.model.Importance
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class)
class TodoListViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun item(text: String) =
        TodoListItem(UUID.randomUUID(), text, Importance.NORMAL, -1, null, isDone = false)

    /**
     * Поддельный сервис: список живёт в MutableStateFlow (как в репозитории).
     * Первое обновление медленное (500 мс) и падает, второе быстрое (100 мс) и успешное.
     */
    private inner class FakeService : TodoListService {
        val items = MutableStateFlow(listOf(item("из кэша")))
        private var refreshes = 0

        override fun observeItems(): Flow<TodoListAction> = items.map { TodoListAction.ItemsChanged(it) }

        override suspend fun refresh(requestId: Long): TodoListAction {
            refreshes++
            return if (refreshes == 1) {
                delay(500)
                TodoListAction.RefreshFailed(requestId)
            } else {
                delay(100)
                TodoListAction.RefreshFinished(requestId)
            }
        }

        override suspend fun save(item: TodoListItem): TodoListAction? {
            items.value = items.value.map { if (it.uid == item.uid) item else it }
            return null
        }

        override suspend fun delete(uid: UUID): TodoListAction? = null
        override suspend fun restore(index: Int, item: TodoListItem): TodoListAction? = null
    }

    private val naiveReduce: TodoListReduce = { state, action ->
        if (action is TodoListAction.RefreshFailed) {
            TodoListUpdate(state.copy(isLoading = false, error = TodoListError.LOAD))
        } else {
            TodoListReducer.reduce(state, action)
        }
    }

    @Test
    fun `list follows repository flow`() = runTest(dispatcher) {
        val service = FakeService()
        val vm = TodoListViewModel(service, TodoListReducer::reduce, NOPLogger.NOP_LOGGER)
        advanceUntilIdle()

        val first = vm.state.value.items.single()
        vm.dispatch(TodoListAction.ToggleDone(first.uid, isDone = true))
        advanceUntilIdle()

        assertEquals(listOf(first.copy(isDone = true)), vm.state.value.items)
    }

    @Test
    fun `naive reducer shows error of the stale refresh`() = runTest(dispatcher) {
        val vm = TodoListViewModel(FakeService(), naiveReduce, NOPLogger.NOP_LOGGER) // обновление #1, медленное
        vm.dispatch(TodoListAction.Refresh) // #2, быстрое
        advanceUntilIdle()

        assertEquals(TodoListError.LOAD, vm.state.value.error)
    }

    @Test
    fun `reducer ignores late answer of older refresh`() = runTest(dispatcher) {
        val vm = TodoListViewModel(FakeService(), TodoListReducer::reduce, NOPLogger.NOP_LOGGER)
        vm.dispatch(TodoListAction.Refresh)
        advanceUntilIdle()

        assertNull(vm.state.value.error)
        assertFalse(vm.state.value.isLoading)
    }
}
