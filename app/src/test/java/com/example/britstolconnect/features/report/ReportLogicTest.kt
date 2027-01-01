package com.example.britstolconnect.features.report

import com.example.britstolconnect.features.report.model.Coordinates
import com.example.britstolconnect.features.report.model.ProblemReport
import com.example.britstolconnect.features.report.model.ReportCategory
import com.example.britstolconnect.features.report.model.ReportStatus
import com.example.britstolconnect.features.report.model.coordinates
import com.example.britstolconnect.features.report.model.displayLocation
import com.example.britstolconnect.features.report.model.filterReports
import com.example.britstolconnect.features.report.model.parseCoordinates
import com.example.britstolconnect.features.report.model.reportReference
import com.example.britstolconnect.features.report.model.shortAddress
import com.example.britstolconnect.features.report.model.validateReport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReportLogicTest {

    private val pothole = ProblemReport(
        id = 1, category = "Pothole", description = "Deep hole by the crossing",
        imagePath = null, location = "Park Street", status = "Submitted", createdAt = 0
    )
    private val litter = ProblemReport(
        id = 12, category = "Litter", description = "Overflowing bin",
        imagePath = null, location = "51.454514, -2.587910", status = "Resolved", createdAt = 0
    )
    private val reports = listOf(pothole, litter)

    @Test
    fun completeFormHasNoErrors() {
        assertTrue(validateReport("Pothole", "Deep hole", "Park Street").isEmpty)
    }

    @Test
    fun blankFieldsEachGetTheirOwnError() {
        val errors = validateReport("", "   ", "")
        assertNotNull(errors.category)
        assertNotNull(errors.description)
        assertNotNull(errors.location)
    }

    @Test
    fun onlyTheMissingFieldIsReported() {
        val errors = validateReport("Pothole", "Deep hole", " ")
        assertNull(errors.category)
        assertNull(errors.description)
        assertNotNull(errors.location)
        assertFalse(errors.isEmpty)
    }

    @Test
    fun referenceIsPaddedToFourDigits() {
        assertEquals("BR-0007", reportReference(7))
        assertEquals("BR-12345", reportReference(12345))
    }

    @Test
    fun gpsLocationsAreRecognisedAndShortened() {
        assertEquals(Coordinates(51.4545137, -2.5879101), parseCoordinates("51.4545137, -2.5879101"))
        assertEquals("51.45451, -2.58791", displayLocation("51.4545137, -2.5879101"))
    }

    @Test
    fun typedLocationsAreLeftAlone() {
        assertNull(parseCoordinates("12, Park Street"))
        assertEquals("12, Park Street", displayLocation("12, Park Street"))
    }

    @Test
    fun savedMapPositionIsUsedBeforeTheText() {
        val onMap = pothole.copy(latitude = 51.46, longitude = -2.6)
        assertEquals(Coordinates(51.46, -2.6), onMap.coordinates())
        assertEquals(Coordinates(51.454514, -2.58791), litter.coordinates())
        assertNull(pothole.coordinates())
    }

    @Test
    fun addressSkipsMissingParts() {
        assertEquals("12 Park Street, Bristol, BS1 5NT", shortAddress("12", "Park Street", "Bristol", "BS1 5NT"))
        assertEquals("Park Street, Bristol", shortAddress(null, "Park Street", "Bristol", null))
        assertEquals("Bristol, BS1", shortAddress("12", null, "Bristol", "BS1"))
        assertNull(shortAddress(null, null, null, ""))
    }

    @Test
    fun emptySearchReturnsEverything() {
        assertEquals(reports, filterReports(reports, "  ", null))
    }

    @Test
    fun searchIgnoresCaseAndMatchesReference() {
        assertEquals(listOf(pothole), filterReports(reports, "PARK", null))
        assertEquals(listOf(litter), filterReports(reports, "br-0012", null))
    }

    @Test
    fun statusAndSearchWorkTogether() {
        assertEquals(listOf(litter), filterReports(reports, "", ReportStatus.RESOLVED))
        assertTrue(filterReports(reports, "park", ReportStatus.RESOLVED).isEmpty())
    }

    @Test
    fun unknownSavedValuesFallBackSafely() {
        assertEquals(ReportStatus.SUBMITTED, ReportStatus.fromLabel("something else"))
        assertEquals(ReportStatus.IN_PROGRESS, ReportStatus.fromLabel("in progress"))
        assertEquals(ReportCategory.OTHER, ReportCategory.fromLabel("something else"))
    }
}
