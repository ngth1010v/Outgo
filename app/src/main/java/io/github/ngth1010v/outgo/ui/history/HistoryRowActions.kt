package io.github.ngth1010v.outgo.ui.history

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import io.github.ngth1010v.outgo.R
import io.github.ngth1010v.outgo.data.db.entity.TradeEntity
import io.github.ngth1010v.outgo.domain.TradeType
import io.github.ngth1010v.outgo.ui.theme.SwipeMotion
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * What the History tab's rows can do beyond a tap: a swipe from right to left shows Edit and Delete
 * at the row's end (one row open at a time), a long press opens a small menu with the same two,
 * and delete mode ([selecting]) gives every row a tick box. [reset] puts all of it away.
 */
@Stable
internal class HistoryRowActions(
    val onEdit: (Long) -> Unit,
    val onDelete: (Long) -> Unit,
) {
    /** The row swiped open, if any. */
    var swipedId by mutableStateOf<Long?>(null)

    /** The row whose long-press menu is open, if any: the other rows fade while it is. */
    var menuId by mutableStateOf<Long?>(null)

    var selecting by mutableStateOf(false)
    var selected by mutableStateOf(emptySet<Long>())

    /** The list's bottom edge in the window: a menu that wouldn't fit under its row opens above it. */
    var listBottom by mutableIntStateOf(Int.MAX_VALUE)

    fun reset() {
        swipedId = null
        menuId = null
        selecting = false
        selected = emptySet()
    }

    fun toggle(id: Long) {
        selected = if (id in selected) selected - id else selected + id
    }
}

/** An adjustment has no form of its own: the account's balance is where it is changed. */
internal fun TradeEntity.canEdit() = !TradeType.isAdjustment(type)

/** A budget offset's automatic transfer is locked like on its form: it can't be deleted by hand. */
internal fun TradeEntity.canDelete() = canEdit() && offsetMonth == null

private val ACTION_SIZE = 36.dp
/** Between a swiped row's text and its Edit button: with the button's own 4dp, the 8dp between the two buttons. */
private val SWIPE_GAP = 4.dp
/** The tick box (24dp without its minimum touch target) and the 4dp between it and the row's text. */
private val TICK_WIDTH = 28.dp

/** Past this fling speed (px/s) a released swipe opens or shuts by its direction, not by how far it got. */
private const val FLING_VELOCITY = 600f

