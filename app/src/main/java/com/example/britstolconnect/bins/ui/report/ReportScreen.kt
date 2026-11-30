package com.example.britstolconnect.bins.ui.report

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.britstolconnect.bins.data.BinType
import com.example.britstolconnect.bins.data.local.MissedReport
import com.example.britstolconnect.bins.reports.GeoPoint
import com.example.britstolconnect.bins.reports.PhotoStore
import com.example.britstolconnect.bins.reports.ReportEligibility
import com.example.britstolconnect.bins.reports.describeDistance
import com.example.britstolconnect.bins.reports.formatTimeLeft
import com.example.britstolconnect.bins.ui.BinBadge
import com.example.britstolconnect.bins.ui.theme.BristolBinsTheme
import java.io.File
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val COUNCIL_MISSED_BIN_URL =
    "https://www.bristol.gov.uk/residents/bins-and-recycling/missed-bin-or-recycling-collection"
private const val STREETS_NOT_COLLECTED_URL = "https://bristolwastecompany.co.uk/household/collections/"

private val dayFormatter = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.UK)   // Thursday 12 November
private val closesFormatter = DateTimeFormatter.ofPattern("EEEE h a", Locale.UK)   // Friday 5 pm
private val shortDateFormatter = DateTimeFormatter.ofPattern("d MMM", Locale.UK)   // 12 Nov
private val reportedAtFormatter = DateTimeFormatter.ofPattern("d MMM, h:mm a", Locale.UK)

