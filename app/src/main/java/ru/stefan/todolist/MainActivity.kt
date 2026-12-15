package ru.stefan.todolist

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import org.slf4j.LoggerFactory
import ru.stefan.todolist.ui.list.TodoListViewModel
import ru.stefan.todolist.ui.navigation.TodoNavHost
import ru.stefan.todolist.ui.theme.ToDosTheme

class MainActivity : ComponentActivity() {

    private val log = LoggerFactory.getLogger(MainActivity::class.java)

    private val graph by lazy { (application as TodoApplication).graph }

    private val listViewModel: TodoListViewModel by viewModels { graph.todoListViewModelFactory }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        log.info("onCreate: savedInstanceState={}", savedInstanceState != null)
        enableEdgeToEdge()

        setContent {
            ToDosTheme {
                TodoNavHost(
                    listViewModel = listViewModel,
                    editViewModelFactory = graph.editTodoViewModelFactory,
                )
            }
        }
    }

    override fun onDestroy() {
        log.info("onDestroy: isFinishing={}", isFinishing)
        super.onDestroy()
    }
}
