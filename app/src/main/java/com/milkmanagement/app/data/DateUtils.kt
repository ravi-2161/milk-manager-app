package com.milkmanagement.app.data

import java.util.Calendar
import java.util.Locale

/** Date helpers using a sortable yyyyMMdd Long key (no java.time, works on API 24). */
object DateUtils {
    fun todayKey(): Long {
        val c = Calendar.getInstance()
        return c.get(Calendar.YEAR) * 10000L +
            (c.get(Calendar.MONTH) + 1) * 100 +
            c.get(Calendar.DAY_OF_MONTH)
    }

    fun monthOf(dateKey: Long): Long = dateKey / 100

    fun display(dateKey: Long): String {
        val year = dateKey / 10000
        val month = (dateKey / 100) % 100
        val day = dateKey % 100
        return String.format(Locale.US, "%02d-%02d-%d", day, month, year)
    }

    fun monthLabel(monthKey: Long): String {
        val year = monthKey / 100
        val month = monthKey % 100
        return String.format(Locale.US, "%02d-%d", month, year)
    }

    fun shiftMonth(monthKey: Long, delta: Int): Long {
        val year = (monthKey / 100).toInt()
        val month = (monthKey % 100).toInt()
        val c = Calendar.getInstance()
        c.clear()
        c.set(year, month - 1, 1)
        c.add(Calendar.MONTH, delta)
        return c.get(Calendar.YEAR) * 100L + (c.get(Calendar.MONTH) + 1)
    }
}
