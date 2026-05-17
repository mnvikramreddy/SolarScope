package com.solarscope.feature.home

import com.solarscope.core.domain.model.SolarLocation
import com.solarscope.core.domain.model.SolarRating
import com.solarscope.core.domain.repository.SortOrder
import com.solarscope.core.domain.repository.TemperatureUnit

data class HomeUiState(
    val locations:       List<SolarLocation> = emptyList(),
    val favorites:       List<SolarLocation> = emptyList(),
    val query:           String              = "",
    val ratingFilter:    SolarRating?        = null,
    val sortOrder:       SortOrder           = SortOrder.SOLAR_SCORE_DESC,
    val temperatureUnit: TemperatureUnit     = TemperatureUnit.CELSIUS,
    val isLoading:       Boolean             = false,
    val isRefreshing:    Boolean             = false,
    val isOffline:       Boolean             = false,
    val errorMessage:    String?             = null,
)
