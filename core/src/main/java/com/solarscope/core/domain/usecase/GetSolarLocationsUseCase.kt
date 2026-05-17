package com.solarscope.core.domain.usecase

import com.solarscope.core.domain.model.SolarLocation
import com.solarscope.core.domain.model.SolarRating
import com.solarscope.core.domain.repository.SolarRepository
import com.solarscope.core.domain.repository.SortOrder
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

data class LocationFilter(
    val query: String = "",
    val rating: SolarRating? = null,
    val sortOrder: SortOrder = SortOrder.SOLAR_SCORE_DESC
)

class GetSolarLocationsUseCase @Inject constructor(
    private val repository: SolarRepository
) {
    operator fun invoke(filter: LocationFilter = LocationFilter()): Flow<List<SolarLocation>> {
        return repository.getLocations().map { locations ->
            locations
                .filter { location ->
                    val matchesQuery = filter.query.isBlank() ||
                            location.name.contains(filter.query, ignoreCase = true) ||
                            location.country.contains(filter.query, ignoreCase = true)
                    val matchesRating = filter.rating == null || location.solarRating == filter.rating
                    matchesQuery && matchesRating
                }
                .sortedWith(
                    when (filter.sortOrder) {
                        SortOrder.SOLAR_SCORE_DESC -> compareByDescending { it.solarScore }
                        SortOrder.NAME_ASC -> compareBy { it.name }
                        SortOrder.TEMPERATURE_DESC -> compareByDescending { it.temperature }
                    }
                )
        }
    }
}
