package com.example.britstolconnect.bins.weather

import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import com.example.britstolconnect.bins.data.HomeLocation
import com.example.britstolconnect.bins.data.remote.OpenMeteoApi
import java.io.IOException
import java.time.LocalDate

/**
 * Gets the forecast high for the resident's street. Returns null if it can't (no signal, too far ahead).
 * Answers are remembered for an hour, so redrawing the home screen doesn't keep hitting the internet.
 */
class WeatherRepository(
    private val api: OpenMeteoApi,
    private val clockMillis: () -> Long = { System.currentTimeMillis() }
) {
    private data class CacheKey(val postcode: String, val date: LocalDate)
    private data class CacheEntry(val savedAtMillis: Long, val maxTempC: Double?)

    private val cache = mutableMapOf<CacheKey, CacheEntry>()

    suspend fun maxTemperatureOn(location: HomeLocation, date: LocalDate): Double? {
        val key = CacheKey(location.postcode, date)
        cache[key]?.let { entry ->
            if (clockMillis() - entry.savedAtMillis < CACHE_MILLIS) return entry.maxTempC
        }

        val result = try {
            val daily = api.dailyForecast(
                latitude = location.latitude,
                longitude = location.longitude,
                daily = "temperature_2m_max",
                timezone = "Europe/London",
                forecastDays = 7
            ).daily
            daily?.let { forecastHighOn(it.time, it.temperatureMax, date) }
        } catch (e: IOException) {
            return null // don't cache failures – try again next time
        } catch (e: HttpException) {
            return null
        } catch (e: SerializationException) {
            return null
        }

        cache[key] = CacheEntry(clockMillis(), result)
        return result
    }

    private companion object {
        const val CACHE_MILLIS = 60 * 60 * 1000L
    }
}
