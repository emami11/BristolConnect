package com.example.britstolconnect.features.report.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.britstolconnect.features.report.model.ProblemReport
import com.example.britstolconnect.features.report.model.ReportStatus
import com.example.britstolconnect.features.report.model.filterReports

@Composable
fun ReportHistoryScreen(
    reports: List<ProblemReport>,
    onBack: () -> Unit,
    onReportClick: (Long) -> Unit,
    onCreateReport: () -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    var status by rememberSaveable { mutableStateOf<ReportStatus?>(null) }
    val visibleReports = filterReports(reports, query, status)

    Scaffold(
        topBar = { ReportTopBar(title = "My Reports", onBack = onBack) },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = onCreateReport) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Text("New report", modifier = Modifier.padding(start = 8.dp))
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) {
            if (reports.isEmpty()) {
                EmptyMessage(
                    icon = Icons.AutoMirrored.Filled.List,
                    title = "No reports yet",
                    message = "Tap New report to tell us about a problem in your area."
                )
                return@Column
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                placeholder = { Text("Search reports") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = ControlShape
            )

            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = status == null,
                    onClick = { status = null },
                    label = { Text("All") }
                )
                ReportStatus.entries.forEach { option ->
                    FilterChip(
                        selected = status == option,
                        onClick = { status = if (status == option) null else option },
                        label = { Text(option.label) }
                    )
                }
            }

            if (visibleReports.isEmpty()) {
                EmptyMessage(
                    icon = Icons.Filled.Search,
                    title = "No matching reports",
                    message = "Try a different search or status."
                ) {
                    TextButton(
                        onClick = {
                            query = ""
                            status = null
                        }
                    ) {
                        Text("Clear filters")
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    // Extra space at the bottom so the button never covers the last report.
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(visibleReports, key = { it.id }) { report ->
                        ReportCard(report, onClick = { onReportClick(report.id) })
                    }
                }
            }
        }
    }
}
