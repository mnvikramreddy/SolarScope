package com.solarscope.feature.home

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.solarscope.core.common.Constants
import com.solarscope.core.domain.Resource
import com.solarscope.core.domain.model.SolarLocation
import com.solarscope.core.domain.model.SolarRating
import com.solarscope.core.domain.network.NetworkMonitor
import com.solarscope.core.domain.paging.CitySearchPagingSourceFactory
import com.solarscope.core.domain.repository.SolarRepository
import com.solarscope.core.domain.repository.SortOrder
import com.solarscope.core.domain.repository.UserPreferencesRepository
import com.solarscope.core.domain.usecase.GetSolarLocationsUseCase
import com.solarscope.core.domain.usecase.LocationFilter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val getLocations: GetSolarLocationsUseCase,
    private val repository: SolarRepository,
    private val preferences: UserPreferencesRepository,
    networkMonitor: NetworkMonitor,
    private val pagingSourceFactory: CitySearchPagingSourceFactory,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val _state = MutableStateFlow(HomeUiState(query = savedStateHandle[KEY_QUERY] ?: ""))
    val uiState: StateFlow<HomeUiState> = _state.asStateFlow()

    private val _snackBarEvents = Channel<String>(Channel.BUFFERED)
    val snackBarEvents = _snackBarEvents.receiveAsFlow()

    // ─── Search paging: debounce only the query string ────────────────────────
    // Using _query directly (not _state) avoids triggering the 300ms debounce
    // window on every unrelated state change (isRefreshing, offline flag, etc.)
    val searchPagingFlow: StateFlow<PagingData<SolarLocation>> =
        _state.map { it.query }
            .distinctUntilChanged()
            .debounce(Constants.SEARCH_DEBOUNCE_MS)    // ← debounce only query
            .filter { it.isNotBlank() }
            .flatMapLatest { query ->
                Pager(
                    config = PagingConfig(
                        pageSize = Constants.PAGE_SIZE,
                        enablePlaceholders = false
                    ),
                    pagingSourceFactory = { pagingSourceFactory.create(query) }
                ).flow
            }
            .cachedIn(viewModelScope)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PagingData.empty())

    init {
        // Browse-mode locations: reactive to query, filter, and sort preference
        combine(
            _state.map { it.query }.debounce(Constants.SEARCH_DEBOUNCE_MS).distinctUntilChanged(),
            _state.map { it.ratingFilter }.distinctUntilChanged(),
            preferences.preferences
        ) { q, rating, prefs ->
            LocationFilter(
                query = if (q.isBlank()) q else "",  // only filter locally when browsing
                rating = rating,
                sortOrder = prefs.sortOrder
            )
        }.debounce(Constants.SEARCH_DEBOUNCE_MS)
            .flatMapLatest { filter -> getLocations(filter) }
            .onEach { locations ->
                _state.update {
                    it.copy(locations = if (it.query.isBlank()) locations else emptyList())
                }
            }.launchIn(viewModelScope)

        // Favorites
        repository.getFavorites()
            .onEach { favs -> _state.update { it.copy(favorites = favs) } }
            .launchIn(viewModelScope)

        // User preferences (temperature unit + sort order)
        preferences.preferences
            .onEach { prefs ->
                _state.update {
                    it.copy(
                        temperatureUnit = prefs.temperatureUnit,
                        sortOrder = prefs.sortOrder
                    )
                }
            }.launchIn(viewModelScope)

        // Network connectivity
        networkMonitor.isOnline
            .distinctUntilChanged()
            .onEach { online ->
                _state.update { it.copy(isOffline = !online) }
                if (online) refresh()
            }.launchIn(viewModelScope)
    }

    fun onQueryChange(query: String) {
        // Persist query via SavedStateHandle — survives process death
        savedStateHandle[KEY_QUERY] = query
        _state.update { it.copy(query = query) }
    }

    fun onRatingFilterChange(rating: SolarRating?) {
        _state.update { it.copy(ratingFilter = rating) }
    }

    fun onSortOrderChange(order: SortOrder) {
        viewModelScope.launch { preferences.setSortOrder(order) }
    }

    fun onFavoriteToggle(id: String) {
        viewModelScope.launch { repository.toggleFavorite(id) }
    }

    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(isRefreshing = true) }
            val message = when (val result = repository.refreshLocations()) {
                is Resource.Error -> "Failed to refresh: ${result.message ?: "Unknown error"}"
                is Resource.Success -> "Locations refreshed successfully"
                else -> null
            }
            message?.let { _snackBarEvents.send(it) }
            _state.update {
                it.copy(
                    isRefreshing = false,
                )
            }
        }
    }

    companion object {
        private const val KEY_QUERY = "search_query"
    }
}
