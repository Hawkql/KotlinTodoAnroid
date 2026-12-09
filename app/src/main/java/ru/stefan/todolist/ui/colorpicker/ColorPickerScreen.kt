package ru.stefan.todolist.ui.colorpicker

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ru.stefan.todolist.R
import ru.stefan.todolist.ui.components.AppIcons
import ru.stefan.todolist.ui.theme.ToDosTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ColorPickerScreen(
    initialColor: Color,
    onDone: (Color) -> Unit,
    onCancel: () -> Unit,
) {
    var argb by rememberSaveable { mutableIntStateOf(initialColor.toArgb()) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.color_picker_title)) },
                navigationIcon = {
                    IconButton(onClick = onCancel) {
                        Icon(AppIcons.Close, contentDescription = stringResource(R.string.close))
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .padding(16.dp)
                .fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            ColorPicker(
                color = Color(argb),
                onColorChange = { argb = it.toArgb() },
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 840.dp)
                    .fillMaxWidth(),
            )
            Button(
                onClick = { onDone(Color(argb)) },
                modifier = Modifier.widthIn(min = 200.dp),
            ) {
                Text(stringResource(R.string.color_picker_done))
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ColorPickerScreenPreview() {
    ToDosTheme(dynamicColor = false) {
        ColorPickerScreen(initialColor = Color(0xFF4CAF50), onDone = {}, onCancel = {})
    }
}
