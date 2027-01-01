package com.example.britstolconnect.features.report.ui

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.britstolconnect.features.report.model.ProblemReport
import com.example.britstolconnect.features.report.model.ReportCategory
import com.example.britstolconnect.features.report.model.ReportStatus
import com.example.britstolconnect.features.report.model.displayLocation
import com.example.britstolconnect.features.report.model.reportReference
import com.example.britstolconnect.features.report.viewmodel.ReportViewModel
import kotlinx.coroutines.flow.map

/** Lets the screen tell "still loading" apart from "this report doesn't exist". */
private data class DetailState(val isLoading: Boolean, val report: ProblemReport?)

@Composable
fun ReportDetailScreen(
    reportId: Long,
    onBack: () -> Unit,
    reportViewModel: ReportViewModel
) {
    val state by remember(reportId, reportViewModel) {
        reportViewModel.observeReport(reportId).map { DetailState(isLoading = false, report = it) }
    }.collectAsState(initial = DetailState(isLoading = true, report = null))

    Scaffold(
        topBar = { ReportTopBar(title = reportReference(reportId), onBack = onBack) }
    ) { innerPadding ->
        val report = state.report
        when {
            state.isLoading -> Box(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }

            report == null -> EmptyMessage(
                icon = Icons.Filled.Search,
                title = "Report not found",
                message = "It may have been removed from this device.",
                modifier = Modifier.padding(innerPadding)
            )

            else -> ReportDetails(report, Modifier.padding(innerPadding))
        }
    }
}

@Composable
private fun ReportDetails(report: ProblemReport, modifier: Modifier = Modifier) {
    val category = ReportCategory.fromLabel(report.category)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (report.imagePath != null) {
            ReportPhoto(
                uri = Uri.parse(report.imagePath),
                description = "Photo of the reported problem",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(CardShape)
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(category.icon, size = 52.dp)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(category.label, style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = "Reported ${formatDate(report.createdAt, "d MMMM yyyy, HH:mm")}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        SectionCard(spacing = 0.dp) {
            SectionTitle("Progress", modifier = Modifier.padding(bottom = 12.dp))
            StatusTimeline(ReportStatus.fromLabel(report.status))
        }

        SectionCard {
            LabelledText("Description", report.description)
            HorizontalDivider()
            LabelledText("Location", displayLocation(report.location))
            if (report.imagePath == null) {
                HorizontalDivider()
                LabelledText("Photo", "No photo added")
            }
        }
    }
}

/** Submitted, In Progress, Resolved, with the stages reached so far filled in. */
@Composable
private fun StatusTimeline(current: ReportStatus) {
    val colors = MaterialTheme.colorScheme

    ReportStatus.entries.forEach { stage ->
        val reached = stage <= current
        Row(modifier = Modifier.padding(vertical = 6.dp)) {
            IconBadge(
                icon = stage.icon,
                size = 36.dp,
                container = if (reached) colors.primary else colors.surfaceContainerHigh,
                tint = if (reached) colors.onPrimary else colors.onSurfaceVariant
            )
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = stage.label,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (reached) colors.onSurface else colors.onSurfaceVariant
                )
                Text(
                    text = when {
                        stage == current -> stage.explanation
                        reached -> "Done"
                        else -> "Not yet"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
            }
        }
    }
}
