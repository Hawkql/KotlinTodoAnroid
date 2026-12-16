package ru.stefan.todolist.ui.list

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ru.stefan.todolist.R
import ru.stefan.todolist.domain.model.Importance
import ru.stefan.todolist.ui.components.AppIcons
import ru.stefan.todolist.ui.theme.ToDosTheme
import java.time.LocalDateTime
import java.util.UUID

/**
 * Компоненты главного экрана (ДЗ-5, задание 1): вход → выход, зависимости.
 *
 * - TodoListScreen: TodoListState → TodoListAction (onAction), onItemClick(uid), onAddClick.
 *   Зависимостей нет.
 * - TodoRow: TodoListItem → onClick, onDoneChange(Boolean). Зависимостей нет.
 * - SwipeToDeleteBox: content → onDelete. Внутри только состояние жеста (не состояние экрана).
 * - Snackbar «Дело удалено»: state.lastDeleted → UndoDelete / UndoDismissed.
 * - Snackbar ошибки: state.error → ErrorShown.
 * - TodoListReducer.reduce: (TodoListState, TodoListAction) → TodoListUpdate (состояние + эффекты).
 *   Чистая функция, зависимостей нет.
 * - TodoListViewModel: TodoListAction → StateFlow<TodoListState>.
 *   Зависимости: TodoListService, функция reduce, Logger.
 * - TodoListService (RepositoryTodoListService): Flow списка → ItemsChanged;
 *   эффект → команда репозиторию, ошибка → RefreshFailed / CommandFailed.
 *   Зависимости: TodoRepository, Logger.
 * - TodoRepository (DefaultTodoRepository): Flow<List<TodoItem>> + suspend-команды.
 *   Зависимости: TodoCache (файл, работает на фоновом потоке), TodoRemoteDataSource (сеть: Retrofit + OkHttp), CoroutineScope.
 * - AppGraph: создаёт и связывает хранилище, кэш, сеть, репозиторий, сервис, фабрики ViewModel.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodoListScreen(
    state: TodoListState,
    onAction: (TodoListAction) -> Unit,
    onItemClick: (UUID) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }

    UndoSnackbar(state.lastDeleted, snackbarHostState, onAction)
    ErrorSnackbar(state.error, snackbarHostState, onAction)

    Scaffold(
        modifier = modifier,
        topBar = {
            Column {
                TopAppBar(
                    title = { Text(stringResource(R.string.list_title)) },
                    actions = {
                        IconButton(onClick = { onAction(TodoListAction.Refresh) }) {
                            Icon(AppIcons.Refresh, contentDescription = stringResource(R.string.list_refresh))
                        }
                    },
                )
                if (state.isLoading) LinearProgressIndicator(Modifier.fillMaxWidth())
            }
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddClick) {
                Icon(AppIcons.Add, contentDescription = stringResource(R.string.list_add))
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        if (state.items.isEmpty()) {
            if (!state.isLoading) EmptyList(Modifier.padding(innerPadding))
        } else {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 840.dp)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(
                        top = innerPadding.calculateTopPadding(),
                        bottom = innerPadding.calculateBottomPadding() + FabSpace,
                    ),
                ) {
                    items(state.items, key = { it.uid }) { item ->
                        SwipeToDeleteBox(
                            onDelete = { onAction(TodoListAction.Delete(item.uid)) },
                            modifier = Modifier.animateItem(),
                        ) {
                            TodoRow(
                                item = item,
                                onClick = { onItemClick(item.uid) },
                                onDoneChange = { onAction(TodoListAction.ToggleDone(item.uid, it)) },
                            )
                        }
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}

private val FabSpace = 88.dp

@Composable
private fun UndoSnackbar(
    deleted: DeletedItem?,
    snackbarHostState: SnackbarHostState,
    onAction: (TodoListAction) -> Unit,
) {
    val message = stringResource(R.string.list_deleted)
    val undoLabel = stringResource(R.string.list_undo)
    LaunchedEffect(deleted) {
        if (deleted == null) return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = message,
            actionLabel = undoLabel,
            withDismissAction = true,
            duration = SnackbarDuration.Long,
        )
        onAction(
            if (result == SnackbarResult.ActionPerformed) {
                TodoListAction.UndoDelete
            } else {
                TodoListAction.UndoDismissed(deleted.item.uid)
            },
        )
    }
}

@Composable
private fun ErrorSnackbar(
    error: TodoListError?,
    snackbarHostState: SnackbarHostState,
    onAction: (TodoListAction) -> Unit,
) {
    val message = when (error) {
        TodoListError.LOAD -> stringResource(R.string.list_error_load)
        TodoListError.SAVE -> stringResource(R.string.list_error_save)
        null -> null
    }
    LaunchedEffect(error) {
        if (message == null) return@LaunchedEffect
        snackbarHostState.showSnackbar(message, withDismissAction = true)
        onAction(TodoListAction.ErrorShown)
    }
}

@Composable
private fun EmptyList(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Text(
            text = stringResource(R.string.list_empty),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

private fun previewItem(
    text: String,
    importance: Importance = Importance.NORMAL,
    colorArgb: Int = 0xFFFFFFFF.toInt(),
    deadline: LocalDateTime? = null,
    isDone: Boolean = false,
) = TodoListItem(UUID.randomUUID(), text, importance, colorArgb, deadline, isDone)

internal val previewItems = listOf(
    previewItem("Купить хлеб"),
    previewItem(
        text = "Подготовиться к защите ДЗ: повторить навигацию, подъём состояния, " +
            "ключи в LazyColumn и SwipeToDismissBox, проверить поворот экрана",
        importance = Importance.HIGH,
        colorArgb = 0xFFFFEB3B.toInt(),
        deadline = LocalDateTime.of(2026, 12, 31, 23, 59),
    ),
    previewItem("Полить цветы", importance = Importance.LOW, isDone = true),
    previewItem("Позвонить маме", colorArgb = 0xFF4CAF50.toInt()),
)

@Preview(name = "Список", showSystemUi = true, device = "spec:width=411dp,height=891dp")
@Composable
private fun TodoListScreenPreview() {
    ToDosTheme(dynamicColor = false) {
        TodoListScreen(TodoListState(items = previewItems), {}, {}, {})
    }
}

@Preview(name = "Загрузка", showSystemUi = true, device = "spec:width=411dp,height=891dp")
@Composable
private fun TodoListScreenLoadingPreview() {
    ToDosTheme(dynamicColor = false) {
        TodoListScreen(TodoListState(isLoading = true), {}, {}, {})
    }
}

@Preview(name = "Пустой список", showSystemUi = true, device = "spec:width=411dp,height=891dp")
@Composable
private fun TodoListScreenEmptyPreview() {
    ToDosTheme(dynamicColor = false) {
        TodoListScreen(TodoListState(), {}, {}, {})
    }
}
