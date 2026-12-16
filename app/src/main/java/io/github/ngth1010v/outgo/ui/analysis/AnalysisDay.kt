package io.github.ngth1010v.outgo.ui.analysis

import androidx.compose.runtime.Immutable
import io.github.ngth1010v.outgo.data.db.dao.TradeSlim
import io.github.ngth1010v.outgo.domain.TradeType
import java.time.Instant
import java.time.ZoneId

/**
 * The day page's own data: the summary, the hour-by-hour totals and the category pies, each against
 * the day before. Pure, like [AnalysisAggregate]. Its Trades charts come from the insight maps
 * under the day's `yyyyMMdd` key.
 */

/** Hours of a day: the by-hour charts' x axis. */
const val HOURS_PER_DAY = 24

/** A day page's own data; a null part had nothing to show. */
@Immutable
data class DayUi(
    val summary: SummaryUi?,
    /** The day's transfers against the day before's. */
    val transfers: KindSummary,
    /** Income and expense added up hour by hour (up to the current hour today). */
    val running: RunningTotalsUi?,
    /**
     * Per category: in [YearLinesUi.share] two points, the day before and the day; in
     * [YearLinesUi.monthly] the day added up hour by hour, one point per hour of [YearLinesUi.months].
     */
    val categories: YearLinesUi?,
    /** [categories] counting trades instead of money. */
    val categoryCounts: YearLinesUi?,
)

/**
 * [dayKey]'s data from [rows], the expense and income trades of the day and of the day before.
 * [hours] is how many hours the running totals reach: [HOURS_PER_DAY], or fewer today.
 */
fun buildDay(rows: List<TradeSlim>, transfers: Long, prevTransfers: Long, dayKey: Int, zone: ZoneId, hours: Int = HOURS_PER_DAY): DayUi {
    val prevKey = dayKeyOf(dateOfDayKey(dayKey).minusDays(1))
    val byDay = rows.groupBy { dayKeyOf(Instant.ofEpochMilli(it.occurredAt).atZone(zone).toLocalDate()) }
    val current = byDay[dayKey].orEmpty()
    val previous = byDay[prevKey].orEmpty()
    fun total(list: List<TradeSlim>, type: Int) = list.filter { it.type == type }.sumOf { it.amount }
    val summary = if (current.isEmpty()) {
        null
    } else {
        val expense = KindSummary(total(current, TradeType.EXPENSE), total(previous, TradeType.EXPENSE))
        val income = KindSummary(total(current, TradeType.INCOME), total(previous, TradeType.INCOME))
        SummaryUi(expense, income, net = income.total - expense.total, prevNet = income.prevTotal - expense.prevTotal)
    }
    val running = if (current.isEmpty()) {
        null
    } else {
        fun of(type: Int): List<Long> {
            val perHour = LongArray(HOURS_PER_DAY)
            current.filter { it.type == type }.forEach { perHour[hourOf(it, zone)] += it.amount }
            return runningSum(perHour, hours.coerceIn(1, HOURS_PER_DAY))
        }
        RunningTotalsUi(HOURS_PER_DAY, of(TradeType.INCOME), of(TradeType.EXPENSE))
    }
    return DayUi(
        summary,
        KindSummary(transfers, prevTransfers),
        running,
        dayLines(current, previous, hours, zone) { it.amount },
        dayLines(current, previous, hours, zone) { 1L },
    )
}

/**
 * Per category, what [value] adds up to the day before and on the day, and on the day hour by hour
 * up to [hours]; null when the day has none.
 */
private fun dayLines(current: List<TradeSlim>, previous: List<TradeSlim>, hours: Int, zone: ZoneId, value: (TradeSlim) -> Long): YearLinesUi? {
    if (current.none { it.categoryId != null }) return null
    val before = previous.filter { it.categoryId != null }.groupBy { it.categoryId!! }.mapValues { (_, r) -> r.sumOf(value) }
    val now = current.filter { it.categoryId != null }.groupBy { it.categoryId!! }.mapValues { (_, r) -> r.sumOf(value) }
    val share = (before.keys + now.keys).map { id -> BalanceLine(id, "", OTHER_COLOR, listOf(before[id] ?: 0L, now[id] ?: 0L)) }
    val points = hours.coerceIn(1, HOURS_PER_DAY)
    val hourly = current.filter { it.categoryId != null }.groupBy { it.categoryId!! }.map { (id, rows) ->
        val perHour = LongArray(HOURS_PER_DAY)
        rows.forEach { perHour[hourOf(it, zone)] += value(it) }
        BalanceLine(id, "", OTHER_COLOR, runningSum(perHour, points))
    }
    return YearLinesUi((0 until points).toList(), hourly, share, emptyList(), emptyList())
}

private fun hourOf(trade: TradeSlim, zone: ZoneId): Int = Instant.ofEpochMilli(trade.occurredAt).atZone(zone).hour

/** The day's trades per hour, 0h first, for the by-hour chart. */
fun buildHours(trades: List<TradeSlim>, zone: ZoneId): List<DayTotals> {
    val expense = LongArray(HOURS_PER_DAY)
    val income = LongArray(HOURS_PER_DAY)
    val expenseCount = IntArray(HOURS_PER_DAY)
    val incomeCount = IntArray(HOURS_PER_DAY)
    trades.forEach { t ->
        val h = hourOf(t, zone)
        if (t.type == TradeType.INCOME) {
            income[h] += t.amount
            incomeCount[h]++
        } else {
            expense[h] += t.amount
            expenseCount[h]++
        }
    }
    return (0 until HOURS_PER_DAY).map { DayTotals(expense[it], income[it], expenseCount[it], incomeCount[it]) }
}
