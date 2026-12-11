package ru.stefan.todolist.ui.navigation

import java.util.UUID

object Routes {
    const val LIST = "list"

    const val ARG_TODO_ID = "todoId"
    const val EDIT = "edit?$ARG_TODO_ID={$ARG_TODO_ID}"

    const val ARG_COLOR = "color"
    const val COLOR_PICKER = "colorPicker?$ARG_COLOR={$ARG_COLOR}"

    const val RESULT_PICKED_COLOR = "pickedColor"

    fun edit(todoId: UUID? = null): String =
        if (todoId == null) "edit" else "edit?$ARG_TODO_ID=$todoId"

    fun colorPicker(argb: Int): String = "colorPicker?$ARG_COLOR=$argb"
}
