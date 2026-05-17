package com.solarscope.core.network.api

import com.solarscope.core.network.dto.GeocodingResponseDto
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Geocoding API — geocoding-api.open-meteo.com
 * No API key required. Returns up to [count] matching cities worldwide.
 */
interface GeocodingApiService {

    @GET("v1/search")
    suspend fun searchCities(
        @Query("name")     name: String,
        @Query("count")    count: Int = 10,
        @Query("language") language: String = "en",
        @Query("format")   format: String = "json"
    ): GeocodingResponseDto
}
