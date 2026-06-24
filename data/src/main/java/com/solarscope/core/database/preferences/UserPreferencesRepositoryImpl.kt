package com.solarscope.core.database.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.solarscope.core.common.Constants
import com.solarscope.core.domain.repository.SortOrder
import com.solarscope.core.domain.repository.TemperatureUnit
import com.solarscope.core.domain.repository.UserPreferences
import com.solarscope.core.domain.repository.UserPreferencesRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = Constants.PREFERENCES_NAME)

@Singleton
class UserPreferencesRepositoryImpl @Inject constructor(
   @ApplicationContext private val context: Context
) : UserPreferencesRepository {

    private val temperatureUnitKey = stringPreferencesKey("temperature_unit")
    private val sortOrderKey = stringPreferencesKey("sort_order")

    override val preferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            temperatureUnit = prefs[temperatureUnitKey]?.let { runCatching { TemperatureUnit.valueOf(it) }.getOrNull() }
                ?: TemperatureUnit.CELSIUS,
            sortOrder = prefs[sortOrderKey]?.let { runCatching { SortOrder.valueOf(it) }.getOrNull() }
                ?: SortOrder.SOLAR_SCORE_DESC
        )
    }

    override suspend fun setTemperatureUnit(unit: TemperatureUnit) {
        context.dataStore.edit { it[temperatureUnitKey] = unit.name }
    }

    override suspend fun setSortOrder(order: SortOrder) {
        context.dataStore.edit { it[sortOrderKey] = order.name }
    }
}
