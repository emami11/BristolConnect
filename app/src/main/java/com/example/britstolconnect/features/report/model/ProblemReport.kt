
package com.example.britstolconnect.features.report.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "problem_reports")
data class ProblemReport(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    val category: String,
    val description: String,
    val imagePath: String?,
    val location: String,
    // The exact spot, when it came from GPS or the map. Null when an address was typed in.
    val latitude: Double? = null,
    val longitude: Double? = null,

    val status: String = "Submitted",
    val createdAt: Long = System.currentTimeMillis()
)

