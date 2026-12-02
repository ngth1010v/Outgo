package io.github.ngth1010v.outgo.ui.analysis

import io.github.ngth1010v.outgo.data.db.dao.AccountBalance
import io.github.ngth1010v.outgo.data.db.dao.AccountFlow
import io.github.ngth1010v.outgo.data.db.dao.AccountMove
import io.github.ngth1010v.outgo.data.db.dao.FLOW_TRANSFER_IN
import io.github.ngth1010v.outgo.domain.TradeType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class AnalysisLayoutTest {

    @Test
    fun `never saved anywhere gives the old category then account defaults`() {
        val cards = decodeSlot(LayoutSlot.MONTH) { null }.withIds(10)
        assertEquals(listOf(ChartType.SUMMARY), cards.map { it.type })
        assertEquals((10L until 10L + cards.size).toList(), cards.map { it.id })
    }

    @Test
    fun `old category and account rows are joined, removed charts dropped`() {
        val saved = mapOf(
            "analysis_layout_month_categories" to "DONUT.EXPENSE..;SUMMARY.INCOME..",
            "analysis_layout_month_accounts" to "NET_FLOW.ALL..;DAILY_BALANCE.ALL.3.0",
        )
        assertEquals(listOf(ChartCard(0, ChartType.SUMMARY, AnalysisMode.INCOME)), decodeSlot(LayoutSlot.MONTH) { saved[it] })
    }

    @Test
    fun `the merged row wins over the old ones`() {
        val saved = mapOf("analysis_layout_month" to "SUMMARY.EXPENSE..", "analysis_layout_month_categories" to "SUMMARY.INCOME..")
        assertEquals(listOf(ChartCard(0, ChartType.SUMMARY, AnalysisMode.EXPENSE)), decodeSlot(LayoutSlot.MONTH) { saved[it] })
    }

    @Test
    fun `a list offers each chart once, with its own icon, and its defaults are all offered`() {
        LayoutSlot.entries.forEach { slot ->
            val offered = slot.groups.flatMap { it.allCharts() }
            assertEquals(slot.name, offered.size, offered.toSet().size)
            assertEquals(slot.name, offered.size, offered.map { it.icon }.toSet().size)
            // The "+" sheet also offers charts that no first-run layout has.
            assertTrue(slot.name, offered.containsAll(slot.charts))
            assertEquals(slot.name, slot.offered, offered.toSet())
        }
    }

    @Test
    fun `charts under a sub-header survive a restart`() {
        // The Accounts and Categories charts sit in sub-groups of the "+" sheet; reading the saved
        // row back must keep them (they used to be dropped on every app start).
        val cards = (MonthBalanceCharts + MonthCategoryGroupCharts + ChartType.SUMMARY).map { ChartCard(0, it) }
        val saved = mapOf("analysis_layout_month" to encodeLayout(cards))
        assertEquals(cards, decodeSlot(LayoutSlot.MONTH) { saved[it] })
    }

    @Test
    fun `saved empty list stays empty`() {
        assertEquals(emptyList<ChartCard>(), decodeSlot(LayoutSlot.MONTH) { if (it == "analysis_layout_month") "" else null })
    }

    @Test
    fun `round trip keeps order, mode, parent and hidden, skips unknown and removed charts`() {
        val cards = listOf(
            ChartCard(0, ChartType.SUBACCOUNT_DAILY, accountId = 7, hidden = listOf(3, 4)),
            ChartCard(0, ChartType.SUMMARY, AnalysisMode.INCOME),
            ChartCard(0, ChartType.EXPENSE_CATEGORY_SHARE, hidden = listOf(9)),
            ChartCard(0, ChartType.INCOME_SUBCATEGORY_MONTHS, accountId = 2),
        )
        val offered = LayoutSlot.MONTH.offered
        val encoded = encodeLayout(cards)
        assertEquals(cards, decodeLayout(encoded, emptyList(), offered))
        // A newer version's chart and a removed one are both skipped.
        assertEquals(cards, decodeLayout("FUTURE_CHART.ALL.;PACE.ALL..0;$encoded", emptyList(), offered))
        // Saved by the previous version, with budget picks in the ids and month parts: hidden still reads.
        assertEquals(
            listOf(ChartCard(0, ChartType.ACCOUNT_SHARE, hidden = listOf(5))),
            decodeLayout("ACCOUNT_SHARE.ALL...4,7.202609.5", emptyList(), offered),
        )
        // Saved before the zero option existed.
        assertEquals(listOf(ChartCard(0, ChartType.SUMMARY)), decodeLayout("SUMMARY.ALL.", emptyList(), offered))
    }

    @Test
    fun `balance trend runs each account from its opening, in the user's account order`() {
        val accounts = mapOf(1L to Triple("Cash", null, 1), 2L to Triple("Bank", null, 2), 3L to Triple("Empty", null, 3))
        val flows = listOf(
            AccountFlow(202607, 1, TradeType.EXPENSE, 100),
            AccountFlow(202608, 1, TradeType.EXPENSE, 300),
            AccountFlow(202608, 2, TradeType.INCOME, 1_000),
            // Bank -> Cash 200
            AccountFlow(202608, 2, TradeType.TRANSFER, 200),
            AccountFlow(202608, 1, FLOW_TRANSFER_IN, 200),
        )
        val ui = buildBalanceTrend(flows, listOf(AccountBalance(1, 500), AccountBalance(3, 0)), listOf(202607, 202608), accounts)
        assertEquals(listOf(202607, 202608), ui.months)
        // Cash 500 -100, then -300 +200; Bank +1000 -200. Account 3 sits at 0 and is left out.
        assertEquals(listOf(1L, 2L), ui.lines.map { it.accountId })
        assertEquals(listOf(listOf(400L, 300L), listOf(0L, 800L)), ui.lines.map { it.values })
    }

    @Test
    fun `value axis pads the data, or takes in 0, with ticks at least the gap apart`() {
        // 1000..1100 padded by 10 each side; 50 is the smallest 1/2/5 step 20px apart on 100px.
        assertEquals(ValueAxis(990.0, 1110.0, listOf(1_000L, 1_050L, 1_100L)), valueAxis(1_000, 1_100, 100f, 20f, zero = false))
        // Pinned to 0 at the bottom, padded only at the top.
        assertEquals(ValueAxis(0.0, 1210.0, listOf(0L, 500L, 1_000L)), valueAxis(1_000, 1_100, 100f, 20f, zero = true))
        // All below 0: pinned at the top instead.
        assertEquals(0.0, valueAxis(-500, -100, 100f, 20f, zero = true).high, 0.0)
        // A flat line is widened by a tenth of its value.
        assertEquals(ValueAxis(450.0, 550.0, listOf(460L, 480L, 500L, 520L, 540L)), valueAxis(500, 500, 100f, 20f, zero = false))
        // Unpadded: the range is the data; a flat line still gets padded.
        assertEquals(ValueAxis(0.0, 700.0, listOf(0L, 200L, 400L, 600L)), valueAxis(0, 700, 100f, 20f, zero = true, pad = false))
        assertEquals(550.0, valueAxis(500, 500, 100f, 20f, zero = false, pad = false).high, 0.0)
        // No height yet, no ticks.
        assertEquals(emptyList<Long>(), valueAxis(0, 10, 0f, 20f, zero = false).ticks)
    }

    @Test
    fun `daily balance runs from the month's opening, stops at today on the live month`() {
        val accounts = mapOf(1L to Triple("Cash", null, 1), 2L to Triple("Bank", null, 2))
        fun at(day: Int) = LocalDate.of(2026, 8, day).atTime(12, 0).toInstant(ZoneOffset.UTC).toEpochMilli()
        val moves = listOf(
            AccountMove(1, at(2), -100),
            // Bank -> Cash 50 on the 3rd.
            AccountMove(2, at(3), -50),
            AccountMove(1, at(3), 50),
        )
        val ui = buildDailyBalance(
            opening = listOf(AccountBalance(1, 500)),
            // July moved Bank to 1000 before August started.
            flows = listOf(AccountFlow(202607, 2, TradeType.INCOME, 1_000), AccountFlow(202608, 2, TradeType.INCOME, 9)),
            moves = moves,
            month = 202608,
            accounts = accounts,
            zone = ZoneOffset.UTC,
            nowMillis = at(4),
        )
        assertEquals(31, ui.daysInMonth)
        assertEquals(listOf(1L, 2L), ui.lines.map { it.accountId })
        assertEquals(listOf(500L, 400L, 450L, 450L), ui.lines[0].values)
        assertEquals(listOf(1_000L, 1_000L, 950L, 950L), ui.lines[1].values)

        val past = buildDailyBalance(listOf(AccountBalance(1, 500)), emptyList(), moves, 202608, accounts, ZoneOffset.UTC, nowMillis = at(31) + 86_400_000L * 40)
        assertEquals(31, past.lines[0].values.size)
    }
}
