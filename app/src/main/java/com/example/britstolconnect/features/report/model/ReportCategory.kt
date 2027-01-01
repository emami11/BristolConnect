package com.example.britstolconnect.features.report.model

/** The kinds of problem a resident can report. [label] is what gets saved in the database. */
enum class ReportCategory(val label: String) {
    POTHOLE("Pothole"),
    LITTER("Litter"),
    STREETLIGHT("Damaged Streetlight"),
    GRAFFITI("Graffiti"),
    OTHER("Other");

    companion object {
        fun fromLabel(label: String): ReportCategory =
            entries.firstOrNull { it.label.equals(label.trim(), ignoreCase = true) } ?: OTHER
    }
}
