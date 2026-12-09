package ru.stefan.todolist.ui.colorpicker

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import ru.stefan.todolist.R
import ru.stefan.todolist.ui.theme.ToDosTheme

@Composable
fun ColorPicker(
    color: Color,
    onColorChange: (Color) -> Unit,
    modifier: Modifier = Modifier,
) {
    var hsv by remember { mutableStateOf(HsvColor.from(color)) }
    LaunchedEffect(color) {
        if (hsv.toColor().toArgb() != color.toArgb()) hsv = HsvColor.from(color)
    }
    val update: (HsvColor) -> Unit = { new ->
        hsv = new
        onColorChange(new.toColor())
    }

    BoxWithConstraints(modifier) {
        val wide = maxWidth > maxHeight
        if (wide) {
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                ColorControls(
                    hsv = hsv,
                    onChange = update,
                    modifier = Modifier.width(240.dp),
                )
                ColorPalette(
                    hsv = hsv,
                    onChange = update,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
                ColorControls(hsv = hsv, onChange = update, modifier = Modifier.fillMaxWidth())
                ColorPalette(
                    hsv = hsv,
                    onChange = update,
                    modifier = Modifier.fillMaxWidth().weight(1f),
                )
            }
        }
    }
}

@Composable
private fun ColorControls(
    hsv: HsvColor,
    onChange: (HsvColor) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CurrentColorSwatch(color = hsv.toColor())
            Text(
                text = hsv.toColor().toHex(),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(start = 16.dp),
            )
        }
        BrightnessSlider(value = hsv.value, onValueChange = { onChange(hsv.copy(value = it)) })
    }
}

@Composable
fun CurrentColorSwatch(color: Color, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier
            .size(72.dp)
            .background(color, shape)
            .border(1.dp, MaterialTheme.colorScheme.outline, shape),
    )
}

@Composable
private fun BrightnessSlider(value: Float, onValueChange: (Float) -> Unit) {
    Column {
        Text(stringResource(R.string.color_picker_brightness), style = MaterialTheme.typography.labelLarge)
        Slider(value = value, onValueChange = onValueChange, valueRange = 0f..1f)
    }
}

@Composable
private fun ColorPalette(
    hsv: HsvColor,
    onChange: (HsvColor) -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentHsv by rememberUpdatedState(hsv)
    val currentOnChange by rememberUpdatedState(onChange)
    val shape = RoundedCornerShape(12.dp)

    Canvas(
        modifier
            .border(1.dp, MaterialTheme.colorScheme.outline, shape)
            .pointerInput(Unit) {
                fun pick(position: Offset) {
                    currentOnChange(currentHsv.withPosition(position, size))
                }
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    pick(down.position)
                    drag(down.id) { change ->
                        change.consume()
                        pick(change.position)
                    }
                }
            },
    ) {
        val hues = HUE_STOPS.map { Color.hsv(it, 1f, hsv.value) }
        val corner = CornerRadius(12.dp.toPx())
        drawRoundRect(Brush.horizontalGradient(hues), cornerRadius = corner)
        drawRoundRect(
            Brush.verticalGradient(listOf(Color.Transparent, Color.hsv(0f, 0f, hsv.value))),
            cornerRadius = corner,
        )

        val center = Offset(
            x = hsv.hue / 360f * size.width,
            y = (1f - hsv.saturation) * size.height,
        )
        val radius = 14.dp.toPx()
        drawCircle(hsv.toColor(), radius, center)
        drawCircle(Color.White, radius, center, style = Stroke(3.dp.toPx()))
        drawCircle(Color.Black, radius + 1.5.dp.toPx(), center, style = Stroke(1.dp.toPx()))
    }
}

private fun HsvColor.withPosition(position: Offset, size: IntSize): HsvColor {
    if (size.width == 0 || size.height == 0) return this
    return copy(
        hue = (position.x / size.width).coerceIn(0f, 1f) * 360f,
        saturation = 1f - (position.y / size.height).coerceIn(0f, 1f),
    )
}

private val HUE_STOPS = listOf(0f, 60f, 120f, 180f, 240f, 300f, 360f)

fun Color.toHex(): String = "#%06X".format(toArgb() and 0xFFFFFF)

@Preview(showBackground = true, heightDp = 640)
@Composable
private fun ColorPickerPreview() {
    ToDosTheme(dynamicColor = false) {
        var color by remember { mutableStateOf(Color(0xFF2196F3)) }
        ColorPicker(color = color, onColorChange = { color = it }, modifier = Modifier.fillMaxSize().padding(16.dp))
    }
}

@Preview(showBackground = true, widthDp = 800, heightDp = 360)
@Composable
private fun ColorPickerLandscapePreview() {
    ToDosTheme(dynamicColor = false) {
        var color by remember { mutableStateOf(Color(0xFFE91E63)) }
        ColorPicker(color = color, onColorChange = { color = it }, modifier = Modifier.fillMaxSize().padding(16.dp))
    }
}
