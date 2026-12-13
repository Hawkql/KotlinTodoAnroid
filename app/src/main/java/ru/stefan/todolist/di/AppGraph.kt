package ru.stefan.todolist.di

import android.content.Context
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.Dispatchers
import org.slf4j.LoggerFactory
import ru.stefan.todolist.data.local.FileStorage
import ru.stefan.todolist.ui.list.FileTodoListService
import ru.stefan.todolist.ui.list.TodoListReducer
import ru.stefan.todolist.ui.list.TodoListService
import ru.stefan.todolist.ui.list.TodoListViewModel
import java.io.File
import java.time.Clock

class AppGraph(context: Context) {

    private val clock: Clock = Clock.systemDefaultZone()

    private val storage = FileStorage(
        file = File(context.filesDir, TODOS_FILE),
        clock = clock,
    )

    private val todoListService: TodoListService = FileTodoListService(
        storage = storage,
        ioDispatcher = Dispatchers.IO,
    )

    val todoListViewModelFactory: ViewModelProvider.Factory = viewModelFactory {
        initializer {
            TodoListViewModel(
                service = todoListService,
                reduce = TodoListReducer::reduce,
                log = LoggerFactory.getLogger(TodoListViewModel::class.java),
            )
        }
    }

    private companion object {
        const val TODOS_FILE = "todos.json"
    }
}
