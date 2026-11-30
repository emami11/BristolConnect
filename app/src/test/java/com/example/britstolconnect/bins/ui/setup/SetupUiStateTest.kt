package com.example.britstolconnect.bins.ui.setup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import com.example.britstolconnect.bins.data.BinType
import com.example.britstolconnect.bins.data.HomeLocation
import com.example.britstolconnect.bins.data.HouseholdSchedule
import com.example.britstolconnect.bins.data.ScheduleGenerator
import java.time.DayOfWeek
import java.time.LocalDate

class SetupUiStateTest {
    private val bristolPostcode = PostcodeStatus.Valid(
        HomeLocation("BS1 5TR", "Hotwells and Harbourside", 51.452605, -2.60207)
    )
    private val monday9Nov = LocalDate.of(2026, 11, 9)
    private val thursday12Nov = LocalDate.of(2026, 11, 12)
    private val thursday19Nov = LocalDate.of(2026, 11, 19)

    @Test
    fun cannotSaveUntilRequiredQuestionsAnswered() {
        val answered = SetupUiState(collectionDay = DayOfWeek.THURSDAY, blackBinThisWeek = true)
        assertFalse(answered.canSave)                                         // no postcode yet
        assertTrue(answered.copy(postcodeStatus = bristolPostcode).canSave)  // now complete
    }

    @Test
    fun gardenWasteNeedsItsOwnAnswerBeforeSaving() {
        val answered = SetupUiState(
            postcodeStatus = bristolPostcode,
            collectionDay = DayOfWeek.THURSDAY,
            blackBinThisWeek = true,
            hasGardenWaste = true
        )
        assertFalse(answered.canSave)
        assertTrue(answered.copy(greenBinThisWeek = false).canSave)
    }

    @Test
    fun yesThisWeekAnchorsToThisWeeksCollectionDay() {
        assertEquals(thursday12Nov, anchorFor(DayOfWeek.THURSDAY, collectedThisWeek = true, today = monday9Nov))
        assertEquals(thursday19Nov, anchorFor(DayOfWeek.THURSDAY, collectedThisWeek = false, today = monday9Nov))
    }

    @Test
    fun answersBecomeAScheduleTheGeneratorAgreesWith() {
        // Resident on Monday 9 Nov: "Thursday, black bin NOT this week, green bin this week"
        val schedule = SetupUiState(
            collectionDay = DayOfWeek.THURSDAY,
            blackBinThisWeek = false,
            hasGardenWaste = true,
            greenBinThisWeek = true
        ).toHouseholdSchedule(monday9Nov)!!

        val collections = ScheduleGenerator.upcomingCollections(schedule, monday9Nov, weeksAhead = 2)

        assertEquals(listOf(thursday19Nov), collections.filter { it.binType == BinType.RUBBISH }.map { it.date })
        assertEquals(listOf(thursday12Nov), collections.filter { it.binType == BinType.GARDEN }.map { it.date })
    }

    @Test
    fun editingWeeksLaterStillShowsCorrectAnswers() {
        val saved = HouseholdSchedule(DayOfWeek.THURSDAY, rubbishAnchor = thursday19Nov, gardenAnchor = thursday12Nov)

        // Week of Tuesday 1 Dec: Thursday 3 Dec is 2 weeks after the black bin anchor, 3 after the green one
        val form = saved.toSetupUiState(LocalDate.of(2026, 12, 1))

        assertEquals(true, form.blackBinThisWeek)
        assertEquals(false, form.greenBinThisWeek)
    }

    @Test
    fun noGardenSubscriptionMeansNoGreenBinAnswer() {
        val saved = HouseholdSchedule(DayOfWeek.THURSDAY, rubbishAnchor = thursday19Nov)
        assertNull(saved.toSetupUiState(monday9Nov).greenBinThisWeek)
    }
}