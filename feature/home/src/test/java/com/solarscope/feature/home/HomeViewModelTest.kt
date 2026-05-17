package com.solarscope.feature.home

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.solarscope.core.domain.Resource
import com.solarscope.core.database.paging.CitySearchPagingSourceFactory
import com.solarscope.core.domain.model.SolarLocation
import com.solarscope.core.domain.repository.SolarRepository
import com.solarscope.core.domain.repository.UserPreferences
import com.solarscope.core.domain.repository.UserPreferencesRepository
import com.solarscope.core.domain.usecase.GetSolarLocationsUseCase
import com.solarscope.core.network.NetworkMonitor
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private val repository: SolarRepository = mockk()
    private val getLocations: GetSolarLocationsUseCase = mockk()
    private val preferences: UserPreferencesRepository = mockk()
    private val networkMonitor: NetworkMonitor = mockk()
    private val pagingFactory: CitySearchPagingSourceFactory = mockk()
    private var savedStateHandle = SavedStateHandle()


    @Before
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        every { networkMonitor.isOnline }    returns flowOf(true)
        every { preferences.preferences }   returns flowOf(UserPreferences())
        every { getLocations(any()) }        returns flowOf(sampleLocations())
        every { repository.getFavorites() } returns flowOf(emptyList())
        every { repository.getLocations() } returns flowOf(sampleLocations())
        coEvery { repository.refreshLocations() } returns Resource.Success(Unit)
    }

    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `initial state shows locations from repository`() = runTest {
        val vm = buildVm()
        advanceUntilIdle()
        vm.uiState.test {
            assertEquals(2, awaitItem().locations.size)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `query change sets query in state`() = runTest {
        val vm = buildVm()
        vm.onQueryChange("Tokyo")
        assertEquals("Tokyo", vm.uiState.value.query)
    }

    @Test
    fun `query is persisted to SavedStateHandle`() = runTest {
        val vm = buildVm()
        vm.onQueryChange("Berlin")
        assertEquals("Berlin", savedStateHandle["search_query"])
    }


    @Test
    fun `favorites update reactively`() = runTest {
        val favs = sampleLocations().map { it.copy(isFavorite = true) }
        every { repository.getFavorites() } returns flowOf(favs)
        val vm = buildVm()
        assertEquals(2, vm.uiState.value.favorites.size)
    }

    @Test
    fun `offline flag set when network reports offline`() = runTest {
        every { networkMonitor.isOnline } returns flowOf(false)
        val vm = buildVm()
        assertTrue(vm.uiState.value.isOffline)
    }


    @Test
    fun `offline device does not trigger refresh`() = runTest {
        every { networkMonitor.isOnline } returns flowOf(false)
        coEvery { repository.refreshLocations() } returns Resource.Success(Unit)
        // Should not throw — refreshLocations is never called when offline
        val vm = buildVm()
        assertTrue(vm.uiState.value.isOffline)
        // Verify no refresh was triggered by checking isRefreshing stayed false
        assertTrue(!vm.uiState.value.isRefreshing)
    }


    @Test
    fun `refresh error is emitted as event`() = runTest {
        coEvery { repository.refreshLocations() } returns Resource.Error("No network")
        val vm = buildVm()

        vm.snackBarEvents.test {
            vm.refresh()
            assertEquals("Failed to refresh: No network", awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }


    @Test
    fun `successful refresh emit success event`() = runTest {
        coEvery { repository.refreshLocations() } returns Resource.Success(Unit)
        val vm = buildVm()

        vm.snackBarEvents.test {
            vm.refresh()
            // No item — success is silent
            assertEquals("Locations refreshed successfully", awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }


    private fun buildVm() = HomeViewModel(getLocations, repository, preferences, networkMonitor, pagingFactory, savedStateHandle )

    private fun sampleLocations() = listOf(
        SolarLocation("phoenix_us", "Phoenix", "US", 33.4, -112.0, 34.0, 38.0, 10.0, 5, 14.0, "Clear", "01d", 0, 0),
        SolarLocation("london_gb",  "London",  "GB", 51.5, -0.1, 14.0, 12.0,  3.0, 80, 5.0, "Overcast", "04d", 0, 0)
    )
}
