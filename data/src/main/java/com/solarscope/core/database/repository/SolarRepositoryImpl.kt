package com.solarscope.core.database.repository

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.solarscope.core.common.Constants
import com.solarscope.core.domain.Resource
import com.solarscope.core.database.dao.LocationDao
import com.solarscope.core.database.entity.LocationEntity
import com.solarscope.core.domain.model.DailyForecast
import com.solarscope.core.domain.model.SolarLocation
import com.solarscope.core.domain.model.SolarRating
import com.solarscope.core.domain.repository.SolarRepository
import com.solarscope.core.domain.repository.SortOrder
import com.solarscope.core.network.api.WeatherApiService
import com.solarscope.core.network.dto.OpenMeteoWeatherDto
import com.solarscope.core.network.util.DateParser
import com.solarscope.core.network.util.DateParser.parseIso
import com.solarscope.core.network.util.WmoMapper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SolarRepositoryImpl @Inject constructor(
    private val api: WeatherApiService,
    private val dao: LocationDao,
) : SolarRepository {

    // Seed cities with known lat/lon — used for the default browse list
    private data class SeedCity(val id: String, val name: String, val country: String, val lat: Double, val lon: Double)

/*
    private val seedCities = listOf(
        SeedCity("phoenix_us",     "Phoenix",     "Arizona, United States",    33.45, -112.07),
        SeedCity("los_angeles_us", "Los Angeles", "California, United States", 34.05, -118.24),
        SeedCity("seattle_us",     "Seattle",     "Washington, United States", 47.61, -122.33),
        SeedCity("london_gb",      "London",      "England, United Kingdom",   51.51,   -0.13),
        SeedCity("dubai_ae",       "Dubai",       "Dubai, United Arab Emirates", 25.20, 55.27),
        SeedCity("tokyo_jp",       "Tokyo",       "Tokyo, Japan",              35.69,  139.69),
        SeedCity("sydney_au",      "Sydney",      "New South Wales, Australia",-33.87, 151.21),
        SeedCity("cairo_eg",       "Cairo",       "Cairo, Egypt",              30.06,   31.25),
        SeedCity("reykjavik_is",   "Reykjavik",   "Iceland",                   64.13,  -21.82),
        SeedCity("singapore_sg",   "Singapore",   "Singapore",                  1.35,  103.82),
        SeedCity("berlin_de",      "Berlin",      "Berlin, Germany",           52.52,   13.40),
        SeedCity("madrid_es",      "Madrid",      "Community of Madrid, Spain",40.42,   -3.70),
        SeedCity("mumbai_in",      "Mumbai",      "Maharashtra, India",        19.08,   72.88),
        SeedCity("nairobi_ke",     "Nairobi",     "Nairobi, Kenya",            -1.29,   36.82),
        SeedCity("lima_pe",        "Lima",        "Lima Region, Peru",        -12.05,  -77.04)
    )
*/

    // ─── Repository interface ─────────────────────────────────────────────────

    override fun getLocations(): Flow<List<SolarLocation>> =
        dao.observeAll().map { it.map { e -> e.toDomain() } }

    override fun getFavorites(): Flow<List<SolarLocation>> =
        dao.observeFavorites().map { it.map { e -> e.toDomain() } }

    override fun getLocationDetail(id: String): Flow<Resource<SolarLocation>> = flow {
        emit(Resource.Loading)
        val cached = dao.getById(id)
        if (cached != null) {
            emit(Resource.Success(cached.toDomain()))
            if (isStale(cached.lastUpdated)) {
                try {
                    val fresh = api.getWeather(cached.latitude, cached.longitude)
                    val updatedEntity = LocationEntity.fromDomain(fresh.toSolarLocation(id, cached.name, cached.country, cached.isFavorite))
                    dao.insert(updatedEntity)
                    emit(Resource.Success(updatedEntity.toDomain()))
                }catch (e: CancellationException) {
                    throw e  // Don't catch cancellations — they should propagate immediately
                }catch (e: Exception) {
                    emit(Resource.Error("Failed to refresh data", e))
                }
            }
        } else {
            emit(Resource.Error("Location not found"))
        }
    }.flowOn(Dispatchers.IO)

    override fun getDailyForecast(latitude: Double, longitude: Double): Flow<Resource<List<DailyForecast>>> = flow {
        emit(Resource.Loading)
        try {
            val response = api.getWeather(latitude, longitude)
            emit(Resource.Success(response.toDailyForecasts()))
        } catch (e: IOException) {
            emit(Resource.Error("No internet — unable to load forecast", e))
        } catch (e: Exception) {
            emit(Resource.Error(e.message ?: "Forecast failed", e))
        }
    }.flowOn(Dispatchers.IO)

    /**
     * Two-step strategy:
     * 1. Pre-seed the DB immediately with built-in data if empty (app always starts usable).
     * 2. Refresh each seed city from Open-Meteo (no API key needed).
     */
    override suspend fun refreshLocations(): Resource<Unit> = withContext(Dispatchers.IO) {
        //if (dao.countAll() == 0) dao.insertAll(offlineSeedData())

        val locations = dao.getAll()
        if(locations.isEmpty()){
            return@withContext Resource.Success(Unit)
        }
       // val cities = dao.observeAll().firstOrNull() ?: return@withContext Resource.Error("Failed to load locations from database.")
        return@withContext try {
            val semaphore = Semaphore(5)  // Limit concurrent API calls to avoid overwhelming the service
            val results = coroutineScope {
                locations.map { city ->
                   async {
                       semaphore.withPermit {
                           runCatching {
                               val existing = dao.getById(city.id)
                               val weather = api.getWeather(city.latitude, city.longitude)
                               val fresh = weather.toSolarLocation(
                                   city.id,
                                   city.name,
                                   city.country,
                                   existing?.isFavorite ?: false,
                               )
                               if(existing!= null){
                                   dao.updateWeatherData(
                                       id = city.id,
                                       temperature = fresh.temperature,
                                       feelsLike = fresh.feelsLike,
                                       uvIndex = fresh.uvIndex,
                                       cloudCover = fresh.cloudCover,
                                       sunshineHours = fresh.sunshineHours,
                                       weatherDescription = fresh.weatherDescription,
                                       weatherIcon = fresh.weatherIcon,
                                       sunriseEpoch = fresh.sunriseEpoch,
                                       sunsetEpoch = fresh.sunsetEpoch,
                                       lastUpdated = fresh.lastUpdated
                                   )
                               }else{
                                   dao.insert(
                                       LocationEntity.fromDomain(
                                           fresh
                                       )
                                   )
                               }
                           }.isSuccess
                       }
                   }
                }.awaitAll()
            }
            val ok = results.count { it }
            if (ok > 0) Resource.Success(Unit) else Resource.Error("No network — showing built-in data.")
        } catch (e: IOException) {
            Resource.Error("No internet connection — showing cached data.")
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Refresh failed")
        }
    }

    override suspend fun toggleFavorite(locationId: String) = withContext(Dispatchers.IO) {
        val current = dao.getById(locationId) ?: return@withContext
        dao.setFavorite(locationId, !current.isFavorite)
    }

    override suspend fun deleteLocation(locationId: String) {
        dao.deleteById(locationId)
    }

    override fun getPagingSource(
        sortOrder: SortOrder,
        rating: SolarRating?
    ): PagingSource<Int, SolarLocation> {
       return MappedPagingSource(dao.pagingSource(sortOrder.name, rating?.name))
    }

    // ─── Mapping ─────────────────────────────────────────────────────────────

    private fun OpenMeteoWeatherDto.toSolarLocation(
        id: String, name: String, country: String, isFavorite: Boolean
    ): SolarLocation {
        val cur = current
        val sunriseEpoch  = daily.sunrise.firstOrNull()?.let { parseIso(it) } ?: 0L
        val sunsetEpoch   = daily.sunset.firstOrNull()?.let { parseIso(it) } ?: 0L
        val sunshineHours = if (sunriseEpoch in 1..<sunsetEpoch)
            ((sunsetEpoch - sunriseEpoch) / 3600.0) * (1.0 - cur.cloudCover / 100.0)
        else 8.0

        return SolarLocation(
            id = id, name = name, country = country,
            latitude = latitude, longitude = longitude,
            temperature = cur.temperature,
            feelsLike = cur.apparentTemperature,
            uvIndex = cur.uvIndex,
            cloudCover = cur.cloudCover,
            sunshineHours = sunshineHours,
            weatherDescription = WmoMapper.toDescription(cur.weatherCode),
            weatherIcon = WmoMapper.toIconCode(cur.weatherCode),
            sunriseEpoch = sunriseEpoch,
            sunsetEpoch = sunsetEpoch,
            isFavorite = isFavorite,
            lastUpdated = System.currentTimeMillis()
        )
    }

    private fun OpenMeteoWeatherDto.toDailyForecasts(): List<DailyForecast> {
        val d = daily
        return d.time.indices.map { i ->
            val sunriseEpoch = d.sunrise.getOrNull(i)?.let { parseIso(it) } ?: 0L
            val sunsetEpoch = d.sunset.getOrNull(i)?.let { parseIso(it) } ?: 0L
            val daylightHours = if (sunriseEpoch in 1..<sunsetEpoch)
                (sunsetEpoch - sunriseEpoch) / 3600.0
            else 12.0
            DailyForecast(
                dateEpoch = parseIso("${d.time[i]}T12:00"),
                temperatureMin = d.tempMin.getOrElse(i) { 0.0 },
                temperatureMax = d.tempMax.getOrElse(i) { 0.0 },
                uvIndex = d.uvIndexMax.getOrElse(i) { 0.0 },
                cloudCover = 0,
                sunshineHours = daylightHours,
                weatherDescription = WmoMapper.toDescription(d.weatherCode.getOrElse(i) { 0 }),
                weatherIcon = WmoMapper.toIconCode(d.weatherCode.getOrElse(i) { 0 })
            )
        }.take(7)
    }

    private fun isStale(lastUpdated: Long): Boolean =
        System.currentTimeMillis() - lastUpdated > TimeUnit.MINUTES.toMillis(Constants.CACHE_DURATION_MINUTES)

    // ─── Offline seed data ────────────────────────────────────────────────────
    private fun offlineSeedData(): List<LocationEntity> {
        val now = System.currentTimeMillis() - TimeUnit.HOURS.toMillis(1)
        return listOf(
            seed("phoenix_us",     "Phoenix",     "Arizona, United States",     33.45, -112.07, 41.0, 44.0, 10.0,  5, 13.5, "Clear sky",       "01d", now),
            seed("los_angeles_us", "Los Angeles", "California, United States",  34.05, -118.24, 28.0, 30.0,  7.5, 20, 11.2, "Partly cloudy",   "02d", now),
            seed("seattle_us",     "Seattle",     "Washington, United States",  47.61, -122.33, 18.0, 16.0,  3.0, 75,  4.8, "Overcast",        "04d", now),
            seed("london_gb",      "London",      "England, United Kingdom",    51.51,   -0.13, 14.0, 12.0,  3.5, 70,  5.2, "Overcast",        "04d", now),
            seed("dubai_ae",       "Dubai",       "Dubai, United Arab Emirates",25.20,   55.27, 42.0, 46.0, 10.5,  5, 14.0, "Clear sky",       "01d", now),
            seed("tokyo_jp",       "Tokyo",       "Tokyo, Japan",               35.69,  139.69, 29.0, 33.0,  6.0, 45,  8.5, "Partly cloudy",   "02d", now),
            seed("sydney_au",      "Sydney",      "New South Wales, Australia",-33.87,  151.21, 17.0, 15.0,  4.0, 30,  9.1, "Partly cloudy",   "02d", now),
            seed("cairo_eg",       "Cairo",       "Cairo, Egypt",               30.06,   31.25, 36.0, 38.0,  9.0, 10, 13.2, "Clear sky",       "01d", now),
            seed("reykjavik_is",   "Reykjavik",   "Iceland",                    64.13,  -21.82,  8.0,  5.0,  1.5, 60, 19.0, "Partly cloudy",   "02d", now),
            seed("singapore_sg",   "Singapore",   "Singapore",                   1.35,  103.82, 31.0, 35.0,  5.0, 65,  7.2, "Light rain",      "10d", now),
            seed("berlin_de",      "Berlin",      "Berlin, Germany",            52.52,   13.40, 22.0, 20.0,  5.0, 40,  9.0, "Partly cloudy",   "02d", now),
            seed("madrid_es",      "Madrid",      "Community of Madrid, Spain", 40.42,   -3.70, 33.0, 31.0,  8.5, 10, 12.8, "Clear sky",       "01d", now),
            seed("mumbai_in",      "Mumbai",      "Maharashtra, India",         19.08,   72.88, 30.0, 36.0,  4.0, 80,  6.0, "Heavy rain",      "10d", now),
            seed("nairobi_ke",     "Nairobi",     "Nairobi, Kenya",             -1.29,   36.82, 22.0, 20.0,  6.5, 40, 11.5, "Partly cloudy",   "02d", now),
            seed("lima_pe",        "Lima",        "Lima Region, Peru",         -12.05,  -77.04, 17.0, 15.0,  2.5, 85,  4.0, "Mist",            "50d", now)
        )
    }

    private fun seed(
        id: String, name: String, country: String,
        lat: Double, lon: Double,
        temp: Double, feelsLike: Double,
        uvIndex: Double, cloudCover: Int, sunshineHours: Double,
        description: String, icon: String, updatedAt: Long
    ) = LocationEntity(
        id = id, name = name, country = country,
        latitude = lat, longitude = lon,
        temperature = temp, feelsLike = feelsLike,
        uvIndex = uvIndex, cloudCover = cloudCover, sunshineHours = sunshineHours,
        weatherDescription = description, weatherIcon = icon,
        sunriseEpoch = 0L, sunsetEpoch = 0L,
        isFavorite = false, lastUpdated = updatedAt
    )
}

class MappedPagingSource(
    private val original: PagingSource<Int, LocationEntity>
) : PagingSource<Int, SolarLocation>() {

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, SolarLocation> {
        return when (val result = original.load(params)) {
            is LoadResult.Page -> LoadResult.Page(
                data = result.data.map { it.toDomain() },
                prevKey = result.prevKey,
                nextKey = result.nextKey
            )

            is LoadResult.Error -> LoadResult.Error(result.throwable)
            is LoadResult.Invalid -> LoadResult.Invalid()
        }
    }

    override fun getRefreshKey(state: PagingState<Int, SolarLocation>): Int? = null

    init {
        original.registerInvalidatedCallback { invalidate() }
    }
}
