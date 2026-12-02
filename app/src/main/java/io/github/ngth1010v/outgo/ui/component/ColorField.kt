package io.github.ngth1010v.outgo.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.ngth1010v.outgo.R

/** A color input: the color's box, then a "Select color" button that opens [ColorPickerSheet]. */
@Composable
fun ColorField(
    color: Int?,
    onColorChange: (Int?) -> Unit,
    modifier: Modifier = Modifier,
    /** Shown for a null [color]; also offered in the sheet, as [defaultLabel]. */
    defaultColor: Color = MaterialTheme.colorScheme.primary,
    defaultLabel: String? = null,
) {
    var open by remember { mutableStateOf(false) }
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            Modifier
                .size(40.dp)
                .background(color?.let(::Color) ?: defaultColor, CircleShape)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
        )
        OutlinedButton(onClick = { open = true }) { Text(stringResource(R.string.common_choose_color)) }
    }
    if (open) ColorPickerSheet(color, { onColorChange(it); open = false }, { open = false }, defaultLabel)
}

/** The icon preview (in its color), then "Select color" and "Select icon" buttons. */
@Composable
fun IconColorField(iconId: Long?, color: Int, onColorChange: (Int) -> Unit, onPickIcon: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        IconView(iconId = iconId, size = 48.dp, color = color, modifier = Modifier.padding(end = 4.dp))
        OutlinedButton(onClick = { open = true }) { Text(stringResource(R.string.common_choose_color), maxLines = 1) }
        OutlinedButton(onClick = onPickIcon) { Text(stringResource(R.string.common_choose_icon), maxLines = 1) }
    }
    if (open) ColorPickerSheet(color, { if (it != null) onColorChange(it); open = false }, { open = false })
}

/** A bottom sheet of [ColorPickerGrid]'s swatches, led by a [defaultLabel] row (picks null) when given. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ColorPickerSheet(selected: Int?, onSelect: (Int?) -> Unit, onDismiss: () -> Unit, defaultLabel: String? = null) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp).navigationBarsPadding()) {
            Text(stringResource(R.string.common_choose_color), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(12.dp))
            if (defaultLabel != null) {
                Row(
                    Modifier.fillMaxWidth().clickable { onSelect(null) }.padding(bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = selected == null, onClick = { onSelect(null) })
                    Text(defaultLabel, modifier = Modifier.padding(start = 8.dp))
                }
            }
            ColorPickerGrid(selected = selected, onSelect = onSelect)
        }
    }
}
