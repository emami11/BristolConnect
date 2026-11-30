package com.example.britstolconnect.bins.whichbin

import kotlinx.coroutines.runBlocking
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import com.example.britstolconnect.bins.data.remote.OffPackaging
import com.example.britstolconnect.bins.data.remote.OffProduct
import com.example.britstolconnect.bins.data.remote.OffProductResponse
import com.example.britstolconnect.bins.data.remote.OpenFoodFactsApi
import java.io.IOException

class ProductRepositoryTest {

    /** A pretend Open Food Facts, so tests don't need the internet. */
    private class FakeOpenFoodFacts(
        private val respond: suspend (String) -> OffProductResponse
    ) : OpenFoodFactsApi {
        var lastBarcode: String? = null

        override suspend fun product(barcode: String, fields: String): OffProductResponse {
            lastBarcode = barcode
            return respond(barcode)
        }
    }

    @Test
    fun foundProductGetsAdviceForEachPart() {
        runBlocking {
            val api = FakeOpenFoodFacts {
                OffProductResponse(
                    status = 1,
                    product = OffProduct(
                        productName = "Nutella",
                        brands = "Ferrero, Nutella",
                        packagings = listOf(OffPackaging("en:glass", "en:jar"), OffPackaging("en:plastic", "en:lid"))
                    )
                )
            }

            val result = ProductRepository(api).lookUp("3017620422003")

            assertEquals(
                ProductLookupResult.Found(
                    "Nutella – Ferrero",
                    listOf(
                        PackagingAdvice("Jar (glass)", Disposal.BLACK_BOX),
                        PackagingAdvice("Lid (plastic)", Disposal.RED_BAG)
                    )
                ),
                result
            )
        }
    }

    @Test
    fun productWithoutPackagingDataSaysSo() {
        runBlocking {
            val api = FakeOpenFoodFacts { OffProductResponse(status = 1, product = OffProduct(productName = "Mystery snack")) }
            assertEquals(ProductLookupResult.NoPackagingInfo("Mystery snack"), ProductRepository(api).lookUp("5000000000000"))
        }
    }

    @Test
    fun invalidBarcodeNeverCallsTheInternet() {
        runBlocking {
            val api = FakeOpenFoodFacts { error("Should not be called") }
            assertEquals(ProductLookupResult.InvalidBarcode, ProductRepository(api).lookUp("12ab"))
            assertNull(api.lastBarcode)
        }
    }

    @Test
    fun unknownBarcodeIsNotFound() {
        runBlocking {
            val api = FakeOpenFoodFacts {
                throw HttpException(Response.error<OffProductResponse>(404, "{}".toResponseBody()))
            }
            assertEquals(ProductLookupResult.NotFound, ProductRepository(api).lookUp("0000000000000"))
        }
    }

    @Test
    fun noInternetIsANetworkError() {
        runBlocking {
            val api = FakeOpenFoodFacts { throw IOException("No signal") }
            assertEquals(ProductLookupResult.NetworkError, ProductRepository(api).lookUp("3017620422003"))
        }
    }
}
