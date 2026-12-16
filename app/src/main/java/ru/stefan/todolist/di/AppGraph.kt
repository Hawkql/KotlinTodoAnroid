package ru.stefan.todolist.di

import android.content.Context
import android.os.Build
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.slf4j.LoggerFactory
import ru.stefan.todolist.BuildConfig
import ru.stefan.todolist.data.local.FileStorage
import ru.stefan.todolist.data.local.TodoCache
import ru.stefan.todolist.data.remote.NetworkTodoRemoteDataSource
import ru.stefan.todolist.data.remote.StorageObjectMapper
import ru.stefan.todolist.data.remote.TodoRemoteDataSource
import ru.stefan.todolist.data.remote.api.TodoApiFactory
import ru.stefan.todolist.data.repository.DefaultTodoRepository
import ru.stefan.todolist.data.repository.TodoRepository
import ru.stefan.todolist.ui.edit.EditTodoViewModel
import ru.stefan.todolist.ui.list.RepositoryTodoListService
import ru.stefan.todolist.ui.list.TodoListReducer
import ru.stefan.todolist.ui.list.TodoListService
import ru.stefan.todolist.ui.list.TodoListViewModel
import ru.stefan.todolist.ui.navigation.Routes
import java.io.File
import java.time.Clock
import java.util.UUID

class AppGraph(context: Context) {

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val clock: Clock = Clock.systemDefaultZone()

    private val storage = FileStorage(
        file = File(context.filesDir, TODOS_FILE),
        clock = clock,
    )

    private val cache = TodoCache(
        storage = storage,
        ioDispatcher = Dispatchers.IO,
    )

    private val remote: TodoRemoteDataSource = NetworkTodoRemoteDataSource(
        api = TodoApiFactory.create(
            baseUrl = BuildConfig.TODO_API_URL,
            token = BuildConfig.TODO_API_TOKEN,
            log = LoggerFactory.getLogger("OkHttp"),
        ),
        mapper = StorageObjectMapper(
            deviceId = "${Build.MANUFACTURER} ${Build.MODEL}",
            clock = clock,
        ),
        log = LoggerFactory.getLogger(NetworkTodoRemoteDataSource::class.java),
    )

    private val repository: TodoRepository = DefaultTodoRepository(
        cache = cache,
        remote = remote,
        externalScope = applicationScope,
        log = LoggerFactory.getLogger(DefaultTodoRepository::class.java),
    )

    private val todoListService: TodoListService = RepositoryTodoListService(
        repository = repository,
        log = LoggerFactory.getLogger(RepositoryTodoListService::class.java),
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

    val editTodoViewModelFactory: ViewModelProvider.Factory = viewModelFactory {
        initializer {
            EditTodoViewModel(
                todoId = createSavedStateHandle().todoId(),
                repository = repository,
                log = LoggerFactory.getLogger(EditTodoViewModel::class.java),
            )
        }
    }

    private fun SavedStateHandle.todoId(): UUID? =
        get<String>(Routes.ARG_TODO_ID)?.let { runCatching { UUID.fromString(it) }.getOrNull() }

    private companion object {
        const val TODOS_FILE = "todos.json"
    }
}
