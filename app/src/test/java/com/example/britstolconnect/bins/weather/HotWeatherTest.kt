package com.example.britstolconnect.bins.weather

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import com.example.britstolconnect.bins.data.BinType
import com.example.britstolconnect.bins.data.DemoData
import com.example.britstolconnect.bins.data.ScheduleGenerator
import com.example.britstolconnect.bins.reminders.reminderText
import com.example.britstolconnect.bins.ui.buildUiState
import java.time.LocalDate

class HotWeatherTest {

    @Test
    fun twentyFiveDegreesIsTheThreshold() {
        assertTrue(isHotDay(25.0))
        assertFalse(isHotDay(24.9))
    }

    @Test
    fun picksTheRightDayFromTheForecast() {
        val dates = listOf("2027-07-01", "2027-07-02", "2027-07-03")
        val highs = listOf(21.0, 27.5, null)
        assertEquals(27.5, forecastHighOn(dates, highs, LocalDate.of(2027, 7, 2)))
        assertNull(forecastHighOn(dates, highs, LocalDate.of(2027, 7, 3))) // no data for that day
        assertNull(forecastHighOn(dates, highs, LocalDate.of(2027, 7, 9))) // beyond the forecast
    }

    @Test
    fun hotDayChangesTheReminder() {
        assertEquals(
            "General waste and food waste – put them out tonight. It's forecast to reach 27°C, so crews may start at 5am.",
            reminderText(listOf(BinType.RUBBISH, BinType.FOOD), forecastMaxC = 27.4)
        )
        assertEquals("Recycling – out by 6am.", reminderText(listOf(BinType.RECYCLING), forecastMaxC = 20.0))
    }

    @Test
    fun homeScreenOnlyWarnsOnHotDays() {
        val monday = LocalDate.of(2026, 11, 2)
        val collections = ScheduleGenerator.upcomingCollections(DemoData.household, monday, weeksAhead = 2)
        assertEquals(27.0, buildUiState(collections, monday, nextDayMaxTempC = 27.0).hotForecastC)
        assertNull(buildUiState(collections, monday, nextDayMaxTempC = 18.0).hotForecastC)
    }
}
