package io.github.ngth1010v.outgo.ui.analysis

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.fillMaxHeight
import kotlinx.coroutines.launch
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.size
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.ngth1010v.outgo.R
import io.github.ngth1010v.outgo.domain.CategoryKind
import io.github.ngth1010v.outgo.ui.component.IconView
import io.github.ngth1010v.outgo.ui.theme.ExpenseRed
import io.github.ngth1010v.outgo.ui.theme.IncomeGreen
import io.github.ngth1010v.outgo.util.AppMode
import io.github.ngth1010v.outgo.util.Money
import io.github.ngth1010v.outgo.util.ThemePrefs
import java.util.Locale

/**
 * The Analysis sections of the month page. Each one has a fixed height for its chart area (longer
 * lists scroll inside their box), so the skeleton, the empty state and the loaded state are all
 * exactly as tall — nothing on the page moves when data arrives, and every page of a pager lays its
 * cards out identically. The whole card's height is [chartHeight].
 */

// Heights are shared by the real content, the empty state and the skeleton.
val BalanceHeight = 160.dp

/**
 * The height under a card's title row. Depends only on the chart and its own chip, never on the
 * data, so a chart sits at the same place on every page and a pager switch keeps the scroll
 * position meaningful. Text lines go through the font scale.
 */
@Composable
fun chartContentHeight(type: ChartType): Dp {
    val typography = MaterialTheme.typography
    val density = LocalDensity.current
    fun line(style: androidx.compose.ui.text.TextStyle): Dp = with(density) { style.lineHeight.toDp() }
    val small = line(typography.bodySmall)
    // The summary's lines as a Text really lays them out: under a large font scale a line can come
    // out a few dp taller than its lineHeight, and five of them would cut the last one off.
    val measurer = rememberTextMeasurer()
    fun measured(style: androidx.compose.ui.text.TextStyle): Dp =
        with(density) { measurer.measure("Ag", style, maxLines = 1).size.height.toDp() }
    // A year chart is drawn like its month chart, at its height.
    return when (type.base ?: type) {
        // Net, the comparison, then income, expense and transfers, all three in the small style.
        ChartType.SUMMARY -> if (AppMode.simple) measured(typography.headlineMedium) + measured(typography.bodySmall) + SummaryLineGap
        else measured(typography.headlineMedium) + measured(typography.bodySmall) * 4 + SummaryLineGap * 4
        ChartType.ACCOUNT_DAILY, ChartType.SUBACCOUNT_DAILY, ChartType.ACCOUNT_MONTHS, ChartType.SUBACCOUNT_MONTHS,
        ChartType.EXPENSE_CATEGORY_DAILY, ChartType.EXPENSE_SUBCATEGORY_DAILY, ChartType.EXPENSE_CATEGORY_MONTHS,
        ChartType.EXPENSE_SUBCATEGORY_MONTHS, ChartType.INCOME_CATEGORY_DAILY, ChartType.INCOME_SUBCATEGORY_DAILY,
        ChartType.INCOME_CATEGORY_MONTHS, ChartType.INCOME_SUBCATEGORY_MONTHS,
        ChartType.OVERVIEW_RUNNING, ChartType.OVERVIEW_RATE,
        ChartType.EXPENSE_CATEGORY_COUNT_DAILY, ChartType.EXPENSE_SUBCATEGORY_COUNT_DAILY,
        ChartType.INCOME_CATEGORY_COUNT_DAILY, ChartType.INCOME_SUBCATEGORY_COUNT_DAILY ->
            BalanceHeight + SectionGap + small
        ChartType.ACCOUNT_SHARE, ChartType.SUBACCOUNT_SHARE, ChartType.EXPENSE_CATEGORY_SHARE, ChartType.EXPENSE_SUBCATEGORY_SHARE,
        ChartType.INCOME_CATEGORY_SHARE, ChartType.INCOME_SUBCATEGORY_SHARE,
        ChartType.EXPENSE_CATEGORY_COUNT_SHARE, ChartType.EXPENSE_SUBCATEGORY_COUNT_SHARE,
        ChartType.INCOME_CATEGORY_COUNT_SHARE, ChartType.INCOME_SUBCATEGORY_COUNT_SHARE, ChartType.OVERVIEW_SHARE -> ShareHeight
        else -> insightContentHeight(type.base ?: type)
    }
}

