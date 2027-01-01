package com.example.britstolconnect.features.report.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.CancellationSignal
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.britstolconnect.features.report.data.findAddress
import com.example.britstolconnect.features.report.model.Coordinates
import com.example.britstolconnect.features.report.model.FormErrors
import com.example.britstolconnect.features.report.model.MAX_DESCRIPTION_LENGTH
import com.example.britstolconnect.features.report.model.ReportCategory
import com.example.britstolconnect.features.report.model.displayLocation
import com.example.britstolconnect.features.report.model.validateReport
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun ReportScreen(
    onContinue: (
        category: String,
        description: String,
        imageUri: Uri?,
        location: String,
        coordinates: Coordinates?
    ) -> Unit,
    onCancel: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // ------------------------------------------
    // Form state
    // ------------------------------------------

    var selectedCategory by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var showErrors by rememberSaveable { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }

    // Photo
    var selectedImageUriString by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingCameraUriString by rememberSaveable { mutableStateOf<String?>(null) }
    var photoError by remember { mutableStateOf<String?>(null) }

    // Location
    var useManualLocation by rememberSaveable { mutableStateOf(false) }
    var manualLocation by rememberSaveable { mutableStateOf("") }
    var coordinates by rememberSaveable { mutableStateOf<Coordinates?>(null) }
    var address by rememberSaveable { mutableStateOf<String?>(null) }
    var showMap by rememberSaveable { mutableStateOf(false) }
    var locationError by remember { mutableStateOf<String?>(null) }
    var locationLoading by remember { mutableStateOf(false) }

    val locationManager = remember(context) {
        context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    }

    // Prevent an old GPS callback replacing a newer manual selection.
    var locationRequestId by remember { mutableIntStateOf(0) }

    // Without internet there is no address, so fall back to the numbers.
    // The app looks the address up again later.
    val enteredLocation = when {
        useManualLocation -> manualLocation.trim()
        else -> address ?: coordinates?.let { "${it.latitude}, ${it.longitude}" }.orEmpty()
    }
    val currentErrors = validateReport(selectedCategory, description, enteredLocation)
    val errors = if (showErrors) currentErrors else FormErrors()

    // Look up the street address whenever a new spot is chosen.
    LaunchedEffect(coordinates) {
        val spot = coordinates
        if (spot != null && address == null) address = findAddress(context, spot)
    }

    // ------------------------------------------
    // Photo pickers
    // ------------------------------------------

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedImageUriString = uri.toString()
            photoError = null
        }
    }

    // If the user backs out of the camera we simply keep whatever photo was there before.
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && pendingCameraUriString != null) {
            selectedImageUriString = pendingCameraUriString
            photoError = null
        }
        pendingCameraUriString = null
    }

    fun takePhoto() {
        try {
            val uri = newCameraPhotoUri(context)
            pendingCameraUriString = uri.toString()
            photoError = null
            cameraLauncher.launch(uri)
        } catch (_: Exception) {
            pendingCameraUriString = null
            photoError = "The camera couldn't be opened. Try choosing a photo instead."
        }
    }

    // ------------------------------------------
    // GPS location function
    // ------------------------------------------

    @SuppressLint("MissingPermission")
    fun getCurrentLocation() {
        val fineGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val coarseGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!fineGranted && !coarseGranted) {
            locationError = "Location permission is required."
            return
        }

        val requestId = ++locationRequestId
        locationLoading = true
        locationError = null

        try {
            val provider = when {
                fineGranted &&
                        locationManager.isProviderEnabled(
                            LocationManager.GPS_PROVIDER
                        ) -> LocationManager.GPS_PROVIDER

                locationManager.isProviderEnabled(
                    LocationManager.NETWORK_PROVIDER
                ) -> LocationManager.NETWORK_PROVIDER

                else -> null
            }

            if (provider == null) {
                locationLoading = false
                locationError =
                    "Location is unavailable. Enter it manually."
                return
            }

            fun handleLocation(location: Location?) {
                if (requestId != locationRequestId) return

                locationLoading = false

                if (location != null) {
                    address = null
                    coordinates = Coordinates(location.latitude, location.longitude)
                    useManualLocation = false
                    locationError = null
                } else {
                    locationError =
                        "Unable to detect location. Enter it manually."
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                locationManager.getCurrentLocation(
                    provider,
                    CancellationSignal(),
                    ContextCompat.getMainExecutor(context)
                ) { location ->
                    handleLocation(location)
                }
            } else {
                val location =
                    locationManager.getLastKnownLocation(provider)

                handleLocation(location)
            }
        } catch (_: SecurityException) {
            if (requestId == locationRequestId) {
                locationLoading = false
                locationError = "Location permission was denied."
            }
        } catch (_: Exception) {
            if (requestId == locationRequestId) {
                locationLoading = false
                locationError = "Unable to retrieve location."
            }
        }
    }

    // ------------------------------------------
    // Location permission launcher
    // ------------------------------------------

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions.values.any { it }) {
            getCurrentLocation()
        } else {
            locationError =
                "Location permission denied. Enter it manually."
        }
    }

    fun detectLocation() {
        useManualLocation = false
        val granted = listOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ).any {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }
        if (granted) {
            getCurrentLocation()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    fun enterLocationManually() {
        locationRequestId++
        locationLoading = false
        locationError = null
        coordinates = null
        address = null
        useManualLocation = true
    }

    fun pickOnMap(spot: Coordinates) {
        locationRequestId++
        locationLoading = false
        locationError = null
        useManualLocation = false
        address = null
        coordinates = spot
        showMap = false
    }

    // ------------------------------------------
    // Leaving the form
    // ------------------------------------------

    fun continueToReview() {
        showErrors = true
        if (!currentErrors.isEmpty || isSaving) return

        isSaving = true
        scope.launch {
            try {
                val savedPhoto = selectedImageUriString?.let {
                    savePhotoPermanently(context, Uri.parse(it))
                }
                selectedImageUriString = savedPhoto?.toString()
                onContinue(selectedCategory, description.trim(), savedPhoto, enteredLocation, coordinates)
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                photoError = "That photo couldn't be saved. Please choose or take another."
            } finally {
                isSaving = false
            }
        }
    }

    val hasStarted = selectedCategory.isNotBlank() || description.isNotBlank() ||
        selectedImageUriString != null || enteredLocation.isNotBlank()

    fun cancel() {
        if (hasStarted) showDiscardDialog = true else onCancel()
    }

    BackHandler { cancel() }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text("Discard this report?") },
            text = { Text("What you've entered will be lost.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDiscardDialog = false
                        onCancel()
                    }
                ) {
                    Text("Discard")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) { Text("Keep editing") }
            }
        )
    }

    // ------------------------------------------
    // Main screen
    // ------------------------------------------

    val scrollState = rememberScrollState()

    if (showMap) {
        LocationPickerScreen(
            start = coordinates,
            onPick = ::pickOnMap,
            onCancel = { showMap = false }
        )
        return
    }

    Scaffold(
        modifier = Modifier.imePadding(),
        topBar = { ReportTopBar(title = "Report a problem", onBack = ::cancel) },
        bottomBar = {
            BottomActionBar {
                if (!errors.isEmpty) ErrorText("Some details are missing. Check the form above.")
                Button(
                    onClick = ::continueToReview,
                    enabled = !isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp),
                    shape = ControlShape
                ) {
                    Text("Continue")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            StepIndicator(step = 1)

            SectionCard {
                SectionTitle("What's the problem?")
                CategoryPicker(
                    selected = selectedCategory,
                    onSelect = { selectedCategory = it.label }
                )
                errors.category?.let { ErrorText(it) }
            }

            SectionCard {
                SectionTitle("Describe it")
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(MAX_DESCRIPTION_LENGTH) },
                    label = { Text("Description") },
                    placeholder = { Text("How big is it? Is it blocking the way?") },
                    supportingText = {
                        Text("${description.length} of $MAX_DESCRIPTION_LENGTH characters")
                    },
                    minLines = 3,
                    maxLines = 6,
                    isError = errors.description != null,
                    shape = ControlShape,
                    modifier = Modifier.fillMaxWidth()
                )
                errors.description?.let { ErrorText(it) }
            }

            SectionCard {
                SectionTitle("Where is it?")
                TwoButtons(
                    firstText = "Use my location",
                    firstIcon = ReportIcons.MyLocation,
                    onFirst = ::detectLocation,
                    secondText = "Pick on map",
                    secondIcon = Icons.Filled.Place,
                    onSecond = { showMap = true }
                )
                when {
                    locationLoading -> {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Text("Finding your location…", style = MaterialTheme.typography.bodyMedium)
                    }

                    useManualLocation -> OutlinedTextField(
                        value = manualLocation,
                        onValueChange = { manualLocation = it },
                        label = { Text("Street, postcode or landmark") },
                        isError = errors.location != null,
                        singleLine = true,
                        shape = ControlShape,
                        modifier = Modifier.fillMaxWidth()
                    )

                    enteredLocation.isNotBlank() -> Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(8.dp))
                        LabelledText("Location found", displayLocation(enteredLocation))
                    }
                }
                if (!useManualLocation) {
                    TextButton(onClick = ::enterLocationManually) { Text("Type an address instead") }
                }
                val message = locationError ?: errors.location
                if (message != null && !locationLoading) ErrorText(message)
            }

            SectionCard {
                SectionTitle("Add a photo", supporting = "Optional, but it helps show the problem.")
                selectedImageUriString?.let { photo ->
                    ReportPhoto(
                        uri = Uri.parse(photo),
                        description = "Your photo of the problem",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .clip(ControlShape)
                    )
                    TextButton(
                        onClick = {
                            selectedImageUriString = null
                            photoError = null
                        }
                    ) {
                        Text("Remove photo")
                    }
                }
                TwoButtons(
                    firstText = if (selectedImageUriString == null) "Take photo" else "Retake",
                    firstIcon = ReportIcons.Camera,
                    onFirst = ::takePhoto,
                    secondText = "Gallery",
                    secondIcon = ReportIcons.Gallery,
                    onSecond = {
                        photoPicker.launch(
                            PickVisualMediaRequest(
                                ActivityResultContracts.PickVisualMedia.ImageOnly
                            )
                        )
                    }
                )
                photoError?.let { ErrorText(it) }
            }
        }
    }
}