@Composable
fun ReportRoute(
    onBack: (() -> Unit)? = null,
    viewModel: ReportViewModel = viewModel(factory = ReportViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Remember where the camera should save, even if Android rebuilds the screen while the camera is open.
    var pendingPhotoPath by rememberSaveable { mutableStateOf<String?>(null) }

    val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        val path = pendingPhotoPath ?: return@rememberLauncherForActivityResult
        if (saved) viewModel.onPhotoTaken(path) else File(path).delete() // cancelled: don't keep an empty file
        pendingPhotoPath = null
    }

    val locationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        if (results.values.any { it }) viewModel.attachLocation() else viewModel.onLocationPermissionDenied()
    }

    ReportScreen(
        uiState = uiState,
        onBack = onBack,
        onBinToggled = viewModel::onBinToggled,
        onNotesChanged = viewModel::onNotesChanged,
        onTakePhoto = {
            val file = PhotoStore.newPhotoFile(context)
            pendingPhotoPath = file.absolutePath
            takePicture.launch(PhotoStore.contentUriFor(context, file))
        },
        onRemovePhoto = viewModel::onPhotoRemoved,
        onAttachLocation = {
            // Android shows "Allow location?" the first time; afterwards this goes straight through.
            locationPermission.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        },
        onRemoveLocation = viewModel::removeLocation,
        onSubmit = viewModel::submit
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportScreen(
    uiState: ReportUiState,
    onBack: (() -> Unit)?,
    onBinToggled: (BinType) -> Unit,
    onNotesChanged: (String) -> Unit,
    onTakePhoto: () -> Unit,
    onRemovePhoto: () -> Unit,
    onAttachLocation: () -> Unit,
    onRemoveLocation: () -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uriHandler = LocalUriHandler.current

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("Report a missed bin") },
                navigationIcon = {
                    // As a bottom tab there's nowhere to go "back" to, so the arrow only shows when given one.
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (uiState.isLoading) {
            Box(Modifier.padding(innerPadding).fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize()
                    .wrapContentWidth(Alignment.CenterHorizontally)
                    .widthIn(max = 640.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    EligibilityCard(
                        eligibility = uiState.eligibility,
                        now = uiState.now,
                        needsSetup = uiState.needsSetup
                    )
                }

                if (uiState.form.justSubmitted.isNotEmpty()) {
                    item {
                        SubmittedCard(
                            references = uiState.form.justSubmitted,
                            onOpenCouncilForm = { uriHandler.openUri(COUNCIL_MISSED_BIN_URL) }
                        )
                    }
                }

                val open = uiState.eligibility as? ReportEligibility.Open
                if (open != null) {
                    item {
                        BinChooser(
                            bins = open.bins,
                            selected = uiState.form.selectedBins,
                            alreadyReported = uiState.alreadyReported,
                            onBinToggled = onBinToggled
                        )
                    }
                    item {
                        EvidenceSection(
                            uiState = uiState,
                            onTakePhoto = onTakePhoto,
                            onRemovePhoto = onRemovePhoto,
                            onAttachLocation = onAttachLocation,
                            onRemoveLocation = onRemoveLocation
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = uiState.form.notes,
                            onValueChange = onNotesChanged,
                            label = { Text("Anything the crew should know? (optional)") },
                            placeholder = { Text("e.g. Bin was out by 6am at the front gate") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        TextButton(onClick = { uriHandler.openUri(STREETS_NOT_COLLECTED_URL) }) {
                            Text("First, check Bristol Waste's 'streets not collected' list")
                        }
                    }
                    item {
                        Button(
                            onClick = onSubmit,
                            enabled = uiState.canSubmit,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (uiState.form.isSubmitting) "Saving…" else "Report missed collection")
                        }
                    }
                }

                if (uiState.history.isNotEmpty()) {
                    item {
                        Text(
                            text = "Your reports",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                    items(uiState.history, key = { it.id }) { report ->
                        ReportHistoryRow(report)
                    }
                }
            }
        }
    }
}

@Composable
private fun EligibilityCard(eligibility: ReportEligibility, now: LocalDateTime, needsSetup: Boolean) {
    val isOpen = eligibility is ReportEligibility.Open
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = if (isOpen) {
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer
            )
        } else {
            CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        }
    ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val (title, body) = when {
                needsSetup -> "Set up your bin days first" to
                    "Go back and tap the settings icon, so we know when your bins are collected."

                eligibility is ReportEligibility.Open -> "Reporting is open for your ${eligibility.collectionDate.format(dayFormatter)} collection" to
                    "Closes in ${formatTimeLeft(Duration.between(now, eligibility.closesAt))} " +
                    "(${eligibility.closesAt.format(closesFormatter)})."

                eligibility is ReportEligibility.NotYet -> "Reporting opens at 5pm on ${eligibility.opensAt.format(dayFormatter)}" to
                    "Crews have until the end of collection day, so Bristol City Council asks residents to wait until 5pm before reporting."

                else -> "No collections found" to "We couldn't find any collections for your address."
            }
            Text(text = title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(text = body, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BinChooser(
    bins: List<BinType>,
    selected: Set<BinType>,
    alreadyReported: Set<BinType>,
    onBinToggled: (BinType) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Which bins weren't collected?", style = MaterialTheme.typography.titleMedium)
        Text(
            text = "We'll make a separate report for each – the council needs them that way.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            bins.forEach { bin ->
                val reported = bin in alreadyReported
                FilterChip(
                    selected = bin in selected || reported,
                    enabled = !reported,
                    onClick = { onBinToggled(bin) },
                    label = { Text(if (reported) "${bin.displayName} (reported)" else bin.displayName) },
                    leadingIcon = { BinBadge(bin, size = 18.dp) }
                )
            }
        }
    }
}

/** Optional photo and GPS evidence. */
@Composable
private fun EvidenceSection(
    uiState: ReportUiState,
    onTakePhoto: () -> Unit,
    onRemovePhoto: () -> Unit,
    onAttachLocation: () -> Unit,
    onRemoveLocation: () -> Unit
) {
    val form = uiState.form
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Add evidence (optional)", style = MaterialTheme.typography.titleMedium)

        // ---- Photo ----
        if (form.photoPath == null) {
            OutlinedButton(onClick = onTakePhoto, modifier = Modifier.fillMaxWidth()) {
                Text("Take a photo of the bin")
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PhotoThumbnail(
                    path = form.photoPath,
                    contentDescription = "Photo of the bin that wasn't collected",
                    modifier = Modifier
                        .size(96.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("Photo attached ✓", style = MaterialTheme.typography.titleSmall)
                    Row {
                        TextButton(onClick = onTakePhoto) { Text("Retake") }
                        TextButton(onClick = onRemovePhoto) { Text("Remove") }
                    }
                }
            }
        }

        // ---- Location ----
        when {
            form.isLocating -> Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(10.dp))
                Text("Finding your location…")
            }
            form.location != null -> Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Location attached ✓", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = uiState.distanceFromHomeMetres?.let { describeDistance(it) }
                            ?: "%.5f, %.5f".format(form.location.latitude, form.location.longitude),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                TextButton(onClick = onRemoveLocation) { Text("Remove") }
            }
            else -> OutlinedButton(onClick = onAttachLocation, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Attach my location")
            }
        }
        form.locationMessage?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
private fun SubmittedCard(references: List<String>, onOpenCouncilForm: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Report saved ✓", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("Reference: ${references.joinToString(", ")}", style = MaterialTheme.typography.bodyMedium)
            Text(
                text = "This pilot keeps reports on your phone. To send it to the council officially, " +
                    "use their online form – your reference helps you match them up.",
                style = MaterialTheme.typography.bodySmall
            )
            OutlinedButton(onClick = onOpenCouncilForm) {
                Text("Open the council's missed bin form")
            }
        }
    }
}

