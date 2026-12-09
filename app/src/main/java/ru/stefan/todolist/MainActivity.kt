package ru.stefan.todolist

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import org.slf4j.LoggerFactory
import ru.stefan.todolist.data.local.FileStorage
import ru.stefan.todolist.domain.model.Importance
import ru.stefan.todolist.domain.model.TodoItem
import ru.stefan.todolist.ui.theme.ToDosTheme
import java.io.File
import java.time.LocalDateTime

class MainActivity : ComponentActivity() {

    private val log = LoggerFactory.getLogger(MainActivity::class.java)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        log.info("onCreate: savedInstanceState={}", savedInstanceState != null)
        enableEdgeToEdge()

        val count = storageExperiment()

        setContent {
            ToDosTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    Greeting(
                        itemsCount = count,
                        modifier = Modifier.padding(innerPadding),
                    )
                }
            }
        }
    }

    /**
     * Временная площадка для проверки FileStorage из ДЗ-1 внутри Android-приложения.
     * Работает в главном потоке — известное ограничение до модуля о корутинах.
     */
    private fun storageExperiment(): Int {
        val file = File(filesDir, TODOS_FILE)
        log.debug("storageExperiment: file={}", file.absolutePath)

        val storage = FileStorage(file)
        storage.load()
        log.info("storageExperiment: {} items loaded from previous run", storage.items.size)

        val milk = TodoItem(text = "Купить молоко", importance = Importance.NORMAL)
        val report = TodoItem(
            text = "Сдать ДЗ-2",
            importance = Importance.HIGH,
            color = Color.valueOf(0xFFFFE082.toInt()),
            deadline = LocalDateTime.now().plusDays(3),
        )
        storage.add(milk)
        storage.add(report)
        storage.add(report.copy(isDone = true))
        storage.remove(milk.uid)
        storage.save()

        val check = FileStorage(file)
        check.load()
        log.info("storageExperiment: {} items after reload", check.items.size)
        return check.items.size
    }

    override fun onDestroy() {
        log.info("onDestroy: isFinishing={}", isFinishing)
        super.onDestroy()
    }

    private companion object {
        const val TODOS_FILE = "todos.json"
    }
}

@Composable
fun Greeting(itemsCount: Int, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = stringResource(R.string.greeting), style = MaterialTheme.typography.headlineMedium)
        Text(text = stringResource(R.string.items_loaded, itemsCount))
    }
}

@Preview(showBackground = true)
@Composable
private fun GreetingPreview() {
    ToDosTheme {
        Greeting(itemsCount = 3)
    }
}
