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
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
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

    private val _query = savedStateHandle.getStateFlow(KEY_QUERY, "")

    private val _ratingFilter = MutableStateFlow<SolarRating?>(null)

    // private val _state = MutableStateFlow(HomeUiState())
    //  val uiState: StateFlow<HomeUiState> = _state.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    private val _snackBarEvents = Channel<String>(Channel.BUFFERED)
    val snackBarEvents = _snackBarEvents.receiveAsFlow()

    // ─── Search paging: debounce only the query string ────────────────────────
    // Using _query directly (not _state) avoids triggering the 300ms debounce
    // window on every unrelated state change (isRefreshing, offline flag, etc.)
    val searchPagingFlow: StateFlow<PagingData<SolarLocation>> =
        _query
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

    // ─── Single unified paging flow ─────────────────────────────────────────────

    val locationsPagingFlow: StateFlow<PagingData<SolarLocation>> = combine(
        _query.debounce(Constants.SEARCH_DEBOUNCE_MS).distinctUntilChanged(),
        _ratingFilter,
        preferences.preferences
    ) { query, rating, prefs ->
        Triple(query, rating, prefs)
    }
        .distinctUntilChanged()
        .flatMapLatest { (query, rating, prefs) ->
            Pager(
                config = PagingConfig(
                    pageSize = Constants.PAGE_SIZE,
                    enablePlaceholders = false
                ),
                pagingSourceFactory = {
                    if (query.isBlank()) {
                        // Browse mode — read from Room with sort in SQL
                        repository.getPagingSource(prefs.sortOrder, rating)

                    } else {
                        // Search mode — fetch from API
                        pagingSourceFactory.create(query)
                    }
                }
            ).flow
        }
        .cachedIn(viewModelScope)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PagingData.empty())

    // Browse-mode locations: reactive to query, filter, and sort preference
    private val browseContent: StateFlow<List<SolarLocation>> = combine(
        _query.debounce(Constants.SEARCH_DEBOUNCE_MS).distinctUntilChanged(),
        _ratingFilter,
        preferences.preferences
    ) { q, rating, prefs ->
        LocationFilter(
            query = q.ifBlank { "" },  // only filter locally when browsing
            rating = rating,
            sortOrder = prefs.sortOrder
        )
    }.distinctUntilChanged()
        .flatMapLatest { filter -> getLocations(filter) }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000), emptyList()
        )

    val uiState: StateFlow<HomeUiState> = combine(
        browseContent,
        repository.getFavorites(),
        _query,
        _ratingFilter,
        combine(
            preferences.preferences,
            _isRefreshing,
            networkMonitor.isOnline.distinctUntilChanged()
        ) { prefs, isRefresh, online ->
            Triple(prefs, isRefresh, online)
        }
    ) {  locations, favorites, query, ratingFilter, (prefs, isRefresh, online) ->
        HomeUiState(
            locations = locations.toImmutableList(),
            favorites = favorites.toImmutableList(),
            query = query,
            ratingFilter = ratingFilter,
            sortOrder = prefs.sortOrder,
            temperatureUnit = prefs.temperatureUnit,
            isRefreshing = isRefresh,
            isOffline = !online
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    init {
        // Network connectivity
        networkMonitor.isOnline
            .distinctUntilChanged()
            .onEach { online ->
                //_state.update { it.copy(isOffline = !online) }
                if (online) refresh()
            }.launchIn(viewModelScope)
    }

    fun onQueryChange(query: String) {
        // Persist query via SavedStateHandle — survives process death
        savedStateHandle[KEY_QUERY] = query
    }

    fun onRatingFilterChange(rating: SolarRating?) {
        _ratingFilter.value = rating
    }

    fun onSortOrderChange(order: SortOrder) {
        viewModelScope.launch { preferences.setSortOrder(order) }
    }

    fun onFavoriteToggle(id: String) {
        viewModelScope.launch { repository.toggleFavorite(id) }
    }

    fun deleteLocation(id: String) {
        viewModelScope.launch {
            repository.deleteLocation(id)
        }
    }
    fun refresh() {
        viewModelScope.launch {
            _isRefreshing.value = true
            val message = when (val result = repository.refreshLocations()) {
                is Resource.Error -> "Failed to refresh: ${result.message ?: "Unknown error"}"
                is Resource.Success -> "Locations refreshed successfully"
                else -> null
            }
            message?.let { _snackBarEvents.send(it) }
            _isRefreshing.value = false

        }
    }

    companion object {
        private const val KEY_QUERY = "search_query"
    }
}
