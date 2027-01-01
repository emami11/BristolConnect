package com.example.britstolconnect.features.report.model

import java.io.Serializable
import java.util.Locale

// Plain Kotlin rules with no Android code, so they can be unit tested quickly.

const val MAX_DESCRIPTION_LENGTH = 500

/** The error to show under each part of the form. Null means that part is fine. */
data class FormErrors(
    val category: String? = null,
    val description: String? = null,
    val location: String? = null
) {
    val isEmpty: Boolean
        get() = category == null && description == null && location == null
}

fun validateReport(category: String, description: String, location: String): FormErrors =
    FormErrors(
        category = if (category.isBlank()) "Choose what kind of problem it is" else null,
        description = if (description.isBlank()) "Describe the problem" else null,
        location = if (location.isBlank()) "Add a location" else null
    )

/** "BR-0007": the reference shown to the user for a saved report. */
fun reportReference(id: Long): String = "BR-" + id.toString().padStart(4, '0')

private val coordinatePattern = Regex("""^\s*(-?\d+(?:\.\d+)?)\s*,\s*(-?\d+(?:\.\d+)?)\s*$""")

/** A spot on the map. Serializable so the form can keep it when the screen rotates. */
data class Coordinates(val latitude: Double, val longitude: Double) : Serializable

/** Reads text like "51.45, -2.58". Returns null for an ordinary typed address. */
fun parseCoordinates(text: String): Coordinates? {
    val (latitude, longitude) = coordinatePattern.find(text)?.destructured ?: return null
    return Coordinates(latitude.toDouble(), longitude.toDouble())
}

/** Where a report is on the map, including older reports that only saved it as text. */
fun ProblemReport.coordinates(): Coordinates? =
    if (latitude != null && longitude != null) Coordinates(latitude, longitude)
    else parseCoordinates(location)

/** "12 Park Street, Bristol, BS1 5NT", skipping missing parts. Null if nothing useful is known. */
fun shortAddress(houseNumber: String?, street: String?, town: String?, postcode: String?): String? {
    val streetLine = if (street.isNullOrBlank()) {
        null
    } else {
        listOfNotNull(houseNumber?.takeIf { it.isNotBlank() }, street).joinToString(" ")
    }
    return listOfNotNull(streetLine, town, postcode)
        .filter { it.isNotBlank() }
        .joinToString(", ")
        .ifEmpty { null }
}

/** Shortens long GPS values to 5 decimal places (about 1 metre). Typed locations are unchanged. */
fun displayLocation(location: String): String {
    val coordinates = parseCoordinates(location) ?: return location
    return String.format(Locale.UK, "%.5f, %.5f", coordinates.latitude, coordinates.longitude)
}

/** Applies the search box and the status chips on the My Reports screen. */
fun filterReports(
    reports: List<ProblemReport>,
    query: String,
    status: ReportStatus?
): List<ProblemReport> {
    val text = query.trim()
    return reports.filter { report ->
        val matchesStatus = status == null || ReportStatus.fromLabel(report.status) == status
        val matchesText = text.isEmpty() || listOf(
            report.category,
            report.description,
            report.location,
            reportReference(report.id)
        ).any { it.contains(text, ignoreCase = true) }
        matchesStatus && matchesText
    }
}
