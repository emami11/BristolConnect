package com.example.britstolconnect.bins.reports

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

/**
 * Report photos live in the app's private storage (filesDir/report_photos), so they stay with the
 * report and are deleted if the app is uninstalled. The camera app gets temporary access through
 * a FileProvider "content://" address – it never sees our private folder directly.
 */
object PhotoStore {

    fun newPhotoFile(context: Context): File {
        val folder = File(context.filesDir, "report_photos").apply { mkdirs() }
        return File(folder, "report_${System.currentTimeMillis()}.jpg")
    }

    fun contentUriFor(context: Context, file: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}
