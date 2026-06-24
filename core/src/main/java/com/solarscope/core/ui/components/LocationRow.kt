package com.solarscope.core.ui.components

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.solarscope.core.domain.model.SolarLocation
import com.solarscope.core.domain.repository.TemperatureUnit
import com.solarscope.core.ui.util.formatTemp

/**
 * Standard location row used in every list throughout the app.
 *
 * @param temperatureUnit Controls whether temperature is shown in °C or °F.
 * @param onFavoriteToggle When non-null a heart button is shown; pass null to hide it and show a
 *                         chevron instead (e.g. inside the Favorites screen where the heart IS
 *                         the row's action).
 */
@Composable
fun LocationRow(
    location: SolarLocation,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    temperatureUnit: TemperatureUnit = TemperatureUnit.CELSIUS,
    onFavoriteToggle: ((String) -> Unit)? = null
) {
    val accentColor = solarScoreColor(location.solarScore)
    SideEffect { Log.d("Recompose", "Card: ${location.name}") }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Weather icon badge
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accentColor.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            WeatherIcon(iconCode = location.weatherIcon, modifier = Modifier.size(20.dp))
        }

        // City name + weather + temperature (unit-aware)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "${location.name}, ${location.country}",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${location.weatherDescription} — ${
                    formatTemp(
                        location.temperature,
                        temperatureUnit
                    )
                }",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        SolarScoreBadge(score = location.solarScore)

        if (onFavoriteToggle != null) {
            val isFavorite = remember(location.isFavorite) { mutableStateOf(location.isFavorite) }
            IconButton(
                onClick = {
                    isFavorite.value = !isFavorite.value
                    onFavoriteToggle(location.id)
                },
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = if (isFavorite.value) Icons.Default.Favorite
                    else Icons.Default.FavoriteBorder,
                    contentDescription = if (isFavorite.value) "Remove from favorites"
                    else "Add to favorites",
                    tint = if (isFavorite.value) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        } else {
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
