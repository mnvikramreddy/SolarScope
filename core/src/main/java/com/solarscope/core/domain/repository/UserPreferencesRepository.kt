package com.solarscope.core.domain.repository

import kotlinx.coroutines.flow.Flow

enum class TemperatureUnit { CELSIUS, FAHRENHEIT }
enum class SortOrder { SOLAR_SCORE_DESC, NAME_ASC, TEMPERATURE_DESC }

data class UserPreferences(
    val temperatureUnit: TemperatureUnit = TemperatureUnit.CELSIUS,
    val sortOrder: SortOrder = SortOrder.SOLAR_SCORE_DESC
)

interface UserPreferencesRepository {
    val preferences: Flow<UserPreferences>
    suspend fun setTemperatureUnit(unit: TemperatureUnit)
    suspend fun setSortOrder(order: SortOrder)
}
