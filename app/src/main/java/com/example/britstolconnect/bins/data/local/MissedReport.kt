package com.example.britstolconnect.bins.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.britstolconnect.bins.data.BinType
import java.time.LocalDate
import java.time.LocalDateTime

/** One row in the "missed_reports" table: one bin that wasn't collected. */
@Entity(tableName = "missed_reports")
data class MissedReport(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val reference: String,
    val binType: BinType,
    val collectionDate: LocalDate,
    val reportedAt: LocalDateTime,
    val postcode: String,
    val notes: String,
    // Filled in by Lesson 8b (camera + GPS). Added now so we won't need a database upgrade later.
    val photoUri: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null
)