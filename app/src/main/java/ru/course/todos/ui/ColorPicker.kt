package ru.course.todos.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp

@Composable
fun ColorPicker(initial: Int, confirm: (Int) -> Unit, close: () -> Unit) {
    val hsv =
        remember(initial) { FloatArray(3).also { android.graphics.Color.colorToHSV(initial, it) } }
    var hue by rememberSaveable { mutableFloatStateOf(hsv[0]) };
    var saturation by rememberSaveable { mutableFloatStateOf(hsv[1]) };
    var brightness by rememberSaveable { mutableFloatStateOf(hsv[2]) }
    val current = Color.hsv(hue, saturation, brightness)
    AlertDialog(
        onDismissRequest = close,
        title = { Text("Выбор цвета") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    Modifier
                     .size(48.dp)
                     .background(current, RoundedCornerShape(10.dp))
                     .border(1.dp, Color.Gray, RoundedCornerShape(10.dp))
                )
                Text("Яркость"); Slider(brightness, { brightness = it })
                Canvas(
                    Modifier
                     .fillMaxWidth()
                     .height(190.dp)
                     .pointerInput(Unit) {
                      detectTapGestures { p ->
                       hue = (p.x / size.width * 359.9f).coerceIn(0f, 359.9f); saturation =
                       (p.y / size.height).coerceIn(0f, 1f)
                      }
                     }
                     .pointerInput(Unit) {
                      detectDragGestures { change, _ ->
                       change.consume(); hue =
                       (change.position.x / size.width * 359.9f).coerceIn(
                        0f,
                        359.9f
                       ); saturation = (change.position.y / size.height).coerceIn(0f, 1f)
                      }
                     }) {
                    drawRect(Brush.horizontalGradient((0..6).map {
                        Color.hsv(
                            (it * 60f).coerceAtMost(
                                359.9f
                            ), 1f, brightness
                        )
                    })); drawRect(
                    Brush.verticalGradient(
                        listOf(
                            Color.hsv(0f, 0f, brightness),
                            Color.Transparent
                        )
                    )
                );
                    val point =
                        Offset(hue / 359.9f * size.width, saturation * size.height); drawCircle(
                    Color.Black,
                    12.dp.toPx(),
                    point
                ); drawCircle(current, 9.dp.toPx(), point)
                }
            }
        },
        confirmButton = { TextButton(onClick = { confirm(current.toArgb()) }) { Text("Выбрать") } },
        dismissButton = { TextButton(onClick = close) { Text("Отмена") } })
}
