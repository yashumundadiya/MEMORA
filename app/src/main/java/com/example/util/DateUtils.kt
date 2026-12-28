package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class TimelineBucket(val label: String) {
    TODAY("Today"),
    YESTERDAY("Yesterday"),
    THIS_WEEK("This Week"),
    THIS_MONTH("This Month"),
    PREVIOUS_YEARS("Previous Years")
}

object DateUtils {

    private val shortDateFormat = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
    private val dateTimeFormat = SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault())
    private val fullGreetingDateFormat = SimpleDateFormat("EEEE, MMMM d", Locale.getDefault())
    private val monthYearFormat = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
    private val yearFormat = SimpleDateFormat("yyyy", Locale.getDefault())

    fun formatShortDate(timestamp: Long): String = shortDateFormat.format(Date(timestamp))
    fun formatDateTime(timestamp: Long): String = dateTimeFormat.format(Date(timestamp))
    fun formatGreetingDate(timestamp: Long = System.currentTimeMillis()): String =
        fullGreetingDateFormat.format(Date(timestamp))
    fun formatMonthYear(year: Int, monthZeroBased: Int): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return monthYearFormat.format(cal.time)
    }

    fun getYear(timestamp: Long): Int {
        return Calendar.getInstance().apply { timeInMillis = timestamp }.get(Calendar.YEAR)
    }

    fun isOnThisDay(memoryDate: Long, now: Long = System.currentTimeMillis()): Boolean {
        val cm = Calendar.getInstance().apply { timeInMillis = memoryDate }
        val cn = Calendar.getInstance().apply { timeInMillis = now }
        return cm.get(Calendar.MONTH) == cn.get(Calendar.MONTH) &&
            cm.get(Calendar.DAY_OF_MONTH) == cn.get(Calendar.DAY_OF_MONTH) &&
            cm.get(Calendar.YEAR) < cn.get(Calendar.YEAR)
    }

    fun bucketFor(memoryDate: Long, now: Long = System.currentTimeMillis()): TimelineBucket {
        val cm = Calendar.getInstance().apply { timeInMillis = memoryDate }
        val cn = Calendar.getInstance().apply { timeInMillis = now }

        if (cm.get(Calendar.YEAR) < cn.get(Calendar.YEAR)) {
            return TimelineBucket.PREVIOUS_YEARS
        }
        val dayDiff = cn.get(Calendar.DAY_OF_YEAR) - cm.get(Calendar.DAY_OF_YEAR)
        return when {
            cm.get(Calendar.YEAR) == cn.get(Calendar.YEAR) && dayDiff == 0 -> TimelineBucket.TODAY
            cm.get(Calendar.YEAR) == cn.get(Calendar.YEAR) && dayDiff == 1 -> TimelineBucket.YESTERDAY
            cm.get(Calendar.YEAR) == cn.get(Calendar.YEAR) && dayDiff in 2..6 -> TimelineBucket.THIS_WEEK
            cm.get(Calendar.YEAR) == cn.get(Calendar.YEAR) &&
                cm.get(Calendar.MONTH) == cn.get(Calendar.MONTH) -> TimelineBucket.THIS_MONTH
            else -> TimelineBucket.PREVIOUS_YEARS
        }
    }

    fun yearsAgoLabel(memoryDate: Long, now: Long = System.currentTimeMillis()): String {
        val diff = getYear(now) - getYear(memoryDate)
        return when {
            diff <= 0 -> "This year"
            diff == 1 -> "1 year ago"
            else -> "$diff years ago"
        }
    }

    fun timeGreeting(): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..21 -> "Good evening"
            else -> "Quiet evening"
        }
    }

    fun daysUntil(futureMillis: Long, now: Long = System.currentTimeMillis()): Long {
        val diff = futureMillis - now
        if (diff <= 0L) return 0L
        return ((diff + 86_399_999L) / 86_400_000L)
    }

    fun dateKey(year: Int, monthZeroBased: Int, day: Int): String =
        "$year-${monthZeroBased + 1}-$day"

    fun dateKey(timestamp: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
        return dateKey(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun yearString(timestamp: Long): String = yearFormat.format(Date(timestamp))
}