/** The whole card inside its padding: title row, gap, content. */
@Composable
fun chartHeight(type: ChartType): Dp = SectionTitleHeight + SectionGap + chartContentHeight(type)

private val SummaryLineGap = 2.dp

/** Which slice/row the user tapped; read through `derivedStateOf` at the call sites. */
@Stable
class AnalysisSelection {
    var rootId by mutableStateOf<Long?>(null)
    fun toggle(id: Long?) {
        rootId = if (id == null || id == rootId) null else id
    }
}


/** More of a kind is red for expense and green for income; less is the other way round. */
@Composable
internal fun deltaColor(delta: Long, kind: Int = CategoryKind.EXPENSE): Color {
    val up = if (kind == CategoryKind.INCOME) IncomeGreen else ExpenseRed
    val down = if (kind == CategoryKind.INCOME) ExpenseRed else IncomeGreen
    return when {
        delta > 0 -> up
        delta < 0 -> down
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
}

/**
 * Drawn at the end of a section's title row: the card's chips. Provided by the chart list around
 * each card, so the skeleton, the empty state and the loaded section all carry it.
 */
val LocalSectionAction = compositionLocalOf<(@Composable () -> Unit)?> { null }

/** The chart a section belongs to: its title row starts with an (i) opening [ChartInfoDialog]. */
val LocalSectionInfo = compositionLocalOf<ChartType?> { null }

/**
 * Opens the card's full-screen view, or (inside it, see [LocalFullscreenChart]) closes it: drawn
 * right after the (i) in the title row.
 */
val LocalSectionExpand = compositionLocalOf<(() -> Unit)?> { null }

/**
 * Set inside a chart's full-screen view: [height] is all the room under its title row. Plots then
 * grow (see [plotHeight]), lists that scroll in a fixed box fill it (see [listHeight]), and a
 * chart's legend turns into one row per line with its value (see [AccountLegend]).
 */
@Immutable
class FullscreenChart(val height: Dp)

val LocalFullscreenChart = compositionLocalOf<FullscreenChart?> { null }

/** A plot's height: [normal] on the card, most of the screen in full screen, leaving room for its legend rows. */
@Composable
fun plotHeight(normal: Dp = BalanceHeight): Dp = LocalFullscreenChart.current?.let { maxOf(normal, it.height * FULLSCREEN_PLOT_SHARE) } ?: normal

/** A scrolling list's box: [normal] on the card; in full screen all the room but [reserve] for the lines around it. */
@Composable
fun listHeight(normal: Dp, reserve: Dp = 0.dp): Dp = LocalFullscreenChart.current?.let { maxOf(normal, it.height - reserve) } ?: normal

private const val FULLSCREEN_PLOT_SHARE = 0.6f
private const val FULLSCREEN_PIE_SHARE = 0.45f

@Composable
private fun SectionIcon(
    icon: Int,
    description: String,
    /** Taken off the box's start, so the glyph sits that much closer to the icon before it. */
    pullStart: Dp = 0.dp,
    onClick: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.CenterEnd,
        modifier = Modifier
            .size(width = SectionTitleHeight - pullStart, height = SectionTitleHeight)
            .clip(androidx.compose.foundation.shape.CircleShape)
            .clickable(onClick = onClick),
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = description,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            // The same margin on the end as a centred glyph has.
            modifier = Modifier.padding(end = (SectionTitleHeight - SectionIconSize) / 2).size(SectionIconSize),
        )
    }
}

private val SectionIconSize = 16.dp

/** Brings the expand glyph to 7dp from the (i)'s, from the 12dp two centred glyphs leave. */
private val ExpandIconPull = 5.dp

