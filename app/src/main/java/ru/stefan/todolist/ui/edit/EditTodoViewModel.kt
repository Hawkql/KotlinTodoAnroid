package ru.stefan.todolist.ui.edit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.slf4j.Logger
import ru.stefan.todolist.data.repository.TodoRepository
import ru.stefan.todolist.domain.model.TodoItem
import java.util.UUID
import kotlin.coroutines.cancellation.CancellationException

data class EditTodoUiState(
    val initial: EditTodoState? = null,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
)

class EditTodoViewModel(
    private val todoId: UUID?,
    private val repository: TodoRepository,
    private val log: Logger,
) : ViewModel() {

    private val _state = MutableStateFlow(EditTodoUiState())
    val state: StateFlow<EditTodoUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val item = todoId?.let { repository.getTodo(it) }
            _state.update { it.copy(initial = item?.let(EditTodoState::from) ?: EditTodoState()) }
        }
    }

    fun save(item: TodoItem) {
        if (_state.value.isSaving) return
        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            try {
                repository.save(item)
                _state.update { it.copy(isSaving = false, isSaved = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                log.error("save {} failed", item.uid, e)
                _state.update { it.copy(isSaving = false) }
            }
        }
    }
}
