package ru.stefan.todolist.ui.edit

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ru.stefan.todolist.R
import ru.stefan.todolist.ui.components.AppIcons
import ru.stefan.todolist.ui.theme.ToDosTheme

val PresetColors: List<Color> = listOf(
    Color.White,
    Color(0xFFF44336),
    Color(0xFFFF9800),
    Color(0xFFFFEB3B),
    Color(0xFF4CAF50),
    Color(0xFF2196F3),
    Color(0xFF9C27B0),
)

private val SquareSize = 44.dp
private val SquareShape = RoundedCornerShape(4.dp)

@Composable
fun ColorSection(
    selected: Color,
    customColor: Color?,
    onColorSelected: (Color) -> Unit,
    onOpenColorPicker: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.edit_color_title), style = MaterialTheme.typography.titleMedium)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PresetColors.forEach { color ->
                ColorSquare(
                    color = color,
                    selected = color == selected,
                    onClick = { onColorSelected(color) },
                )
            }
            CustomColorSquare(
                customColor = customColor,
                selected = customColor != null && customColor == selected && selected !in PresetColors,
                onClick = { if (customColor == null) onOpenColorPicker() else onColorSelected(customColor) },
                onLongClick = onOpenColorPicker,
            )
        }
        Text(
            text = stringResource(R.string.edit_color_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun ColorSquare(
    color: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(SquareSize)
            .background(color, SquareShape)
            .border(1.5.dp, Color.Black, SquareShape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) SelectedMark(background = color)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CustomColorSquare(
    customColor: Color?,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val description = stringResource(R.string.edit_color_custom)
    val fill = if (customColor == null) {
        Modifier.background(Brush.sweepGradient(PaletteColors), SquareShape)
    } else {
        Modifier.background(customColor, SquareShape)
    }
    Box(
        modifier = modifier
            .size(SquareSize)
            .then(fill)
            .border(1.5.dp, Color.Black, SquareShape)
            .combinedClickable(role = Role.RadioButton, onClick = onClick, onLongClick = onLongClick)
            .semantics {
                this.selected = selected
                contentDescription = description
            },
        contentAlignment = Alignment.Center,
    ) {
        if (selected && customColor != null) SelectedMark(background = customColor)
        if (customColor != null) {
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(3.dp)
                    .size(10.dp)
                    .background(Brush.sweepGradient(PaletteColors), RoundedCornerShape(50)),
            )
        }
    }
}

@Composable
private fun SelectedMark(background: Color) {
    Icon(
        imageVector = AppIcons.Check,
        contentDescription = stringResource(R.string.selected),
        tint = if (background.luminance() > 0.5f) Color.Black else Color.White,
    )
}

private val PaletteColors = listOf(
    Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red,
)

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun ColorSectionPreview() {
    ToDosTheme(dynamicColor = false) {
        ColorSection(
            selected = PresetColors[4],
            customColor = null,
            onColorSelected = {},
            onOpenColorPicker = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun ColorSectionCustomSelectedPreview() {
    ToDosTheme(dynamicColor = false) {
        ColorSection(
            selected = Color(0xFF00897B),
            customColor = Color(0xFF00897B),
            onColorSelected = {},
            onOpenColorPicker = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}
