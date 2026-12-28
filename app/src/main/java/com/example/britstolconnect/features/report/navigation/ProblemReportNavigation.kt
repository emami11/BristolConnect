package com.example.britstolconnect.features.report.navigation

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

import com.example.britstolconnect.features.report.ui.ReportScreen
import com.example.britstolconnect.features.report.ui.ReportReviewScreen
import com.example.britstolconnect.features.report.ui.ReportHistoryScreen
import com.example.britstolconnect.features.report.ui.ReportDetailScreen
import com.example.britstolconnect.features.report.viewmodel.ReportViewModel

private enum class ReportPage {
    HOME,
    FORM,
    REVIEW,
    SUCCESS,
    HISTORY,
    DETAILS
}

@Composable
fun ProblemReportNavigation(
    onExit: () -> Unit = {},
    reportViewModel: ReportViewModel = viewModel()
) {
    var currentPage by remember {
        mutableStateOf(ReportPage.HOME)
    }

    var category by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var imageUri by remember { mutableStateOf<Uri?>(null) }
    var location by remember { mutableStateOf("") }

    var selectedReportId by remember { mutableStateOf<Long?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }
    var submissionError by remember { mutableStateOf<String?>(null) }

    val reports by reportViewModel.allReports.collectAsState()

    when (currentPage) {

        ReportPage.HOME -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Community Reports",
                    style = MaterialTheme.typography.headlineMedium
                )

                Text(
                    text = "Report local problems and view your saved reports."
                )

                Button(
                    onClick = {
                        submissionError = null
                        currentPage = ReportPage.FORM
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Report a Problem")
                }

                OutlinedButton(
                    onClick = {
                        currentPage = ReportPage.HISTORY
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("My Reports")
                }

                OutlinedButton(
                    onClick = onExit,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Back")
                }
            }
        }

        ReportPage.FORM -> {
            ReportScreen(
                onContinue = { selectedCategory, enteredDescription, selectedImage, enteredLocation ->
                    category = selectedCategory
                    description = enteredDescription
                    imageUri = selectedImage
                    location = enteredLocation
                    submissionError = null
                    currentPage = ReportPage.REVIEW
                },
                onCancel = {
                    currentPage = ReportPage.HOME
                }
            )
        }

        ReportPage.REVIEW -> {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                ReportReviewScreen(
                    category = category,
                    description = description,
                    imageUri = imageUri,
                    location = location,
                    onBack = {
                        submissionError = null
                        currentPage = ReportPage.FORM
                    },
                    onSubmit = {
                        if (!isSubmitting) {
                            isSubmitting = true
                            submissionError = null

                            reportViewModel.submitReport(
                                category = category,
                                description = description,
                                imagePath = imageUri?.toString(),
                                location = location,
                                onSuccess = {
                                    isSubmitting = false
                                    currentPage = ReportPage.SUCCESS
                                },
                                onError = { error ->
                                    isSubmitting = false
                                    submissionError = error.message
                                        ?: "Unable to submit your report."
                                }
                            )
                        }
                    }
                )

                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.padding(16.dp)
                    )
                    Text(
                        text = "Submitting report...",
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }

                submissionError?.let { error ->
                    Text(
                        text = error,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }

        ReportPage.SUCCESS -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Report Submitted Successfully!",
                    style = MaterialTheme.typography.headlineMedium
                )

                Text("Your report has been saved on this device.")

                Button(
                    onClick = {
                        category = ""
                        description = ""
                        imageUri = null
                        location = ""
                        currentPage = ReportPage.HOME
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Return Home")
                }

                OutlinedButton(
                    onClick = {
                        currentPage = ReportPage.HISTORY
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("View My Reports")
                }
            }
        }

        ReportPage.HISTORY -> {
            ReportHistoryScreen(
                onReportClick = { reportId ->
                    selectedReportId = reportId
                    currentPage = ReportPage.DETAILS
                },
                onCreateReport = {
                    submissionError = null
                    currentPage = ReportPage.FORM
                },
                reportViewModel = reportViewModel
            )
        }

        ReportPage.DETAILS -> {
            val reportId = selectedReportId

            if (reportId != null) {
                ReportDetailScreen(
                    reportId = reportId,
                    onBack = {
                        currentPage = ReportPage.HISTORY
                    },
                    reportViewModel = reportViewModel
                )
            } else {
                Column(
                    modifier = Modifier.padding(24.dp)
                ) {
                    Text("No report selected.")

                    Spacer(modifier = Modifier.height(8.dp))

                    Button(
                        onClick = {
                            currentPage = ReportPage.HISTORY
                        }
                    ) {
                        Text("Back to My Reports")
                    }
                }
            }
        }
    }
}
