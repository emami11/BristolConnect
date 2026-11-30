package com.example.britstolconnect.bins.data

import retrofit2.HttpException
import com.example.britstolconnect.bins.data.remote.PostcodeResult
import com.example.britstolconnect.bins.data.remote.PostcodesApi
import java.io.IOException

/** Every way a postcode check can turn out. The UI is forced to handle each one. */
sealed interface PostcodeLookupResult {
    data class Found(val location: HomeLocation) : PostcodeLookupResult
    data class NotInBristol(val councilName: String?) : PostcodeLookupResult
    data object NotFound : PostcodeLookupResult
    data object InvalidFormat : PostcodeLookupResult
    data object NetworkError : PostcodeLookupResult
}

/** ONS code for Bristol City Council – more reliable than matching the name "Bristol, City of". */
const val BRISTOL_COUNCIL_CODE = "E06000023"

/** UK postcode shape with spaces removed, e.g. BS15TR, BS161QY, EC1A1BB. */
private val ukPostcodePattern = Regex("^[A-Z]{1,2}[0-9][A-Z0-9]?[0-9][A-Z]{2}$")

/**
 * Tidies whatever the resident typed into the standard format ("bs15tr" -> "BS1 5TR"),
 * or returns null if it can't be a UK postcode – so we don't waste a network call.
 */
fun normalisePostcode(input: String): String? {
    val compact = input.uppercase().filterNot { it.isWhitespace() }
    if (!ukPostcodePattern.matches(compact)) return null
    return compact.dropLast(3) + " " + compact.takeLast(3)
}

/** Decides what a successful lookup means for us: in Bristol or not? */
fun classifyPostcode(result: PostcodeResult): PostcodeLookupResult {
    if (result.codes?.adminDistrict != BRISTOL_COUNCIL_CODE) {
        return PostcodeLookupResult.NotInBristol(result.adminDistrict)
    }
    val latitude = result.latitude ?: return PostcodeLookupResult.NotFound
    val longitude = result.longitude ?: return PostcodeLookupResult.NotFound
    return PostcodeLookupResult.Found(HomeLocation(result.postcode, result.adminWard, latitude, longitude))
}

/** Checks postcodes against postcodes.io and turns every outcome – including failures – into a result. */
class PostcodeRepository(private val api: PostcodesApi) {

    suspend fun lookup(input: String): PostcodeLookupResult {
        val postcode = normalisePostcode(input) ?: return PostcodeLookupResult.InvalidFormat

        return try {
            val response = api.lookup(postcode)
            response.result?.let { classifyPostcode(it) } ?: PostcodeLookupResult.NotFound
        } catch (e: HttpException) {
            // postcodes.io replies 404 for postcodes that don't exist
            if (e.code() == 404) PostcodeLookupResult.NotFound else PostcodeLookupResult.NetworkError
        } catch (e: IOException) {
            // No signal, airplane mode, server unreachable...
            PostcodeLookupResult.NetworkError
        }
    }
}