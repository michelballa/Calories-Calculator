package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateUtils {
    private val isoFormat: SimpleDateFormat
        get() = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }

    private val displayFormat: SimpleDateFormat
        get() = SimpleDateFormat("MMM d", Locale.getDefault())

    private val fullDisplayFormat: SimpleDateFormat
        get() = SimpleDateFormat("EEE, MMM d", Locale.getDefault())

    fun todayIso(): String = isoFormat.format(Date())

    fun parseIso(dateIso: String): Date? = runCatching { isoFormat.parse(dateIso) }.getOrNull()

    fun addDays(dateIso: String, deltaDays: Int): String {
        val date = parseIso(dateIso) ?: Date()
        val cal = Calendar.getInstance().apply {
            time = date
            add(Calendar.DAY_OF_YEAR, deltaDays)
        }
        return isoFormat.format(cal.time)
    }

    fun daysAgoIso(days: Int): String = addDays(todayIso(), -days)

    fun formatDiaryHeader(dateIso: String): String {
        val today = todayIso()
        val yesterday = addDays(today, -1)
        val date = parseIso(dateIso) ?: return dateIso
        val formatted = displayFormat.format(date)
        return when (dateIso) {
            today -> "Today, $formatted"
            yesterday -> "Yesterday, $formatted"
            else -> fullDisplayFormat.format(date)
        }
    }

    fun formatShortAxisDate(dateIso: String): String {
        val date = parseIso(dateIso) ?: return dateIso
        return displayFormat.format(date)
    }

    fun greetingForCurrentHour(): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when {
            hour < 12 -> "Good Morning!"
            hour < 17 -> "Good Afternoon!"
            else -> "Good Evening!"
        }
    }
}
