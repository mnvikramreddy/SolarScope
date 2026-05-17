package com.solarscope.feature.detail

import androidx.lifecycle.SavedStateHandle
import com.solarscope.core.domain.Resource
import com.solarscope.core.domain.model.DailyForecast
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DetailViewModelTest {

    private val repository:  SolarRepository            = mockk()
    private val preferences: UserPreferencesRepository  = mockk()

    @Before
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        every { preferences.preferences } returns flowOf(UserPreferences())
        // Default: successful location + loading forecast
        every { repository.getLocationDetail(any()) } returns flowOf(Resource.Success(sampleLocation()))
        every { repository.getDailyForecast(any(), any()) } returns flowOf(Resource.Loading)
    }

    @After fun tearDown() = Dispatchers.resetMain()

    // ─── Loading state ────────────────────────────────────────────────────────

    @Test
    fun `emits loading state when only Loading resource received`() = runTest {
        every { repository.getLocationDetail(any()) } returns flowOf(Resource.Loading)
        val vm = buildVm()
        // location == null while loading → isLoading = true
        assertTrue(vm.state.value.isLoading)
        assertNull(vm.state.value.location)
    }

    // ─── Success state ────────────────────────────────────────────────────────

    @Test
    fun `location populated on success`() = runTest {
        val vm = buildVm()
        assertNotNull(vm.state.value.location)
        assertEquals("Phoenix", vm.state.value.location?.name)
        assertFalse(vm.state.value.isLoading)
    }

    @Test
    fun `isLoading false after success`() = runTest {
        val vm = buildVm()
        assertFalse(vm.state.value.isLoading)
    }

    @Test
    fun `forecast populated when getDailyForecast succeeds`() = runTest {
        val forecast = listOf(sampleForecast(), sampleForecast())
        every { repository.getDailyForecast(any(), any()) } returns flowOf(Resource.Success(forecast))
        val vm = buildVm()
        assertEquals(2, vm.state.value.forecast.size)
        assertFalse(vm.state.value.isForecastLoading)
    }

    // ─── Error state ──────────────────────────────────────────────────────────

    @Test
    fun `error message set on load failure`() = runTest {
        every { repository.getLocationDetail(any()) } returns flowOf(Resource.Error("Not found"))
        val vm = buildVm()
        assertEquals("Not found", vm.state.value.errorMessage)
        assertFalse(vm.state.value.isLoading)
        assertNull(vm.state.value.location)
    }

    // ─── Retry ───────────────────────────────────────────────────────────────

    @Test
    fun `retry clears error and reloads location`() = runTest {
        val location = sampleLocation()
        every { repository.getLocationDetail(any()) } returnsMany listOf(
            flowOf(Resource.Error("Network error")),
            flowOf(Resource.Success(location))
        )
        val vm = buildVm()
        assertEquals("Network error", vm.state.value.errorMessage)

        vm.retry()

        assertNull(vm.state.value.errorMessage)
        assertEquals(location, vm.state.value.location)
    }

    // ─── Temperature unit ────────────────────────────────────────────────────

    @Test
    fun `temperature unit defaults to Celsius`() = runTest {
        val vm = buildVm()
        assertEquals(TemperatureUnit.CELSIUS, vm.state.value.temperatureUnit)
    }

    @Test
    fun `temperature unit reflects user preference`() = runTest {
        every { preferences.preferences } returns
                flowOf(UserPreferences(temperatureUnit = TemperatureUnit.FAHRENHEIT))
        val vm = buildVm()
        assertEquals(TemperatureUnit.FAHRENHEIT, vm.state.value.temperatureUnit)
    }

    // ─── Favourite toggle ────────────────────────────────────────────────────

    @Test
    fun `onFavoriteToggle calls repository with correct locationId`() = runTest {
        coJustRun { repository.toggleFavorite(any()) }
        val vm = buildVm(locationId = "phoenix_us")
        vm.onFavoriteToggle()
        coVerify(exactly = 1) { repository.toggleFavorite("phoenix_us") }
    }

    // ─── Helpers ─────────────────────────────────────────────────────────────

    private fun buildVm(locationId: String = "phoenix_us") = DetailViewModel(
        repository   = repository,
        preferences  = preferences,
        savedStateHandle = SavedStateHandle(mapOf("locationId" to locationId))
    )

    private fun sampleLocation() = SolarLocation(
        id = "phoenix_us",   name = "Phoenix", country = "Arizona, United States",
        latitude = 33.4,     longitude = -112.0,
        temperature = 34.0,  feelsLike = 38.0,
        uvIndex = 10.0,      cloudCover = 5,   sunshineHours = 14.0,
        weatherDescription = "Clear",          weatherIcon = "01d",
        sunriseEpoch = 0L,   sunsetEpoch = 0L
    )

    private fun sampleForecast() = DailyForecast(
        dateEpoch          = System.currentTimeMillis() / 1000,
        temperatureMin     = 20.0,
        temperatureMax     = 35.0,
        uvIndex            = 8.0,
        cloudCover         = 10,
        weatherDescription = "Clear",
        weatherIcon        = "01d"
    )
}