/**
 * One History tab row with [actions]: [content] is the row itself, drawn with no click of its own.
 * The row shrinks to make room for what it reveals (the swipe's buttons, the tick box).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ActionTradeRow(
    trade: TradeEntity,
    actions: HistoryRowActions,
    modifier: Modifier = Modifier,
    content: @Composable (Modifier) -> Unit,
) {
    val id = trade.id
    val canEdit = trade.canEdit()
    val canDelete = trade.canDelete()
    val density = LocalDensity.current
    val buttons = (if (canEdit) 1 else 0) + (if (canDelete) 1 else 0)
    val revealMax = with(density) { (ACTION_SIZE * buttons + SWIPE_GAP).toPx() }
    // How far the swipe's buttons are shown, 0 (shut) to revealMax.
    var reveal by remember { mutableFloatStateOf(0f) }
    val scope = rememberCoroutineScope()
    var settle by remember { mutableStateOf<Job?>(null) }
    fun settleTo(target: Float) {
        settle?.cancel()
        settle = scope.launch(SwipeMotion) { animate(reveal, target) { value, _ -> reveal = value } }
    }
    // Another row swiped open, a long press, delete mode or leaving the tab shuts this one.
    val open = actions.swipedId == id
    LaunchedEffect(open) { if (!open && reveal != 0f) settleTo(0f) }

    val selecting = actions.selecting
    val tick by animateDpAsState(if (selecting) TICK_WIDTH else 0.dp, label = "tick")
    val menuOpen = actions.menuId == id
    val dimmed = actions.menuId != null && !menuOpen
    val haptic = LocalHapticFeedback.current
    val highlight = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)

    Box(modifier.fillMaxWidth().alpha(if (dimmed) 0.35f else 1f)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .pointerInput(id, buttons, selecting) {
                    if (buttons == 0 || selecting) return@pointerInput
                    val slop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var dx = 0f
                        var dy = 0f
                        // Claims only a right-to-left swipe, or any swipe of an open row: a left-to-right
                        // one on a shut row is left to the tab swipe around the list.
                        while (true) {
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: return@awaitEachGesture
                            if (!change.pressed || change.isConsumed) return@awaitEachGesture
                            dx += change.positionChange().x
                            dy += change.positionChange().y
                            if (abs(dy) > slop && abs(dy) > abs(dx)) return@awaitEachGesture // the list scrolls
                            if (abs(dx) > slop) {
                                if (dx > 0 && reveal == 0f) return@awaitEachGesture
                                change.consume()
                                break
                            }
                        }
                        settle?.cancel()
                        actions.swipedId = id
                        actions.menuId = null
                        val velocity = VelocityTracker()
                        horizontalDrag(down.id) { change ->
                            velocity.addPosition(change.uptimeMillis, change.position)
                            reveal = (reveal - change.positionChange().x).coerceIn(0f, revealMax)
                            change.consume()
                        }
                        val speed = velocity.calculateVelocity().x
                        val opening = if (abs(speed) > FLING_VELOCITY) speed < 0 else reveal > revealMax / 2
                        settleTo(if (opening) revealMax else 0f)
                        if (!opening && actions.swipedId == id) actions.swipedId = null
                    }
                },
        ) {
            Box(
                Modifier
                    .weight(1f)
                    // The long-pressed row's light background, a little wider than the row itself.
                    .drawBehind {
                        if (menuOpen) {
                            val pad = 8.dp.toPx()
                            drawRoundRect(highlight, Offset(-pad, 0f), Size(size.width + 2 * pad, size.height), CornerRadius(12.dp.toPx()))
                        }
                    }
                    .combinedClickable(
                        onClick = {
                            when {
                                selecting -> if (canDelete) actions.toggle(id)
                                // A tap while a row is swiped open only shuts it.
                                actions.swipedId != null -> actions.swipedId = null
                                canEdit -> actions.onEdit(id)
                            }
                        },
                        onLongClick = if (selecting || buttons == 0) null else {
                            {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                actions.swipedId = null
                                actions.menuId = id
                            }
                        },
                    ),
            ) { content(Modifier) }

            val shown = with(density) { reveal.toDp() }
            if (shown > 0.dp) {
                Box(Modifier.width(shown).fillMaxHeight().clipToBounds(), contentAlignment = Alignment.CenterStart) {
                    Row(
                        Modifier.requiredWidth(ACTION_SIZE * buttons + SWIPE_GAP).padding(start = SWIPE_GAP),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (canEdit) {
                            SwipeAction(R.drawable.ph_pencil_simple, stringResource(R.string.common_edit), MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant) {
                                actions.swipedId = null
                                actions.onEdit(id)
                            }
                        }
                        if (canDelete) {
                            SwipeAction(R.drawable.ph_trash, stringResource(R.string.common_delete), MaterialTheme.colorScheme.error, MaterialTheme.colorScheme.onError) {
                                actions.onDelete(id)
                            }
                        }
                    }
                }
            }
            if (tick > 0.dp) {
                // No 48dp minimum touch target: it would make the row taller than its text and icon.
                Box(Modifier.width(tick).clipToBounds(), contentAlignment = Alignment.CenterEnd) {
                    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) { Checkbox(
                        checked = id in actions.selected,
                        onCheckedChange = { actions.toggle(id) },
                        enabled = canDelete,
                    ) }
                }
            }
        }
        if (menuOpen) RowMenu(actions, canEdit, canDelete, id)
    }
}

@Composable
private fun SwipeAction(icon: Int, description: String, container: Color, tint: Color, onClick: () -> Unit) {
    // No 48dp minimum touch target: it would make the row taller than its text and icon.
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) { IconButton(onClick = onClick, modifier = Modifier.size(ACTION_SIZE)) {
        Box(Modifier.size(30.dp).background(container, CircleShape), contentAlignment = Alignment.Center) {
            Icon(painterResource(icon), contentDescription = description, tint = tint, modifier = Modifier.size(16.dp))
        }
    } }
}

/** The long-press menu: under its row at the row's end, or above it when the row is too close to the list's bottom. */
@Composable
private fun RowMenu(actions: HistoryRowActions, canEdit: Boolean, canDelete: Boolean, id: Long) {
    val gap = with(LocalDensity.current) { 4.dp.roundToPx() }
    val position = remember(actions.listBottom, gap) {
        object : PopupPositionProvider {
            override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset {
                val x = (anchorBounds.right - popupContentSize.width).coerceAtLeast(0)
                val below = anchorBounds.bottom + gap
                val bottom = minOf(actions.listBottom, windowSize.height)
                val y = if (below + popupContentSize.height <= bottom) below else anchorBounds.top - gap - popupContentSize.height
                return IntOffset(x, y)
            }
        }
    }
    Popup(popupPositionProvider = position, onDismissRequest = { actions.menuId = null }, properties = PopupProperties(focusable = true)) {
        Surface(shape = RoundedCornerShape(12.dp), tonalElevation = 3.dp, shadowElevation = 6.dp) {
            Row(Modifier.padding(horizontal = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (canEdit) {
                    TextButton(onClick = { actions.menuId = null; actions.onEdit(id) }) {
                        Icon(painterResource(R.drawable.ph_pencil_simple), contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.common_edit))
                    }
                }
                if (canDelete) {
                    TextButton(onClick = { actions.menuId = null; actions.onDelete(id) }) {
                        val red = MaterialTheme.colorScheme.error
                        Icon(painterResource(R.drawable.ph_trash), contentDescription = null, tint = red, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.common_delete), color = red)
                    }
                }
            }
        }
    }
}
