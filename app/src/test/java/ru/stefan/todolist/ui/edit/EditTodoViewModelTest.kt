package ru.stefan.todolist.ui.edit

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.slf4j.helpers.NOPLogger
import ru.stefan.todolist.data.repository.TodoRepository
import ru.stefan.todolist.domain.model.Importance
import ru.stefan.todolist.domain.model.TodoItem
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class EditTodoViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private class FakeRepository(items: List<TodoItem>) : TodoRepository {
        val todos = MutableStateFlow(items)
        override fun observeTodos(): Flow<List<TodoItem>> = todos
        override suspend fun getTodo(uid: UUID) = todos.value.find { it.uid == uid }
        override suspend fun save(item: TodoItem) {
            todos.value = todos.value.filterNot { it.uid == item.uid } + item
        }
        override suspend fun restore(index: Int, item: TodoItem) = save(item)
        override suspend fun delete(uid: UUID) {
            todos.value = todos.value.filterNot { it.uid == uid }
        }
        override suspend fun refreshFromBackend() = Unit
    }

    private val existing = TodoItem(text = "Сдать ДЗ-6", importance = Importance.HIGH)

    @Test
    fun `existing todo is loaded from repository`() = runTest(dispatcher) {
        val vm = EditTodoViewModel(existing.uid, FakeRepository(listOf(existing)), NOPLogger.NOP_LOGGER)
        advanceUntilIdle()

        assertEquals(EditTodoState.from(existing), vm.state.value.initial)
    }

    @Test
    fun `new todo starts empty`() = runTest(dispatcher) {
        val vm = EditTodoViewModel(null, FakeRepository(emptyList()), NOPLogger.NOP_LOGGER)
        advanceUntilIdle()

        assertEquals("", vm.state.value.initial?.text)
    }

    @Test
    fun `save goes to repository and list sees it`() = runTest(dispatcher) {
        val repository = FakeRepository(listOf(existing))
        val vm = EditTodoViewModel(existing.uid, repository, NOPLogger.NOP_LOGGER)
        advanceUntilIdle()

        vm.save(existing.copy(text = "Сдать ДЗ-6 вовремя"))
        advanceUntilIdle()

        assertTrue(vm.state.value.isSaved)
        assertEquals("Сдать ДЗ-6 вовремя", repository.todos.value.single().text)
    }
}
