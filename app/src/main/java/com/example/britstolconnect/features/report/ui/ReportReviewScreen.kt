
package com.example.britstolconnect.features.report.ui

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import android.graphics.BitmapFactory

@Composable
fun ReportReviewScreen(
    category: String,
    description: String,
    imageUri: Uri?,
    location: String,
    onBack: () -> Unit,
    onSubmit: () -> Unit
) {
    val context = LocalContext.current

    val bitmap = remember(imageUri) {
        imageUri?.let { uri ->
            try {
                context.contentResolver
                    .openInputStream(uri)
                    ?.use { BitmapFactory.decodeStream(it) }
            } catch (e: Exception) {
                null
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {

        Text(
            text = "Review Your Report",
            style = MaterialTheme.typography.headlineMedium
        )

        Text(
            text = "Please check your information before submitting."
        )

        HorizontalDivider()

        Text(
            text = "Problem Category",
            style = MaterialTheme.typography.titleMedium
        )
        Text(category)

        HorizontalDivider()

        Text(
            text = "Problem Description",
            style = MaterialTheme.typography.titleMedium
        )
        Text(description)

        HorizontalDivider()

        Text(
            text = "Photo Evidence",
            style = MaterialTheme.typography.titleMedium
        )

        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Report photo",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp),
                contentScale = ContentScale.Crop
            )
        } else {
            Text("No photo attached")
        }

        HorizontalDivider()

        Text(
            text = "Problem Location",
            style = MaterialTheme.typography.titleMedium
        )

        Text(location)

        HorizontalDivider()

        OutlinedButton(
            onClick = onBack,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Back to Edit")
        }

        Button(
            onClick = onSubmit,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Submit Report")
        }
    }
}

