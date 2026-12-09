package io.github.ngth1010v.outgo.ui.analysis

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import io.github.ngth1010v.outgo.R
import io.github.ngth1010v.outgo.domain.CategoryKind
import io.github.ngth1010v.outgo.ui.theme.ExpenseRed
import io.github.ngth1010v.outgo.ui.theme.IncomeGreen

/**
 * The overview charts of the "Other" group, month or year: income, expense and net added up over
 * the period, the share of the income kept, and the income as a pie cut into expense and net.
 * They are drawn by the account charts' sections, from the period's own totals.
 */

/** Ids of the overview lines and pie rows; they only tell the three apart inside one chart. */
private const val INCOME_ID = 1L
private const val EXPENSE_ID = 2L
private const val NET_ID = 3L

/** The net's colour: neither kind's, so it stands apart from both. */
@Composable
private fun netColor(): Color = MaterialTheme.colorScheme.primary

/** Income, expense and net, each added up from the period's start. [xLabels] names a year's months. */
@Composable
fun OverviewRunningSection(title: String, running: RunningTotalsUi, animate: Boolean, xLabels: List<String>? = null) {
    val names = Triple(stringResource(R.string.trade_income), stringResource(R.string.trade_expense), stringResource(R.string.analysis_overview_net))
    val net = netColor()
    val lines = remember(running, names, net) {
        if (running.income.all { it == 0L } && running.expense.all { it == 0L }) {
            emptyList()
        } else {
            listOf(
                BalanceLine(INCOME_ID, names.first, IncomeGreen.toArgb(), running.income),
                BalanceLine(EXPENSE_ID, names.second, ExpenseRed.toArgb(), running.expense),
                BalanceLine(NET_ID, names.third, net.toArgb(), running.income.zip(running.expense) { i, e -> i - e }),
            )
        }
    }
    BalanceDaysSection(title, lines, running.points, animate, xLabels = xLabels)
}

/** The share of the income kept so far, (income - expense) / income, from the first point with income. */
@Composable
fun OverviewRateSection(title: String, running: RunningTotalsUi, animate: Boolean, xLabels: List<String>? = null) {
    val name = stringResource(R.string.analysis_overview_kept)
    val color = netColor()
    val lines = remember(running, name, color) {
        keptPercents(running)?.let { (start, values) -> listOf(BalanceLine(NET_ID, name, color.toArgb(), values, start = start)) }.orEmpty()
    }
    BalanceDaysSection(title, lines, running.points, animate, xLabels = xLabels, percent = true)
}

/**
 * The kept share of the income at each point, in whole percents, and the index of the first point:
 * the first one with any income, since there is nothing to divide before it. Null without income.
 * ponytail: unbounded below, so a tiny income against a large expense (-4900%) flattens the rest of
 * the line; clamp it if that turns out common.
 */
internal fun keptPercents(running: RunningTotalsUi): Pair<Int, List<Long>>? {
    val first = running.income.indexOfFirst { it > 0 }
    if (first < 0) return null
    return first to (first until running.income.size).map { i ->
        Math.round((running.income[i] - running.expense[i]) * 100.0 / running.income[i])
    }
}

/** Income against expense as one pie: the larger of the two is the whole; see [overviewShare]. */
@Composable
fun OverviewShareSection(title: String, summary: SummaryUi, selection: AnalysisSelection, animate: Boolean) {
    val names = Triple(stringResource(R.string.trade_income), stringResource(R.string.trade_expense), stringResource(R.string.analysis_overview_net))
    val share = remember(summary, names) { overviewShare(summary, names) }
    BalanceShareSection(title, share, selection, animate, CategoryKind.INCOME)
}

/**
 * The income, expense and net rows of the pie, largest share first, each row's share being of the
 * whole pie. The row the whole pie stands for has no slice, so selecting it leaves the pie as it is. Income at or above the expense: the pie is
 * the income, cut into the expense (red) and the net (green). Above it: the pie is the expense, cut
 * into the part the income covered (green) and the part over it (the net, below 0) in red.
 * Nothing either way: no rows.
 */
internal fun overviewShare(summary: SummaryUi, names: Triple<String, String, String>): List<ShareRow> {
    val income = summary.income.total
    val expense = summary.expense.total
    if (income <= 0L && expense <= 0L) return emptyList()
    val over = expense > income
    val whole = if (over) expense else income
    // Shares are of the whole pie, so they add up with the slices: the income, or the expense once it is larger.
    fun share(amount: Long): Float = amount.toFloat() / whole
    // The slices, in drawing order from 12 o'clock: (row id, part of the whole, colour).
    val slices = if (over) {
        listOf(Triple(INCOME_ID, income, IncomeGreen), Triple(NET_ID, expense - income, ExpenseRed))
    } else {
        listOf(Triple(EXPENSE_ID, expense, ExpenseRed), Triple(NET_ID, income - expense, IncomeGreen))
    }
    val angles = HashMap<Long, Pair<Float, Float>>()
    var angle = -90f
    slices.forEach { (id, part, _) ->
        val sweep = part.toFloat() / whole * 360f
        angles[id] = angle to sweep
        angle += sweep
    }
    fun row(id: Long, name: String, color: Color, kind: KindSummary, good: Int) = ShareRow(
        id = id,
        name = name,
        iconId = null,
        color = color.toArgb(),
        amount = kind.total,
        delta = kind.deltaAmount,
        deltaPercent = kind.deltaPercent,
        share = share(kind.total),
        startAngle = angles[id]?.first ?: 0f,
        sweepAngle = angles[id]?.second ?: 0f,
        kind = good,
        dot = true,
    )
    val netKind = KindSummary(summary.net, summary.prevNet)
    val rows = listOf(
        row(INCOME_ID, names.first, IncomeGreen, summary.income, CategoryKind.INCOME),
        row(EXPENSE_ID, names.second, ExpenseRed, summary.expense, CategoryKind.EXPENSE),
        row(NET_ID, names.third, slices.first { it.first == NET_ID }.third, netKind, CategoryKind.INCOME),
    ).sortedByDescending { it.share }
    return rows
}
