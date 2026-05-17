package com.solarscope.core.database.paging

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.solarscope.core.common.Constants
import com.solarscope.core.database.dao.LocationDao
import com.solarscope.core.database.entity.LocationEntity
import com.solarscope.core.domain.model.SolarLocation
import com.solarscope.core.network.api.GeocodingApiService
import com.solarscope.core.network.api.WeatherApiService
import com.solarscope.core.network.dto.CityResultDto
import com.solarscope.core.network.dto.OpenMeteoWeatherDto
import com.solarscope.core.network.util.WmoMapper
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.TimeUnit
import javax.inject.Inject

/**
 * Paging 3 source that searches the Open-Meteo Geocoding API.
 *
 * Strategy:
 * 1. Request up to 100 results for the query in the FIRST page load.
 * 2. Slice that result list locally to simulate offset-based pagination (10 per page).
 * 3. For each city result, fetch live weather from Open-Meteo and cache in Room.
 * 4. On [IOException] (offline), fall back to Room's [LocationDao.searchByName].
 */
class CitySearchPagingSource(
    private val geocodingApi: GeocodingApiService,
    private val weatherApi: WeatherApiService,
    private val dao: LocationDao,
    val query: String
) : PagingSource<Int, SolarLocation>() {

    // We load all geocoding results at once on the first page, then slice locally.
    private var allResults: List<CityResultDto>? = null

    override fun getRefreshKey(state: PagingState<Int, SolarLocation>): Int? =
        state.anchorPosition?.let { anchor ->
            val page = state.closestPageToPosition(anchor)
            page?.prevKey?.plus(Constants.PAGE_SIZE) ?: page?.nextKey?.minus(Constants.PAGE_SIZE)
        }

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, SolarLocation> {
        val offset = params.key ?: 0

        return try {
            // ── 1. Fetch geocoding results (cached after first call) ──────────
            if (allResults == null) {
                val response = geocodingApi.searchCities(name = query, count = 100)
                allResults = response.results ?: emptyList()
            }
            val page = (allResults ?: emptyList())
                .drop(offset)
                .take(params.loadSize)

            // ── 2. For each city, get live weather (or use stale cache) ───────
            val locations = page.map { city ->
                val cached = dao.getById(generateId(city))
                if (cached != null && !isStale(cached.lastUpdated)) {
                    cached.toDomain()
                } else {
                    runCatching {
                        val weather = weatherApi.getWeather(city.latitude, city.longitude)
                        val location = merge(city, weather)
                        dao.insert(LocationEntity.fromDomain(location))
                        location
                    }.getOrElse {
                        // Weather fetch failed — create a minimal location from geocoding data
                        city.toBasicSolarLocation()
                    }
                }
            }

            val total = allResults?.size ?: 0
            LoadResult.Page(
                data = locations,
                prevKey = if (offset == 0) null else offset - params.loadSize,
                nextKey = if (offset + params.loadSize >= total) null else offset + params.loadSize
            )

        } catch (e: IOException) {
            // ── 3. Offline fallback: search Room cache ────────────────────────
            val cached = dao.searchByName(query, limit = params.loadSize, offset = offset)
            if (cached.isNotEmpty() || offset == 0) {
                LoadResult.Page(
                    data = cached.map { it.toDomain() },
                    prevKey = if (offset == 0) null else offset - params.loadSize,
                    nextKey = if (cached.size < params.loadSize) null else offset + params.loadSize
                )
            } else {
                LoadResult.Error(IOException("Offline and no cached data for \"$query\""))
            }
        } catch (e: Exception) {
            LoadResult.Error(e)
        }
    }

    // ─── Mapping helpers ─────────────────────────────────────────────────────

//    private fun generateId(city: CityResultDto) =
//        "${city.name.lowercase().replace(" ", "_")}_${city.countryCode.lowercase()}"

    private fun generateId(city: CityResultDto) = "geo_${city.id}"

    private fun buildDisplayCountry(city: CityResultDto): String =
        listOfNotNull(city.region?.takeIf { it.isNotBlank() }, city.country)
            .joinToString(", ")

    private fun isStale(lastUpdated: Long): Boolean =
        System.currentTimeMillis() - lastUpdated > TimeUnit.MINUTES.toMillis(Constants.CACHE_DURATION_MINUTES)

    private fun merge(city: CityResultDto, weather: OpenMeteoWeatherDto): SolarLocation {
        val cur = weather.current
        val daily = weather.daily
        val sunriseEpoch = daily.sunrise.firstOrNull()?.let { parseIso(it) } ?: 0L
        val sunsetEpoch = daily.sunset.firstOrNull()?.let { parseIso(it) } ?: 0L
        val sunshineHours = if (sunriseEpoch in 1..<sunsetEpoch)
            ((sunsetEpoch - sunriseEpoch) / 3600.0) * (1.0 - cur.cloudCover / 100.0)
        else 8.0

        return SolarLocation(
            id = generateId(city),
            name = city.name,
            country = buildDisplayCountry(city),
            latitude = city.latitude,
            longitude = city.longitude,
            temperature = cur.temperature,
            feelsLike = cur.apparentTemperature,
            uvIndex = cur.uvIndex,
            cloudCover = cur.cloudCover,
            sunshineHours = sunshineHours,
            weatherDescription = WmoMapper.toDescription(cur.weatherCode),
            weatherIcon = WmoMapper.toIconCode(cur.weatherCode),
            sunriseEpoch = sunriseEpoch,
            sunsetEpoch = sunsetEpoch,
            isFavorite = false,
            lastUpdated = System.currentTimeMillis()
        )
    }

    /** Minimal location when weather fetch fails — just shows the city name. */
    private fun CityResultDto.toBasicSolarLocation() = SolarLocation(
        id = generateId(this),
        name = name,
        country = buildDisplayCountry(this),
        latitude = latitude,
        longitude = longitude,
        temperature = 0.0,
        feelsLike = 0.0,
        uvIndex = 0.0,
        cloudCover = 0,
        sunshineHours = 0.0,
        weatherDescription = "Loading…",
        weatherIcon = "01d",
        sunriseEpoch = 0L,
        sunsetEpoch = 0L,
        isFavorite = false,
        lastUpdated = System.currentTimeMillis() - TimeUnit.HOURS.toMillis(2)
    )

    companion object {
        private val isoFmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm", Locale.getDefault())
        fun parseIso(s: String): Long =
            runCatching { isoFmt.parse(s)!!.time / 1000L }.getOrDefault(0L)
    }
}

// ─── Factory — injected into HomeViewModel via Hilt ──────────────────────────

class CitySearchPagingSourceFactory @Inject constructor(
    private val geocodingApi: GeocodingApiService,
    private val weatherApi: WeatherApiService,
    private val dao: LocationDao
) {
    fun create(query: String) = CitySearchPagingSource(geocodingApi, weatherApi, dao, query)
}
