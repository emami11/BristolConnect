
package com.example.britstolconnect.features.report.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.britstolconnect.features.report.data.ReportDatabase
import com.example.britstolconnect.features.report.data.ReportRepository
import com.example.britstolconnect.features.report.model.ProblemReport
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ReportViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val database =
        ReportDatabase.getDatabase(application)

    private val repository =
        ReportRepository(database.reportDao())

    // Automatically updates when reports change
    val allReports = repository.allReports.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Save a new report
    fun submitReport(
        category: String,
        description: String,
        imagePath: String?,
        location: String,
        onSuccess: (Long) -> Unit,
        onError: (Throwable) -> Unit = {}
    ) {
        viewModelScope.launch {
            try {
                val report = ProblemReport(
                    category = category,
                    description = description,
                    imagePath = imagePath,
                    location = location
                )

                val reportId = repository.insertReport(report)

                onSuccess(reportId)

            } catch (e: Exception) {
                onError(e)
            }
        }
    }

    // Update an existing report's status
    fun updateStatus(
        reportId: Long,
        status: String
    ) {
        viewModelScope.launch {
            repository.updateReportStatus(
                reportId,
                status
            )
        }
    }


    fun getReportById(
        reportId: Long
    ): kotlinx.coroutines.flow.Flow<ProblemReport?> {
        return kotlinx.coroutines.flow.flow {
            emit(repository.getReportById(reportId))
        }
    }


}

