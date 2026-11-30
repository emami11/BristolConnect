package com.example.britstolconnect.bins.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import com.example.britstolconnect.bins.data.BinType
import com.example.britstolconnect.bins.data.DemoData
import com.example.britstolconnect.bins.data.ScheduleGenerator
import java.time.LocalDate

class BinsUiStateTest {

    private val monday = LocalDate.of(2026, 11, 2)
    private val wednesday = LocalDate.of(2026, 11, 4)
    private val thursday = LocalDate.of(2026, 11, 5)

    @Test
    fun headlineSaysTonightTheDayBefore() {
        assertEquals("Put your bins out tonight", headlineFor(thursday, today = wednesday))
    }

    @Test
    fun headlineCountsDaysWhenFurtherAway() {
        assertEquals("Next collection in 3 days", headlineFor(thursday, today = monday))
    }

    @Test
    fun nextDayHoldsAllBinsForThatDate() {
        val collections = ScheduleGenerator.upcomingCollections(DemoData.household, monday, weeksAhead = 4)
        val state = buildUiState(collections, monday)

        assertEquals(CollectionDay(thursday, listOf(BinType.RUBBISH, BinType.RECYCLING, BinType.FOOD)), state.nextDay)
        assertEquals(3, state.upcomingDays.size)
        assertFalse(state.isLoading)
    }

    @Test
    fun noCollectionsGivesFriendlyMessage() {
        val state = buildUiState(emptyList(), monday)

        assertNull(state.nextDay)
        assertEquals("No collections scheduled", state.headline)
    }
}