package com.example.britstolconnect.bins.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class ScheduleGeneratorTest {

    private val monday2Nov = LocalDate.of(2026, 11, 2)

    /** A household with Thursday collections and black bin collected on 5 Nov. */
    private val thursdayHousehold = HouseholdSchedule(
        collectionDay = DayOfWeek.THURSDAY,
        rubbishAnchor = LocalDate.of(2026, 11, 5)
    )

    /** Bristol's 2026/27 festive pause: Christmas Day, Boxing Day bank holiday, New Year's Day. */
    private val festivePause = setOf(
        LocalDate.of(2026, 12, 25),
        LocalDate.of(2026, 12, 28),
        LocalDate.of(2027, 1, 1)
    )

    private fun datesFor(binType: BinType, collections: List<BinCollection>) =
        collections.filter { it.binType == binType }.map { it.date }

    @Test
    fun recyclingIsCollectedEveryWeek() {
        val collections = ScheduleGenerator.upcomingCollections(thursdayHousehold, monday2Nov, weeksAhead = 3)
        assertEquals(
            listOf(LocalDate.of(2026, 11, 5), LocalDate.of(2026, 11, 12), LocalDate.of(2026, 11, 19)),
            datesFor(BinType.RECYCLING, collections)
        )
    }

    @Test
    fun rubbishIsCollectedEveryOtherWeek() {
        val collections = ScheduleGenerator.upcomingCollections(thursdayHousehold, monday2Nov, weeksAhead = 3)
        assertEquals(
            listOf(LocalDate.of(2026, 11, 5), LocalDate.of(2026, 11, 19)),
            datesFor(BinType.RUBBISH, collections)
        )
    }

    @Test
    fun gardenWasteIsNeverDueWithoutSubscription() {
        val collections = ScheduleGenerator.upcomingCollections(thursdayHousehold, monday2Nov, weeksAhead = 4)
        assertTrue(datesFor(BinType.GARDEN, collections).isEmpty())
    }

    @Test
    fun collectionBeforeChristmasIsUnaffected() {
        // Thursday 24 Dec: the pause is on the Friday, AFTER collection, so no change
        assertEquals(
            LocalDate.of(2026, 12, 24),
            ScheduleGenerator.shiftForPausedDays(LocalDate.of(2026, 12, 24), festivePause)
        )
    }

    @Test
    fun christmasDayCollectionMovesToSaturday() {
        assertEquals(
            LocalDate.of(2026, 12, 26),
            ScheduleGenerator.shiftForPausedDays(LocalDate.of(2026, 12, 25), festivePause)
        )
    }

    @Test
    fun collectionAlsoSkipsNewYearsDay() {
        // Thursday 31 Dec: Monday 28th lost, so slips to Fri 1 Jan, which is ALSO paused, so Sat 2 Jan
        assertEquals(
            LocalDate.of(2027, 1, 2),
            ScheduleGenerator.shiftForPausedDays(LocalDate.of(2026, 12, 31), festivePause)
        )
    }
}