package com.solarscope.core.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.NightlightRound
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbCloudy
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.solarscope.core.ui.theme.SkyBlue
import com.solarscope.core.ui.theme.SolarAmber
import com.solarscope.core.ui.theme.SolarYellow

@Composable
fun WeatherIcon(
    iconCode: String,
    modifier: Modifier = Modifier,
    tint: Color? = null
) {
    val (icon, defaultTint) = weatherIconFor(iconCode)
    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = tint ?: defaultTint,
        modifier = modifier
    )
}

private fun weatherIconFor(code: String): Pair<ImageVector, Color> {
    // OWM icon codes: https://openweathermap.org/weather-conditions
    return when (code.take(2)) {
        "01" -> Icons.Default.WbSunny to SolarAmber          // clear sky
        "02" -> Icons.Default.WbCloudy to SolarYellow        // few clouds
        "03", "04" -> Icons.Default.Cloud to SkyBlue         // scattered/broken
        "09", "10" -> Icons.Default.WaterDrop to SkyBlue     // rain
        "11" -> Icons.Default.Bolt to SolarYellow            // thunderstorm
        "13" -> Icons.Default.AcUnit to SkyBlue              // snow
        "50" -> Icons.Default.Grain to SkyBlue               // mist
        else -> {
            if (code.endsWith("n")) Icons.Default.NightlightRound to SkyBlue
            else Icons.Default.WbSunny to SolarAmber
        }
    }
}
