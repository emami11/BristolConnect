package com.example.britstolconnect.bins.centres

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class RecyclingCentresTest {

    private val stPhilips = BristolRecyclingCentres.all.single { it.name == "St Philips" }
    private val avonmouth = BristolRecyclingCentres.all.single { it.name == "Avonmouth" }

    @Test
    fun weekdaysAre9To5AndWeekends8To4() {
        assertEquals(LocalTime.of(9, 0)..LocalTime.of(17, 0), openingHoursOn(stPhilips, LocalDate.of(2026, 11, 23))) // Monday
        assertEquals(LocalTime.of(8, 0)..LocalTime.of(16, 0), openingHoursOn(stPhilips, LocalDate.of(2026, 11, 28))) // Saturday
    }

    @Test
    fun eachCentreIsShutTwoDaysAWeek() {
        assertNull(openingHoursOn(stPhilips, LocalDate.of(2026, 11, 26))) // St Philips: closed Thursday
        assertNull(openingHoursOn(avonmouth, LocalDate.of(2026, 11, 25))) // Avonmouth: closed Wednesday
    }

    @Test
    fun christmasRulesApply() {
        assertNull(openingHoursOn(stPhilips, LocalDate.of(2026, 12, 25)))
        assertNull(openingHoursOn(stPhilips, LocalDate.of(2027, 1, 1)))
        // Monday 28 December: still open, but on short Christmas-week hours
        assertEquals(LocalTime.of(8, 0)..LocalTime.of(16, 0), openingHoursOn(stPhilips, LocalDate.of(2026, 12, 28)))
    }

    @Test
    fun statusTextIsFriendly() {
        val mondayMorning = LocalDateTime.of(2026, 11, 23, 10, 0)
        assertEquals("Open now · closes 5 pm", describeStatus(statusAt(stPhilips, mondayMorning), mondayMorning))

        val mondayEvening = LocalDateTime.of(2026, 11, 23, 17, 0)
        assertEquals("Closed · opens tomorrow 9 am", describeStatus(statusAt(stPhilips, mondayEvening), mondayEvening))

        val wednesdayEvening = LocalDateTime.of(2026, 11, 25, 18, 0) // Thursday and Friday closed
        assertEquals("Closed · opens Saturday 8 am", describeStatus(statusAt(stPhilips, wednesdayEvening), wednesdayEvening))
    }

    @Test
    fun openDaysAreListedInWeekOrder() {
        assertEquals("Mon, Tue, Fri, Sat, Sun", describeOpenDays(avonmouth))
    }
}
