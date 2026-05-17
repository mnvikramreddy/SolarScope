package com.solarscope.feature.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.solarscope.core.domain.Resource
import com.solarscope.core.domain.model.DailyForecast
import com.solarscope.core.domain.model.SolarLocation
import com.solarscope.core.domain.repository.SolarRepository
import com.solarscope.core.domain.repository.TemperatureUnit
import com.solarscope.core.domain.repository.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DetailUiState(
    val location: SolarLocation? = null,
    val forecast: List<DailyForecast> = emptyList(),
    val temperatureUnit: TemperatureUnit = TemperatureUnit.CELSIUS,
    val isLoading: Boolean = true,
    val isForecastLoading: Boolean = true,
    val errorMessage: String? = null,
    val forecastError: String? = null
)

@HiltViewModel
class DetailViewModel @Inject constructor(
    private val repository: SolarRepository,
    private val preferences: UserPreferencesRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val locationId: String = checkNotNull(savedStateHandle["locationId"])

    private val _state = MutableStateFlow(DetailUiState())
    val state: StateFlow<DetailUiState> = _state.asStateFlow()

    init {
        loadLocation()
        preferences.preferences
            .onEach { prefs -> _state.update { it.copy(temperatureUnit = prefs.temperatureUnit) } }
            .launchIn(viewModelScope)
    }

    private fun loadLocation() {
        viewModelScope.launch {
            repository.getLocationDetail(locationId).collect { resource ->
                when (resource) {
                    Resource.Loading -> _state.update { it.copy(isLoading = it.location == null) }
                    is Resource.Success -> {
                        _state.update { it.copy(location = resource.data, isLoading = false) }
                        loadForecast(resource.data.latitude, resource.data.longitude)
                    }

                    is Resource.Error -> _state.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = resource.message
                        )
                    }
                }
            }
        }
    }

    private fun loadForecast(lat: Double, lon: Double) {
        viewModelScope.launch {
            repository.getDailyForecast(lat, lon).collect { resource ->
                when (resource) {
                    Resource.Loading -> _state.update { it.copy(isForecastLoading = true) }
                    is Resource.Success -> _state.update {
                        it.copy(
                            forecast = resource.data,
                            isForecastLoading = false,
                            forecastError = null
                        )
                    }

                    is Resource.Error -> _state.update {
                        it.copy(
                            isForecastLoading = false,
                            forecastError = resource.message
                        )
                    }
                }
            }
        }
    }

    fun onFavoriteToggle() {
        viewModelScope.launch { repository.toggleFavorite(locationId) }
    }

    fun retry() {
        _state.update { it.copy(errorMessage = null, isLoading = true) }; loadLocation()
    }
}
