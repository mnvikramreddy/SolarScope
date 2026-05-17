package com.solarscope.core.network.dto

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/** Top-level response from geocoding-api.open-meteo.com/v1/search */
@JsonClass(generateAdapter = true)
data class GeocodingResponseDto(
    @Json(name = "results") val results: List<CityResultDto>? = null
)

@JsonClass(generateAdapter = true)
data class CityResultDto(
    @Json(name = "id")           val id: Long,
    @Json(name = "name")         val name: String,
    @Json(name = "country")      val country: String,
    @Json(name = "country_code") val countryCode: String,
    @Json(name = "latitude")     val latitude: Double,
    @Json(name = "longitude")    val longitude: Double,
    @Json(name = "population")   val population: Int? = null,
    @Json(name = "admin1")       val region: String? = null   // state / province
)
