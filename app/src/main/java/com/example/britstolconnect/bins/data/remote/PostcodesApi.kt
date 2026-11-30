package com.example.britstolconnect.bins.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.Path

/**
 * The postcodes.io web API (https://postcodes.io – free, no key needed).
 * Retrofit turns this interface into real network code for us.
 */
interface PostcodesApi {
    @GET("postcodes/{postcode}")
    suspend fun lookup(@Path("postcode") postcode: String): PostcodeResponse
}

// ---- The shape of the JSON that comes back. We only list the fields we use. ----

@Serializable
data class PostcodeResponse(
    val status: Int,
    val result: PostcodeResult? = null
)

@Serializable
data class PostcodeResult(
    val postcode: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    @SerialName("admin_district") val adminDistrict: String? = null,
    @SerialName("admin_ward") val adminWard: String? = null,
    val codes: PostcodeCodes? = null
)

@Serializable
data class PostcodeCodes(
    @SerialName("admin_district") val adminDistrict: String? = null
)