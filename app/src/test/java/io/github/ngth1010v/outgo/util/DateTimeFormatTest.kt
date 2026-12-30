package io.github.ngth1010v.outgo.util

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale

class DateTimeFormatTest {
    private val locale = Locale.getDefault()

    @Before
    fun english() = Locale.setDefault(Locale.US)

    @After
    fun reset() {
        Locale.setDefault(locale)
        DateTimePrefs.monthFirst = false
        DateTimePrefs.amPm = false
    }

    @Test
    fun datesFollowTheSetting() {
        val date = LocalDate.of(2026, 12, 3)
        assertEquals("03/12/2026", formatDate(date))
        DateTimePrefs.monthFirst = true
        assertEquals("12/03/2026", formatDate(date))
        assertEquals("Thursday, 12/03/2026", formatDayHeader(date))
    }

    @Test
    fun timesFollowTheSetting() {
        assertEquals("00:05", formatTime(LocalTime.of(0, 5)))
        assertEquals("24h", formatHour(24))
        DateTimePrefs.amPm = true
        assertEquals("12:05 AM", formatTime(LocalTime.of(0, 5)))
        assertEquals("2:30 PM", formatTime(LocalTime.of(14, 30)))
        assertEquals("12 PM", formatHour(12))
        assertEquals("12 AM", formatHour(24))
    }
}
