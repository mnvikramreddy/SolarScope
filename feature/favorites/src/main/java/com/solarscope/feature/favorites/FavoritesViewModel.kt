package com.solarscope.feature.favorites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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

data class FavoritesUiState(
    val favorites:       List<SolarLocation> = emptyList(),
    val temperatureUnit: TemperatureUnit     = TemperatureUnit.CELSIUS
)

@HiltViewModel
class FavoritesViewModel @Inject constructor(
    private val repository: SolarRepository,
    preferences: UserPreferencesRepository
) : ViewModel() {

    private val _state = MutableStateFlow(FavoritesUiState())
    val uiState: StateFlow<FavoritesUiState> = _state.asStateFlow()

    init {
        repository.getFavorites()
            .onEach { favs -> _state.update { it.copy(favorites = favs) } }
            .launchIn(viewModelScope)

        preferences.preferences
            .onEach { prefs -> _state.update { it.copy(temperatureUnit = prefs.temperatureUnit) } }
            .launchIn(viewModelScope)
    }

    fun removeFavorite(id: String) { viewModelScope.launch { repository.toggleFavorite(id) } }
}
