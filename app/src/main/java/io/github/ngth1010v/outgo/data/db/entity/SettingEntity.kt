package io.github.ngth1010v.outgo.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A single app setting (theme, default account, currency symbol…), stored as
 * a key/value pair so it lives inside the same database file and is included
 * in every backup, instead of an OS-level SharedPreferences file.
 */
@Entity(tableName = "setting")
data class SettingEntity(
    @PrimaryKey
    @ColumnInfo(name = "key")
    val key: String,
    @ColumnInfo(name = "value")
    val value: String,
)

/** Well-known [SettingEntity.key] values. */
object SettingKeys {
    const val DEFAULT_ACCOUNT_ID = "default_account_id"

    /** BCP-47 language tag ("en", "vi"), or absent/empty to follow the system locale. */
    const val LOCALE = "locale"

    /** Currency symbol shown next to every amount, e.g. "$". Absent in pre-currency backups — see [io.github.ngth1010v.outgo.util.Money.DEFAULT_SYMBOL]. */
    const val CURRENCY = "currency"

    /** Thousands/decimal separators, a [io.github.ngth1010v.outgo.util.NumberStyle.key]. Absent means [io.github.ngth1010v.outgo.util.NumberStyle.DEFAULT]. */
    const val NUMBER_STYLE = "number_style"

    /** Decimals every amount is written with, "0" to "2". Absent means [io.github.ngth1010v.outgo.util.Money.DEFAULT_DECIMALS]. */
    const val DECIMALS = "decimals"

    /** "mdy" for mm/dd/yyyy. Absent means "dmy", dd/mm/yyyy (see [io.github.ngth1010v.outgo.util.DateTimePrefs]). */
    const val DATE_FORMAT = "date_format"

    /** "12h" for AM/PM. Absent means "24h". */
    const val TIME_FORMAT = "time_format"

    /**
     * "1" while Home's available-balance figure is masked. Stored as "hidden" rather than
     * "visible" so an absent row — every pre-existing database and backup — means shown.
     */
    const val AVAILABLE_BALANCE_HIDDEN = "available_balance_hidden"

    /**
     * Legacy: "1" while Home's savings *and* total balance figures were masked by one shared toggle.
     * No longer written; read only as the fallback for [SAVINGS_BALANCE_HIDDEN] and
     * [TOTAL_BALANCE_HIDDEN] while their own rows are absent, so an older choice carries over.
     */
    const val OTHER_BALANCES_HIDDEN = "other_balances_hidden"

    /** "1" while Home's free-balance figure is masked. Absent row means shown. */
    const val FREE_BALANCE_HIDDEN = "free_balance_hidden"

    /** "1" while Home's budgets-balance figure is masked. Absent row means shown. */
    const val BUDGETS_BALANCE_HIDDEN = "budgets_balance_hidden"

    /** "1" while Home's savings-balance figure is masked. Absent row falls back to [OTHER_BALANCES_HIDDEN]. */
    const val SAVINGS_BALANCE_HIDDEN = "savings_balance_hidden"

    /** "1" while Home's total-balance figure is masked. Absent row falls back to [OTHER_BALANCES_HIDDEN]. */
    const val TOTAL_BALANCE_HIDDEN = "total_balance_hidden"

    /** "1" while simple mode's "Spent this month" on Home is masked. Absent row means shown. */
    const val SPENT_MONTH_HIDDEN = "spent_month_hidden"

    /** "1" while simple mode's "Left in budgets" on Home is masked. Absent row means shown. */
    const val BUDGETS_LEFT_HIDDEN = "budgets_left_hidden"

    /**
     * Comma-separated order of Home's balance rows, by name (e.g. "FREE,BUDGETS,SAVINGS,AVAILABLE,TOTAL,SPENT,LEFT").
     * Holds both modes' rows; each mode shows only its own, the first of them drawn large. Absent row means the default order; unknown names are skipped and
     * missing ones appended, so a renamed or added balance never breaks an older value.
     */
    const val HOME_BALANCE_ORDER = "home_balance_order"

    /** "0" while the Trade screen's predictions are off. Absent row means on. */
    const val PREDICT_ENABLED = "predict_enabled"

    /** Lowest confidence, in percent, a Trade screen prediction needs to show. Absent row means 60. */
    const val PREDICT_MIN_CONFIDENCE = "predict_min_confidence"

    /** "1" to blank the whole Trade form after adding a transaction. Absent row clears only the amount and note. */
    const val CLEAR_AFTER_ADD = "clear_after_add"

    /**
     * "1" until the first-launch tour has opened. Only a new database gets the row, so an absent one
     * (every older install and backup) means no tour.
     */
    const val TOUR_PENDING = "tour_pending"

    /** "simple" or "expert" (see [io.github.ngth1010v.outgo.util.AppMode]). Absent, as in every older install and backup, means expert. */
    const val APP_MODE = "app_mode"

    /** "1" until the user of a new install picks a mode. Only a new database gets the row, like [TOUR_PENDING]. */
    const val MODE_PENDING = "mode_pending"

    /** The subaccount simple mode's expenses go to, by id; empty once the user edited that account. */
    const val SYSTEM_ACCOUNT_ID = "system_account_id"

    /** The app's theme color as a signed ARGB int. Absent or empty means the phone's own colors. */
    const val THEME_COLOR = "theme_color"

    /** "light", "dark", or absent/empty to follow the phone (see [io.github.ngth1010v.outgo.util.ThemePrefs]). */
    const val THEME_MODE = "theme_mode"

    /** The app's font size in percent (70 to 130, in steps of 5). Absent or 0 follows the phone. */
    const val FONT_PERCENT = "font_percent"

    /** Most lines a name or note may take: 1 (cut with "…"), 2, 3, or 0 for no limit. Absent means 1. */
    const val NAME_LINES = "name_lines"

    /** "1" while the app's animations are off (swipes keep theirs). Absent means on. */
    const val NO_ANIMATION = "no_animation"

    /** Colors picked in the color picker's Custom tab, newest first, as comma-separated signed ARGB ints. */
    const val CUSTOM_COLORS = "custom_colors"
}
