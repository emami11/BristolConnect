package com.example.britstolconnect.features.report.data

import com.example.britstolconnect.features.report.model.ProblemReport
import kotlinx.coroutines.flow.Flow

class ReportRepository(
    private val reportDao: ReportDao
) {

    val allReports: Flow<List<ProblemReport>> =
        reportDao.getAllReports()

    fun observeReport(reportId: Long): Flow<ProblemReport?> =
        reportDao.observeReport(reportId)

    suspend fun insertReport(report: ProblemReport): Long =
        reportDao.insertReport(report)

    suspend fun updateReportStatus(reportId: Long, status: String) =
        reportDao.updateReportStatus(reportId, status)

    suspend fun updateReportLocation(reportId: Long, location: String) =
        reportDao.updateReportLocation(reportId, location)

    suspend fun deleteReport(reportId: Long) =
        reportDao.deleteReport(reportId)
}
