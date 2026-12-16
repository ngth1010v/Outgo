package io.github.ngth1010v.outgo.ui.analysis

import io.github.ngth1010v.outgo.data.db.dao.TradeSlim
import io.github.ngth1010v.outgo.domain.TradeType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneOffset

class AnalysisDayTest {
    private val zone = ZoneOffset.UTC

    private fun trade(id: Long, type: Int, amount: Long, at: String, category: Long = 1) =
        TradeSlim(id, type, amount, LocalDateTime.parse(at).toInstant(zone).toEpochMilli(), category, null)

    @Test
    fun dayPagesRunFromTheFirstOfTheEarliestMonthToToday() {
        val pages = buildDayPages(202602, 20260302)
        assertEquals(AnalysisPage.Day(20260201), pages.first())
        assertEquals(AnalysisPage.Day(20260302), pages.last())
        assertEquals(28 + 2, pages.size)
    }

    @Test
    fun daySwitchOpensTodayOrThePeriodsLastDay() {
        assertEquals(20261216, dayFor(AnalysisPage.Month(202612), 20261216))
        assertEquals(20261130, dayFor(AnalysisPage.Month(202611), 20261216))
        assertEquals(20251231, dayFor(AnalysisPage.Year(2025), 20261216))
        assertEquals(20261216, dayFor(AnalysisPage.Year(2026), 20261216))
        assertEquals(20240229, dayFor(AnalysisPage.Month(202402), 20261216))
    }

    @Test
    fun pageKeysRoundTrip() {
        listOf(AnalysisPage.Day(20261216), AnalysisPage.Month(202612), AnalysisPage.Year(2026)).forEach {
            assertEquals(it, pageOfKey(it.key))
        }
    }

    @Test
    fun dayComparesWithTheDayBeforeAcrossAMonth() {
        val rows = listOf(
            trade(1, TradeType.EXPENSE, 300, "2026-12-01T09:15"),
            trade(2, TradeType.EXPENSE, 200, "2026-12-01T18:40", category = 2),
            trade(3, TradeType.INCOME, 1000, "2026-12-01T09:59", category = 3),
            trade(4, TradeType.EXPENSE, 100, "2026-11-30T23:59"),
        )
        val day = buildDay(rows, transfers = 50, prevTransfers = 0, dayKey = 20261201, zone = zone)
        val summary = day.summary!!
        assertEquals(500, summary.expense.total)
        assertEquals(100, summary.expense.prevTotal)
        assertEquals(500, summary.net)
        assertEquals(-100, summary.prevNet)
        assertEquals(50, day.transfers.total)
        val running = day.running!!
        assertEquals(HOURS_PER_DAY, running.expense.size)
        assertEquals(0L, running.expense[8])
        assertEquals(300L, running.expense[9])
        assertEquals(500L, running.expense[23])
        assertEquals(1000L, running.income[9])
        val share = day.categories!!.share.associate { it.accountId to it.values }
        assertEquals(listOf(100L, 300L), share[1L])
        assertEquals(listOf(0L, 200L), share[2L])
        assertEquals(listOf(0L, 1L), day.categoryCounts!!.share.first { it.accountId == 2L }.values)
        // Hour by hour: only the day's own categories, added up from midnight.
        val hourly = day.categories!!.monthly.associate { it.accountId to it.values }
        assertEquals(setOf(1L, 2L, 3L), hourly.keys)
        assertEquals(0L, hourly[2L]!![17])
        assertEquals(200L, hourly[2L]!![18])
        assertEquals(1L, day.categoryCounts!!.monthly.first { it.accountId == 1L }.values[23])
    }

    @Test
    fun todayStopsAtTheCurrentHourAndAnEmptyDayHasNoCharts() {
        val rows = listOf(trade(1, TradeType.EXPENSE, 300, "2026-12-16T09:15"))
        val today = buildDay(rows, 0, 0, 20261216, zone, hours = 11)
        assertEquals(11, today.running!!.expense.size)
        assertEquals(11, today.categories!!.months.size)
        assertEquals(300L, today.categories!!.monthly.single().values.last())
        val empty = buildDay(rows, 0, 0, 20261217, zone)
        assertNull(empty.summary)
        assertNull(empty.running)
        assertNull(empty.categories)
    }

    @Test
    fun hoursSplitByKind() {
        val hours = buildHours(
            listOf(trade(1, TradeType.EXPENSE, 300, "2026-12-16T09:15"), trade(2, TradeType.INCOME, 50, "2026-12-16T09:30")),
            zone,
        )
        assertEquals(DayTotals(300, 50, 1, 1), hours[9])
        assertEquals(DayTotals(0, 0, 0, 0), hours[10])
    }
}
