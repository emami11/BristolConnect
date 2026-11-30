package com.example.britstolconnect.bins.ui.report

import com.example.britstolconnect.bins.data.BinType
import com.example.britstolconnect.bins.data.local.MissedReport
import com.example.britstolconnect.bins.reports.GeoPoint
import com.example.britstolconnect.bins.reports.ReportEligibility
import com.example.britstolconnect.bins.reports.distanceMetres
import java.time.LocalDate
import java.time.LocalDateTime

/** What the resident has filled in on the report form. */
data class ReportForm(
    val selectedBins: Set<BinType> = emptySet(),
    val notes: String = "",
    val photoPath: String? = null,
    val location: GeoPoint? = null,
    val isLocating: Boolean = false,
    val locationMessage: String? = null,
    val isSubmitting: Boolean = false,
    val justSubmitted: List<String> = emptyList() // references, shown in the "saved" card
)

/** Everything the report screen needs to draw itself. */
data class ReportUiState(
    val isLoading: Boolean = true,
    val needsSetup: Boolean = false,
    val eligibility: ReportEligibility = ReportEligibility.NoUpcomingCollection,
    val now: LocalDateTime = LocalDateTime.MIN,
    val postcode: String = "",
    val home: GeoPoint? = null,
    val alreadyReported: Set<BinType> = emptySet(),
    val form: ReportForm = ReportForm(),
    val history: List<MissedReport> = emptyList()
) {
    val canSubmit: Boolean
        get() = eligibility is ReportEligibility.Open &&
            (form.selectedBins - alreadyReported).isNotEmpty() &&
            !form.isSubmitting

    /** How far the attached location is from the saved address – a quick sanity check. */
    val distanceFromHomeMetres: Double?
        get() {
            val here = form.location ?: return null
            val homePoint = home ?: return null
            return distanceMetres(homePoint, here)
        }
}

/** Which bins have already been reported for this collection day (so we can stop duplicates). */
fun binsAlreadyReported(history: List<MissedReport>, collectionDate: LocalDate): Set<BinType> =
    history.filter { it.collectionDate == collectionDate }.map { it.binType }.toSet()
