package io.github.ngth1010v.outgo.domain

/** Values for `category.type` and the Trade screen's Expense/Income toggle. */
object CategoryKind {
    const val EXPENSE = 0
    const val INCOME = 1
}

/**
 * Values for `trade.type`. EXPENSE/INCOME are real user transactions and
 * always carry a category. ADJUST_IN/ADJUST_OUT are balance-adjustment
 * trades created when an account's "current balance" is edited directly;
 * they have no category and are excluded from charts and budgets. TRANSFER
 * moves money between two of the user's own accounts (`account_id` ->
 * `to_account_id`); it has no category either and is excluded the same way.
 */
object TradeType {
    const val EXPENSE = 0
    const val INCOME = 1
    const val ADJUST_IN = 2
    const val ADJUST_OUT = 3
    const val TRANSFER = 4

    /** True for types that increase the account balance. */
    fun isCredit(type: Int) = type == INCOME || type == ADJUST_IN

    /** A balance adjustment, either way: what editing an account's balance records. */
    fun isAdjustment(type: Int) = type == ADJUST_IN || type == ADJUST_OUT
}

/** Values for `account.account_type`. */
object AccountType {
    const val NORMAL = 0
    const val SAVINGS = 1
}

/** Values for `account.hide_saving_progress`: when a savings account's monthly progress is hidden. */
object SavingProgressHide {
    const val NEVER = 0
    /** Hidden once the month's target is reached; shown again when the next month starts. */
    const val WHEN_REACHED = 1
    const val ALWAYS = 2
}

/** Values for `icon.kind`. */
object IconKind {
    const val BUILTIN = 0
    const val USER = 1
}

/**
 * Values for `budget.kind`. Only LIMIT (a monthly spending cap on a
 * category) remains — the old SAVING kind was replaced by savings accounts
 * (see [AccountType.SAVINGS]).
 */
object BudgetKind {
    const val LIMIT = 0
}

/** Special target of a budget's over/under offset; any other value is the target budget's category id. */
object BudgetOffset {
    const val SELF = 0L
}
