package com.solarscope.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.solarscope.core.domain.model.SolarLocation

@Entity(tableName = "locations")
data class LocationEntity(
    @PrimaryKey val id: String,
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
    val isFavorite: Boolean,
    val lastUpdated: Long
) {
    fun toDomain(): SolarLocation = SolarLocation(
        id = id,
        name = name,
        country = country,
        latitude = latitude,
        longitude = longitude,
        temperature = temperature,
        feelsLike = feelsLike,
        uvIndex = uvIndex,
        cloudCover = cloudCover,
        sunshineHours = sunshineHours,
        weatherDescription = weatherDescription,
        weatherIcon = weatherIcon,
        sunriseEpoch = sunriseEpoch,
        sunsetEpoch = sunsetEpoch,
        isFavorite = isFavorite,
        lastUpdated = lastUpdated
    )

    companion object {
        fun fromDomain(location: SolarLocation): LocationEntity = LocationEntity(
            id = location.id,
            name = location.name,
            country = location.country,
            latitude = location.latitude,
            longitude = location.longitude,
            temperature = location.temperature,
            feelsLike = location.feelsLike,
            uvIndex = location.uvIndex,
            cloudCover = location.cloudCover,
            sunshineHours = location.sunshineHours,
            weatherDescription = location.weatherDescription,
            weatherIcon = location.weatherIcon,
            sunriseEpoch = location.sunriseEpoch,
            sunsetEpoch = location.sunsetEpoch,
            isFavorite = location.isFavorite,
            lastUpdated = location.lastUpdated
        )
    }
}
