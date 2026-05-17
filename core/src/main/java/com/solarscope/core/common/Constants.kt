package com.solarscope.core.common

object Constants {
    // Open-Meteo — completely free, no API key required
    const val WEATHER_BASE_URL    = "https://api.open-meteo.com/"
    const val GEOCODING_BASE_URL  = "https://geocoding-api.open-meteo.com/"

    const val CACHE_DURATION_MINUTES = 30L
    const val SEARCH_DEBOUNCE_MS     = 300L
    const val DATABASE_NAME          = "solarscope.db"
    const val PREFERENCES_NAME       = "solarscope_prefs"
    const val PAGE_SIZE              = 10
}
