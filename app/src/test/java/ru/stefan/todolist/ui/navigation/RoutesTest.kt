package ru.stefan.todolist.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.UUID

class RoutesTest {

    @Test
    fun `new todo route has no id`() {
        assertEquals("edit", Routes.edit())
    }

    @Test
    fun `existing todo route passes only id`() {
        val id = UUID.fromString("123e4567-e89b-12d3-a456-426614174000")
        assertEquals("edit?todoId=123e4567-e89b-12d3-a456-426614174000", Routes.edit(id))
    }

    @Test
    fun `color picker route keeps negative argb`() {
        assertEquals("colorPicker?color=-16777216", Routes.colorPicker(0xFF000000.toInt()))
    }
}
