package io.github.ngth1010v.outgo.data.repo

import android.content.Context
import io.github.ngth1010v.outgo.data.db.dao.SettingDao
import io.github.ngth1010v.outgo.data.db.entity.SettingEntity
import io.github.ngth1010v.outgo.data.db.entity.SettingKeys
import io.github.ngth1010v.outgo.util.CurrencyPrefs
import io.github.ngth1010v.outgo.util.DateTimePrefs
import io.github.ngth1010v.outgo.util.LocalePrefs
import io.github.ngth1010v.outgo.util.Money
import io.github.ngth1010v.outgo.util.NumberStyle
import io.github.ngth1010v.outgo.util.ThemePrefs
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class SettingRepository(private val context: Context, private val settingDao: SettingDao) {

    /** BCP-47 language tag ("en", "vi"), or "" to follow the system locale. */
    fun observeLocale(): Flow<String> = settingDao.observe(SettingKeys.LOCALE).map { it.orEmpty() }

    /**
     * Currency symbol. A fresh install has its region's (see [Money.regionalSymbol]); backups taken
     * before this setting existed have no row and keep [Money.DEFAULT_SYMBOL], what they were made with.
     */
    fun observeCurrency(): Flow<String> =
        settingDao.observe(SettingKeys.CURRENCY).map { it?.takeIf(String::isNotBlank) ?: Money.DEFAULT_SYMBOL }

    suspend fun setCurrency(symbol: String) {
        settingDao.set(SettingEntity(SettingKeys.CURRENCY, symbol))
        // Mirrored so the next cold start paints the right symbol in its first frame.
        CurrencyPrefs.set(context, symbol)
    }

    /** Thousands/decimal separators; [NumberStyle.DEFAULT] while there is no row. */
    fun observeNumberStyle(): Flow<NumberStyle> = settingDao.observe(SettingKeys.NUMBER_STYLE).map(NumberStyle::fromKey)

    suspend fun setNumberStyle(style: NumberStyle) {
        settingDao.set(SettingEntity(SettingKeys.NUMBER_STYLE, style.key))
        CurrencyPrefs.setNumberStyle(context, style)
    }

    /** Decimals every amount is written with; [Money.DEFAULT_DECIMALS] while there is no row. */
    fun observeDecimals(): Flow<Int> = settingDao.observe(SettingKeys.DECIMALS)
        .map { it?.toIntOrNull()?.coerceIn(0, Money.MAX_DECIMALS) ?: Money.DEFAULT_DECIMALS }

    suspend fun setDecimals(decimals: Int) {
        settingDao.set(SettingEntity(SettingKeys.DECIMALS, decimals.toString()))
        CurrencyPrefs.setDecimals(context, decimals)
    }

    /** See [DateTimePrefs.monthFirst]. */
    fun observeMonthFirst(): Flow<Boolean> = settingDao.observe(SettingKeys.DATE_FORMAT).map { it == "mdy" }

    suspend fun setMonthFirst(on: Boolean) {
        DateTimePrefs.monthFirst = on
        settingDao.set(SettingEntity(SettingKeys.DATE_FORMAT, if (on) "mdy" else "dmy"))
    }

    /** See [DateTimePrefs.amPm]. */
    fun observeAmPm(): Flow<Boolean> = settingDao.observe(SettingKeys.TIME_FORMAT).map { it == "12h" }

    suspend fun setAmPm(on: Boolean) {
        DateTimePrefs.amPm = on
        settingDao.set(SettingEntity(SettingKeys.TIME_FORMAT, if (on) "12h" else "24h"))
    }

    /** The chosen theme color (ARGB), or null to follow the phone's colors. */
    fun observeThemeColor(): Flow<Int?> = settingDao.observe(SettingKeys.THEME_COLOR).map { it?.toIntOrNull() }

    suspend fun setThemeColor(color: Int?) {
        // Applied now; the DB row (and its mirror, kept by OutgoApp) follows.
        ThemePrefs.color = color
        settingDao.set(SettingEntity(SettingKeys.THEME_COLOR, color?.toString().orEmpty()))
    }

    /** [ThemePrefs.MODE_SYSTEM], [ThemePrefs.MODE_LIGHT] or [ThemePrefs.MODE_DARK]. */
    fun observeThemeMode(): Flow<String> = settingDao.observe(SettingKeys.THEME_MODE).map { it.orEmpty() }

    suspend fun setThemeMode(mode: String) {
        ThemePrefs.mode = mode
        settingDao.set(SettingEntity(SettingKeys.THEME_MODE, mode))
    }

    /** The app's font size in percent, or [ThemePrefs.FONT_SYSTEM]. */
    fun observeFontPercent(): Flow<Int> = settingDao.observe(SettingKeys.FONT_PERCENT)
        .map { it?.toIntOrNull()?.takeIf(ThemePrefs.FONT_PERCENTS::contains) ?: ThemePrefs.FONT_SYSTEM }

    suspend fun setFontPercent(percent: Int) {
        ThemePrefs.fontPercent = percent
        settingDao.set(SettingEntity(SettingKeys.FONT_PERCENT, percent.toString()))
    }

    /** Most lines a name or note may take; [Int.MAX_VALUE] for no limit (stored as 0). */
    fun observeNameLines(): Flow<Int> = settingDao.observe(SettingKeys.NAME_LINES).map {
        when (val n = it?.toIntOrNull()) {
            0 -> Int.MAX_VALUE
            2, 3 -> n
            else -> 1
        }
    }

    suspend fun setNameLines(lines: Int) {
        ThemePrefs.nameLines = lines
        settingDao.set(SettingEntity(SettingKeys.NAME_LINES, (if (lines == Int.MAX_VALUE) 0 else lines).toString()))
    }

    /** See [ThemePrefs.noAnimation]. */
    fun observeNoAnimation(): Flow<Boolean> = settingDao.observe(SettingKeys.NO_ANIMATION).map { it == "1" }

    suspend fun setNoAnimation(on: Boolean) {
        ThemePrefs.noAnimation = on
        setFlag(SettingKeys.NO_ANIMATION, on)
    }

    suspend fun setLocale(languageTag: String) {
        settingDao.set(SettingEntity(SettingKeys.LOCALE, languageTag))
        // Mirrored to SharedPreferences so the next cold start can apply it in
        // attachBaseContext, before the database can safely be opened.
        LocalePrefs.set(context, languageTag)
    }

    /**
     * Whether Home masks the balance figure stored under [key] (one of the `*_BALANCE_HIDDEN`
     * [SettingKeys]). While [key] has no row, [legacyKey]'s value is used instead. No
     * SharedPreferences mirror: Home is not the start destination, and HomeViewModel reads this in
     * the same flow as the balances, so the figure and its mask always arrive together.
     */
    fun observeBalanceHidden(key: String, legacyKey: String? = null): Flow<Boolean> {
        val own = settingDao.observe(key)
        if (legacyKey == null) return own.map { it == "1" }
        return combine(own, settingDao.observe(legacyKey)) { value, legacy -> (value ?: legacy) == "1" }
    }

    suspend fun setBalanceHidden(key: String, hidden: Boolean) = setFlag(key, hidden)

    /** Home's balance row order as stored (see [SettingKeys.HOME_BALANCE_ORDER]); null until the user reorders. */
    fun observeHomeBalanceOrder(): Flow<String?> = settingDao.observe(SettingKeys.HOME_BALANCE_ORDER)

    suspend fun setHomeBalanceOrder(order: String) = settingDao.set(SettingEntity(SettingKeys.HOME_BALANCE_ORDER, order))

    /** Whether the Trade screen predicts the fields not filled yet. */
    fun observePredictEnabled(): Flow<Boolean> = settingDao.observe(SettingKeys.PREDICT_ENABLED).map { it != "0" }

    suspend fun setPredictEnabled(on: Boolean) = setFlag(SettingKeys.PREDICT_ENABLED, on)

    /** Lowest confidence (percent) a prediction needs to show. */
    fun observePredictMinConfidence(): Flow<Int> =
        settingDao.observe(SettingKeys.PREDICT_MIN_CONFIDENCE).map { it?.toIntOrNull() ?: DEFAULT_PREDICT_MIN_CONFIDENCE }

    suspend fun setPredictMinConfidence(percent: Int) =
        settingDao.set(SettingEntity(SettingKeys.PREDICT_MIN_CONFIDENCE, percent.toString()))

    /** Whether adding a transaction blanks the whole Trade form, not only the amount and note. */
    fun observeClearAfterAdd(): Flow<Boolean> = settingDao.observe(SettingKeys.CLEAR_AFTER_ADD).map { it == "1" }

    suspend fun setClearAfterAdd(on: Boolean) = setFlag(SettingKeys.CLEAR_AFTER_ADD, on)

    /** True once, on a fresh install: the first-launch tour should open now (see [SettingKeys.TOUR_PENDING]). */
    suspend fun takeTourPending(): Boolean {
        if (settingDao.get(SettingKeys.TOUR_PENDING) != "1") return false
        setFlag(SettingKeys.TOUR_PENDING, false)
        return true
    }

    private suspend fun setFlag(key: String, value: Boolean) {
        settingDao.set(SettingEntity(key, if (value) "1" else "0"))
    }

    suspend fun get(key: String): String? = settingDao.get(key)

    suspend fun set(key: String, value: String) = settingDao.set(SettingEntity(key, value))

    companion object {
        const val DEFAULT_PREDICT_MIN_CONFIDENCE = 60
    }
}
