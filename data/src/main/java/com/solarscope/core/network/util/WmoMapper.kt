package com.solarscope.core.network.util

/**
 * Maps WMO Weather Interpretation Codes (used by Open-Meteo) to the same internal
 * icon-code strings that WeatherIcon.kt already understands (OWM-style: "01d", "10d", …).
 * This keeps the UI layer unchanged.
 */
object WmoMapper {

    fun toIconCode(wmoCode: Int): String = when (wmoCode) {
        0            -> "01d"   // Clear sky
        1            -> "01d"   // Mainly clear
        2            -> "02d"   // Partly cloudy
        3            -> "04d"   // Overcast
        45, 48       -> "50d"   // Fog / rime fog
        51, 53, 55   -> "09d"   // Drizzle
        56, 57       -> "09d"   // Freezing drizzle
        61, 63, 65   -> "10d"   // Rain
        66, 67       -> "10d"   // Freezing rain
        71, 73, 75   -> "13d"   // Snow
        77           -> "13d"   // Snow grains
        80, 81, 82   -> "09d"   // Rain showers
        85, 86       -> "13d"   // Snow showers
        95           -> "11d"   // Thunderstorm
        96, 99       -> "11d"   // Thunderstorm + hail
        else         -> "01d"
    }

    fun toDescription(wmoCode: Int): String = when (wmoCode) {
        0    -> "Clear sky"
        1    -> "Mainly clear"
        2    -> "Partly cloudy"
        3    -> "Overcast"
        45   -> "Foggy"
        48   -> "Icy fog"
        51   -> "Light drizzle"
        53   -> "Drizzle"
        55   -> "Heavy drizzle"
        56   -> "Freezing drizzle"
        57   -> "Heavy freezing drizzle"
        61   -> "Light rain"
        63   -> "Rain"
        65   -> "Heavy rain"
        66   -> "Freezing rain"
        67   -> "Heavy freezing rain"
        71   -> "Light snow"
        73   -> "Snow"
        75   -> "Heavy snow"
        77   -> "Snow grains"
        80   -> "Light showers"
        81   -> "Showers"
        82   -> "Heavy showers"
        85   -> "Snow showers"
        86   -> "Heavy snow showers"
        95   -> "Thunderstorm"
        96   -> "Thunderstorm w/ hail"
        99   -> "Heavy thunderstorm"
        else -> "Unknown"
    }
}
