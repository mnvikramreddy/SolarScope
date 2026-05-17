package com.solarscope.feature.settings

import app.cash.turbine.test
import com.solarscope.core.domain.Resource
import com.solarscope.core.domain.model.SolarLocation
import com.solarscope.core.domain.repository.SolarRepository
import com.solarscope.core.domain.repository.SortOrder
import com.solarscope.core.domain.repository.TemperatureUnit
import com.solarscope.core.domain.repository.UserPreferences
import com.solarscope.core.domain.repository.UserPreferencesRepository
import io.mockk.coEvery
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
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private val repository:  SolarRepository            = mockk()
    private val preferences: UserPreferencesRepository  = mockk()

    @Before
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        every { preferences.preferences }    returns flowOf(UserPreferences())
        every { repository.getLocations() }  returns flowOf(emptyList())
        every { repository.getFavorites() }  returns flowOf(emptyList())
        coEvery { repository.refreshLocations() } returns Resource.Success(Unit)
    }

    @After fun tearDown() = Dispatchers.resetMain()

    // ─── Metrics ─────────────────────────────────────────────────────────────

    @Test
    fun `cached location count reflects repository`() = runTest {
        every { repository.getLocations() } returns flowOf(listOf(sampleLocation(), sampleLocation()))
        val vm = buildVm()
        assertEquals(2, vm.uiState.value.cachedLocationCount)
    }

    @Test
    fun `favorites count reflects repository`() = runTest {
        every { repository.getFavorites() } returns flowOf(listOf(sampleLocation()))
        val vm = buildVm()
        assertEquals(1, vm.uiState.value.favoritesCount)
    }

    @Test
    fun `lastRefreshed shows Never when no locations cached`() = runTest {
        every { repository.getLocations() } returns flowOf(emptyList())
        val vm = buildVm()
        assertEquals("Never", vm.uiState.value.lastRefreshed)
    }

    @Test
    fun `lastRefreshed shows formatted timestamp when locations exist`() = runTest {
        val location = sampleLocation(lastUpdated = 1_700_000_000_000L)
        every { repository.getLocations() } returns flowOf(listOf(location))
        val vm = buildVm()
        // Just verify it's not "Never" — exact format depends on locale/timezone
        assertNotEquals("Never", vm.uiState.value.lastRefreshed)
    }

    // ─── Preferences ─────────────────────────────────────────────────────────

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
    fun `setTemperatureUnit delegates to preferences repository`() = runTest {
        coJustRun { preferences.setTemperatureUnit(any()) }
        val vm = buildVm()
        vm.setTemperatureUnit(TemperatureUnit.FAHRENHEIT)
        coVerify(exactly = 1) { preferences.setTemperatureUnit(TemperatureUnit.FAHRENHEIT) }
    }

    @Test
    fun `setSortOrder delegates to preferences repository`() = runTest {
        coJustRun { preferences.setSortOrder(any()) }
        val vm = buildVm()
        vm.setSortOrder(SortOrder.NAME_ASC)
        coVerify(exactly = 1) { preferences.setSortOrder(SortOrder.NAME_ASC) }
    }

    // ─── Refresh events (Channel, not state) ─────────────────────────────────

    @Test
    fun `refreshAll success emits confirmation event`() = runTest {
        coEvery { repository.refreshLocations() } returns Resource.Success(Unit)
        val vm = buildVm()

        vm.snackBarEvents.test {
            vm.refreshAll()
            assertEquals("All locations refreshed", awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `refreshAll error emits error message event`() = runTest {
        coEvery { repository.refreshLocations() } returns Resource.Error("Server error")
        val vm = buildVm()

        vm.snackBarEvents.test {
            vm.refreshAll()
            assertEquals("Server error", awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `isRefreshing is false when refresh completes`() = runTest {
        val vm = buildVm()
        assertFalse(vm.uiState.value.isRefreshing)
        vm.refreshAll()  // completes synchronously with UnconfinedTestDispatcher
        assertFalse(vm.uiState.value.isRefreshing)
    }

    // ─── Helpers ─────────────────────────────────────────────────────────────

    private fun buildVm() = SettingsViewModel(preferences, repository)

    private fun sampleLocation(lastUpdated: Long = 0L) = SolarLocation(
        id = "london_gb",    name = "London", country = "England, United Kingdom",
        latitude = 51.5,     longitude = -0.1,
        temperature = 14.0,  feelsLike = 12.0,
        uvIndex = 3.0,       cloudCover = 80,  sunshineHours = 5.0,
        weatherDescription = "Overcast",       weatherIcon = "04d",
        sunriseEpoch = 0L,   sunsetEpoch = 0L,
        lastUpdated = if (lastUpdated > 0) lastUpdated else System.currentTimeMillis()
    )
}