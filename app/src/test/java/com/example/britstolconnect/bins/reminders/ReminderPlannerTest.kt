package com.example.britstolconnect.bins.reminders

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import com.example.britstolconnect.bins.data.BinType
import com.example.britstolconnect.bins.data.DemoData
import com.example.britstolconnect.bins.data.HouseholdSchedule
import com.example.britstolconnect.bins.data.ScheduleGenerator
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class ReminderPlannerTest {

    private val sevenPm = LocalTime.of(19, 0)
    private val thursday12 = LocalDate.of(2026, 11, 12)
    private val thursday19 = LocalDate.of(2026, 11, 19)

    // Three bins on the 12th means the date appears three times – should still be one reminder.
    private val dates = listOf(thursday12, thursday12, thursday12, thursday19)

    @Test
    fun remindsTheEveningBeforeTheNextCollection() {
        val plan = planNextReminder(dates, sevenPm, now = LocalDateTime.of(2026, 11, 9, 10, 0))
        assertEquals(ReminderPlan(thursday12, LocalDateTime.of(2026, 11, 11, 19, 0)), plan)
    }

    @Test
    fun oneMinuteBeforeReminderTimeStillBooksTonight() {
        val plan = planNextReminder(dates, sevenPm, now = LocalDateTime.of(2026, 11, 11, 18, 59))
        assertEquals(thursday12, plan?.collectionDate)
    }

    @Test
    fun onceTonightsReminderHasGoneMovesToNextWeek() {
        val plan = planNextReminder(dates, sevenPm, now = LocalDateTime.of(2026, 11, 11, 19, 0))
        assertEquals(thursday19, plan?.collectionDate)
    }

    @Test
    fun noCollectionsMeansNoReminder() {
        assertNull(planNextReminder(emptyList(), sevenPm, LocalDateTime.of(2026, 11, 11, 12, 0)))
    }

    @Test
    fun christmasDayCollectionMovesSoReminderIsChristmasEvening() {
        // Friday household: Fri 25 Dec collection slips to Sat 26 Dec, so remind on Fri 25 Dec at 7pm
        val fridayHousehold = HouseholdSchedule(DayOfWeek.FRIDAY, rubbishAnchor = LocalDate.of(2026, 12, 25))
        val collections = ScheduleGenerator.upcomingCollections(
            fridayHousehold, LocalDate.of(2026, 12, 21), weeksAhead = 1, pausedDays = DemoData.festivePause
        )

        val plan = planNextReminder(collections.map { it.date }, sevenPm, LocalDateTime.of(2026, 12, 21, 9, 0))

        assertEquals(LocalDateTime.of(2026, 12, 25, 19, 0), plan?.remindAt)
    }

    @Test
    fun reminderTextReadsNaturally() {
        assertEquals(
            "General waste, recycling and food waste – out by 6am.",
            reminderText(listOf(BinType.RUBBISH, BinType.RECYCLING, BinType.FOOD))
        )
        assertEquals("Recycling and food waste – out by 6am.", reminderText(listOf(BinType.RECYCLING, BinType.FOOD)))
    }
}