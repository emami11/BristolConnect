package com.example.britstolconnect.bins.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.Query

/** Open-Meteo (https://open-meteo.com) – free weather forecasts, no API key needed. */
interface OpenMeteoApi {
    @GET("v1/forecast")
    suspend fun dailyForecast(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("daily") daily: String,
        @Query("timezone") timezone: String,
        @Query("forecast_days") forecastDays: Int
    ): OpenMeteoResponse
}

@Serializable
data class OpenMeteoResponse(
    val daily: OpenMeteoDaily? = null
)

/** Two lists side by side: time[0] goes with temperatureMax[0], and so on. */
@Serializable
data class OpenMeteoDaily(
    val time: List<String> = emptyList(),
    @SerialName("temperature_2m_max") val temperatureMax: List<Double?> = emptyList()
)
