package io.github.ngth1010v.outgo.ui.component

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRowScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp

/**
 * A [SegmentedButton] whose check sits 4dp from its label instead of Material's fixed 8dp. The
 * check's own glyph padding and that nudge leave a selected button's content looking right of
 * centre, so it is drawn 3dp to the left while selected. [compactCheck] takes 6dp off the check's
 * slot and draws it closer still, for a tight row like Analysis' Day / Month / Year.
 */
@Composable
fun SingleChoiceSegmentedButtonRowScope.OutgoSegmentedButton(
    selected: Boolean,
    onClick: () -> Unit,
    shape: Shape,
    enabled: Boolean = true,
    compactCheck: Boolean = false,
    label: @Composable () -> Unit,
) {
    // Read in the offset lambdas (layout), so the 3dp slide doesn't recompose the button every frame.
    val shift by animateDpAsState(if (selected) (-3).dp else 0.dp, label = "segmentShift")
    // Compact: the check and its label close the last of Material's gap from both sides, so the pair stays centred.
    val pull by animateDpAsState(if (selected && compactCheck) CompactPull else 0.dp, label = "segmentPull")
    SegmentedButton(
        selected = selected,
        onClick = onClick,
        shape = shape,
        enabled = enabled,
        // Disabled borders keep the enabled outline: the selected segment is drawn over its
        // neighbours' edges, and Material's faint disabled border left a gap in the frame there.
        // Disabled labels are clearly faded (the default inactive one looked tappable), so a locked
        // choice, like an edited transaction's type, reads as locked.
        colors = SegmentedButtonDefaults.colors(
            disabledActiveBorderColor = MaterialTheme.colorScheme.outline,
            disabledInactiveBorderColor = MaterialTheme.colorScheme.outline,
            disabledInactiveContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
            disabledInactiveContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        ),
        icon = {
            SegmentedButtonDefaults.Icon(
                active = selected,
                // Material places the icon at the top of the label's line; fill that line's height and
                // centre the check in it, or it rides high once a large font makes the line taller.
                activeContent = {
                    if (compactCheck) {
                        // A 12dp slot: the 18dp check spills 3dp past each side, and sits 9dp right.
                        Box(
                            Modifier.fillMaxHeight().width(CompactCheckSlot).offset { IntOffset((9.dp + shift).roundToPx(), 0) },
                            contentAlignment = Alignment.Center,
                        ) { Box(Modifier.requiredWidth(SegmentedButtonDefaults.IconSize)) { SegmentedButtonDefaults.ActiveIcon() } }
                    } else {
                        Box(
                            Modifier.fillMaxHeight().offset { IntOffset((4.dp + shift).roundToPx(), 0) },
                            contentAlignment = Alignment.Center,
                        ) { SegmentedButtonDefaults.ActiveIcon() }
                    }
                },
            )
        },
        label = { Box(Modifier.offset { IntOffset((shift - pull).roundToPx(), 0) }) { label() } },
    )
}

private val CompactCheckSlot = 12.dp

/** How far a compact selected label moves towards its check. */
private val CompactPull = 3.dp
