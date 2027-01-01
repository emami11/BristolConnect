package com.example.britstolconnect.features.report.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.britstolconnect.features.report.data.ReportDatabase
import com.example.britstolconnect.features.report.data.ReportNotifier
import com.example.britstolconnect.features.report.data.ReportRepository
import com.example.britstolconnect.features.report.data.findAddress
import com.example.britstolconnect.features.report.model.Coordinates
import com.example.britstolconnect.features.report.model.ProblemReport
import com.example.britstolconnect.features.report.model.ReportStatus
import com.example.britstolconnect.features.report.model.parseCoordinates
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class ReportViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val appContext = application.applicationContext

    private val repository =
        ReportRepository(ReportDatabase.getDatabase(application).reportDao())

    private val notifier = ReportNotifier(appContext)

    // Automatically updates when reports change
    val allReports = repository.allReports.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    init {
        fillMissingAddresses()
    }

    // Save a new report
    fun submitReport(
        category: String,
        description: String,
        imagePath: String?,
        location: String,
        coordinates: Coordinates?,
        onSuccess: (Long) -> Unit,
        onError: (Throwable) -> Unit = {}
    ) {
        viewModelScope.launch {
            try {
                val report = ProblemReport(
                    category = category,
                    description = description,
                    imagePath = imagePath,
                    location = location,
                    latitude = coordinates?.latitude,
                    longitude = coordinates?.longitude
                )

                val reportId = repository.insertReport(report)

                onSuccess(reportId)
                fillMissingAddresses()

            } catch (e: Exception) {
                onError(e)
            }
        }
    }

    // Update an existing report's status and tell the user about it
    fun updateStatus(report: ProblemReport, status: ReportStatus) {
        viewModelScope.launch {
            repository.updateReportStatus(report.id, status.label)
            notifier.showStatusChange(report, status)
        }
    }

    // Delete a report and the copy of its photo
    fun deleteReport(report: ProblemReport) {
        viewModelScope.launch {
            repository.deleteReport(report.id)

            val photo = report.imagePath?.let(Uri::parse)
            val photoPath = photo?.path
            if (photo?.scheme == "file" && photoPath != null) {
                withContext(Dispatchers.IO) { File(photoPath).delete() }
            }
        }
    }

    // Watch a single report for the details screen
    fun observeReport(reportId: Long): Flow<ProblemReport?> =
        repository.observeReport(reportId)

    // Reports made with no internet only have GPS numbers. Try again to find their addresses.
    private fun fillMissingAddresses() {
        viewModelScope.launch {
            repository.allReports.first().forEach { report ->
                val coordinates = parseCoordinates(report.location) ?: return@forEach
                val address = findAddress(appContext, coordinates) ?: return@forEach
                repository.updateReportLocation(report.id, address)
            }
        }
    }
}
