package com.example.britstolconnect.features.report.ui

import android.Manifest
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.britstolconnect.bins.reminders.hasNotificationPermission
import com.example.britstolconnect.features.report.model.ReportCategory
import com.example.britstolconnect.features.report.model.displayLocation
import com.example.britstolconnect.features.report.model.reportReference

@Composable
fun ReportReviewScreen(
    category: String,
    description: String,
    imageUri: Uri?,
    location: String,
    isSubmitting: Boolean,
    error: String?,
    onBack: () -> Unit,
    onSubmit: () -> Unit
) {
    Scaffold(
        topBar = {
            ReportTopBar(
                title = "Check your report",
                onBack = onBack,
                actions = {
                    TextButton(onClick = onBack, enabled = !isSubmitting) { Text("Edit") }
                }
            )
        },
        bottomBar = {
            BottomActionBar {
                if (error != null) ErrorText(error)
                Button(
                    onClick = onSubmit,
                    enabled = !isSubmitting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp),
                    shape = ControlShape
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Submitting…")
                    } else {
                        Text("Submit report")
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            StepIndicator(step = 2)

            SectionCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(ReportCategory.fromLabel(category).icon)
                    Spacer(Modifier.width(12.dp))
                    LabelledText("Problem", category)
                }
                HorizontalDivider()
                LabelledText("Description", description)
                HorizontalDivider()
                LabelledText("Location", displayLocation(location))
                HorizontalDivider()
                if (imageUri == null) {
                    LabelledText("Photo", "No photo added")
                } else {
                    LabelledText("Photo", null)
                    ReportPhoto(
                        uri = imageUri,
                        description = "Your photo of the problem",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .clip(ControlShape)
                    )
                }
            }
        }
    }
}

@Composable
fun LabelledText(label: String, value: String?) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (value != null) Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
fun ReportSuccessScreen(reportId: Long, onViewReport: () -> Unit, onDone: () -> Unit) {
    Scaffold(
        bottomBar = {
            BottomActionBar {
                Button(
                    onClick = onViewReport,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp),
                    shape = ControlShape
                ) {
                    Text("View this report")
                }
                OutlinedButton(
                    onClick = onDone,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp),
                    shape = ControlShape
                ) {
                    Text("Done")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            IconBadge(Icons.Filled.CheckCircle, size = 96.dp)
            Text(
                text = "Thanks for your report",
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center
            )
            Text(
                text = "It's saved on this device. You can follow its progress in My Reports.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            SectionCard {
                LabelledText("Your reference", null)
                Text(
                    text = reportReference(reportId),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            UpdatesPrompt()
        }
    }
}

/** Offers notifications, but only on phones that need to ask and haven't been asked yet. */
@Composable
private fun UpdatesPrompt() {
    val context = LocalContext.current
    var allowed by remember { mutableStateOf(hasNotificationPermission(context)) }
    var refused by rememberSaveable { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        allowed = granted
        refused = !granted
    }

    when {
        allowed -> Unit
        refused -> Text(
            text = "Notifications are off. You can turn them on in your phone's settings.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> TextButton(
            onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
        ) {
            Icon(Icons.Filled.Notifications, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Notify me when the status changes")
        }
    }
}
