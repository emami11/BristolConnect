package com.example.britstolconnect.bins.centres

import java.time.DayOfWeek
import java.time.DayOfWeek.FRIDAY
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.SATURDAY
import java.time.DayOfWeek.SUNDAY
import java.time.DayOfWeek.THURSDAY
import java.time.DayOfWeek.TUESDAY
import java.time.DayOfWeek.WEDNESDAY
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.Month
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/** A Bristol household reuse and recycling centre ("the tip"). */
data class RecyclingCentre(
    val name: String,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    /** Each centre opens 5 days a week, on different days. */
    val openDays: Set<DayOfWeek>
)

/** Source: bristol.gov.uk "Find your nearest reuse and recycling centre" (2026). */
object BristolRecyclingCentres {
    const val PHONE = "0117 304 9580"
    const val BOOKING_URL = "https://www.bristol.gov.uk/bins-recycling/book-a-visit-to-a-reuse-and-recycling-centre"

    val all: List<RecyclingCentre> = listOf(
        RecyclingCentre(
            name = "St Philips",
            address = "Folly Lane, off Days Road, St Philips, BS2 0QS",
            latitude = 51.453985, longitude = -2.5708,
            openDays = setOf(MONDAY, TUESDAY, WEDNESDAY, SATURDAY, SUNDAY)
        ),
        RecyclingCentre(
            name = "Avonmouth",
            address = "Kings Weston Lane, Avonmouth, BS11 0YS",
            latitude = 51.515103, longitude = -2.673756,
            openDays = setOf(MONDAY, TUESDAY, FRIDAY, SATURDAY, SUNDAY)
        ),
        RecyclingCentre(
            name = "Hartcliffe Way",
            address = "83 Hartcliffe Way, BS3 5RN",
            latitude = 51.427857, longitude = -2.602782,
            openDays = setOf(WEDNESDAY, THURSDAY, FRIDAY, SATURDAY, SUNDAY)
        )
    )
}

private val NINE_AM: LocalTime = LocalTime.of(9, 0)
private val FIVE_PM: LocalTime = LocalTime.of(17, 0)
private val EIGHT_AM: LocalTime = LocalTime.of(8, 0)
private val FOUR_PM: LocalTime = LocalTime.of(16, 0)

/**
 * Opening hours on a given date, or null if closed.
 * Weekdays 9am–5pm, weekends 8am–4pm, 24–31 December 8am–4pm,
 * and every site closed on 25 December, 26 December and 1 January.
 */
fun openingHoursOn(centre: RecyclingCentre, date: LocalDate): ClosedRange<LocalTime>? {
    val closedAllSites = (date.month == Month.DECEMBER && date.dayOfMonth in 25..26) ||
        (date.month == Month.JANUARY && date.dayOfMonth == 1)
    if (closedAllSites || date.dayOfWeek !in centre.openDays) return null

    val christmasWeek = date.month == Month.DECEMBER && date.dayOfMonth in 24..31
    val weekend = date.dayOfWeek == SATURDAY || date.dayOfWeek == SUNDAY
    return if (christmasWeek || weekend) EIGHT_AM..FOUR_PM else NINE_AM..FIVE_PM
}

/** Is a centre open right now – and if not, when does it next open? */
sealed interface CentreStatus {
    data class OpenNow(val closesAt: LocalTime) : CentreStatus
    data class Closed(val nextOpening: LocalDateTime?) : CentreStatus
}

fun statusAt(centre: RecyclingCentre, now: LocalDateTime): CentreStatus {
    val today = now.toLocalDate()
    val todaysHours = openingHoursOn(centre, today)
    if (todaysHours != null && now.toLocalTime() >= todaysHours.start && now.toLocalTime() < todaysHours.endInclusive) {
        return CentreStatus.OpenNow(todaysHours.endInclusive)
    }

    // Look up to two weeks ahead for the next opening (covers Christmas closures).
    val nextOpening = (0L..14L).asSequence()
        .map { today.plusDays(it) }
        .mapNotNull { date -> openingHoursOn(centre, date)?.let { date.atTime(it.start) } }
        .firstOrNull { it.isAfter(now) }
    return CentreStatus.Closed(nextOpening)
}

private val timeFormatter = DateTimeFormatter.ofPattern("h a", Locale.UK)

/** "Open now · closes 5 pm", "Closed · opens tomorrow 9 am", "Closed · opens Saturday 8 am". */
fun describeStatus(status: CentreStatus, now: LocalDateTime): String = when (status) {
    is CentreStatus.OpenNow -> "Open now · closes ${status.closesAt.format(timeFormatter)}"
    is CentreStatus.Closed -> {
        val next = status.nextOpening
        when {
            next == null -> "Closed"
            next.toLocalDate() == now.toLocalDate() -> "Closed · opens at ${next.format(timeFormatter)}"
            next.toLocalDate() == now.toLocalDate().plusDays(1) -> "Closed · opens tomorrow ${next.format(timeFormatter)}"
            else -> "Closed · opens ${next.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.UK)} ${next.format(timeFormatter)}"
        }
    }
}

/** "Mon, Tue, Fri, Sat, Sun" in week order. */
fun describeOpenDays(centre: RecyclingCentre): String =
    DayOfWeek.entries
        .filter { it in centre.openDays }
        .joinToString(", ") { it.getDisplayName(TextStyle.SHORT, Locale.UK) }
