package com.example.britstolconnect.bins.calendar

import com.example.britstolconnect.bins.data.BinCollection
import com.example.britstolconnect.bins.data.BinType
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

/** One square on the month calendar. */
data class CalendarDay(
    val date: LocalDate,
    val bins: List<BinType>,
    val isToday: Boolean,
    /** True when the collection isn't on the usual weekday – e.g. moved by Christmas. */
    val isMoved: Boolean
)

/**
 * Lays a month out as a Monday-first grid, 7 squares per row.
 * Empty squares before the 1st and after the last day are null, so every row is complete.
 */
fun monthGrid(
    month: YearMonth,
    collections: List<BinCollection>,
    usualDay: DayOfWeek,
    today: LocalDate
): List<CalendarDay?> {
    val binsByDate = collections.groupBy({ it.date }, { it.binType })

    val leadingBlanks = month.atDay(1).dayOfWeek.value - 1 // Monday = 1, so Monday needs 0 blanks
    val days = (1..month.lengthOfMonth()).map { dayOfMonth ->
        val date = month.atDay(dayOfMonth)
        val bins = binsByDate[date].orEmpty()
        CalendarDay(
            date = date,
            bins = bins,
            isToday = date == today,
            isMoved = bins.isNotEmpty() && date.dayOfWeek != usualDay
        )
    }

    val cells: List<CalendarDay?> = List(leadingBlanks) { null } + days
    val trailingBlanks = (7 - cells.size % 7) % 7
    return cells + List(trailingBlanks) { null }
}
