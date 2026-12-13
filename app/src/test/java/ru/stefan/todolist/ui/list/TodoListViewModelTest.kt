package ru.stefan.todolist.ui.list

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

    private val oldList = listOf(item("старый ответ"))
    private val newList = listOf(item("свежий ответ"))

    /** Первый запрос отвечает через 500 мс, второй — через 100 мс: второй приходит раньше. */
    private inner class SlowFirstService : TodoListService {
        private var calls = 0

        override suspend fun load(requestId: Long): TodoListAction {
            calls++
            return if (calls == 1) {
                delay(500)
                TodoListAction.ItemsLoaded(requestId, oldList)
            } else {
                delay(100)
                TodoListAction.ItemsLoaded(requestId, newList)
            }
        }

        override suspend fun save(requestId: Long, item: TodoListItem) = error("not used")
        override suspend fun delete(requestId: Long, uid: UUID) = error("not used")
        override suspend fun restore(requestId: Long, index: Int, item: TodoListItem) = error("not used")
    }

    /** Наивный исполнитель: применяет любой ответ, не глядя на номер запроса. */
    private val naiveReduce: TodoListReduce = { state, action ->
        if (action is TodoListAction.ItemsLoaded) {
            TodoListUpdate(state.copy(items = action.items, isLoading = false))
        } else {
            TodoListReducer.reduce(state, action)
        }
    }

    private fun viewModel(reduce: TodoListReduce) =
        TodoListViewModel(SlowFirstService(), reduce, NOPLogger.NOP_LOGGER)

    @Test
    fun `naive reducer shows stale answer`() = runTest(dispatcher) {
        val vm = viewModel(naiveReduce) // init: запрос #1 (медленный)
        vm.dispatch(TodoListAction.Refresh) // запрос #2 (быстрый)
        advanceUntilIdle()

        assertEquals(oldList, vm.state.value.items)
    }

    @Test
    fun `reducer ignores late answer of older request`() = runTest(dispatcher) {
        val vm = viewModel(TodoListReducer::reduce)
        vm.dispatch(TodoListAction.Refresh)
        advanceUntilIdle()

        assertEquals(newList, vm.state.value.items)
        assertFalse(vm.state.value.isLoading)
    }
}
