package io.github.ngth1010v.outgo.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.ngth1010v.outgo.R
import io.github.ngth1010v.outgo.data.repo.CategoryColorPalette

private const val COLUMNS = 15
private val SwatchShape = RoundedCornerShape(4.dp)

/**
 * 75 square swatches (see [CategoryColorPalette]) laid out as 5 rows of 15, for the
 * category/account color pickers. Each row fills the available width (matching the sheet's other inputs) with
 * swatches sized to divide it evenly, rather than a fixed dot size. A [selected] color that is not a
 * swatch marks none: the sheet shows it in its Custom tab instead.
 */
@Composable
fun ColorPickerGrid(selected: Int?, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        CategoryColorPalette.toList().chunked(COLUMNS).forEach { SwatchRow(it, selected, onSelect) }
    }
}

/**
 * One row of up to 15 swatches, sized as [ColorPickerGrid]'s; a short row leaves its end empty. While
 * [removing], each shows an X and a tap on it means delete.
 */
@Composable
fun SwatchRow(colors: List<Int>, selected: Int?, onSelect: (Int) -> Unit, removing: Boolean = false) {
    val deleteLabel = stringResource(R.string.common_delete)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        colors.forEach { swatch ->
            val isSelected = swatch == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .aspectRatio(1f)
                    .background(Color(swatch), SwatchShape)
                    .border(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant,
                        shape = SwatchShape,
                    )
                    .clickable(onClickLabel = if (removing) deleteLabel else null) { onSelect(swatch) },
                contentAlignment = Alignment.Center,
            ) {
                // A check as well as the border, so the picked swatch is plain to see on any colour.
                if (isSelected || removing) {
                    Icon(
                        painterResource(if (removing) R.drawable.ph_x else R.drawable.ph_check),
                        contentDescription = if (removing) deleteLabel else null,
                        tint = if (Color(swatch).luminance() > 0.5f) Color.Black else Color.White,
                        modifier = Modifier.fillMaxSize(0.7f),
                    )
                }
            }
        }
        repeat(COLUMNS - colors.size) { Spacer(Modifier.weight(1f)) }
    }
}
