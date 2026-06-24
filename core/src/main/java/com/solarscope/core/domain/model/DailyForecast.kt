package com.solarscope.core.domain.model

data class DailyForecast(
    val dateEpoch: Long,
    val temperatureMin: Double,
    val temperatureMax: Double,
    val uvIndex: Double,
    val cloudCover: Int,
    val sunshineHours: Double = 12.0, // estimated daylight hours of the day
    val weatherDescription: String,
    val weatherIcon: String
) {
    /**
     * Same algorithm as SolarLocation; estimates daylight from 12h baseline since
     * the forecast endpoint doesn't return per-day sunshine duration.
     */
    val solarScore: Int
        get() {
            val uvComponent = (uvIndex / 11.0).coerceAtMost(1.0) * 40
            val clearSkyComponent = ((100 - cloudCover) / 100.0) * 35
            val daylightComponent = (sunshineHours/ 16.0).coerceAtMost(1.0) * 25
            return (uvComponent + clearSkyComponent + daylightComponent).toInt().coerceIn(0, 100)
        }
}
