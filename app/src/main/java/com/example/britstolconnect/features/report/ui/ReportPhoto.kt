package com.example.britstolconnect.features.report.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

private sealed interface PhotoState {
    data object Loading : PhotoState
    data object Failed : PhotoState
    data class Ready(val bitmap: Bitmap) : PhotoState
}

/** Shows a report photo, loaded in the background so the screen never freezes. */
@Composable
fun ReportPhoto(uri: Uri, description: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val state by produceState<PhotoState>(PhotoState.Loading, uri) {
        value = PhotoState.Loading
        value = withContext(Dispatchers.IO) {
            loadPhoto(context, uri)?.let { PhotoState.Ready(it) } ?: PhotoState.Failed
        }
    }

    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center
    ) {
        when (val photo = state) {
            PhotoState.Loading -> CircularProgressIndicator()
            PhotoState.Failed -> Text(
                text = "This photo can't be opened",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            is PhotoState.Ready -> Image(
                bitmap = photo.bitmap.asImageBitmap(),
                contentDescription = description,
                modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.Crop
            )
        }
    }
}

/** Reads a photo at a sensible size and turns it the right way up. */
private fun loadPhoto(context: Context, uri: Uri, maxSize: Int = 1280): Bitmap? = try {
    val resolver = context.contentResolver

    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }

    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / sample > maxSize) sample *= 2

    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    val bitmap = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }

    // Phones often save photos sideways and record the rotation separately.
    val orientation = resolver.openInputStream(uri)?.use {
        ExifInterface(it).getAttributeInt(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_NORMAL
        )
    }
    val degrees = when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
        else -> 0f
    }

    if (bitmap == null || degrees == 0f) {
        bitmap
    } else {
        val matrix = Matrix().apply { postRotate(degrees) }
        Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
} catch (_: Exception) {
    null
}

/**
 * Makes an empty file for the camera app to save into. The folder must be one listed in
 * res/xml/file_paths.xml, otherwise FileProvider refuses to share it and the camera can't open.
 */
fun newCameraPhotoUri(context: Context): Uri {
    val folder = File(context.filesDir, "report_photos").apply { mkdirs() }
    val file = File.createTempFile("problem_", ".jpg", folder)
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}

/** Copies a camera or gallery photo into the app's own storage, so it stays with the report. */
suspend fun savePhotoPermanently(context: Context, source: Uri): Uri = withContext(Dispatchers.IO) {
    // Already copied: the user went back to edit and pressed Continue again.
    if (source.scheme == "file") return@withContext source

    val folder = File(context.filesDir, "report_images").apply { mkdirs() }
    val destination = File.createTempFile("report_", ".jpg", folder)
    try {
        val input = context.contentResolver.openInputStream(source)
            ?: throw IOException("Unable to open the selected photo.")
        input.use { from -> destination.outputStream().use { to -> from.copyTo(to) } }
        Uri.fromFile(destination)
    } catch (exception: Exception) {
        destination.delete()
        throw exception
    }
}