/** "Step 1 of 2" with a progress bar, shown on the form and the review screen. */
@Composable
fun StepIndicator(step: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = if (step == 1) "Step 1 of 2: Details" else "Step 2 of 2: Check and submit",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
        LinearProgressIndicator(
            progress = { step / 2f },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/** Two tiles per row. With an odd number of categories the last tile fills its row. */
@Composable
private fun CategoryPicker(selected: String, onSelect: (ReportCategory) -> Unit) {
    Column(
        modifier = Modifier.selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ReportCategory.entries.chunked(2).forEach { rowCategories ->
            Row(
                modifier = Modifier.height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowCategories.forEach { category ->
                    CategoryTile(
                        category = category,
                        selected = category.label == selected,
                        onClick = { onSelect(category) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryTile(
    category: ReportCategory,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier
            .clip(ControlShape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        shape = ControlShape,
        color = if (selected) colors.primaryContainer else colors.surface,
        contentColor = if (selected) colors.onPrimaryContainer else colors.onSurface,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) colors.primary else colors.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 60.dp)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(category.icon, contentDescription = null, tint = colors.primary)
            Spacer(Modifier.width(10.dp))
            Text(category.label, style = MaterialTheme.typography.titleSmall)
        }
    }
}

@Composable
private fun TwoButtons(
    firstText: String,
    firstIcon: ImageVector,
    onFirst: () -> Unit,
    secondText: String,
    secondIcon: ImageVector,
    onSecond: () -> Unit
) {
    // Smaller side padding so the text still fits on narrow phones.
    val padding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilledTonalButton(
            onClick = onFirst,
            shape = ControlShape,
            contentPadding = padding,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
        ) {
            Icon(firstIcon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(firstText)
        }
        OutlinedButton(
            onClick = onSecond,
            shape = ControlShape,
            contentPadding = padding,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
        ) {
            Icon(secondIcon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(secondText)
        }
    }
}
