package ru.stefan.todolist

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import org.slf4j.LoggerFactory
import ru.stefan.todolist.data.local.FileStorage
import ru.stefan.todolist.domain.model.TodoItem
import ru.stefan.todolist.ui.edit.EditTodoRoute
import ru.stefan.todolist.ui.edit.EditTodoState
import ru.stefan.todolist.ui.theme.ToDosTheme
import java.io.File

class MainActivity : ComponentActivity() {

    private val log = LoggerFactory.getLogger(MainActivity::class.java)

    private val storage by lazy {
        FileStorage(File(filesDir, TODOS_FILE)).also { it.load() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        log.info("onCreate: savedInstanceState={}", savedInstanceState != null)
        enableEdgeToEdge()

        setContent {
            ToDosTheme {
                EditTodoRoute(
                    initialState = EditTodoState(),
                    onSave = ::saveItem,
                )
            }
        }
    }

    private fun saveItem(item: TodoItem) {
        log.info("saveItem: {} importance={} done={}", item.uid, item.importance, item.isDone)
        storage.add(item)
        storage.save()
    }

    override fun onDestroy() {
        log.info("onDestroy: isFinishing={}", isFinishing)
        super.onDestroy()
    }

    private companion object {
        const val TODOS_FILE = "todos.json"
    }
}
