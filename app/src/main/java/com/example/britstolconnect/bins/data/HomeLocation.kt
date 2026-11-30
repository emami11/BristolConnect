package com.example.britstolconnect.bins.data

/** Where the resident lives, as confirmed by the postcode lookup. */
data class HomeLocation(
    val postcode: String,
    val ward: String?,
    val latitude: Double,
    val longitude: Double
)