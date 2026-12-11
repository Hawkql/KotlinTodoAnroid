package ru.stefan.todolist

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import org.slf4j.LoggerFactory
import ru.stefan.todolist.data.local.FileStorage
import ru.stefan.todolist.ui.TodoStore
import ru.stefan.todolist.ui.navigation.TodoNavHost
import ru.stefan.todolist.ui.theme.ToDosTheme
import java.io.File

class MainActivity : ComponentActivity() {

    private val log = LoggerFactory.getLogger(MainActivity::class.java)

    private val store by lazy {
        TodoStore(FileStorage(File(filesDir, TODOS_FILE)).also { it.load() })
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        log.info("onCreate: savedInstanceState={}", savedInstanceState != null)
        enableEdgeToEdge()

        setContent {
            ToDosTheme {
                TodoNavHost(store = store)
            }
        }
    }

    override fun onDestroy() {
        log.info("onDestroy: isFinishing={}", isFinishing)
        super.onDestroy()
    }

    private companion object {
        const val TODOS_FILE = "todos.json"
    }
}
