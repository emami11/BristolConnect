package com.example.britstolconnect.bins.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Open Food Facts (https://world.openfoodfacts.org) – a free, open database of food products.
 * Data is © Open Food Facts contributors, available under the Open Database Licence.
 */
interface OpenFoodFactsApi {
    @GET("api/v2/product/{barcode}.json")
    suspend fun product(
        @Path("barcode") barcode: String,
        @Query("fields") fields: String
    ): OffProductResponse
}

/** status is 1 when the product was found, 0 when it wasn't. */
@Serializable
data class OffProductResponse(
    val status: Int = 0,
    val product: OffProduct? = null
)

@Serializable
data class OffProduct(
    @SerialName("product_name") val productName: String? = null,
    val brands: String? = null,
    val packagings: List<OffPackaging> = emptyList(),
    @SerialName("packaging_materials_tags") val materialTags: List<String> = emptyList()
)

/** One part of the packaging, e.g. material "en:glass", shape "en:jar". */
@Serializable
data class OffPackaging(
    val material: String? = null,
    val shape: String? = null
)
