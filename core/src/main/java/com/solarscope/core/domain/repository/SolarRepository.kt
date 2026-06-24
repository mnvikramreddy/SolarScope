package com.solarscope.core.domain.repository

import androidx.paging.PagingSource
import com.solarscope.core.domain.Resource
import com.solarscope.core.domain.model.DailyForecast
import com.solarscope.core.domain.model.SolarLocation
import com.solarscope.core.domain.model.SolarRating
import kotlinx.coroutines.flow.Flow

interface SolarRepository {
    /** Flow of all locations (with cached weather data) that updates on db changes. */
    fun getLocations(): Flow<List<SolarLocation>>

    /** Flow restricted to favorites only. */
    fun getFavorites(): Flow<List<SolarLocation>>

    /** Single location fetch — emits Loading -> Success/Error. */
    fun getLocationDetail(id: String): Flow<Resource<SolarLocation>>

    /** 7-day forecast for a given location. */
    fun getDailyForecast(latitude: Double, longitude: Double): Flow<Resource<List<DailyForecast>>>

    /** Refresh all known locations from the network. */
    suspend fun refreshLocations(): Resource<Unit>

    suspend fun toggleFavorite(locationId: String)

    suspend fun deleteLocation(locationId: String)

    fun getPagingSource(sortOrder: SortOrder, rating: SolarRating?) : PagingSource<Int, SolarLocation>
}
