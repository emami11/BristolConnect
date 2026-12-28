
package com.example.britstolconnect.features.report.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.britstolconnect.features.report.model.ProblemReport
import com.example.britstolconnect.features.report.viewmodel.ReportViewModel

private val reportStatuses = listOf(
    "Submitted",
    "In Progress",
    "Resolved"
)

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun AdminReportScreen(
    reportViewModel: ReportViewModel,
    onBack: () -> Unit
) {
    val reports by reportViewModel.allReports.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Admin Report Management") },
                navigationIcon = {
                    OutlinedButton(
                        onClick = onBack,
                        modifier = Modifier.padding(start = 8.dp)
                    ) {
                        Text("Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            Text(
                text = "Manage submitted reports",
                style = MaterialTheme.typography.titleMedium
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text("Total reports: ${reports.size}")

            Spacer(modifier = Modifier.height(16.dp))

            if (reports.isEmpty()) {
                Text("There are no reports to manage yet.")
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(
                        items = reports,
                        key = { report -> report.id }
                    ) { report ->
                        AdminReportCard(
                            report = report,
                            onStatusChange = { newStatus ->
                                reportViewModel.updateStatus(
                                    report.id,
                                    newStatus
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminReportCard(
    report: ProblemReport,
    onStatusChange: (String) -> Unit
) {
    var menuExpanded by remember(report.id) {
        mutableStateOf(false)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 3.dp
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Report #${report.id}",
                style = MaterialTheme.typography.titleMedium
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text("Category: ${report.category}")

            Spacer(modifier = Modifier.height(4.dp))

            Text("Description: ${report.description}")

            Spacer(modifier = Modifier.height(4.dp))

            Text("Location: ${report.location}")

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Current status: ${report.status}",
                style = MaterialTheme.typography.bodyLarge
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start
            ) {
                Button(
                    onClick = { menuExpanded = true }
                ) {
                    Text("Change Status")
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = {
                        menuExpanded = false
                    }
                ) {
                    reportStatuses.forEach { status ->
                        DropdownMenuItem(
                            text = { Text(status) },
                            onClick = {
                                menuExpanded = false

                                if (status != report.status) {
                                    onStatusChange(status)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

