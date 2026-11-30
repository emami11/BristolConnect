package com.example.britstolconnect.bins.ui

import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.ChronoUnit

/** Bristol asks for bins to be out by 6am on collection day. */
val BINS_OUT_BY: LocalTime = LocalTime.of(6, 0)

/** What the countdown ring shows: how full the ring is, a big label and a small label. */
data class Countdown(
    val fractionElapsed: Float,
    val label: String,
    val sublabel: String
)

/**
 * The ring fills up over the last 7 days before the 6am deadline.
 * Far away it counts calendar days (matching the headline); in the last 2 days it counts hours and minutes.
 */
fun countdownTo(collectionDate: LocalDate, now: LocalDateTime): Countdown {
    val deadline = collectionDate.atTime(BINS_OUT_BY)
    val remaining = Duration.between(now, deadline)
    val week = Duration.ofDays(7).toMinutes().toFloat()
    val fraction = (1f - remaining.toMinutes() / week).coerceIn(0f, 1f)

    return when {
        remaining.isNegative || remaining.isZero -> Countdown(1f, "Now", "bins out")
        remaining.toHours() >= 48 -> {
            val days = ChronoUnit.DAYS.between(now.toLocalDate(), collectionDate)
            Countdown(fraction, "$days", if (days == 1L) "day" else "days")
        }
        remaining.toHours() >= 1 -> Countdown(fraction, "${remaining.toHours()}h ${remaining.toMinutes() % 60}m", "until 6am")
        else -> Countdown(fraction, "${remaining.toMinutes()}m", "until 6am")
    }
}

/** "Today", "Tomorrow", "In 5 days", "In 3 weeks" – how far away a collection is, in plain words. */
fun relativeDayLabel(date: LocalDate, today: LocalDate): String {
    val days = ChronoUnit.DAYS.between(today, date)
    return when {
        days <= 0L -> "Today"
        days == 1L -> "Tomorrow"
        days < 14L -> "In $days days"
        else -> "In ${days / 7} weeks"
    }
}
