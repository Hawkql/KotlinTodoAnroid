package ru.stefan.todolist.ui.list

import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import ru.stefan.todolist.R
import ru.stefan.todolist.domain.model.Importance
import ru.stefan.todolist.domain.model.TodoItem
import ru.stefan.todolist.ui.components.AppIcons
import ru.stefan.todolist.ui.theme.ToDosTheme
import java.time.LocalDateTime
import java.util.UUID

private val FabSpace = 88.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodoListScreen(
    items: List<TodoItem>,
    onItemClick: (UUID) -> Unit,
    onAddClick: () -> Unit,
    onDoneChange: (TodoItem, Boolean) -> Unit,
    onDelete: (TodoItem) -> Unit,
    onRestore: (index: Int, item: TodoItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val deletedMessage = stringResource(R.string.list_deleted)
    val undoLabel = stringResource(R.string.list_undo)

    val deleteWithUndo: (TodoItem) -> Unit = { item ->
        val index = items.indexOf(item)
        onDelete(item)
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = deletedMessage,
                actionLabel = undoLabel,
                withDismissAction = true,
                duration = SnackbarDuration.Long,
            )
            if (result == SnackbarResult.ActionPerformed) onRestore(index, item)
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = { TopAppBar(title = { Text(stringResource(R.string.list_title)) }) },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddClick) {
                Icon(AppIcons.Add, contentDescription = stringResource(R.string.list_add))
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        if (items.isEmpty()) {
            EmptyList(Modifier.padding(innerPadding))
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
                    items(items, key = { it.uid }) { item ->
                        SwipeToDeleteBox(
                            onDelete = { deleteWithUndo(item) },
                            modifier = Modifier.animateItem(),
                        ) {
                            TodoRow(
                                item = item,
                                onClick = { onItemClick(item.uid) },
                                onDoneChange = { onDoneChange(item, it) },
                            )
                        }
                        HorizontalDivider()
                    }
                }
            }
        }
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

internal val previewItems = listOf(
    TodoItem(text = "Купить хлеб", importance = Importance.NORMAL),
    TodoItem(
        text = "Подготовиться к защите ДЗ: повторить навигацию, подъём состояния, " +
            "ключи в LazyColumn и SwipeToDismissBox, проверить поворот экрана",
        importance = Importance.HIGH,
        color = android.graphics.Color.valueOf(0xFFFFEB3B.toInt()),
        deadline = LocalDateTime.of(2026, 12, 31, 23, 59),
    ),
    TodoItem(text = "Полить цветы", importance = Importance.LOW, isDone = true),
    TodoItem(
        text = "Позвонить маме",
        importance = Importance.NORMAL,
        color = android.graphics.Color.valueOf(0xFF4CAF50.toInt()),
    ),
)

@Preview(name = "Список", showSystemUi = true, device = "spec:width=411dp,height=891dp")
@Composable
private fun TodoListScreenPreview() {
    ToDosTheme(dynamicColor = false) {
        TodoListScreen(previewItems, {}, {}, { _, _ -> }, {}, { _, _ -> })
    }
}

@Preview(name = "Пустой список", showSystemUi = true, device = "spec:width=411dp,height=891dp")
@Composable
private fun TodoListScreenEmptyPreview() {
    ToDosTheme(dynamicColor = false) {
        TodoListScreen(emptyList(), {}, {}, { _, _ -> }, {}, { _, _ -> })
    }
}
