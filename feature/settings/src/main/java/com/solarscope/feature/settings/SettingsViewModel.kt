package com.solarscope.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.solarscope.core.domain.Resource
import com.solarscope.core.domain.repository.SolarRepository
import com.solarscope.core.domain.repository.SortOrder
import com.solarscope.core.domain.repository.TemperatureUnit
import com.solarscope.core.domain.repository.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

data class SettingsUiState(
    val temperatureUnit:      TemperatureUnit = TemperatureUnit.CELSIUS,
    val sortOrder:            SortOrder       = SortOrder.SOLAR_SCORE_DESC,
    val cachedLocationCount:  Int             = 0,
    val favoritesCount:       Int             = 0,
    val lastRefreshed:        String          = "Never",
    val isRefreshing:         Boolean         = false,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferences: UserPreferencesRepository,
    private val repository: SolarRepository
) : ViewModel() {

    private val _state = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _state.asStateFlow()

    private val _snackBarEvents = Channel<String>(Channel.BUFFERED)
    val snackBarEvents = _snackBarEvents.receiveAsFlow()

    private val timeFmt = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault())

    init {
        preferences.preferences
            .onEach { prefs ->
                _state.update { it.copy(temperatureUnit = prefs.temperatureUnit, sortOrder = prefs.sortOrder) }
            }.launchIn(viewModelScope)

        repository.getLocations()
            .onEach { locations ->
                val lastEpoch = locations.maxOfOrNull { it.lastUpdated } ?: 0L
                _state.update {
                    it.copy(
                        cachedLocationCount = locations.size,
                        lastRefreshed = if (lastEpoch > 0) timeFmt.format(Date(lastEpoch)) else "Never"
                    )
                }
            }.launchIn(viewModelScope)

        repository.getFavorites()
            .onEach { favs -> _state.update { it.copy(favoritesCount = favs.size) } }
            .launchIn(viewModelScope)
    }

    fun setTemperatureUnit(unit: TemperatureUnit) {
        viewModelScope.launch { preferences.setTemperatureUnit(unit) }
    }

    fun setSortOrder(order: SortOrder) {
        viewModelScope.launch { preferences.setSortOrder(order) }
    }

    fun refreshAll() {
        viewModelScope.launch {
            _state.update { it.copy(isRefreshing = true) }
            val msg = when (val result = repository.refreshLocations()) {
                is Resource.Success -> "All locations refreshed"
                is Resource.Error   -> result.message
                Resource.Loading    -> null
            }
            msg?.let { _snackBarEvents.send(it) }
            _state.update { it.copy(isRefreshing = false) }
        }
    }
}
