package com.example.britstolconnect.features.report.ui

import android.graphics.BitmapFactory
import android.net.Uri

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll

import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember

import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

import androidx.lifecycle.viewmodel.compose.viewModel

import com.example.britstolconnect.features.report.model.ProblemReport
import com.example.britstolconnect.features.report.viewmodel.ReportViewModel

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ReportDetailScreen(
    reportId: Long,
    onBack: () -> Unit,
    reportViewModel: ReportViewModel = viewModel()
) {
    val context = LocalContext.current

    val report by remember(reportId, reportViewModel) {
        reportViewModel.getReportById(reportId)
    }.collectAsState(initial = null)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {

        // Screen heading
        Text(
            text = "Report Details",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary
        )

        Text(
            text = "View the information saved with this report.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedButton(
            onClick = onBack,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Back to My Reports")
        }

        if (report == null) {

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Text(
                    text = "Loading report or report not found.",
                    modifier = Modifier.padding(20.dp),
                    style = MaterialTheme.typography.bodyLarge
                )
            }

        } else {

            val currentReport: ProblemReport = report!!

            // Report reference
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "REPORT REFERENCE",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Text(
                        text = "BR-${currentReport.id}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary
                    )

                    ReportStatusLabel(
                        status = currentReport.status
                    )
                }
            }

            // Problem category
            DetailSection(title = "Problem Category") {
                Text(
                    text = currentReport.category,
                    style = MaterialTheme.typography.bodyLarge
                )
            }

            // Problem description
            DetailSection(title = "Problem Description") {
                Text(
                    text = currentReport.description,
                    style = MaterialTheme.typography.bodyLarge
                )
            }

            // Photo evidence
            DetailSection(title = "Photo Evidence") {

                val bitmap = remember(currentReport.imagePath) {
                    currentReport.imagePath?.let { path ->
                        try {
                            val uri = Uri.parse(path)

                            if (uri.scheme == "content") {
                                context.contentResolver
                                    .openInputStream(uri)
                                    ?.use { stream ->
                                        BitmapFactory.decodeStream(stream)
                                    }
                            } else if (uri.scheme == "file") {
                                BitmapFactory.decodeFile(uri.path)
                            } else {
                                BitmapFactory.decodeFile(path)
                            }
                        } catch (e: Exception) {
                            null
                        }
                    }
                }

                if (bitmap != null) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = "Photo evidence for report BR-${currentReport.id}",
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 320.dp),
                            contentScale = ContentScale.Fit
                        )
                    }
                } else {
                    Text(
                        text = if (currentReport.imagePath == null) {
                            "No photo was attached to this report."
                        } else {
                            "The saved photo could not be loaded."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Problem location
            DetailSection(title = "Problem Location") {
                Text(
                    text = currentReport.location,
                    style = MaterialTheme.typography.bodyLarge
                )
            }

            // Report status
            DetailSection(title = "Report Status") {
                Text(
                    text = currentReport.status,
                    style = MaterialTheme.typography.bodyLarge
                )

                Text(
                    text = "This is the status currently saved in the app.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Submission date
            val formattedDate = remember(currentReport.createdAt) {
                SimpleDateFormat(
                    "dd MMMM yyyy, HH:mm",
                    Locale.getDefault()
                ).format(Date(currentReport.createdAt))
            }

            DetailSection(title = "Date Submitted") {
                Text(
                    text = formattedDate,
                    style = MaterialTheme.typography.bodyLarge
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = onBack,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Return to My Reports")
            }
        }
    }
}

@Composable
private fun DetailSection(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 1.dp
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant
            )

            content()
        }
    }
}

@Composable
private fun ReportStatusLabel(status: String) {
    val normalizedStatus = status.trim().lowercase()

    val statusColor = when (normalizedStatus) {
        "resolved", "completed" ->
            MaterialTheme.colorScheme.tertiary

        "in progress", "in_progress" ->
            MaterialTheme.colorScheme.primary

        "submitted", "pending" ->
            MaterialTheme.colorScheme.secondary

        else ->
            MaterialTheme.colorScheme.outline
    }

    Surface(
        shape = RoundedCornerShape(50),
        color = statusColor.copy(alpha = 0.12f)
    ) {
        Box(
            modifier = Modifier.padding(
                horizontal = 12.dp,
                vertical = 7.dp
            ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = status,
                style = MaterialTheme.typography.labelLarge,
                color = statusColor
            )
        }
    }
}
