package io.github.ngth1010v.outgo.util

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAccessor
import java.util.Locale

/**
 * How dates and times are written. Source of truth is the `setting` table
 * ([io.github.ngth1010v.outgo.data.db.entity.SettingKeys.DATE_FORMAT],
 * [io.github.ngth1010v.outgo.data.db.entity.SettingKeys.TIME_FORMAT]); the SharedPreferences mirror
 * is for the Trade screen, whose first frame shows both before the database opens. Snapshot state,
 * so a change redraws every date on screen: format in composition, not in a ViewModel.
 */
object DateTimePrefs {
    private const val KEY_MONTH_FIRST = "date_month_first"
    private const val KEY_AM_PM = "time_am_pm"

    /** mm/dd/yyyy instead of dd/mm/yyyy. */
    var monthFirst by mutableStateOf(false)

    /** 2:30 PM instead of 14:30. */
    var amPm by mutableStateOf(false)

    fun load(context: Context) {
        val prefs = context.getSharedPreferences(LocalePrefs.PREFS_NAME, Context.MODE_PRIVATE)
        monthFirst = prefs.getBoolean(KEY_MONTH_FIRST, false)
        amPm = prefs.getBoolean(KEY_AM_PM, false)
    }

    fun saveMonthFirst(context: Context, value: Boolean) {
        monthFirst = value
        context.getSharedPreferences(LocalePrefs.PREFS_NAME, Context.MODE_PRIVATE).edit().putBoolean(KEY_MONTH_FIRST, value).apply()
    }

    fun saveAmPm(context: Context, value: Boolean) {
        amPm = value
        context.getSharedPreferences(LocalePrefs.PREFS_NAME, Context.MODE_PRIVATE).edit().putBoolean(KEY_AM_PM, value).apply()
    }
}

private fun dayMonth(monthFirst: Boolean = DateTimePrefs.monthFirst) = if (monthFirst) "MM/dd" else "dd/MM"
private fun time(amPm: Boolean = DateTimePrefs.amPm) = if (amPm) "h:mm a" else "HH:mm"

private fun TemporalAccessor.write(pattern: String): String = DateTimeFormatter.ofPattern(pattern, Locale.getDefault()).format(this)
private fun local(epochMillis: Long) = Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault())

/** "30/12/2026" or "12/30/2026". */
fun formatDate(date: TemporalAccessor, monthFirst: Boolean = DateTimePrefs.monthFirst): String = date.write(dayMonth(monthFirst) + "/yyyy")

fun formatDate(epochMillis: Long): String = formatDate(local(epochMillis))

/** "14:30" or "2:30 PM". */
fun formatTime(time: TemporalAccessor, amPm: Boolean = DateTimePrefs.amPm): String = time.write(time(amPm))

fun formatTime(epochMillis: Long): String = formatTime(local(epochMillis))

/** "30/12 14:30": a date whose year is known. */
fun formatShortDateTime(epochMillis: Long): String = local(epochMillis).write(dayMonth() + " " + time())

/** "Wednesday, 30/12/2026". */
fun formatDayHeader(date: TemporalAccessor): String = date.write("EEEE, " + dayMonth() + "/yyyy")

/** An hour of the day (0 to 24) on a chart: "14h" or "2 PM". */
fun formatHour(hour: Int): String = if (DateTimePrefs.amPm) LocalTime.of(hour % 24, 0).write("h a") else "${hour}h"
