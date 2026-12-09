package io.github.ngth1010v.outgo.ui.analysis

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OverviewChartsTest {

    private val names = Triple("Income", "Expense", "Net")

    private fun summary(income: Long, expense: Long, prevIncome: Long = 0, prevExpense: Long = 0) = SummaryUi(
        expense = KindSummary(expense, prevExpense),
        income = KindSummary(income, prevIncome),
        net = income - expense,
        prevNet = prevIncome - prevExpense,
    )

    @Test
    fun `kept share starts at the first income and runs on the totals so far`() {
        val running = RunningTotalsUi(31, income = listOf(0, 0, 1_000, 1_000), expense = listOf(50, 100, 300, 1_250))
        val (start, values) = keptPercents(running)!!
        assertEquals(2, start)
        assertEquals(listOf(70L, -25L), values)
        assertNull(keptPercents(RunningTotalsUi(31, listOf(0, 0), listOf(10, 20))))
    }

    @Test
    fun `the pie is the income cut into expense and net`() {
        val rows = overviewShare(summary(1_000, 250, prevIncome = 500), names)
        assertEquals(listOf(1L, 3L, 2L), rows.map { it.id })
        val (income, net, expense) = rows
        assertEquals(0f, income.sweepAngle)
        assertEquals(90f, expense.sweepAngle)
        assertEquals(-90f, expense.startAngle)
        assertEquals(270f, net.sweepAngle)
        assertEquals(0.75f, net.share)
        assertEquals(100, income.deltaPercent)
    }

    @Test
    fun `spending over the income makes the expense the whole pie`() {
        val rows = overviewShare(summary(300, 400), names)
        assertEquals(listOf(2L, 1L, 3L), rows.map { it.id })
        val (expense, income, net) = rows
        assertEquals(270f, income.sweepAngle)
        assertEquals(0f, expense.sweepAngle)
        assertEquals(90f, net.sweepAngle)
        assertEquals(-100L, net.amount)
        assertEquals(-0.25f, net.share)
        assertEquals(1f, expense.share)
        assertTrue(overviewShare(summary(0, 0), names).isEmpty())
    }
}
