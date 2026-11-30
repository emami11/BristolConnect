package com.example.britstolconnect.bins.weather

import kotlin.math.roundToInt

/** Bristol Waste starts crews early on hot days (forecast 25°C or more) to protect them from the heat. */
const val HOT_DAY_THRESHOLD_C = 25.0

fun isHotDay(maxTempC: Double): Boolean = maxTempC >= HOT_DAY_THRESHOLD_C

/** The message shown when a collection day is forecast to be hot. */
fun hotWeatherAdvice(maxTempC: Double): String =
    "It's forecast to reach ${maxTempC.roundToInt()}°C, so crews may start at 5am. " +
        "Put your bins out the night before."

/** Picks one day's maximum out of Open-Meteo's parallel lists of dates and temperatures. */
fun forecastHighOn(dates: List<String>, maxTemps: List<Double?>, date: java.time.LocalDate): Double? {
    val index = dates.indexOf(date.toString())
    return if (index < 0) null else maxTemps.getOrNull(index)
}
