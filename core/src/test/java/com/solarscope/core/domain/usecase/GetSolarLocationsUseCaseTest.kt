package com.solarscope.core.domain.usecase

import app.cash.turbine.test
import com.solarscope.core.domain.model.SolarLocation
import com.solarscope.core.domain.model.SolarRating
import com.solarscope.core.domain.repository.SolarRepository
import com.solarscope.core.domain.repository.SortOrder
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GetSolarLocationsUseCaseTest {

    private val repository: SolarRepository = mockk()
    private val useCase = GetSolarLocationsUseCase(repository)

    private val locations = listOf(
        location("phoenix", "Phoenix", "US", uvIndex = 10.0, cloudCover = 5, sunshineHours = 14.0),
        location("london",  "London",  "GB", uvIndex = 3.0,  cloudCover = 80, sunshineHours = 5.0),
        location("dubai",   "Dubai",   "AE", uvIndex = 11.0, cloudCover = 0,  sunshineHours = 16.0),
        location("berlin",  "Berlin",  "DE", uvIndex = 4.0,  cloudCover = 50, sunshineHours = 7.0),
    )

    @Test
    fun `empty query returns all locations sorted by score desc`() = runTest {
        every { repository.getLocations() } returns flowOf(locations)

        useCase(LocationFilter(query = "", sortOrder = SortOrder.SOLAR_SCORE_DESC)).test {
            val result = awaitItem()
            assertEquals(4, result.size)
            // Verify descending order
            val scores = result.map { it.solarScore }
            assertEquals(scores, scores.sortedDescending())
            awaitComplete()
        }
    }

    @Test
    fun `query filters by city name case-insensitive`() = runTest {
        every { repository.getLocations() } returns flowOf(locations)

        useCase(LocationFilter(query = "lon")).test {
            val result = awaitItem()
            assertEquals(1, result.size)
            assertEquals("London", result.first().name)
            awaitComplete()
        }
    }

    @Test
    fun `query filters by country code`() = runTest {
        every { repository.getLocations() } returns flowOf(locations)

        useCase(LocationFilter(query = "US")).test {
            val result = awaitItem()
            assertEquals(1, result.size)
            assertEquals("Phoenix", result.first().name)
            awaitComplete()
        }
    }

    @Test
    fun `rating filter keeps only matching rating`() = runTest {
        every { repository.getLocations() } returns flowOf(locations)

        useCase(LocationFilter(rating = SolarRating.EXCELLENT)).test {
            val result = awaitItem()
            assertTrue(result.all { it.solarRating == SolarRating.EXCELLENT })
            awaitComplete()
        }
    }

    @Test
    fun `name sort returns alphabetical order`() = runTest {
        every { repository.getLocations() } returns flowOf(locations)

        useCase(LocationFilter(sortOrder = SortOrder.NAME_ASC)).test {
            val result = awaitItem()
            val names = result.map { it.name }
            assertEquals(names, names.sorted())
            awaitComplete()
        }
    }

    @Test
    fun `combined query and rating filter applies both`() = runTest {
        every { repository.getLocations() } returns flowOf(locations)

        useCase(LocationFilter(query = "a", rating = SolarRating.EXCELLENT)).test {
            val result = awaitItem()
            // "a" matches Phoenix, Dubai, Berlin — but only EXCELLENT passes
            assertTrue(result.all { it.solarRating == SolarRating.EXCELLENT })
            assertTrue(result.all { it.name.contains("a", ignoreCase = true) || it.country.contains("a", ignoreCase = true) })
            awaitComplete()
        }
    }

    private fun location(
        id: String, name: String, country: String,
        uvIndex: Double, cloudCover: Int, sunshineHours: Double
    ) = SolarLocation(
        id = id, name = name, country = country,
        latitude = 0.0, longitude = 0.0,
        temperature = 25.0, feelsLike = 25.0,
        uvIndex = uvIndex, cloudCover = cloudCover,
        sunshineHours = sunshineHours,
        weatherDescription = "Clear", weatherIcon = "01d",
        sunriseEpoch = 0L, sunsetEpoch = 0L
    )
}
