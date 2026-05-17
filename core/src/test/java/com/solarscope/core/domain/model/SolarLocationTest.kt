package com.solarscope.core.domain.model

import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue

class SolarLocationTest {

    private fun makeLocation(
        uvIndex: Double,
        cloudCover: Int,
        sunshineHours: Double
    ) = SolarLocation(
        id = "test",
        name = "Test City",
        country = "TC",
        latitude = 0.0,
        longitude = 0.0,
        temperature = 25.0,
        feelsLike = 25.0,
        uvIndex = uvIndex,
        cloudCover = cloudCover,
        sunshineHours = sunshineHours,
        weatherDescription = "Clear",
        weatherIcon = "01d",
        sunriseEpoch = 0L,
        sunsetEpoch = 0L
    )

    @Test
    fun `perfect solar conditions produce score close to 100`() {
        val location = makeLocation(uvIndex = 11.0, cloudCover = 0, sunshineHours = 16.0)
        assertEquals(100, location.solarScore)
    }

    @Test
    fun `zero solar input produces score of zero`() {
        val location = makeLocation(uvIndex = 0.0, cloudCover = 100, sunshineHours = 0.0)
        assertEquals(0, location.solarScore)
    }

    @Test
    fun `score is clamped to 0-100 range`() {
        val location = makeLocation(uvIndex = 99.0, cloudCover = 0, sunshineHours = 100.0)
        assertTrue(location.solarScore in 0..100)
    }

    @Test
    fun `high UV high cloud moderate score`() {
        val location = makeLocation(uvIndex = 10.0, cloudCover = 80, sunshineHours = 5.0)
        // UV component: ~36.4, cloud: 7.0, sunshine: ~7.8 → ~51
        assertTrue(location.solarScore in 40..60)
    }

    @Test
    fun `solarRating EXCELLENT when score above 80`() {
        val location = makeLocation(uvIndex = 11.0, cloudCover = 0, sunshineHours = 16.0)
        assertEquals(SolarRating.EXCELLENT, location.solarRating)
    }

    @Test
    fun `solarRating LOW when score below 30`() {
        val location = makeLocation(uvIndex = 1.0, cloudCover = 95, sunshineHours = 1.0)
        assertEquals(SolarRating.LOW, location.solarRating)
    }

    @Test
    fun `UV cap at 11 does not allow overflow`() {
        val a = makeLocation(uvIndex = 11.0, cloudCover = 0, sunshineHours = 16.0)
        val b = makeLocation(uvIndex = 15.0, cloudCover = 0, sunshineHours = 16.0)
        assertEquals(a.solarScore, b.solarScore)
    }
}
