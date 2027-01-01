package com.example.britstolconnect.features.report.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.britstolconnect.features.report.model.ProblemReport
import com.example.britstolconnect.features.report.model.ReportCategory
import com.example.britstolconnect.features.report.model.ReportStatus
import com.example.britstolconnect.features.report.model.reportReference
import com.example.britstolconnect.features.report.viewmodel.ReportViewModel

@Composable
fun AdminReportScreen(
    reportViewModel: ReportViewModel,
    onBack: () -> Unit
) {
    val reports by reportViewModel.allReports.collectAsState()

    Scaffold(
        topBar = { ReportTopBar(title = "Manage reports", onBack = onBack) }
    ) { innerPadding ->
        if (reports.isEmpty()) {
            EmptyMessage(
                icon = Icons.AutoMirrored.Filled.List,
                title = "Nothing to manage",
                message = "New reports will appear here.",
                modifier = Modifier.padding(innerPadding)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(reports, key = { it.id }) { report ->
                    AdminReportCard(
                        report = report,
                        onStatusChange = { reportViewModel.updateStatus(report.id, it.label) }
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminReportCard(report: ProblemReport, onStatusChange: (ReportStatus) -> Unit) {
    val category = ReportCategory.fromLabel(report.category)
    val current = ReportStatus.fromLabel(report.status)

    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(category.icon)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(category.label, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "${reportReference(report.id)} · ${formatDate(report.createdAt)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Text(report.description, style = MaterialTheme.typography.bodyMedium)
        LocationLine(report.location)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ReportStatus.entries.forEach { status ->
                FilterChip(
                    selected = status == current,
                    onClick = { if (status != current) onStatusChange(status) },
                    label = { Text(status.label) }
                )
            }
        }
    }
}
