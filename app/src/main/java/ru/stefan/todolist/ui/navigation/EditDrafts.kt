package ru.stefan.todolist.ui.navigation

import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import ru.stefan.todolist.ui.edit.EditTodoState

class EditDrafts(initial: Map<String, EditTodoState> = emptyMap()) {

    private val drafts = LinkedHashMap(initial)

    operator fun get(todoId: String?): EditTodoState? = drafts[key(todoId)]

    fun put(todoId: String?, state: EditTodoState) {
        drafts[key(todoId)] = state
    }

    fun remove(todoId: String?) {
        drafts.remove(key(todoId))
    }

    companion object {
        private const val NEW_TODO_KEY = "new"

        private fun key(todoId: String?) = todoId ?: NEW_TODO_KEY

        val Saver: Saver<EditDrafts, Any> = listSaver(
            save = { editDrafts ->
                editDrafts.drafts.flatMap { (key, state) ->
                    listOf(key, with(EditTodoState.Saver) { save(state) })
                }
            },
            restore = { saved ->
                EditDrafts(
                    saved.chunked(2).associate { (key, state) ->
                        key as String to EditTodoState.Saver.restore(state!!)!!
                    },
                )
            },
        )
    }
}
