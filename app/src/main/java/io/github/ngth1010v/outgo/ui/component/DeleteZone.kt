package io.github.ngth1010v.outgo.ui.component

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import io.github.ngth1010v.outgo.R
import io.github.ngth1010v.outgo.ui.theme.ExpenseRed

/** The delete zone opens once the finger is this close to the right edge… */
private val DeleteZoneReach = 120.dp

/** …and is this wide when open; dropping inside it deletes. */
private val DeleteZoneWidth = 45.dp

/** A thin hint of the zone while the finger is still far from it. */
private val DeleteZoneCollapsed = 6.dp

/**
 * A red zone on the right edge of a reorderable list's container while a row is lifted: dropping
 * the row with the finger inside it deletes the row instead of placing it. Put [edge] on the
 * container, draw [DeleteZone] last inside it, and check [isActive] in the drop.
 */
@Stable
class DeleteZoneState internal constructor(private val reorder: ReorderState, private val reach: Float, private val width: Float) {
    private var right by mutableFloatStateOf(0f)

    // Both in root space, read on demand so a drag step recomposes the zone alone.
    private fun distanceToEdge() = right - reorder.fingerX
    val dragging: Boolean get() = reorder.draggingKey != null
    fun isNear() = distanceToEdge() < reach
    fun isActive() = distanceToEdge() < width

    /** On the container whose right edge holds the zone. */
    val edge: Modifier = Modifier.onGloballyPositioned { right = it.boundsInRoot().right }
}

@Composable
fun rememberDeleteZone(reorder: ReorderState): DeleteZoneState {
    val density = LocalDensity.current
    return remember(reorder, density) {
        with(density) { DeleteZoneState(reorder, DeleteZoneReach.toPx(), DeleteZoneWidth.toPx()) }
    }
}

/** A thin red edge while dragging; it opens as the finger nears it and turns solid when a drop would delete. */
@Composable
fun DeleteZone(state: DeleteZoneState, contentDescription: String, modifier: Modifier = Modifier) {
    if (!state.dragging) return
    val near = state.isNear()
    val active = state.isActive()
    val width by animateDpAsState(if (near) DeleteZoneWidth else DeleteZoneCollapsed, label = "deleteZone")
    Box(
        modifier = modifier
            .fillMaxHeight()
            .width(width)
            .background(ExpenseRed.copy(alpha = if (active) 0.5f else 0.2f)),
        contentAlignment = Alignment.Center,
    ) {
        if (near) {
            Icon(
                painter = painterResource(R.drawable.ph_trash),
                contentDescription = contentDescription,
                tint = if (active) Color.White else ExpenseRed,
            )
        }
    }
}
