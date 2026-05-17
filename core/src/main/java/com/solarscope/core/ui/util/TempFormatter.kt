package com.solarscope.core.ui.util

import com.solarscope.core.domain.repository.TemperatureUnit

/**
 * Converts a Celsius value to the user-selected unit and formats it as a display string.
 * All temperatures from Open-Meteo arrive in Celsius; conversion happens only at display time.
 */
fun formatTemp(celsius: Double, unit: TemperatureUnit): String =
    if (unit == TemperatureUnit.CELSIUS) {
        "${celsius.toInt()}°C"
    } else {
        "${(celsius * 9.0 / 5.0 + 32.0).toInt()}°F"
    }
