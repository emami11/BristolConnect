package com.example.britstolconnect.bins.ui

import com.example.britstolconnect.bins.data.BinCollection
import com.example.britstolconnect.bins.data.BinType
import com.example.britstolconnect.bins.weather.isHotDay
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** All the bins collected on one day. */
data class CollectionDay(
    val date: LocalDate,
    val bins: List<BinType>,
    /** True when this collection isn't on the household's usual weekday (e.g. moved by Christmas). */
    val isMoved: Boolean = false
)

/** Everything the bins home screen needs to draw itself – nothing more, nothing less. */
data class BinsUiState(
    val isLoading: Boolean = true,
    val needsSetup: Boolean = false,
    val headline: String = "",
    val daysUntilNext: Long? = null,
    val nextDay: CollectionDay? = null,
    val upcomingDays: List<CollectionDay> = emptyList(),
    /** Only set when the next collection day is forecast to be hot (25°C+). */
    val hotForecastC: Double? = null,
    /** The resident has ticked "I've put them out" for the next collection. */
    val binsPutOut: Boolean = false
) {
    /** Tonight or today – the home screen shouts a bit louder. */
    val isUrgent: Boolean
        get() = daysUntilNext?.let { it <= 1 } == true
}

/** The big message at the top, based on how far away the next collection is. */
fun headlineFor(nextDate: LocalDate, today: LocalDate): String {
    val daysAway = ChronoUnit.DAYS.between(today, nextDate)
    return when (daysAway) {
        0L -> "Collection today – bins out by 6am"
        1L -> "Put your bins out tonight"
        else -> "Next collection in $daysAway days"
    }
}

/**
 * Turns raw collections into screen-ready state.
 * A pure function: same input, same output, no Android needed – so it's easy to unit test.
 * [nextDayMaxTempC] is the forecast high for the next collection day, if we know it.
 * [putOutFor] is the collection day the resident ticked "I've put them out" for, if any.
 * [usualDay] is the household's normal collection weekday, used to spot moved collections.
 */
fun buildUiState(
    collections: List<BinCollection>,
    today: LocalDate,
    nextDayMaxTempC: Double? = null,
    putOutFor: LocalDate? = null,
    usualDay: DayOfWeek? = null
): BinsUiState {
    val days = collections
        .groupBy { it.date }
        .map { (date, dayCollections) ->
            CollectionDay(
                date = date,
                bins = dayCollections.map { it.binType },
                isMoved = usualDay != null && date.dayOfWeek != usualDay
            )
        }
        .sortedBy { it.date }

    val nextDay = days.firstOrNull()

    return BinsUiState(
        isLoading = false,
        headline = nextDay?.let { headlineFor(it.date, today) } ?: "No collections scheduled",
        daysUntilNext = nextDay?.let { ChronoUnit.DAYS.between(today, it.date) },
        nextDay = nextDay,
        upcomingDays = days.drop(1),
        hotForecastC = nextDayMaxTempC?.takeIf { nextDay != null && isHotDay(it) },
        binsPutOut = nextDay != null && nextDay.date == putOutFor
    )
}