@Composable
private fun ReportHistoryRow(report: MissedReport) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            val photo = report.photoUri
            if (photo != null) {
                PhotoThumbnail(
                    path = photo,
                    contentDescription = "Photo attached to ${report.reference}",
                    modifier = Modifier.size(56.dp).clip(RoundedCornerShape(10.dp))
                )
            } else {
                BinBadge(report.binType, size = 40.dp)
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(report.reference, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "${report.binType.displayName} · collection ${report.collectionDate.format(shortDateFormatter)}",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "Reported ${report.reportedAt.format(reportedAtFormatter)}" +
                        if (report.latitude != null) " · 📍 location attached" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (report.notes.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text("“${report.notes}”", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

// ---------- Previews ----------

private val previewThursday = LocalDate.of(2026, 11, 12)

@Composable
private fun PreviewReport(uiState: ReportUiState) {
    BristolBinsTheme {
        ReportScreen(
            uiState = uiState, onBack = {}, onBinToggled = {}, onNotesChanged = {},
            onTakePhoto = {}, onRemovePhoto = {}, onAttachLocation = {}, onRemoveLocation = {}, onSubmit = {}
        )
    }
}

@Preview(showBackground = true, name = "Before 5pm")
@Composable
private fun NotYetPreview() = PreviewReport(
    ReportUiState(
        isLoading = false,
        eligibility = ReportEligibility.NotYet(previewThursday, previewThursday.atTime(17, 0)),
        now = previewThursday.atTime(11, 0)
    )
)

@Preview(showBackground = true, name = "Open, location attached", heightDp = 1000)
@Composable
private fun OpenPreview() = PreviewReport(
    ReportUiState(
        isLoading = false,
        eligibility = ReportEligibility.Open(
            collectionDate = previewThursday,
            bins = listOf(BinType.RUBBISH, BinType.RECYCLING, BinType.FOOD),
            closesAt = previewThursday.plusDays(1).atTime(17, 0)
        ),
        now = previewThursday.atTime(18, 48),
        home = GeoPoint(51.452605, -2.60207),
        alreadyReported = setOf(BinType.FOOD),
        form = ReportForm(
            selectedBins = setOf(BinType.RUBBISH),
            location = GeoPoint(51.45285, -2.60190)
        ),
        history = listOf(
            MissedReport(
                id = 1, reference = "BB-261112-FOO", binType = BinType.FOOD,
                collectionDate = previewThursday, reportedAt = previewThursday.atTime(17, 20),
                postcode = "BS1 5TR", notes = "Caddy was at the kerb from 6am"
            )
        )
    )
)
