package ru.stefan.todolist.ui.colorpicker

import androidx.compose.ui.graphics.Color
import kotlin.math.max
import kotlin.math.min

data class HsvColor(
    val hue: Float,
    val saturation: Float,
    val value: Float,
) {
    fun toColor(): Color = Color.hsv(
        hue = hue.coerceIn(0f, 360f),
        saturation = saturation.coerceIn(0f, 1f),
        value = value.coerceIn(0f, 1f),
    )

    companion object {
        fun from(color: Color): HsvColor {
            val r = color.red
            val g = color.green
            val b = color.blue
            val maxC = max(r, max(g, b))
            val minC = min(r, min(g, b))
            val delta = maxC - minC

            val hue = when {
                delta == 0f -> 0f
                maxC == r -> 60f * (((g - b) / delta).mod(6f))
                maxC == g -> 60f * (((b - r) / delta) + 2f)
                else -> 60f * (((r - g) / delta) + 4f)
            }
            val saturation = if (maxC == 0f) 0f else delta / maxC
            return HsvColor(hue = hue, saturation = saturation, value = maxC)
        }
    }
}
