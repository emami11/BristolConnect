package com.example.britstolconnect.features.report.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.britstolconnect.features.report.model.ProblemReport

@Composable
fun ReportHomeScreen(
    reports: List<ProblemReport>,
    onBack: () -> Unit,
    onNewReport: () -> Unit,
    onViewAll: () -> Unit,
    onReportClick: (Long) -> Unit,
    onManageReports: () -> Unit
) {
    Scaffold(
        topBar = {
            ReportTopBar(
                title = "Community Reports",
                onBack = onBack,
                actions = { MoreMenu(onManageReports) }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { NewReportHero(onNewReport) }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionTitle("Recent reports", modifier = Modifier.weight(1f))
                    if (reports.isNotEmpty()) {
                        TextButton(onClick = onViewAll) { Text("See all (${reports.size})") }
                    }
                }
            }

            if (reports.isEmpty()) {
                item {
                    SectionCard {
                        EmptyMessage(
                            icon = Icons.AutoMirrored.Filled.List,
                            title = "No reports yet",
                            message = "Reports you make will appear here so you can follow their progress."
                        )
                    }
                }
            } else {
                items(reports.take(3), key = { it.id }) { report ->
                    ReportCard(report, onClick = { onReportClick(report.id) })
                }
            }

            item {
                Text(
                    text = "If someone is in immediate danger, call 999.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

/** Labelled "demo" because there is no login: a real version would be for council staff only. */
@Composable
private fun MoreMenu(onManageReports: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.Filled.MoreVert, contentDescription = "More options")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text("Manage reports (demo)") },
                onClick = {
                    expanded = false
                    onManageReports()
                }
            )
        }
    }
}

@Composable
private fun NewReportHero(onNewReport: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = CardShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        )
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Spotted a problem?", style = MaterialTheme.typography.headlineSmall)
            Text(
                text = "Report potholes, litter, broken streetlights and graffiti in your area.",
                style = MaterialTheme.typography.bodyLarge
            )
            Button(
                onClick = onNewReport,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .heightIn(min = 52.dp),
                shape = ControlShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Report a problem")
            }
        }
    }
}
