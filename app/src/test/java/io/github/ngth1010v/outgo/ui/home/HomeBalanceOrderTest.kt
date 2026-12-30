package io.github.ngth1010v.outgo.ui.home

import io.github.ngth1010v.outgo.ui.home.HomeBalance.*
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeBalanceOrderTest {
    private val saved = listOf(TOTAL, SPENT, FREE, BUDGETS, LEFT, SAVINGS, AVAILABLE)

    @Test
    fun reorderingOneModeKeepsTheOther() {
        val simple = mergeOrder(saved, listOf(LEFT, SPENT))
        assertEquals(listOf(TOTAL, LEFT, FREE, BUDGETS, SPENT, SAVINGS, AVAILABLE), simple)
        val expert = mergeOrder(simple, listOf(AVAILABLE, TOTAL, FREE, BUDGETS, SAVINGS))
        assertEquals(listOf(AVAILABLE, LEFT, TOTAL, FREE, SPENT, BUDGETS, SAVINGS), expert)
    }

    @Test
    fun eachModeShowsItsOwnRows() {
        val state = HomeUiState(order = saved)
        assertEquals(listOf(TOTAL, FREE, BUDGETS, SAVINGS, AVAILABLE), state.rows(simple = false))
        // No budget: nothing can be left in one.
        assertEquals(listOf(SPENT), state.rows(simple = true))
    }
}
