package com.solarscope.feature.favorites

import com.solarscope.core.domain.model.SolarLocation
import com.solarscope.core.domain.repository.SolarRepository
import com.solarscope.core.domain.repository.TemperatureUnit
import com.solarscope.core.domain.repository.UserPreferences
import com.solarscope.core.domain.repository.UserPreferencesRepository
import io.mockk.coJustRun
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FavoritesViewModelTest {

    private val repository:  SolarRepository            = mockk()
    private val preferences: UserPreferencesRepository  = mockk()

    @Before
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        every { repository.getFavorites() }  returns flowOf(emptyList())
        every { preferences.preferences }    returns flowOf(UserPreferences())
    }

    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `initial state has empty favorites list`() = runTest {
        val vm = buildVm()
        assertTrue(vm.uiState.value.favorites.isEmpty())
    }

    @Test
    fun `favorites list updates reactively`() = runTest {
        every { repository.getFavorites() } returns flowOf(listOf(sampleLocation()))
        val vm = buildVm()
        assertEquals(1, vm.uiState.value.favorites.size)
        assertEquals("Phoenix", vm.uiState.value.favorites.first().name)
    }

    @Test
    fun `temperature unit defaults to Celsius`() = runTest {
        val vm = buildVm()
        assertEquals(TemperatureUnit.CELSIUS, vm.uiState.value.temperatureUnit)
    }

    @Test
    fun `temperature unit reflects user preference`() = runTest {
        every { preferences.preferences } returns
                flowOf(UserPreferences(temperatureUnit = TemperatureUnit.FAHRENHEIT))
        val vm = buildVm()
        assertEquals(TemperatureUnit.FAHRENHEIT, vm.uiState.value.temperatureUnit)
    }

    @Test
    fun `removeFavorite delegates to repository toggleFavorite`() = runTest {
        coJustRun { repository.toggleFavorite(any()) }
        val vm = buildVm()
        vm.removeFavorite("phoenix_us")
        coVerify(exactly = 1) { repository.toggleFavorite("phoenix_us") }
    }

    @Test
    fun `removing nonexistent id still calls repository`() = runTest {
        coJustRun { repository.toggleFavorite(any()) }
        val vm = buildVm()
        vm.removeFavorite("unknown_id")
        coVerify(exactly = 1) { repository.toggleFavorite("unknown_id") }
    }

    // ─── Helpers ─────────────────────────────────────────────────────────────

    private fun buildVm() = FavoritesViewModel(repository, preferences)

    private fun sampleLocation() = SolarLocation(
        id = "phoenix_us",   name = "Phoenix", country = "Arizona, United States",
        latitude = 33.4,     longitude = -112.0,
        temperature = 34.0,  feelsLike = 38.0,
        uvIndex = 10.0,      cloudCover = 5,   sunshineHours = 14.0,
        weatherDescription = "Clear",          weatherIcon = "01d",
        sunriseEpoch = 0L,   sunsetEpoch = 0L, isFavorite = true
    )
}