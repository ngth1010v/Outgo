package io.github.ngth1010v.outgo.data.db.dao

import androidx.room.Dao
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * `category_month_stat` in [fromMonth, toMonth] less the transfers taken from a budget: the
 * triggers count those into their budget's category (budgets spend them), but Analysis's expense
 * charts count only expenses. Rows left with no trade are dropped.
 */
private const val STAT_WITHOUT_TRANSFERS = """
    (SELECT s.category_id, s.month_key,
            s.total - COALESCE(x.total, 0) AS total,
            s.exempt_total - COALESCE(x.exempt_total, 0) AS exempt_total,
            s.trade_count - COALESCE(x.trade_count, 0) AS trade_count
     FROM category_month_stat s
     LEFT JOIN (SELECT category_id, month_key, SUM(amount) AS total, COUNT(*) AS trade_count,
                       SUM(CASE WHEN budget_exempt = 1 THEN amount ELSE 0 END) AS exempt_total
                FROM trade
                WHERE type = 4 AND :withoutTransfers AND category_id IS NOT NULL
                  AND month_key BETWEEN :fromMonth AND :toMonth
                GROUP BY category_id, month_key) x
       ON x.category_id = s.category_id AND x.month_key = s.month_key
     WHERE s.month_key BETWEEN :fromMonth AND :toMonth AND s.trade_count > COALESCE(x.trade_count, 0))
"""

@Dao
interface StatDao {
    /** Analysis summary and overview: one row per (month, parent category) in range, expenses and incomes only. */
    @Query(
        """
        SELECT s.month_key AS monthKey, p.id AS rootId, p.type AS type, p.name AS name,
               p.color AS color, p.icon_id AS iconId, SUM(s.total) AS total
        FROM $STAT_WITHOUT_TRANSFERS s
        JOIN category c ON c.id = s.category_id
        JOIN category p ON p.id = COALESCE(c.parent_id, c.id)
        GROUP BY s.month_key, p.id
        ORDER BY s.month_key, p.type, total DESC
        """,
    )
    fun observeMonthlyTotals(fromMonth: Int, toMonth: Int, withoutTransfers: Boolean): Flow<List<MonthCategoryTotal>>

    /** Analysis category charts: one row per (month, category as stored, never rolled up) in range, no transfers. */
    @Query(
        """
        SELECT category_id AS categoryId, month_key AS monthKey, total, trade_count AS tradeCount
        FROM $STAT_WITHOUT_TRANSFERS
        """,
    )
    suspend fun categoryMonthTotals(fromMonth: Int, toMonth: Int, withoutTransfers: Boolean): List<CategoryMonthTotal>

    /**
     * Analysis budget coverage and trade frequency: every category's month totals in range, with its
     * kind and parent. Budgets count a transfer taken from them: [withoutTransfers] false keeps it.
     */
    @Query(
        """
        SELECT s.category_id AS categoryId, c.parent_id AS parentId, c.parent_budget_exempt AS parentExempt, c.type,
               s.month_key AS monthKey, s.total, s.exempt_total AS exemptTotal, s.trade_count AS tradeCount
        FROM $STAT_WITHOUT_TRANSFERS s JOIN category c ON c.id = s.category_id
        """,
    )
    suspend fun categoryMonthStats(fromMonth: Int, toMonth: Int, withoutTransfers: Boolean): List<CategoryMonthStatRow>

    /** Oldest month that has any data, i.e. the lower bound of the Analysis month picker. */
    @Query("SELECT MIN(month_key) FROM category_month_stat")
    suspend fun earliestMonth(): Int?

    @Query(
        """
        SELECT COALESCE(SUM(s.total), 0) FROM category_month_stat s JOIN category c ON c.id = s.category_id
        WHERE s.month_key = :monthKey AND (c.id = :categoryId OR c.parent_id = :categoryId)
        """,
    )
    fun observeSpentForCategory(categoryId: Long, monthKey: Int): Flow<Long>
}
