@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.britstolconnect.features.report.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.CancellationSignal

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider

import java.io.File
import java.io.IOException
import java.util.Locale

// Copies a camera or gallery image into persistent app storage.
private fun savePhotoPermanently(
    context: Context,
    sourceUri: Uri
): Uri {
    val imageDirectory = File(context.filesDir, "report_images")

    if (!imageDirectory.exists() && !imageDirectory.mkdirs()) {
        throw IOException("Unable to create report image directory.")
    }

    val destinationFile = File.createTempFile(
        "report_",
        ".jpg",
        imageDirectory
    )

    try {
        val inputStream = context.contentResolver
            .openInputStream(sourceUri)
            ?: throw IOException("Unable to open the selected photo.")

        inputStream.use { input ->
            destinationFile.outputStream().use { output ->
                input.copyTo(output)
            }
        }

        return Uri.fromFile(destinationFile)
    } catch (exception: Exception) {
        destinationFile.delete()
        throw exception
    }
}

@Composable
fun ReportScreen(
    onContinue: (
        category: String,
        description: String,
        imageUri: Uri?,
        location: String
    ) -> Unit,
    onCancel: () -> Unit
) {
    val context = LocalContext.current

    // ------------------------------------------
    // Problem categories
    // ------------------------------------------

    val categories = listOf(
        "Pothole",
        "Litter",
        "Damaged Streetlight",
        "Graffiti",
        "Other"
    )

    // ------------------------------------------
    // Form state
    // ------------------------------------------

    var selectedCategory by rememberSaveable {
        mutableStateOf("")
    }

    var description by rememberSaveable {
        mutableStateOf("")
    }

    var expanded by remember {
        mutableStateOf(false)
    }

    var showErrors by rememberSaveable {
        mutableStateOf(false)
    }

    var formValid by remember {
        mutableStateOf(false)
    }

    // ------------------------------------------
    // Photo state
    // ------------------------------------------

    var selectedImageUriString by rememberSaveable {
        mutableStateOf<String?>(null)
    }

    var pendingCameraUriString by rememberSaveable {
        mutableStateOf<String?>(null)
    }

    var photoError by remember {
        mutableStateOf<String?>(null)
    }

    val selectedImageUri = selectedImageUriString?.let(Uri::parse)

    // ------------------------------------------
    // Location state
    // ------------------------------------------

    var useManualLocation by rememberSaveable {
        mutableStateOf(false)
    }

    var manualLocation by rememberSaveable {
        mutableStateOf("")
    }

    var latitude by rememberSaveable {
        mutableStateOf<Double?>(null)
    }

    var longitude by rememberSaveable {
        mutableStateOf<Double?>(null)
    }

    var locationError by remember {
        mutableStateOf<String?>(null)
    }

    var locationLoading by remember {
        mutableStateOf(false)
    }

    val locationManager = remember(context) {
        context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    }

    // Prevent an old GPS callback replacing a newer manual selection.
    var locationRequestId by remember {
        mutableIntStateOf(0)
    }

    // ------------------------------------------
    // Gallery picker
    // ------------------------------------------

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedImageUriString = uri.toString()
            photoError = null
            formValid = false
        }
    }

    // ------------------------------------------
    // Camera launcher
    // ------------------------------------------

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && pendingCameraUriString != null) {
            selectedImageUriString = pendingCameraUriString
            photoError = null
            formValid = false
        } else if (!success) {
            photoError = "Photo capture was cancelled or failed."
        }

        pendingCameraUriString = null
    }

    // ------------------------------------------
    // Image preview
    // ------------------------------------------

    val selectedBitmap = remember(selectedImageUriString) {
        selectedImageUri?.let { uri ->
            try {
                val bounds = BitmapFactory.Options().apply {
                    inJustDecodeBounds = true
                }

                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, bounds)
                }

                var sampleSize = 1

                while (
                    bounds.outWidth / sampleSize > 1024 ||
                    bounds.outHeight / sampleSize > 1024
                ) {
                    sampleSize *= 2
                }

                val options = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                }

                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, options)
                }
            } catch (_: Exception) {
                null
            }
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
                    latitude = location.latitude
                    longitude = location.longitude
                    useManualLocation = false
                    locationError = null
                    formValid = false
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

    // ------------------------------------------
    // Main screen
    // ------------------------------------------

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Report a Local Problem",
            style = MaterialTheme.typography.headlineMedium
        )

        Text(
            text = "Tell us about a problem in your area.",
            style = MaterialTheme.typography.bodyMedium
        )

        HorizontalDivider()

        // ------------------------------------------
        // Category
        // ------------------------------------------

        Text(
            text = "Problem Category",
            style = MaterialTheme.typography.titleMedium
        )

        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = it }
        ) {
            OutlinedTextField(
                value = selectedCategory,
                onValueChange = {},
                readOnly = true,
                label = {
                    Text("Select a category")
                },
                isError = showErrors && selectedCategory.isBlank(),
                trailingIcon = {
                    ExposedDropdownMenuDefaults.TrailingIcon(
                        expanded = expanded
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor(
                        ExposedDropdownMenuAnchorType.PrimaryNotEditable
                    )
            )

            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                categories.forEach { category ->
                    DropdownMenuItem(
                        text = { Text(category) },
                        onClick = {
                            selectedCategory = category
                            expanded = false
                            formValid = false
                        }
                    )
                }
            }
        }

        // ------------------------------------------
        // Description
        // ------------------------------------------

        Text(
            text = "Problem Description",
            style = MaterialTheme.typography.titleMedium
        )

        OutlinedTextField(
            value = description,
            onValueChange = {
                description = it
                formValid = false
            },
            label = {
                Text("Description")
            },
            placeholder = {
                Text("Describe the problem and provide details...")
            },
            minLines = 4,
            maxLines = 6,
            isError = showErrors && description.isBlank(),
            modifier = Modifier.fillMaxWidth()
        )

        HorizontalDivider()

        // ------------------------------------------
        // Photo evidence
        // ------------------------------------------

        Text(
            text = "Photo Evidence",
            style = MaterialTheme.typography.titleMedium
        )

        Text(text = "Take a photo or select one from your gallery.")

        Button(
            onClick = {
                try {
                    val imageDirectory = File(
                        context.cacheDir,
                        "report_images"
                    )

                    if (!imageDirectory.exists()) {
                        check(imageDirectory.mkdirs()) {
                            "Unable to create image directory."
                        }
                    }

                    val imageFile = File.createTempFile(
                        "report_",
                        ".jpg",
                        imageDirectory
                    )

                    val imageUri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        imageFile
                    )

                    pendingCameraUriString = imageUri.toString()
                    photoError = null

                    cameraLauncher.launch(imageUri)
                } catch (_: Exception) {
                    pendingCameraUriString = null
                    photoError = "Unable to open the camera."
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Take Photo")
        }

        OutlinedButton(
            onClick = {
                photoPicker.launch(
                    PickVisualMediaRequest(
                        ActivityResultContracts.PickVisualMedia.ImageOnly
                    )
                )
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Choose Photo from Gallery")
        }

        photoError?.let { error ->
            Text(
                text = error,
                color = MaterialTheme.colorScheme.error
            )
        }

        // ------------------------------------------
        // Photo preview and removal
        // ------------------------------------------

        if (selectedImageUri != null) {
            if (selectedBitmap != null) {
                Text(
                    text = "Selected Photo",
                    style = MaterialTheme.typography.labelLarge
                )

                Image(
                    bitmap = selectedBitmap.asImageBitmap(),
                    contentDescription = "Selected photograph of the problem",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    contentScale = ContentScale.Fit
                )

                OutlinedButton(
                    onClick = {
                        selectedImageUriString = null
                        photoError = null
                        formValid = false
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Remove Photo")
                }
            } else {
                Text(
                    text = "Unable to display the selected photo.",
                    color = MaterialTheme.colorScheme.error
                )

                OutlinedButton(
                    onClick = {
                        selectedImageUriString = null
                        photoError = null
                        formValid = false
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Clear Photo")
                }
            }
        }

        HorizontalDivider()

        // ------------------------------------------
        // Problem location
        // ------------------------------------------

        Text(
            text = "Problem Location",
            style = MaterialTheme.typography.titleMedium
        )

        Text(text = "Tell us where the problem is located.")

        Button(
            onClick = {
                useManualLocation = false
                formValid = false

                val fineGranted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED

                val coarseGranted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED

                if (fineGranted || coarseGranted) {
                    getCurrentLocation()
                } else {
                    locationPermissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                    )
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !locationLoading
        ) {
            Text(
                if (locationLoading) {
                    "Detecting Location..."
                } else {
                    "Use Current Location"
                }
            )
        }

        if (locationLoading) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (
            !useManualLocation &&
            latitude != null &&
            longitude != null
        ) {
            val locationText = String.format(
                Locale.US,
                "%.6f, %.6f",
                latitude,
                longitude
            )

            Text(
                text = "Location detected: $locationText",
                color = MaterialTheme.colorScheme.primary
            )
        }

        locationError?.let { error ->
            Text(
                text = error,
                color = MaterialTheme.colorScheme.error
            )
        }

        OutlinedButton(
            onClick = {
                locationRequestId++
                locationLoading = false
                useManualLocation = true
                latitude = null
                longitude = null
                locationError = null
                formValid = false
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Enter Location Manually")
        }

        if (useManualLocation) {
            OutlinedTextField(
                value = manualLocation,
                onValueChange = {
                    manualLocation = it
                    formValid = false
                },
                label = {
                    Text("Street, postcode or landmark")
                },
                placeholder = {
                    Text("e.g. Bristol City Centre, BS1")
                },
                isError = showErrors && manualLocation.isBlank(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        HorizontalDivider()

        // ------------------------------------------
        // Validation
        // ------------------------------------------

        val locationValid = if (useManualLocation) {
            manualLocation.isNotBlank()
        } else {
            latitude != null && longitude != null
        }

        if (showErrors) {
            if (selectedCategory.isBlank()) {
                Text(
                    text = "Please select a problem category.",
                    color = MaterialTheme.colorScheme.error
                )
            }

            if (description.isBlank()) {
                Text(
                    text = "Please enter a problem description.",
                    color = MaterialTheme.colorScheme.error
                )
            }

            if (!locationValid) {
                Text(
                    text = "Please detect or manually enter a location.",
                    color = MaterialTheme.colorScheme.error
                )
            }
        }

        // ------------------------------------------
        // Continue
        // ------------------------------------------

        Button(
            onClick = {
                showErrors = true

                val isFormValid =
                    selectedCategory.isNotBlank() &&
                            description.isNotBlank() &&
                            locationValid

                formValid = isFormValid

                if (isFormValid) {
                    try {
                        // Save a permanent copy of the selected photo.
                        val permanentImageUri = selectedImageUri?.let { uri ->
                            savePhotoPermanently(context, uri)
                        }

                        val reportLocation = if (useManualLocation) {
                            manualLocation.trim()
                        } else {
                            "$latitude, $longitude"
                        }

                        photoError = null

                        onContinue(
                            selectedCategory,
                            description.trim(),
                            permanentImageUri,
                            reportLocation
                        )
                    } catch (_: Exception) {
                        formValid = false
                        photoError =
                            "Unable to save the photo. Please select or take another photo."
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Continue")
        }

        OutlinedButton(
            onClick = onCancel,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Cancel")
        }

        // ------------------------------------------
        // Validated report summary
        // ------------------------------------------

        if (formValid) {
            Text(
                text = "Form validated successfully!",
                color = MaterialTheme.colorScheme.primary
            )

            Text(text = "Category: $selectedCategory")
            Text(text = "Description: $description")

            Text(
                text = if (selectedImageUri != null) {
                    "Photo attached"
                } else {
                    "No photo attached"
                }
            )

            val reportLocation = if (useManualLocation) {
                manualLocation.trim()
            } else {
                String.format(
                    Locale.US,
                    "%.6f, %.6f",
                    latitude,
                    longitude
                )
            }

            Text(text = "Location: $reportLocation")
        }
    }
}
