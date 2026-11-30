package com.example.britstolconnect.bins.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import com.example.britstolconnect.bins.data.DemoData
import com.example.britstolconnect.bins.data.ScheduleGenerator
import java.time.LocalDate
import java.time.LocalDateTime

class CountdownTest {

    private val friday27 = LocalDate.of(2026, 11, 27)

    @Test
    fun farAwayCountsDays() {
        val countdown = countdownTo(friday27, LocalDateTime.of(2026, 11, 22, 14, 0))
        assertEquals("5", countdown.label)
        assertEquals("days", countdown.sublabel)
    }

    @Test
    fun theNightBeforeCountsHoursToSixAm() {
        assertEquals("10h 30m", countdownTo(friday27, LocalDateTime.of(2026, 11, 26, 19, 30)).label)
        assertEquals("40m", countdownTo(friday27, LocalDateTime.of(2026, 11, 27, 5, 20)).label)
    }

    @Test
    fun afterSixAmItSaysNow() {
        val countdown = countdownTo(friday27, LocalDateTime.of(2026, 11, 27, 7, 0))
        assertEquals("Now", countdown.label)
        assertEquals(1f, countdown.fractionElapsed)
    }

    @Test
    fun ringIsEmptyMoreThanAWeekAway() {
        assertEquals(0f, countdownTo(LocalDate.of(2026, 12, 27), LocalDateTime.of(2026, 11, 22, 7, 0)).fractionElapsed)
    }

    @Test
    fun relativeLabelsReadNaturally() {
        val today = LocalDate.of(2026, 11, 26)
        assertEquals("Today", relativeDayLabel(today, today))
        assertEquals("Tomorrow", relativeDayLabel(today.plusDays(1), today))
        assertEquals("In 8 days", relativeDayLabel(today.plusDays(8), today))
        assertEquals("In 3 weeks", relativeDayLabel(today.plusDays(21), today))
    }

    @Test
    fun newYearCollectionIsTaggedAsMoved() {
        // Thursday 31 Dec loses Mon 28 Dec and Fri 1 Jan to the festive pause, so it moves to Saturday 2 Jan.
        val monday14Dec = LocalDate.of(2026, 12, 14)
        val collections = ScheduleGenerator.upcomingCollections(
            DemoData.household, monday14Dec, weeksAhead = 4, pausedDays = DemoData.festivePause
        )
        val state = buildUiState(collections, monday14Dec, usualDay = DemoData.household.collectionDay)

        val moved = state.upcomingDays.single { it.isMoved }
        assertEquals(LocalDate.of(2027, 1, 2), moved.date)
    }

    @Test
    fun putOutTickOnlyCountsForTheNextCollection() {
        val wednesday = LocalDate.of(2026, 11, 4)
        val collections = ScheduleGenerator.upcomingCollections(DemoData.household, wednesday, weeksAhead = 3)

        assertTrue(buildUiState(collections, wednesday, putOutFor = LocalDate.of(2026, 11, 5)).binsPutOut)
        assertFalse(buildUiState(collections, wednesday, putOutFor = LocalDate.of(2026, 10, 29)).binsPutOut) // last week's tick
        assertTrue(buildUiState(collections, wednesday).isUrgent)
    }
}