@Composable
fun Section(title: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val action = LocalSectionAction.current
    val info = LocalSectionInfo.current
    val expand = LocalSectionExpand.current
    val fullscreen = LocalFullscreenChart.current != null
    var showInfo by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(SectionGap)) {
        Row(modifier = Modifier.fillMaxWidth().height(SectionTitleHeight), verticalAlignment = Alignment.CenterVertically) {
            if (info != null) {
                SectionIcon(R.drawable.ph_info, stringResource(R.string.analysis_info_open, title)) { showInfo = true }
            }
            if (expand != null) {
                val pull = if (info != null) ExpandIconPull else 0.dp
                if (fullscreen) {
                    SectionIcon(R.drawable.ph_arrows_in_simple, stringResource(R.string.analysis_fullscreen_close), pull, expand)
                } else {
                    SectionIcon(R.drawable.ph_arrows_out_simple, stringResource(R.string.analysis_fullscreen_open, title), pull, expand)
                }
            }
            if (info != null || expand != null) Spacer(Modifier.width(2.dp))
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            action?.invoke()
        }
        content()
    }
    if (showInfo && info != null) ChartInfoDialog(info, title) { showInfo = false }
}

/** Fits the gear, so a card with one is as tall as a card without. */
private val SectionTitleHeight = 28.dp
private val SectionGap = 8.dp

@Composable
fun modeLabel(mode: AnalysisMode): String = stringResource(
    when (mode) {
        AnalysisMode.EXPENSE -> R.string.trade_expense
        AnalysisMode.INCOME -> R.string.trade_income
        AnalysisMode.ALL -> R.string.analysis_mode_all
    },
)

/** Same height as the loaded section, with a neutral block instead of the chart. */
@Composable
fun SectionSkeleton(title: String, height: Dp, modifier: Modifier = Modifier) {
    Section(title, modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        )
    }
}

@Composable
fun SectionEmpty(title: String, height: Dp, modifier: Modifier = Modifier) {
    Section(title, modifier) { EmptyBox(height) }
}

