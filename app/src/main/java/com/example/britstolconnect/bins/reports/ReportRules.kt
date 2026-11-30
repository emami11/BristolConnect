package com.example.britstolconnect.bins.reports

import com.example.britstolconnect.bins.data.BinCollection
import com.example.britstolconnect.bins.data.BinType
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/** Bristol's rule: crews have until the end of the day, so reports open at 5pm. */
val REPORTING_CUTOFF: LocalTime = LocalTime.of(17, 0)

/** When residents may report a missed collection for one collection day. */
data class ReportWindow(
    val opensAt: LocalDateTime,
    val closesAt: LocalDateTime
) {
    fun contains(moment: LocalDateTime): Boolean = !moment.isBefore(opensAt) && moment.isBefore(closesAt)
}

/** Can the resident report right now – and if not, when? */
sealed interface ReportEligibility {
    data class Open(val collectionDate: LocalDate, val bins: List<BinType>, val closesAt: LocalDateTime) : ReportEligibility
    data class NotYet(val collectionDate: LocalDate, val opensAt: LocalDateTime) : ReportEligibility
    data object NoUpcomingCollection : ReportEligibility
}

/** The next weekday after [date] that isn't a paused day (e.g. Christmas). */
fun nextWorkingDay(date: LocalDate, pausedDays: Set<LocalDate>): LocalDate =
    generateSequence(date.plusDays(1)) { it.plusDays(1) }
        .first { day ->
            day.dayOfWeek != DayOfWeek.SATURDAY &&
                    day.dayOfWeek != DayOfWeek.SUNDAY &&
                    day !in pausedDays
        }

/** 5pm on collection day until 5pm the next working day (so Friday rolls to Monday). */
fun reportWindowFor(collectionDate: LocalDate, pausedDays: Set<LocalDate>): ReportWindow =
    ReportWindow(
        opensAt = collectionDate.atTime(REPORTING_CUTOFF),
        closesAt = nextWorkingDay(collectionDate, pausedDays).atTime(REPORTING_CUTOFF)
    )

/**
 * Looks at recent and upcoming collections and decides whether a report can be made now.
 * [collections] should include the last week as well as the coming weeks.
 */
fun reportEligibility(
    collections: List<BinCollection>,
    now: LocalDateTime,
    pausedDays: Set<LocalDate>
): ReportEligibility {
    val binsByDate = collections.groupBy { it.date }.toSortedMap()

    val openDate = binsByDate.keys.lastOrNull { reportWindowFor(it, pausedDays).contains(now) }
    if (openDate != null) {
        return ReportEligibility.Open(
            collectionDate = openDate,
            bins = binsByDate.getValue(openDate).map { it.binType },
            closesAt = reportWindowFor(openDate, pausedDays).closesAt
        )
    }

    val nextDate = binsByDate.keys.firstOrNull { reportWindowFor(it, pausedDays).opensAt.isAfter(now) }
        ?: return ReportEligibility.NoUpcomingCollection
    return ReportEligibility.NotYet(nextDate, reportWindowFor(nextDate, pausedDays).opensAt)
}

/** "2 hours 5 minutes", "1 hour 1 minute", "45 minutes", "less than a minute". */
fun formatTimeLeft(duration: Duration): String {
    val hours = duration.toHours()
    val minutes = duration.toMinutes() % 60
    fun plural(n: Long, word: String) = "$n $word" + if (n == 1L) "" else "s"
    return when {
        hours > 0 && minutes > 0 -> "${plural(hours, "hour")} ${plural(minutes, "minute")}"
        hours > 0 -> plural(hours, "hour")
        minutes > 0 -> plural(minutes, "minute")
        else -> "less than a minute"
    }
}

private val referenceDateFormat = DateTimeFormatter.ofPattern("yyMMdd")

/** A readable reference, unique per collection day and bin, e.g. "BB-261112-RUB". */
fun reportReference(collectionDate: LocalDate, binType: BinType): String =
    "BB-${collectionDate.format(referenceDateFormat)}-${binType.name.take(3)}"