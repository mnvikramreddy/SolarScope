package com.solarscope.core.domain.model

/**
 * Domain model representing a location with weather + solar data.
 * Pure Kotlin — independent of any framework or data source.
 */
data class SolarLocation(
    val id: String,
    val name: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val temperature: Double,
    val feelsLike: Double,
    val uvIndex: Double,
    val cloudCover: Int,
    val sunshineHours: Double,
    val weatherDescription: String,
    val weatherIcon: String,
    val sunriseEpoch: Long,
    val sunsetEpoch: Long,
    val isFavorite: Boolean = false,
    val lastUpdated: Long = System.currentTimeMillis()
) {
    /**
     * SolarScope's signature metric. Weights UV (40%), clear sky (35%), daylight (25%).
     * Output is clamped to 0..100.
     */
    val solarScore: Int
        get() {
            val uvComponent = (uvIndex / 11.0).coerceAtMost(1.0) * 40
            val clearSkyComponent = ((100 - cloudCover) / 100.0) * 35
            val daylightComponent = (sunshineHours / 16.0).coerceAtMost(1.0) * 25
            return (uvComponent + clearSkyComponent + daylightComponent).toInt().coerceIn(0, 100)
        }

    val solarRating: SolarRating
        get() = when (solarScore) {
            in 0..30 -> SolarRating.LOW
            in 31..60 -> SolarRating.MODERATE
            in 61..80 -> SolarRating.HIGH
            else -> SolarRating.EXCELLENT
        }
}

enum class SolarRating { LOW, MODERATE, HIGH, EXCELLENT }
