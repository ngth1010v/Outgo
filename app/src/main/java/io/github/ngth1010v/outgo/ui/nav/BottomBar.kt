package io.github.ngth1010v.outgo.ui.nav

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.ngth1010v.outgo.R
import io.github.ngth1010v.outgo.ui.theme.WarningDarkYellow
import io.github.ngth1010v.outgo.util.AppMode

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

@Composable
fun OutgoBottomBar(selectedRoute: String?, onSelect: (String) -> Unit, warnedRoutes: Set<String> = emptySet()) {
    // Own items, not NavigationBarItem: its 64x32dp indicator can't be resized.
    // The bar's own height scales with the font size, from 1x to 1.3x. The system navigation
    // inset is added under it, so a phone's 3-button bar or a hidden gesture bar no longer
    // squeezes or stretches it.
    // Everything in the bar (icons, indicator, badge, ripple) grows by the same factor.
    val scale = LocalDensity.current.fontScale.coerceIn(1f, 1.3f)
    val height = BarHeight * scale
    Surface(color = NavigationBarDefaults.containerColor, tonalElevation = NavigationBarDefaults.Elevation) {
        Row(
            modifier = Modifier.fillMaxWidth()
                .windowInsetsPadding(NavigationBarDefaults.windowInsets)
                .height(height)
                .padding(horizontal = 8.dp)
                .selectableGroup(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            bottomItems.forEach { item ->
                val selected = item.route == selectedRoute
                val indicator by animateColorAsState(
                    if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
                    label = "nav-indicator",
                )
                Box(
                    modifier = Modifier.weight(1f).fillMaxHeight().selectable(
                        selected = selected,
                        onClick = { onSelect(item.route) },
                        role = Role.Tab,
                        interactionSource = null,
                        indication = ripple(bounded = false, radius = 24.dp * scale),
                    ),
                    contentAlignment = Alignment.Center,
                ) {
                    // 0.8x the Material indicator (as drawn at this bar's item width).
                    Box(
                        Modifier.size(width = 48.dp * scale, height = 26.dp * scale).background(indicator, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(if (selected) item.iconSelected else item.icon),
                            contentDescription = stringResource(item.labelRes),
                            tint = if (selected) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(20.dp * scale),
                        )
                        if (item.route in warnedRoutes) {
                            Icon(
                                painter = painterResource(R.drawable.ph_warning),
                                contentDescription = stringResource(R.string.balance_negative_warning),
                                tint = WarningDarkYellow,
                                // On the icon's bottom-right corner.
                                modifier = Modifier.offset(x = 9.dp * scale, y = 7.dp * scale).size(12.dp * scale)
                                    .background(MaterialTheme.colorScheme.surface, CircleShape).padding(1.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

/** The bar above the system navigation inset at the default font: 64dp less a 24dp gesture inset. */
private val BarHeight = 40.dp
