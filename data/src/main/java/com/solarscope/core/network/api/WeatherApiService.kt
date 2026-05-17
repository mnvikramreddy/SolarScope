package com.solarscope.core.network.api

import com.solarscope.core.network.dto.OpenMeteoWeatherDto
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Weather API — api.open-meteo.com
 * No API key required.
 * Fetches current conditions and a 7-day daily forecast in a single request.
 */
interface WeatherApiService {

    @GET("v1/forecast")
    suspend fun getWeather(
        @Query("latitude")      latitude: Double,
        @Query("longitude")     longitude: Double,
        @Query("current")       current: String =
            "temperature_2m,apparent_temperature,cloud_cover,uv_index,weather_code",
        @Query("daily")         daily: String =
            "temperature_2m_max,temperature_2m_min,uv_index_max,weather_code,sunrise,sunset",
        @Query("timezone")      timezone: String = "auto",
        @Query("forecast_days") forecastDays: Int = 7
    ): OpenMeteoWeatherDto
}
