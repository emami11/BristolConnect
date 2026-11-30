package com.example.britstolconnect.bins.reports

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import com.example.britstolconnect.bins.data.BinType
import com.example.britstolconnect.bins.data.DemoData
import com.example.britstolconnect.bins.data.HouseholdSchedule
import com.example.britstolconnect.bins.data.ScheduleGenerator
import com.example.britstolconnect.bins.data.local.MissedReport
import com.example.britstolconnect.bins.ui.report.binsAlreadyReported
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime

class ReportRulesTest {

    private val pause = DemoData.festivePause
    private val thursday12 = LocalDate.of(2026, 11, 12)

    private val household = HouseholdSchedule(DayOfWeek.THURSDAY, rubbishAnchor = thursday12)
    private val collections = ScheduleGenerator.upcomingCollections(
        household, from = LocalDate.of(2026, 11, 5), weeksAhead = 3, pausedDays = pause
    )

    @Test
    fun windowRunsFrom5pmToNext5pm() {
        val window = reportWindowFor(thursday12, pause)
        assertEquals(LocalDateTime.of(2026, 11, 12, 17, 0), window.opensAt)
        assertEquals(LocalDateTime.of(2026, 11, 13, 17, 0), window.closesAt)
    }

    @Test
    fun fridayCollectionCanBeReportedUntilMonday() {
        assertEquals(
            LocalDateTime.of(2026, 11, 16, 17, 0),
            reportWindowFor(LocalDate.of(2026, 11, 13), pause).closesAt
        )
    }

    @Test
    fun christmasEveWindowSkipsChristmasWeekendAndBoxingDay() {
        // 25 Dec paused, 26–27 weekend, 28 Dec paused -> next working day is Tue 29 Dec
        assertEquals(
            LocalDateTime.of(2026, 12, 29, 17, 0),
            reportWindowFor(LocalDate.of(2026, 12, 24), pause).closesAt
        )
    }

    @Test
    fun cannotReportBefore5pmOnCollectionDay() {
        val result = reportEligibility(collections, LocalDateTime.of(2026, 11, 12, 16, 59), pause)
        assertEquals(ReportEligibility.NotYet(thursday12, thursday12.atTime(17, 0)), result)
    }

    @Test
    fun canReportFrom5pmWithThatDaysBins() {
        val result = reportEligibility(collections, LocalDateTime.of(2026, 11, 12, 17, 0), pause)
        assertTrue(result is ReportEligibility.Open)
        assertEquals(listOf(BinType.RUBBISH, BinType.RECYCLING, BinType.FOOD), (result as ReportEligibility.Open).bins)
    }

    @Test
    fun onceWindowClosesNextWeekIsShown() {
        val result = reportEligibility(collections, LocalDateTime.of(2026, 11, 13, 17, 0), pause)
        assertEquals(LocalDate.of(2026, 11, 19), (result as ReportEligibility.NotYet).collectionDate)
    }

    @Test
    fun countdownReadsNaturally() {
        assertEquals("2 hours 5 minutes", formatTimeLeft(Duration.ofMinutes(125)))
        assertEquals("1 hour 1 minute", formatTimeLeft(Duration.ofMinutes(61)))
        assertEquals("45 minutes", formatTimeLeft(Duration.ofMinutes(45)))
        assertEquals("less than a minute", formatTimeLeft(Duration.ofSeconds(30)))
    }

    @Test
    fun referenceIsReadableAndUnique() {
        assertEquals("BB-261112-RUB", reportReference(thursday12, BinType.RUBBISH))
        assertEquals("BB-261112-REC", reportReference(thursday12, BinType.RECYCLING))
    }

    @Test
    fun alreadyReportedBinsAreDetected() {
        val history = listOf(
            MissedReport(
                reference = "BB-261112-FOO", binType = BinType.FOOD, collectionDate = thursday12,
                reportedAt = thursday12.atTime(17, 30), postcode = "BS1 5TR", notes = ""
            )
        )
        assertEquals(setOf(BinType.FOOD), binsAlreadyReported(history, thursday12))
        assertEquals(emptySet<BinType>(), binsAlreadyReported(history, thursday12.plusWeeks(1)))
    }
}