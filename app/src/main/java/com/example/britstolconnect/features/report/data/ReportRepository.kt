
package com.example.britstolconnect.features.report.data

import com.example.britstolconnect.features.report.model.ProblemReport
import kotlinx.coroutines.flow.Flow

class ReportRepository(
    private val reportDao: ReportDao
) {

    val allReports: Flow<List<ProblemReport>> =
        reportDao.getAllReports()

    suspend fun insertReport(
        report: ProblemReport
    ): Long {
        return reportDao.insertReport(report)
    }

    fun observeReport(
        reportId: Long
    ): Flow<ProblemReport?> {
        return reportDao.observeReport(reportId)
    }

    suspend fun updateReportStatus(
        reportId: Long,
        status: String
    ) {
        reportDao.updateReportStatus(reportId, status)
    }
}

