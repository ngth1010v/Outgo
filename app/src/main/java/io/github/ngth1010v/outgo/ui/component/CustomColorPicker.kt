package io.github.ngth1010v.outgo.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.ngth1010v.outgo.R
import android.graphics.Color as AndroidColor

/** The rainbow the hue bar draws, red to red. */
private val HueColors = (0..6).map { Color.hsv(it * 60f % 360f, 1f, 1f) }

/** "RRGGBB" for an ARGB color, alpha dropped. */
internal fun hexOf(color: Int): String = "%06X".format(color and 0xFFFFFF)

/** The opaque color six hex digits spell, or null while they are not six yet. */
internal fun parseHex(text: String): Int? =
    if (text.length == 6) text.toIntOrNull(16)?.let { it or 0xFF000000.toInt() } else null

/** Calls [onPosition] on the press and each move of a drag, consuming them so the sheet behind doesn't drag too. */
private suspend fun PointerInputScope.trackDrag(onPosition: (Offset) -> Unit) = awaitEachGesture {
    val down = awaitFirstDown()
    down.consume()
    onPosition(down.position)
    drag(down.id) { it.consume(); onPosition(it.position) }
}

/**
 * Any color: a saturation (across) / brightness (down) square, a hue bar under it, then a preview,
 * a hex field kept in step with both, and an OK button that hands back the color ([onColorChange]
 * only reports it live). The hue is kept
 * apart from the color, so dragging to a gray and back doesn't lose it.
 */
@Composable
fun CustomColorPicker(initial: Int, onDone: (Int) -> Unit, modifier: Modifier = Modifier, onColorChange: (Int) -> Unit = {}) {
    val start = remember { FloatArray(3).also { AndroidColor.colorToHSV(initial, it) } }
    var hue by remember { mutableFloatStateOf(start[0]) }
    var sat by remember { mutableFloatStateOf(start[1]) }
    var value by remember { mutableFloatStateOf(start[2]) }
    var hex by remember { mutableStateOf(hexOf(initial)) }
    val color = AndroidColor.HSVToColor(floatArrayOf(hue, sat, value))
    LaunchedEffect(color) { onColorChange(color) }
    // Read inside the gesture lambdas, which only start once.
    val syncHex by rememberUpdatedState({ hex = hexOf(AndroidColor.HSVToColor(floatArrayOf(hue, sat, value))) })
    val hueColor = Color.hsv(hue, 1f, 1f)
    val svLabel = stringResource(R.string.color_saturation_value)
    val hueLabel = stringResource(R.string.color_hue)

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(2f)
                .clip(RoundedCornerShape(8.dp))
                .semantics { contentDescription = svLabel }
                .pointerInput(Unit) {
                    trackDrag { p ->
                        sat = (p.x / size.width).coerceIn(0f, 1f)
                        value = 1f - (p.y / size.height).coerceIn(0f, 1f)
                        syncHex()
                    }
                }
                .drawWithContent {
                    drawRect(Brush.horizontalGradient(listOf(Color.White, hueColor)))
                    drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
                    val c = Offset(sat * size.width, (1f - value) * size.height)
                    drawCircle(Color.Black.copy(alpha = 0.5f), 11.dp.toPx(), c, style = Stroke(1.dp.toPx()))
                    drawCircle(Color.White, 9.dp.toPx(), c, style = Stroke(3.dp.toPx()))
                },
        )
        Box(
            Modifier
                .fillMaxWidth()
                .height(28.dp)
                .semantics { contentDescription = hueLabel }
                .pointerInput(Unit) {
                    trackDrag { p ->
                        hue = (p.x / size.width).coerceIn(0f, 1f) * 359.99f
                        syncHex()
                    }
                }
                .drawWithContent {
                    val radius = CornerRadius(6.dp.toPx())
                    drawRoundRect(Brush.horizontalGradient(HueColors), cornerRadius = radius)
                    val w = 6.dp.toPx()
                    val x = (hue / 360f * size.width - w / 2).coerceIn(0f, size.width - w)
                    drawRoundRect(Color.White, Offset(x, 0f), Size(w, size.height), CornerRadius(3.dp.toPx()), Stroke(3.dp.toPx()))
                    drawRoundRect(Color.Black.copy(alpha = 0.5f), Offset(x - 2.dp.toPx(), -1f), Size(w + 4.dp.toPx(), size.height + 2f), CornerRadius(4.dp.toPx()), Stroke(1.dp.toPx()))
                },
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                Modifier
                    .size(40.dp)
                    .background(Color(color), CircleShape)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
            )
            OutlinedTextField(
                value = hex,
                onValueChange = { text ->
                    hex = text.uppercase().filter { it in '0'..'9' || it in 'A'..'F' }.take(6)
                    parseHex(hex)?.let { c ->
                        val hsv = FloatArray(3).also { AndroidColor.colorToHSV(c, it) }
                        // A gray has no hue of its own: keep the bar where it is.
                        if (hsv[1] > 0f) hue = hsv[0]
                        sat = hsv[1]
                        value = hsv[2]
                    }
                },
                prefix = { Text("#") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    autoCorrectEnabled = false,
                    keyboardType = KeyboardType.Ascii,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { onDone(color) }),
                modifier = Modifier.weight(1f),
            )
            Button(onClick = { onDone(color) }) { Text(stringResource(R.string.common_ok), maxLines = 1) }
        }
    }
}
