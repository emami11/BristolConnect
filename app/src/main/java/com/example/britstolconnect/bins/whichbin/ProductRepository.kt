package com.example.britstolconnect.bins.whichbin

import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import com.example.britstolconnect.bins.data.remote.OpenFoodFactsApi
import java.io.IOException

/** Every way a barcode lookup can turn out. */
sealed interface ProductLookupResult {
    data class Found(val productName: String, val advice: List<PackagingAdvice>) : ProductLookupResult
    data class NoPackagingInfo(val productName: String) : ProductLookupResult
    data object NotFound : ProductLookupResult
    data object InvalidBarcode : ProductLookupResult
    data object NetworkError : ProductLookupResult
}

/** Looks a barcode up on Open Food Facts and works out which Bristol bin each part goes in. */
class ProductRepository(private val api: OpenFoodFactsApi) {

    suspend fun lookUp(input: String): ProductLookupResult {
        val barcode = normaliseBarcode(input) ?: return ProductLookupResult.InvalidBarcode

        return try {
            val response = api.product(barcode, fields = FIELDS)
            val product = response.product
            if (response.status != 1 || product == null) {
                ProductLookupResult.NotFound
            } else {
                val name = listOfNotNull(
                    product.productName?.takeIf { it.isNotBlank() },
                    product.brands?.substringBefore(',')?.takeIf { it.isNotBlank() }
                ).joinToString(" – ").ifEmpty { "Product $barcode" }

                val advice = adviseFor(product.packagings, product.materialTags)
                if (advice.isEmpty()) ProductLookupResult.NoPackagingInfo(name)
                else ProductLookupResult.Found(name, advice)
            }
        } catch (e: HttpException) {
            if (e.code() == 404) ProductLookupResult.NotFound else ProductLookupResult.NetworkError
        } catch (e: IOException) {
            ProductLookupResult.NetworkError
        } catch (e: SerializationException) {
            ProductLookupResult.NetworkError
        }
    }

    private companion object {
        /** Only ask for what we use – smaller, faster responses. */
        const val FIELDS = "product_name,brands,packagings,packaging_materials_tags"
    }
}
