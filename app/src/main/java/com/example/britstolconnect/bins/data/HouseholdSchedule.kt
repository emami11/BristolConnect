package com.example.britstolconnect.bins.data

import java.time.DayOfWeek
import java.time.LocalDate

/**
 * What we need to know about one household to work out its bin days.
 *
 * @param collectionDay the weekday the crew normally visits (e.g. THURSDAY).
 * @param rubbishAnchor any date the black wheelie bin was (or will be) collected.
 *        Fortnightly bins only come every other week, so we need one known date
 *        to tell "rubbish weeks" apart from "non-rubbish weeks"
 *        (Bristol's calendars call these A and B weeks).
 * @param gardenAnchor the same idea for the green garden bin, or null if the
 *        household doesn't pay for garden waste collection.
 */
data class HouseholdSchedule(
    val collectionDay: DayOfWeek,
    val rubbishAnchor: LocalDate,
    val gardenAnchor: LocalDate? = null
)