@Composable
private fun EmptyBox(height: Dp) {
    Box(modifier = Modifier.fillMaxWidth().height(height), contentAlignment = Alignment.Center) {
        Text(
            stringResource(R.string.analysis_no_data),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Renders [stage]: skeleton while loading, empty state when there is nothing, else [content]. */
@Composable
fun <T> StageSection(
    stage: Stage<T>,
    title: String,
    height: Dp,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit,
) {
    when (stage) {
        is Stage.Loading -> SectionSkeleton(title, height, modifier)
        is Stage.Empty -> SectionEmpty(title, height, modifier)
        is Stage.Ready -> content(stage.data)
    }
}

// -------------------------------------------------------------------- summary

/**
 * The period's net (income - expense) on top, whether it is more or less than the period before's
 * under it, then the income, the expense and the transfers, each with its change in percent.
 */
@Composable
fun SummarySection(
    summary: SummaryUi,
    /** The period's transfers; null until the raw-trade load is in. */
    transfers: KindSummary?,
    modifier: Modifier = Modifier,
    /** The year page's: against the same months of last year. */
    yearly: Boolean = false,
    /** The day page's: against the day before. */
    daily: Boolean = false,
) {
    val title = stringResource(
        when {
            daily -> R.string.analysis_day_summary_title
            yearly -> R.string.analysis_year_summary_title
            else -> R.string.analysis_summary_title
        },
    )
    val net = Money.formatSigned(summary.net)
    val before = when {
        daily -> R.string.analysis_cmp_day_before
        yearly -> R.string.analysis_cmp_last_year
        else -> R.string.analysis_cmp_last_month
    }
    if (AppMode.simple) return SpentSection(title, summary.expense, before, modifier)
    val comparison = comparisonText(summary.net - summary.prevNet, before)
    // Each of the last three lines: its label on the left, the amount and its change on the right.
    val income = stringResource(R.string.analysis_summary_income) to withPercent(Money.format(summary.income.total), summary.income.deltaPercent)
    val expense = stringResource(R.string.analysis_summary_expense) to withPercent(Money.format(summary.expense.total), summary.expense.deltaPercent)
    // Transfers arrive with the raw-trade stage; the line keeps its place until then.
    val moved = stringResource(R.string.analysis_summary_transfers) to
        (transfers?.let { withPercent(Money.format(it.total), it.deltaPercent) } ?: "—")
    val description = (listOf(net, comparison) + listOf(income, expense, moved).map { "${it.first} ${it.second}" }).joinToString(". ")
    Section(title, modifier.semantics { contentDescription = description }) {
        Column(verticalArrangement = Arrangement.spacedBy(SummaryLineGap)) {
            Text(
                net,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = deltaColor(summary.net, CategoryKind.INCOME),
            )
            SummaryLine(comparison, MaterialTheme.typography.bodySmall, MaterialTheme.colorScheme.onSurfaceVariant)
            SummaryAmount(income, IncomeGreen)
            SummaryAmount(expense, ExpenseRed)
            SummaryAmount(moved, MaterialTheme.colorScheme.onSurface)
        }
    }
}

/** Simple mode's summary: what the period cost, and whether that is more or less than the period before. */
@Composable
private fun SpentSection(title: String, expense: KindSummary, @StringRes before: Int, modifier: Modifier) {
    val total = Money.format(expense.total)
    val comparison = withPercent(
        comparisonText(expense.total - expense.prevTotal, before, R.string.analysis_cmp_spent_more, R.string.analysis_cmp_spent_less),
        expense.deltaPercent,
    )
    Section(title, modifier.semantics { contentDescription = "$total. $comparison" }) {
        Column(verticalArrangement = Arrangement.spacedBy(SummaryLineGap)) {
            Text(total, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = ExpenseRed)
            SummaryLine(comparison, MaterialTheme.typography.bodySmall, MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SummaryLine(text: String, style: androidx.compose.ui.text.TextStyle, color: Color) {
    Text(text, style = style, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

/** A label on the left, its amount on the right, one line. */
@Composable
private fun SummaryAmount(line: Pair<String, String>, color: Color) {
    val style = MaterialTheme.typography.bodySmall
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(line.first, Modifier.weight(1f), style = style, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(line.second, style = style, color = color, maxLines = 1)
    }
}

/** "3,300$ (+5%)"; "(—)" when the period before had nothing (see [percentChange]). */
private fun withPercent(text: String, percent: Int?): String = "$text (${signedPercent(percent)})"

/** "+25%"; "—" with no baseline to compare with (see [percentChange]). */
private fun signedPercent(percent: Int?): String = when {
    percent == null -> "—"
    percent > 0 -> "+$percent%"
    else -> "$percent%"
}

/** "Kept 50$ more than last month", in words so its sign can't be misread against the headline's. */
@Composable
private fun comparisonText(
    delta: Long,
    @StringRes before: Int,
    @StringRes more: Int = R.string.analysis_cmp_net_more,
    @StringRes less: Int = R.string.analysis_cmp_net_less,
): String {
    val period = stringResource(before)
    if (delta == 0L) return stringResource(R.string.analysis_cmp_same, period)
    return stringResource(if (delta > 0) more else less, Money.format(kotlin.math.abs(delta)), period)
}

// ------------------------------------------------------------- daily lines

@Composable
private fun DailyLines(
    title: String,
    description: String,
    lines: List<BalanceLine>,
    daysInMonth: Int,
    animate: Boolean,
    modifier: Modifier,
    xLabels: List<String>?,
    counts: Boolean,
    percent: Boolean,
) {
    Section(title, modifier.semantics { contentDescription = description }) {
        if (lines.isEmpty()) {
            EmptyBox(listHeight(BalanceHeight))
        } else {
            // One focused line per chart, shared by the lines and their legend; a tap off both clears it.
            val focus = remember { AnalysisSelection() }
            DailyBalanceChart(
                lines,
                daysInMonth,
                zero = true,
                introProgress(animate),
                Modifier.fillMaxWidth().height(plotHeight()),
                focusedId = focus.rootId,
                onFocus = focus::toggle,
                xLabels = xLabels,
                counts = counts,
                percent = percent,
            )
            AccountLegend(lines, focus.rootId, focus::toggle, counts = counts, percent = percent)
        }
    }
}

/**
 * A small icon in the line's colour (a colour block for a line without an icon) and name per line, on a single row that scrolls sideways when there are more
 * accounts than fit — wrapping would make the card's height depend on the account count.
 * With [onFocus], tapping a name hands its line's id over and tapping between names hands null;
 * while [focusedId] names a line, the other names fade.
 */
@Composable
internal fun AccountLegend(
    lines: List<BalanceLine>,
    focusedId: Long? = null,
    onFocus: ((Long?) -> Unit)? = null,
    /** A short stroke in each line's own style (solid, dashed, dotted) in place of the colour block. */
    strokeSamples: Boolean = false,
    /** The values are trade counts, not money: only the full-screen rows show them. */
    counts: Boolean = false,
    /** The values are whole percents, likewise. */
    percent: Boolean = false,
) {
    val anyFocused = focusedId != null && lines.any { it.accountId == focusedId }
    // Full screen has the room for a row per line with its latest value; a key without values
    // (a colour per kind of bar) stays a single row.
    if (LocalFullscreenChart.current != null && lines.any { it.values.isNotEmpty() }) {
        LegendRows(lines, focusedId, anyFocused, onFocus, strokeSamples, counts, percent)
        return
    }
    val clear = if (onFocus == null) Modifier else Modifier.pointerInput(Unit) { detectTapGestures { onFocus(null) } }
    BoxWithConstraints(modifier = Modifier.fillMaxWidth().then(clear)) {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()).widthIn(min = maxWidth),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            lines.forEach { line ->
                val alpha by animateFloatAsState(if (!anyFocused || line.accountId == focusedId) 1f else 0.35f, label = "legendFocus")
                val item = if (onFocus == null) {
                    Modifier
                } else {
                    Modifier.clip(RoundedCornerShape(4.dp)).clickable { onFocus(line.accountId) }.padding(horizontal = 2.dp)
                }
                Row(
                    modifier = item.alpha(alpha),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (line.iconId != null) {
                        // Takes a text line's height so the fixed-height card doesn't clip; the
                        // glyph has a transparent margin, so it is drawn larger, past that slot.
                        IconView(
                            iconId = line.iconId,
                            modifier = Modifier.size(16.dp).wrapContentSize(unbounded = true),
                            size = 18.dp,
                            color = line.color,
                            circle = false,
                        )
                    } else if (strokeSamples) {
                        LegendStroke(line)
                    } else {
                        Box(Modifier.size(10.dp).background(Color(line.color), RoundedCornerShape(2.dp)))
                    }
                    Text(
                        line.name,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * The full-screen legend: one row per line, with its icon, name and latest value (the month's end,
 * or today's for a running month), filling the room under the plot and scrolling past it.
 */
@Composable
private fun LegendRows(
    lines: List<BalanceLine>,
    focusedId: Long?,
    anyFocused: Boolean,
    onFocus: ((Long?) -> Unit)?,
    strokeSamples: Boolean,
    counts: Boolean,
    percent: Boolean,
) {
    // Under a plot: all the room but the plot and the gap above this list.
    val height = listHeight(0.dp, reserve = plotHeight() + SectionGap)
    Column(modifier = Modifier.fillMaxWidth().height(height).verticalScroll(rememberScrollState())) {
        lines.forEach { line ->
            val alpha by animateFloatAsState(if (!anyFocused || line.accountId == focusedId) 1f else 0.35f, label = "legendFocus")
            val selected = anyFocused && line.accountId == focusedId
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = LegendRowHeight)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selected) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent)
                    .then(if (onFocus == null) Modifier else Modifier.clickable { onFocus(line.accountId) })
                    .padding(horizontal = 6.dp)
                    .alpha(alpha),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                when {
                    line.iconId != null -> IconView(iconId = line.iconId, size = 24.dp, color = line.color)
                    strokeSamples -> LegendStroke(line)
                    else -> Box(Modifier.size(12.dp).background(Color(line.color), RoundedCornerShape(3.dp)))
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    line.name,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = ThemePrefs.nameLines,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                val value = line.values.lastOrNull()
                if (value != null) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        when {
                            percent -> "$value%"
                            counts -> stringResource(R.string.analysis_trades_count, value.toInt())
                            else -> Money.format(value)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

private val LegendRowHeight = 44.dp

// ------------------------------------------------------------ account balances

/**
 * The account balance charts' lines, one per account; all of them may be switched off. The value
 * axis always takes in 0. With [counts] the values are trade counts, not money.
 */
@Composable
fun BalanceDaysSection(
    title: String,
    lines: List<BalanceLine>,
    daysInMonth: Int,
    animate: Boolean,
    modifier: Modifier = Modifier,
    /** A name per point, for a line per month of a year; null labels the days. */
    xLabels: List<String>? = null,
    counts: Boolean = false,
    /** The values are whole percents. */
    percent: Boolean = false,
) {
    val description = stringResource(R.string.analysis_cd_daily_lines, title, lines.size)
    DailyLines(title, description, lines, daysInMonth, animate, modifier, xLabels, counts, percent)
}

/** Month-end balances of the last months, stacked per month in the accounts' own order. */
@Composable
fun BalanceMonthsSection(
    title: String,
    lines: List<BalanceLine>,
    months: List<Int>,
    animate: Boolean,
    modifier: Modifier = Modifier,
    /** A bar's name in place of its month's, for the bars of the last years. */
    barLabels: List<String>? = null,
) {
    val names = stringArrayResource(R.array.month_abbrev)
    val labels = barLabels ?: remember(months, names) { months.map { names[(it % 100) - 1] } }
    val description = stringResource(R.string.analysis_cd_daily_lines, title, lines.size)
    Section(title, modifier.semantics { contentDescription = description }) {
        if (lines.isEmpty()) {
            EmptyBox(listHeight(BalanceHeight))
        } else {
            StackedBalanceBars(lines, labels, introProgress(animate), Modifier.fillMaxWidth().height(plotHeight()))
            AccountLegend(lines)
        }
    }
}

/**
 * The balance pie on the left and its rows on the right, in a fixed box that scrolls inside. A
 * slice and its row share one selection: tapping either picks both out, and a slice tapped on the
 * pie scrolls its row into view.
 */
@Composable
fun BalanceShareSection(
    title: String,
    rows: List<ShareRow>,
    selection: AnalysisSelection,
    animate: Boolean,
    /** Which way a change counts as good: a balance or income going up is, an expense going up isn't. */
    kind: Int = CategoryKind.INCOME,
    modifier: Modifier = Modifier,
    /** The rows are trade counts, not money. */
    counts: Boolean = false,
    /** With [counts]: the counts are in tenths, an average per month like 2.5. */
    tenths: Boolean = false,
    /** Written on the pie when no row has a slice. */
    emptyNote: String = stringResource(R.string.analysis_no_data),
) {
    val description = stringResource(R.string.analysis_cd_daily_lines, title, rows.size)
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    // Each row's top in the list: rows grow with the font and with names that wrap.
    val tops = remember { mutableMapOf<Long, Float>() }
    Section(title, modifier.semantics { contentDescription = description }) {
        if (rows.isEmpty()) {
            EmptyBox(listHeight(ShareHeight))
        } else {
            val onSelect: (Long?) -> Unit = { id ->
                selection.toggle(id)
                val top = tops[id]
                if (top != null && selection.rootId == id) scope.launch { scroll.animateScrollTo(top.toInt()) }
            }
            val full = LocalFullscreenChart.current
            if (full != null) {
                // Full screen: a big pie on top, its rows filling the room under it.
                val pie = full.height * FULLSCREEN_PIE_SHARE
                Column(modifier = Modifier.fillMaxWidth().height(full.height), verticalArrangement = Arrangement.spacedBy(SectionGap)) {
                    SharePie(rows, selection, onSelect, animate, emptyNote, Modifier.fillMaxWidth().height(pie))
                    Column(modifier = Modifier.fillMaxWidth().weight(1f).verticalScroll(scroll)) {
                        rows.forEach { row -> ShareRowItem(row, selection, kind, counts, tenths, Modifier.onPlaced { tops[row.id] = it.positionInParent().y }) }
                    }
                }
            } else {
                Row(modifier = Modifier.fillMaxWidth().height(ShareHeight), verticalAlignment = Alignment.CenterVertically) {
                    // 40% of the row; the pie fits the smaller side and centres in it.
                    SharePie(rows, selection, onSelect, animate, emptyNote, Modifier.fillMaxWidth(0.4f).fillMaxHeight())
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f).fillMaxHeight().verticalScroll(scroll)) {
                        rows.forEach { row -> ShareRowItem(row, selection, kind, counts, tenths, Modifier.onPlaced { tops[row.id] = it.positionInParent().y }) }
                    }
                }
            }
        }
    }
}

/** The pie, or with no slice to draw its grey circle with [emptyNote] on it. */
@Composable
private fun SharePie(
    rows: List<ShareRow>,
    selection: AnalysisSelection,
    onSelect: (Long?) -> Unit,
    animate: Boolean,
    emptyNote: String,
    modifier: Modifier,
) {
    Box(modifier, contentAlignment = Alignment.Center) {
        PieChart(rows, { selection.rootId }, onSelect, introProgress(animate), Modifier.fillMaxSize())
        if (rows.none { it.sweepAngle > 0f }) {
            Text(
                emptyNote,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = EmptyNoteWidth),
            )
        }
    }
}

/** Keeps the note's lines inside the card's pie, about 140dp across. */
private val EmptyNoteWidth = 104.dp

@Composable
private fun ShareRowItem(row: ShareRow, selection: AnalysisSelection, kind: Int, counts: Boolean, tenths: Boolean, modifier: Modifier) {
    // Only the row whose selected-ness actually flips recomposes on a tap.
    val selected by remember(row.id) { derivedStateOf { selection.rootId == row.id } }
    val background by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0f),
        label = "shareRow",
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            // Grows with a large font or a wrapped name, so the lines are never cut.
            .heightIn(min = ShareRowHeight)
            .clip(RoundedCornerShape(10.dp))
            .background(background)
            .clickable { selection.toggle(row.id) }
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (row.dot) {
            Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.size(12.dp).background(Color(row.color), androidx.compose.foundation.shape.CircleShape))
            }
        } else {
            IconView(iconId = row.iconId, size = 24.dp, color = row.color)
        }
        Spacer(Modifier.width(6.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(row.name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, maxLines = ThemePrefs.nameLines, overflow = TextOverflow.Ellipsis)
            Text(
                // No share at or below 0: such a balance has no slice.
                row.share?.let { String.format(Locale.US, "%.2f%%", it * 100f) } ?: "—",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(4.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                when {
                    tenths -> stringResource(R.string.analysis_trades_count_text, tenthsText(row.amount))
                    counts -> stringResource(R.string.analysis_trades_count, row.amount.toInt())
                    else -> Money.format(row.amount)
                },
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
            )
            val delta = when {
                tenths -> (if (row.delta > 0) "+" else "") + tenthsText(row.delta)
                counts -> if (row.delta > 0) "+${row.delta}" else "${row.delta}"
                else -> Money.formatSignedNoCurrency(row.delta)
            }
            Text(
                "$delta (${signedPercent(row.deltaPercent)})",
                style = MaterialTheme.typography.labelSmall,
                color = deltaColor(row.delta, row.kind ?: kind),
                maxLines = 1,
            )
        }
    }
}

/** 25 -> "2.5", with the user's decimal separator. */
private fun tenthsText(tenths: Long): String {
    val abs = kotlin.math.abs(tenths)
    return (if (tenths < 0) "-" else "") + (abs / 10) + Money.style.decimal + (abs % 10)
}

val ShareRowHeight = 44.dp
/** The pie card shows four rows at once; more scroll inside. */
val ShareHeight = ShareRowHeight * 4

/** A legend's stroke sample: the line's colour and style, so lines of one colour still tell apart. */
@Composable
private fun LegendStroke(line: BalanceLine) {
    val color = Color(line.color)
    androidx.compose.foundation.Canvas(Modifier.size(width = 18.dp, height = 10.dp)) {
        val y = size.height / 2f
        val effect = when {
            line.dotted -> androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(0.1f, 3.dp.toPx()))
            line.dashed -> androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 2.dp.toPx()))
            else -> null
        }
        drawLine(
            color,
            androidx.compose.ui.geometry.Offset(1.dp.toPx(), y),
            androidx.compose.ui.geometry.Offset(size.width - 1.dp.toPx(), y),
            strokeWidth = 2.dp.toPx(),
            pathEffect = effect,
            cap = if (line.dotted) androidx.compose.ui.graphics.StrokeCap.Round else androidx.compose.ui.graphics.StrokeCap.Butt,
        )
    }
}
