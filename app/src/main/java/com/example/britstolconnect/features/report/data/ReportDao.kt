package com.example.britstolconnect.features.report.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.britstolconnect.features.report.model.ProblemReport
import kotlinx.coroutines.flow.Flow

@Dao
interface ReportDao {

    // Save a new report and return its generated ID
    @Insert
    suspend fun insertReport(report: ProblemReport): Long

    // Retrieve all reports, newest first
    @Query("SELECT * FROM problem_reports ORDER BY createdAt DESC")
    fun getAllReports(): Flow<List<ProblemReport>>

    // Watch one report, so the screen updates when its status changes
    @Query("SELECT * FROM problem_reports WHERE id = :reportId LIMIT 1")
    fun observeReport(reportId: Long): Flow<ProblemReport?>

    // Update the status of an existing report
    @Query("UPDATE problem_reports SET status = :status WHERE id = :reportId")
    suspend fun updateReportStatus(reportId: Long, status: String)

    // Replace GPS numbers with a street address once it has been looked up
    @Query("UPDATE problem_reports SET location = :location WHERE id = :reportId")
    suspend fun updateReportLocation(reportId: Long, location: String)

    @Query("DELETE FROM problem_reports WHERE id = :reportId")
    suspend fun deleteReport(reportId: Long)
}
