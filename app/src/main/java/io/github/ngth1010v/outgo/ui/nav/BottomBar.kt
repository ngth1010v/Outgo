package io.github.ngth1010v.outgo.ui.nav

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.ngth1010v.outgo.R
import io.github.ngth1010v.outgo.ui.theme.WarningDarkYellow
import io.github.ngth1010v.outgo.util.AppMode
import kotlin.math.abs
import kotlin.math.sign

internal data class BottomItem(
    val route: String,
    val labelRes: Int,
    val icon: Int,
    val iconSelected: Int,
)

private val allItems = listOf(
    BottomItem(Routes.HOME, R.string.nav_home, R.drawable.ph_house, R.drawable.ph_house_fill),
    BottomItem(Routes.BALANCE, R.string.nav_balance, R.drawable.ph_wallet, R.drawable.ph_wallet_fill),
    BottomItem(Routes.CATEGORY, R.string.nav_category, R.drawable.ph_squares_four, R.drawable.ph_squares_four_fill),
    BottomItem(Routes.TRADE, R.string.nav_trade, R.drawable.ph_plus_circle, R.drawable.ph_plus_circle_fill),
    BottomItem(Routes.ANALYSIS, R.string.nav_analysis, R.drawable.ph_chart_pie_slice, R.drawable.ph_chart_pie_slice_fill),
    BottomItem(Routes.HISTORY, R.string.nav_history, R.drawable.ph_clock_counter_clockwise, R.drawable.ph_clock_counter_clockwise_fill),
    BottomItem(Routes.SETTING, R.string.nav_setting, R.drawable.ph_gear_six, R.drawable.ph_gear_six_fill),
)
private val simpleItems = allItems.filter { it.route != Routes.BALANCE }

/** The tabs, left to right. Simple mode has no Accounts tab. */
internal val bottomItems: List<BottomItem> get() = if (AppMode.simple) simpleItems else allItems

/**
 * [position] is where the indicator is, in tabs from the left: between two of them during a swipe or
 * after a tap, and up to 1 past either end when a swipe wraps around. Read only while drawing.
 */
@Composable
fun OutgoBottomBar(selectedRoute: String?, position: () -> Float, onSelect: (String) -> Unit, warnedRoutes: Set<String> = emptySet()) {
    // Own items, not NavigationBarItem: its 64x32dp indicator can't be resized.
    // The bar's own height scales with the font size, from 1x to 1.3x. The system navigation
    // inset is added under it, so a phone's 3-button bar or a hidden gesture bar no longer
    // squeezes or stretches it.
    // Everything in the bar (icons, indicator, badge, ripple) grows by the same factor.
    val scale = LocalDensity.current.fontScale.coerceIn(1f, 1.3f)
    val height = BarHeight * scale
    val items = bottomItems
    val colors = MaterialTheme.colorScheme
    // No tab is selected under a pushed screen.
    val shown by animateFloatAsState(if (selectedRoute != null) 1f else 0f, label = "nav-indicator")
    /** How selected the tab at [index] looks, 0 to 1: it follows the indicator, also around the ends. */
    fun selection(index: Int): Float {
        val distance = abs(position() - index)
        return shown * (1f - minOf(distance, abs(items.size - distance))).coerceAtLeast(0f)
    }
    Surface(color = NavigationBarDefaults.containerColor, tonalElevation = NavigationBarDefaults.Elevation) {
        Row(
            modifier = Modifier.fillMaxWidth()
                .windowInsetsPadding(NavigationBarDefaults.windowInsets)
                .height(height)
                .drawBehind {
                    // 0.8x the Material indicator (as drawn at this bar's item width).
                    val pill = Size(48.dp.toPx() * scale, 26.dp.toPx() * scale)
                    val side = BarSidePadding.toPx()
                    val cell = (size.width - 2 * side) / items.size
                    val at = position()
                    // Past an end it also crosses the side padding, so what leaves at one edge enters at the other.
                    val past = at - at.coerceIn(0f, items.size - 1f)
                    val x = side + at * cell + past * 2 * side + (cell - pill.width) / 2
                    clipRect {
                        for (left in if (past == 0f) listOf(x) else listOf(x, x - size.width * sign(past))) {
                            drawRoundRect(
                                colors.secondaryContainer,
                                Offset(left, (size.height - pill.height) / 2),
                                pill,
                                CornerRadius(pill.height / 2),
                                alpha = shown,
                            )
                        }
                    }
                }
                .padding(horizontal = BarSidePadding)
                .selectableGroup(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEachIndexed { index, item ->
                val label = stringResource(item.labelRes)
                val outline = painterResource(item.icon)
                val filled = painterResource(item.iconSelected)
                Box(
                    modifier = Modifier.weight(1f).fillMaxHeight().selectable(
                        selected = item.route == selectedRoute,
                        onClick = { onSelect(item.route) },
                        role = Role.Tab,
                        interactionSource = null,
                        indication = ripple(bounded = false, radius = 24.dp * scale),
                    ),
                    contentAlignment = Alignment.Center,
                ) {
                    // Drawn by hand: the filled icon fades in over the outline as both change color.
                    Box(
                        Modifier.size(20.dp * scale).semantics { contentDescription = label }.drawBehind {
                            val selection = selection(index)
                            val tint = ColorFilter.tint(lerp(colors.onSurfaceVariant, colors.onSecondaryContainer, selection))
                            if (selection < 1f) with(outline) { draw(size, colorFilter = tint) }
                            if (selection > 0f) with(filled) { draw(size, alpha = selection, colorFilter = tint) }
                        },
                    )
                    if (item.route in warnedRoutes) {
                        Icon(
                            painter = painterResource(R.drawable.ph_warning),
                            contentDescription = stringResource(R.string.balance_negative_warning),
                            tint = WarningDarkYellow,
                            // On the icon's bottom-right corner.
                            modifier = Modifier.offset(x = 9.dp * scale, y = 7.dp * scale).size(12.dp * scale)
                                .background(colors.surface, CircleShape).padding(1.dp),
                        )
                    }
                }
            }
        }
    }
}

/** The bar above the system navigation inset at the default font: 64dp less a 24dp gesture inset. */
private val BarHeight = 40.dp
private val BarSidePadding = 8.dp
