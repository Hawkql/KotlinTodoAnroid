package ru.stefan.todolist

import android.app.Application
import ru.stefan.todolist.di.AppGraph

class TodoApplication : Application() {

    lateinit var graph: AppGraph
        private set

    override fun onCreate() {
        super.onCreate()
        graph = AppGraph(this)
    }
}
