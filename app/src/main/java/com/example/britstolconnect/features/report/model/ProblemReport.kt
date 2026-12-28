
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

    val status: String = "Submitted",
    val createdAt: Long = System.currentTimeMillis()
)

