package com.example.britstolconnect.bins.reminders

import com.example.britstolconnect.bins.data.BinType
import com.example.britstolconnect.bins.weather.isHotDay
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import kotlin.math.roundToInt

/** The resident's reminder choices. Off by default – we only notify people who ask. */
data class ReminderSettings(
    val enabled: Boolean = false,
    val time: LocalTime = LocalTime.of(19, 0)
)

/** One booked reminder: which collection it's for, and when to send it. */
data class ReminderPlan(
    val collectionDate: LocalDate,
    val remindAt: LocalDateTime
)

/**
 * Finds the next reminder to book: the evening before the next collection,
 * skipping any whose reminder time has already passed.
 */
fun planNextReminder(
    collectionDates: List<LocalDate>,
    reminderTime: LocalTime,
    now: LocalDateTime
): ReminderPlan? =
    collectionDates
        .distinct()
        .sorted()
        .map { date -> ReminderPlan(collectionDate = date, remindAt = date.minusDays(1).atTime(reminderTime)) }
        .firstOrNull { it.remindAt.isAfter(now) }

/** "A", "A and B", "A, B and C" – how people actually write lists. */
fun joinNaturally(items: List<String>): String = when (items.size) {
    0 -> ""
    1 -> items.first()
    else -> items.dropLast(1).joinToString(", ") + " and " + items.last()
}

/**
 * The notification's main text, e.g. "General waste, recycling and food waste – out by 6am."
 * On a hot day (25°C+ forecast) crews may start at 5am, so the advice changes to "put them out tonight".
 */
fun reminderText(bins: List<BinType>, forecastMaxC: Double? = null): String {
    val list = joinNaturally(bins.map { it.displayName.lowercase() }).replaceFirstChar { it.uppercase() }
    return if (forecastMaxC != null && isHotDay(forecastMaxC)) {
        "$list – put them out tonight. It's forecast to reach ${forecastMaxC.roundToInt()}°C, so crews may start at 5am."
    } else {
        "$list – out by 6am."
    }
}
