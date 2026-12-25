package com.example.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class SimpleDate(
    val year: Int,
    val month: Int, // 1..12
    val day: Int,   // 1..31
) : Comparable<SimpleDate> {

    fun toKey(): String = String.format(Locale.US, "%04d-%02d-%02d", year, month, day)

    fun plusDays(days: Int): SimpleDate {
        val cal = Calendar.getInstance().apply {
            set(year, month - 1, day, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_MONTH, days)
        }
        return SimpleDate(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH),
        )
    }

    fun plusMonths(months: Int): SimpleDate {
        val cal = Calendar.getInstance().apply {
            set(year, month - 1, 1, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.MONTH, months)
        }
        return SimpleDate(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            day = 1,
        )
    }

    fun daysInMonth(): Int {
        val cal = Calendar.getInstance().apply {
            set(year, month - 1, 1, 12, 0, 0)
        }
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    /** Returns 0 = Sunday .. 6 = Saturday */
    fun firstDayOfWeekOffset(): Int {
        val cal = Calendar.getInstance().apply {
            set(year, month - 1, 1, 12, 0, 0)
        }
        return cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
    }

    fun monthYearLabel(): String {
        val cal = Calendar.getInstance().apply {
            set(year, month - 1, day, 12, 0, 0)
        }
        return SimpleDateFormat("MMMM yyyy", Locale.US).format(cal.time)
    }

    fun shortDisplayLabel(): String {
        val cal = Calendar.getInstance().apply {
            set(year, month - 1, day, 12, 0, 0)
        }
        return SimpleDateFormat("MMM d, yyyy", Locale.US).format(cal.time)
    }

    override fun compareTo(other: SimpleDate): Int {
        if (year != other.year) return year.compareTo(other.year)
        if (month != other.month) return month.compareTo(other.month)
        return day.compareTo(other.day)
    }

    companion object {
        fun today(): SimpleDate {
            val cal = Calendar.getInstance()
            return SimpleDate(
                year = cal.get(Calendar.YEAR),
                month = cal.get(Calendar.MONTH) + 1,
                day = cal.get(Calendar.DAY_OF_MONTH),
            )
        }

        fun parse(key: String): SimpleDate? {
            val parts = key.split("-")
            if (parts.size != 3) return null
            val y = parts[0].toIntOrNull() ?: return null
            val m = parts[1].toIntOrNull() ?: return null
            val d = parts[2].toIntOrNull() ?: return null
            return SimpleDate(y, m, d)
        }
    }
}
