package io.github.ngth1010v.outgo.ui.component

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.coroutines.launch
import androidx.compose.ui.unit.dp
import io.github.ngth1010v.outgo.OutgoApp
import io.github.ngth1010v.outgo.R
import io.github.ngth1010v.outgo.data.repo.DefaultCategoryColor
import io.github.ngth1010v.outgo.ui.LocalAppContainer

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

/** The icon preview (in its color), then "Select color" and "Select icon" buttons; [iconError]: an icon must still be picked. */
@Composable
fun IconColorField(iconId: Long?, color: Int, onColorChange: (Int) -> Unit, onPickIcon: () -> Unit, iconError: Boolean = false) {
    var open by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        IconView(iconId = iconId, size = 48.dp, color = color, modifier = Modifier.padding(end = 4.dp))
        OutlinedButton(onClick = { open = true }) { Text(stringResource(R.string.common_choose_color), maxLines = 1) }
        // Marked like a text field in error while the icon is still missing.
        OutlinedButton(
            onClick = onPickIcon,
            border = if (iconError) BorderStroke(1.dp, MaterialTheme.colorScheme.error) else ButtonDefaults.outlinedButtonBorder(),
        ) {
            Text(stringResource(R.string.common_choose_icon), maxLines = 1, color = if (iconError) MaterialTheme.colorScheme.error else Color.Unspecified)
        }
    }
    if (iconError) FieldError(stringResource(R.string.common_error_icon))
    if (open) ColorPickerSheet(color, { if (it != null) onColorChange(it); open = false }, { open = false })
}

/**
 * A bottom sheet with two tabs, always opening on Palette: Palette ([ColorPickerGrid]'s swatches, led
 * by a [defaultLabel] row (picks null) when given) and Custom ([CustomColorPicker], applied only by its
 * OK button). Under both, "My custom colors" ([io.github.ngth1010v.outgo.data.repo.CategoryRepository.customColors]):
 * a tap picks one on Palette and loads it into the picker on Custom; its Edit button turns the taps
 * into deletes.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ColorPickerSheet(selected: Int?, onSelect: (Int?) -> Unit, onDismiss: () -> Unit, defaultLabel: String? = null) {
    val categoryRepository = LocalAppContainer.current.categoryRepository
    // The app's scope for writes: this sheet (and its own scope) may close right away.
    val appScope = (LocalContext.current.applicationContext as OutgoApp).appScope
    var recent by remember { mutableStateOf(emptyList<Int>()) }
    LaunchedEffect(Unit) { recent = categoryRepository.customColors() }
    var custom by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(false) }
    // The Custom tab's starting color (a tap on "My custom colors" there reloads it) and its live color.
    var customStart by remember { mutableIntStateOf(selected ?: DefaultCategoryColor) }
    var customColor by remember { mutableIntStateOf(customStart) }
    // Fully open: the Custom tab is taller than half the screen, and its OK button sits at the bottom.
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 16.dp).navigationBarsPadding()) {
            Text(stringResource(R.string.common_choose_color), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(12.dp))
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                OutgoSegmentedButton(selected = !custom, onClick = { custom = false }, shape = SegmentedButtonDefaults.itemShape(0, 2)) {
                    Text(stringResource(R.string.color_palette), maxLines = 1)
                }
                OutgoSegmentedButton(selected = custom, onClick = { custom = true }, shape = SegmentedButtonDefaults.itemShape(1, 2)) {
                    Text(stringResource(R.string.color_custom), maxLines = 1)
                }
            }
            if (custom) {
                key(customStart) {
                    CustomColorPicker(
                        initial = customStart,
                        onColorChange = { customColor = it },
                        onDone = { color ->
                            appScope.launch { categoryRepository.addCustomColor(color) }
                            onSelect(color)
                        },
                    )
                }
            } else {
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
            if (recent.isNotEmpty()) {
                Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.color_recent),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { editing = !editing }) {
                        Text(stringResource(if (editing) R.string.color_edit_done else R.string.common_edit), maxLines = 1)
                    }
                }
                SwatchRow(
                    colors = recent,
                    selected = if (editing) null else if (custom) customColor else selected,
                    removing = editing,
                    onSelect = { color ->
                        when {
                            editing -> {
                                recent = recent - color
                                if (recent.isEmpty()) editing = false
                                appScope.launch { categoryRepository.removeCustomColor(color) }
                            }
                            custom -> { customStart = color; customColor = color }
                            else -> onSelect(color)
                        }
                    },
                )
            }
        }
    }
}
