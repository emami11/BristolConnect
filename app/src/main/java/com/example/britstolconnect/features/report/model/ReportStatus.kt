package com.example.britstolconnect.features.report.model

/** The stages a report moves through, in order. [label] is what gets saved in the database. */
enum class ReportStatus(val label: String, val explanation: String) {
    SUBMITTED("Submitted", "Your report has been saved."),
    IN_PROGRESS("In Progress", "The problem is being looked into."),
    RESOLVED("Resolved", "The problem has been dealt with.");

    companion object {
        fun fromLabel(label: String): ReportStatus =
            entries.firstOrNull { it.label.equals(label.trim(), ignoreCase = true) } ?: SUBMITTED
    }
}
