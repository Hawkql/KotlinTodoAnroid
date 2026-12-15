package ru.stefan.todolist.ui.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.slf4j.Logger

class TodoListViewModel(
    private val service: TodoListService,
    private val reduce: TodoListReduce,
    private val log: Logger,
) : ViewModel() {

    private val _state = MutableStateFlow(TodoListState())
    val state: StateFlow<TodoListState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            service.observeItems().collect(::dispatch)
        }
        dispatch(TodoListAction.Refresh)
    }

    fun dispatch(action: TodoListAction) {
        val update = reduce(_state.value, action)
        log.debug("dispatch: {}", action::class.simpleName)
        _state.value = update.state
        update.effects.forEach(::execute)
    }

    private fun execute(effect: TodoListEffect) {
        viewModelScope.launch {
            val result = when (effect) {
                is TodoListEffect.Refresh -> service.refresh(effect.requestId)
                is TodoListEffect.Save -> service.save(effect.item)
                is TodoListEffect.Delete -> service.delete(effect.uid)
                is TodoListEffect.Restore -> service.restore(effect.index, effect.item)
            }
            result?.let(::dispatch)
        }
    }
}
