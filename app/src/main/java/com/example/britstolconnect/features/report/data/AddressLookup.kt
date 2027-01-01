package com.example.britstolconnect.features.report.data

import android.content.Context
import android.location.Geocoder
import com.example.britstolconnect.features.report.model.Coordinates
import com.example.britstolconnect.features.report.model.shortAddress
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Turns a map position into an address like "Park Street, Bristol, BS1 5NT" using Android's
 * built-in Geocoder. Returns null if there is no internet or no address nearby.
 */
suspend fun findAddress(context: Context, coordinates: Coordinates): String? =
    withContext(Dispatchers.IO) {
        try {
            // The newer version of this call needs Android 13; this one works on every version
            // we support and is safe here because we are on a background thread.
            @Suppress("DEPRECATION")
            val address = Geocoder(context, Locale.UK)
                .getFromLocation(coordinates.latitude, coordinates.longitude, 1)
                ?.firstOrNull()

            address?.let {
                shortAddress(
                    houseNumber = it.subThoroughfare,
                    street = it.thoroughfare,
                    town = it.locality,
                    postcode = it.postalCode
                )
            }
        } catch (_: Exception) {
            null
        }
    }
