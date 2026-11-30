package com.example.britstolconnect.bins.calendar

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import com.example.britstolconnect.bins.data.DemoData
import com.example.britstolconnect.bins.data.HouseholdSchedule
import com.example.britstolconnect.bins.data.ScheduleGenerator
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

class CalendarLogicTest {

    private val december = YearMonth.of(2026, 12)
    private val fridayHousehold = HouseholdSchedule(
        collectionDay = DayOfWeek.FRIDAY,
        rubbishAnchor = LocalDate.of(2026, 11, 27),
        gardenAnchor = LocalDate.of(2026, 11, 27)
    )
    private val collections = ScheduleGenerator.upcomingCollections(
        fridayHousehold, from = december.atDay(1).minusDays(7), weeksAhead = 7, pausedDays = DemoData.festivePause
    )
    private val grid = monthGrid(december, collections, DayOfWeek.FRIDAY, today = LocalDate.of(2026, 12, 4))

    @Test
    fun gridIsWholeWeeksStartingOnMonday() {
        assertEquals(0, grid.size % 7)
        assertNull(grid[0]) // 1 December 2026 is a Tuesday, so Monday is blank
        assertEquals(LocalDate.of(2026, 12, 1), grid[1]?.date)
    }

    @Test
    fun christmasDayCollectionShowsAsMovedToBoxingDay() {
        val boxingDay = grid.filterNotNull().single { it.date == LocalDate.of(2026, 12, 26) }
        assertTrue(boxingDay.bins.isNotEmpty())
        assertTrue(boxingDay.isMoved)

        val christmasDay = grid.filterNotNull().single { it.date == LocalDate.of(2026, 12, 25) }
        assertTrue(christmasDay.bins.isEmpty())
    }

    @Test
    fun normalFridaysAreNotMarkedAsMoved() {
        val friday = grid.filterNotNull().single { it.date == LocalDate.of(2026, 12, 4) }
        assertTrue(friday.bins.isNotEmpty())
        assertFalse(friday.isMoved)
        assertTrue(friday.isToday)
    }
}
