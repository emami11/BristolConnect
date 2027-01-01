package com.example.britstolconnect.features.report.navigation

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.britstolconnect.features.report.model.Coordinates
import com.example.britstolconnect.features.report.ui.AdminReportScreen
import com.example.britstolconnect.features.report.ui.ReportDetailScreen
import com.example.britstolconnect.features.report.ui.ReportHistoryScreen
import com.example.britstolconnect.features.report.ui.ReportHomeScreen
import com.example.britstolconnect.features.report.ui.ReportReviewScreen
import com.example.britstolconnect.features.report.ui.ReportScreen
import com.example.britstolconnect.features.report.ui.ReportSuccessScreen
import com.example.britstolconnect.features.report.ui.ReportTheme
import com.example.britstolconnect.features.report.viewmodel.ReportViewModel

private enum class ReportPage {
    HOME,
    FORM,
    REVIEW,
    SUCCESS,
    HISTORY,
    DETAILS,
    MANAGE
}

/** The whole community reports feature. The rest of the app only needs to call this. */
@Composable
fun ProblemReportNavigation(
    onExit: () -> Unit = {},
    reportViewModel: ReportViewModel = viewModel()
) {
    var currentPage by rememberSaveable { mutableStateOf(ReportPage.HOME) }
    // Where Back goes from the form and details screens, which can be opened from two places.
    var previousPage by rememberSaveable { mutableStateOf(ReportPage.HOME) }
    var selectedReportId by rememberSaveable { mutableLongStateOf(0L) }

    var category by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var imageUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    var location by rememberSaveable { mutableStateOf("") }
    var coordinates by rememberSaveable { mutableStateOf<Coordinates?>(null) }

    var isSubmitting by remember { mutableStateOf(false) }
    var submissionError by remember { mutableStateOf<String?>(null) }

    // Remembers what was typed in the form while the review screen is showing.
    // Each new report gets a new number, so it starts with an empty form.
    val savedScreens = rememberSaveableStateHolder()
    var draftNumber by rememberSaveable { mutableIntStateOf(0) }

    val reports by reportViewModel.allReports.collectAsState()

    fun startReport() {
        savedScreens.removeState("form-$draftNumber")
        draftNumber++
        previousPage = currentPage
        currentPage = ReportPage.FORM
    }

    fun openReport(id: Long, backTo: ReportPage) {
        selectedReportId = id
        previousPage = backTo
        currentPage = ReportPage.DETAILS
    }

    fun goBack() {
        when (currentPage) {
            ReportPage.HOME -> onExit()
            ReportPage.REVIEW -> if (!isSubmitting) {
                submissionError = null
                currentPage = ReportPage.FORM
            }
            ReportPage.FORM, ReportPage.DETAILS -> currentPage = previousPage
            ReportPage.SUCCESS, ReportPage.HISTORY, ReportPage.MANAGE -> currentPage = ReportPage.HOME
        }
    }

    // Makes the phone's back button or gesture go back one screen instead of closing the app.
    BackHandler { goBack() }

    ReportTheme {
        when (currentPage) {
            ReportPage.HOME -> ReportHomeScreen(
                reports = reports,
                onBack = ::goBack,
                onNewReport = ::startReport,
                onViewAll = { currentPage = ReportPage.HISTORY },
                onReportClick = { openReport(it, backTo = ReportPage.HOME) },
                onManageReports = { currentPage = ReportPage.MANAGE }
            )

            ReportPage.FORM -> savedScreens.SaveableStateProvider("form-$draftNumber") {
                ReportScreen(
                    onContinue = { newCategory, newDescription, newImage, newLocation, newCoordinates ->
                        category = newCategory
                        description = newDescription
                        imageUri = newImage
                        location = newLocation
                        coordinates = newCoordinates
                        currentPage = ReportPage.REVIEW
                    },
                    onCancel = ::goBack
                )
            }

            ReportPage.REVIEW -> ReportReviewScreen(
                category = category,
                description = description,
                imageUri = imageUri,
                location = location,
                isSubmitting = isSubmitting,
                error = submissionError,
                onBack = ::goBack,
                onSubmit = {
                    if (!isSubmitting) {
                        isSubmitting = true
                        submissionError = null
                        reportViewModel.submitReport(
                            category = category,
                            description = description,
                            imagePath = imageUri?.toString(),
                            location = location,
                            coordinates = coordinates,
                            onSuccess = { id ->
                                isSubmitting = false
                                selectedReportId = id
                                currentPage = ReportPage.SUCCESS
                            },
                            onError = {
                                isSubmitting = false
                                submissionError = "Your report couldn't be saved. Please try again."
                            }
                        )
                    }
                }
            )

            ReportPage.SUCCESS -> ReportSuccessScreen(
                reportId = selectedReportId,
                onViewReport = { openReport(selectedReportId, backTo = ReportPage.HOME) },
                onDone = ::goBack
            )

            ReportPage.HISTORY -> savedScreens.SaveableStateProvider("history") {
                ReportHistoryScreen(
                    reports = reports,
                    onBack = ::goBack,
                    onReportClick = { openReport(it, backTo = ReportPage.HISTORY) },
                    onCreateReport = ::startReport
                )
            }

            ReportPage.DETAILS -> ReportDetailScreen(
                reportId = selectedReportId,
                onBack = ::goBack,
                reportViewModel = reportViewModel
            )

            ReportPage.MANAGE -> AdminReportScreen(
                reportViewModel = reportViewModel,
                onBack = ::goBack
            )
        }
    }
}
