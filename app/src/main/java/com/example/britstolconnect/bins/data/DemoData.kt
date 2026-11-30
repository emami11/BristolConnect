package com.example.britstolconnect.bins.data

import java.time.DayOfWeek
import java.time.LocalDate

/**
 * A sample household used until the user can set up their own address.
 * Thursday collections, black bin on 5 Nov, garden waste subscriber.
 */
object DemoData {

    val household = HouseholdSchedule(
        collectionDay = DayOfWeek.THURSDAY,
        rubbishAnchor = LocalDate.of(2026, 11, 5),
        gardenAnchor = LocalDate.of(2026, 11, 12)
    )

    /** Bristol's 2026/27 festive pause (Bristol Waste Company). */
    val festivePause = setOf(
        LocalDate.of(2026, 12, 25),
        LocalDate.of(2026, 12, 28),
        LocalDate.of(2027, 1, 1)
    )
}