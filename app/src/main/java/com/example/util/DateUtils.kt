package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateUtils {
    private val lock = Any()
    // Always use Locale.US for database date storage (YYYY-MM-DD) to ensure standard ASCII digits across all locales (Arabic, Thai, etc.)
    private val dateOnlyFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val timeFormat = SimpleDateFormat("hh:mm a", Locale.getDefault())
    private val displayDateFormat = SimpleDateFormat("EEEE, MMM d", Locale.getDefault())
    private val shortDayFormat = SimpleDateFormat("EEE", Locale.getDefault())
    private val monthDayFormat = SimpleDateFormat("MMM d", Locale.getDefault())

    fun getTodayDateString(): String = synchronized(lock) {
        dateOnlyFormat.format(Date())
    }

    fun formatDisplayDate(dateString: String): String = synchronized(lock) {
        try {
            val date = dateOnlyFormat.parse(dateString) ?: Date()
            displayDateFormat.format(date)
        } catch (_: Exception) {
            dateString
        }
    }

    fun formatShortDay(dateString: String): String = synchronized(lock) {
        try {
            val date = dateOnlyFormat.parse(dateString) ?: Date()
            shortDayFormat.format(date)
        } catch (_: Exception) {
            dateString
        }
    }

    fun formatMonthDay(dateString: String): String = synchronized(lock) {
        try {
            val date = dateOnlyFormat.parse(dateString) ?: Date()
            monthDayFormat.format(date)
        } catch (_: Exception) {
            dateString
        }
    }

    fun formatTimestampTime(timestamp: Long): String = synchronized(lock) {
        timeFormat.format(Date(timestamp))
    }

    fun formatMinutesToTime(minutes: Int): String {
        val hours = (minutes / 60) % 24
        val mins = minutes % 60
        val isPm = hours >= 12
        val displayHour = when {
            hours == 0 -> 12
            hours > 12 -> hours - 12
            else -> hours
        }
        return String.format(Locale.getDefault(), "%02d:%02d %s", displayHour, mins, if (isPm) "PM" else "AM")
    }

    fun getPastNDays(n: Int): List<String> = synchronized(lock) {
        val dates = mutableListOf<String>()
        val cal = Calendar.getInstance()
        for (i in 0 until n) {
            dates.add(0, dateOnlyFormat.format(cal.time))
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        dates
    }

    fun getCurrentYear(): Int {
        return Calendar.getInstance().get(Calendar.YEAR)
    }

    fun getCurrentMonthIndex(): Int {
        return Calendar.getInstance().get(Calendar.MONTH)
    }

    fun getYearMonthString(year: Int, monthIndex0: Int): String {
        return String.format(Locale.US, "%04d-%02d", year, monthIndex0 + 1)
    }

    fun formatMonthYear(year: Int, monthIndex0: Int): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthIndex0)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val fmt = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
        return fmt.format(cal.time)
    }

    fun getDaysInMonth(year: Int, monthIndex0: Int): Int {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthIndex0)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    fun getFirstDayOfWeek(year: Int, monthIndex0: Int): Int {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthIndex0)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return cal.get(Calendar.DAY_OF_WEEK)
    }

    fun buildDateString(year: Int, monthIndex0: Int, day: Int): String {
        return String.format(Locale.US, "%04d-%02d-%02d", year, monthIndex0 + 1, day)
    }

    fun isFutureDate(dateString: String): Boolean {
        return try {
            val todayStr = getTodayDateString()
            dateString > todayStr
        } catch (_: Exception) {
            false
        }
    }

    fun isToday(dateString: String): Boolean {
        return dateString == getTodayDateString()
    }

    fun parseDayOfMonth(dateString: String): Int {
        return try {
            val parts = dateString.split("-")
            if (parts.size >= 3) parts[2].toInt() else 1
        } catch (_: Exception) {
            1
        }
    }
}
