package com.solarscope.core.network.dto

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/**
 * Response from api.open-meteo.com/v1/forecast
 * We request: current=temperature_2m,apparent_temperature,cloud_cover,uv_index,weather_code
 *             daily=temperature_2m_max,temperature_2m_min,uv_index_max,weather_code,sunrise,sunset
 */
@JsonClass(generateAdapter = true)
data class OpenMeteoWeatherDto(
    @Json(name = "latitude")  val latitude: Double,
    @Json(name = "longitude") val longitude: Double,
    @Json(name = "timezone")  val timezone: String,
    @Json(name = "current")   val current: CurrentDataDto,
    @Json(name = "daily")     val daily: DailyDataDto
)

@JsonClass(generateAdapter = true)
data class CurrentDataDto(
    @Json(name = "temperature_2m")      val temperature: Double,
    @Json(name = "apparent_temperature") val apparentTemperature: Double,
    @Json(name = "cloud_cover")         val cloudCover: Int,
    @Json(name = "uv_index")            val uvIndex: Double,
    @Json(name = "weather_code")        val weatherCode: Int
)

@JsonClass(generateAdapter = true)
data class DailyDataDto(
    @Json(name = "time")              val time: List<String>,
    @Json(name = "temperature_2m_max") val tempMax: List<Double>,
    @Json(name = "temperature_2m_min") val tempMin: List<Double>,
    @Json(name = "uv_index_max")      val uvIndexMax: List<Double>,
    @Json(name = "weather_code")      val weatherCode: List<Int>,
    @Json(name = "sunrise")           val sunrise: List<String>,
    @Json(name = "sunset")            val sunset: List<String>
)
