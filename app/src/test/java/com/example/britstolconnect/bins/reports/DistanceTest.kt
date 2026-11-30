package com.example.britstolconnect.bins.reports

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DistanceTest {

    private val cityHall = GeoPoint(51.452605, -2.60207)
    private val templeMeads = GeoPoint(51.4491, -2.5813)

    @Test
    fun cityHallToTempleMeadsIsAboutOneAndAHalfKilometres() {
        val metres = distanceMetres(cityHall, templeMeads)
        assertTrue("was $metres", metres in 1400.0..1600.0)
    }

    @Test
    fun samePlaceIsZero() {
        assertEquals(0.0, distanceMetres(cityHall, cityHall), 0.001)
    }

    @Test
    fun distanceReadsNaturally() {
        assertEquals("42 m from your address", describeDistance(42.7))
        assertEquals("1.5 km from your address", describeDistance(1487.0))
    }
}
