package com.example.britstolconnect.bins.data

import kotlinx.coroutines.runBlocking
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import com.example.britstolconnect.bins.data.remote.PostcodeCodes
import com.example.britstolconnect.bins.data.remote.PostcodeResponse
import com.example.britstolconnect.bins.data.remote.PostcodeResult
import com.example.britstolconnect.bins.data.remote.PostcodesApi
import java.io.IOException

class PostcodeRepositoryTest {

    /** A pretend API, so tests don't need the internet and always behave the same. */
    private class FakePostcodesApi(
        private val respond: suspend (String) -> PostcodeResponse
    ) : PostcodesApi {
        var lastRequested: String? = null

        override suspend fun lookup(postcode: String): PostcodeResponse {
            lastRequested = postcode
            return respond(postcode)
        }
    }

    // Real data from postcodes.io: Bristol City Hall, and UWE's Frenchay campus
    private val cityHall = PostcodeResult(
        postcode = "BS1 5TR", latitude = 51.452605, longitude = -2.60207,
        adminDistrict = "Bristol, City of", adminWard = "Hotwells and Harbourside",
        codes = PostcodeCodes(adminDistrict = "E06000023")
    )
    private val uweFrenchay = PostcodeResult(
        postcode = "BS16 1QY", latitude = 51.501078, longitude = -2.547459,
        adminDistrict = "South Gloucestershire", adminWard = "Stoke Park & Cheswick",
        codes = PostcodeCodes(adminDistrict = "E06000025")
    )

    @Test
    fun messyInputIsTidiedIntoStandardFormat() {
        assertEquals("BS1 5TR", normalisePostcode("bs15tr"))
        assertEquals("BS1 5TR", normalisePostcode("  bs1 5tr "))
        assertEquals("BS16 1QY", normalisePostcode("BS16 1QY"))
    }

    @Test
    fun nonsenseIsRejectedBeforeAnyNetworkCall() {
        runBlocking {
            val api = FakePostcodesApi { error("Should not be called") }

            val result = PostcodeRepository(api).lookup("hello")

            assertEquals(PostcodeLookupResult.InvalidFormat, result)
            assertNull(api.lastRequested)
        }
    }

    @Test
    fun bristolPostcodeIsAccepted() {
        runBlocking {
            val api = FakePostcodesApi { PostcodeResponse(status = 200, result = cityHall) }

            val result = PostcodeRepository(api).lookup("bs15tr")

            assertTrue(result is PostcodeLookupResult.Found)
            assertEquals("BS1 5TR", api.lastRequested)
        }
    }

    @Test
    fun uweFrenchayIsRejectedAsSouthGlos() {
        assertEquals(
            PostcodeLookupResult.NotInBristol("South Gloucestershire"),
            classifyPostcode(uweFrenchay)
        )
    }

    @Test
    fun unknownPostcodeGives404AndNotFound() {
        runBlocking {
            val api = FakePostcodesApi {
                throw HttpException(Response.error<PostcodeResponse>(404, "{}".toResponseBody()))
            }

            assertEquals(PostcodeLookupResult.NotFound, PostcodeRepository(api).lookup("ZZ1 1ZZ"))
        }
    }

    @Test
    fun noInternetGivesNetworkError() {
        runBlocking {
            val api = FakePostcodesApi { throw IOException("No signal") }

            assertEquals(PostcodeLookupResult.NetworkError, PostcodeRepository(api).lookup("BS1 5TR"))
        }
    }
}