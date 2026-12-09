package ru.stefan.todolist.ui.colorpicker

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import org.junit.Assert.assertEquals
import org.junit.Test

class HsvColorTest {

    @Test
    fun `pure colors map to known hsv`() {
        assertEquals(HsvColor(0f, 1f, 1f), HsvColor.from(Color.Red))
        assertEquals(HsvColor(120f, 1f, 1f), HsvColor.from(Color.Green))
        assertEquals(HsvColor(240f, 1f, 1f), HsvColor.from(Color.Blue))
    }

    @Test
    fun `gray has no saturation`() {
        val hsv = HsvColor.from(Color(0xFF808080))
        assertEquals(0f, hsv.saturation, 0.001f)
        assertEquals(0.502f, hsv.value, 0.001f)
        assertEquals(HsvColor(0f, 0f, 0f), HsvColor.from(Color.Black))
    }

    @Test
    fun `color survives round trip through hsv`() {
        listOf(0xFF2196F3, 0xFFFF9800, 0xFF9C27B0, 0xFF00897B, 0xFFFFFFFF).forEach { argb ->
            val color = Color(argb)
            assertEquals(color.toArgb(), HsvColor.from(color).toColor().toArgb())
        }
    }

    @Test
    fun `hex shows rgb without alpha`() {
        assertEquals("#2196F3", Color(0xFF2196F3).toHex())
    }
}
