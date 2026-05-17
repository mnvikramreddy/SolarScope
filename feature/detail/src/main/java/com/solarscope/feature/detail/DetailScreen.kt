package com.solarscope.feature.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.NightlightRound
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.solarscope.core.domain.model.DailyForecast
import com.solarscope.core.domain.model.SolarLocation
import com.solarscope.core.domain.repository.TemperatureUnit
import com.solarscope.core.ui.components.ErrorState
import com.solarscope.core.ui.components.ShimmerBox
import com.solarscope.core.ui.components.solarScoreColor
import com.solarscope.core.ui.theme.OceanBlue
import com.solarscope.core.ui.theme.SolarAmber
import com.solarscope.core.ui.theme.SolarOrange
import com.solarscope.core.ui.theme.SolarRed
import com.solarscope.core.ui.theme.SolarYellow
import com.solarscope.core.ui.util.formatTemp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    onBack: () -> Unit,
    viewModel: DetailViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val location = state.location
    val unit = state.temperatureUnit

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        location?.let { "${it.name}, ${it.country}" } ?: "Loading…",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (location != null) {
                        val isFavoriteState = remember(location.isFavorite) {
                            mutableStateOf(location.isFavorite)
                        }
                        IconButton(onClick = {
                            isFavoriteState.value = !isFavoriteState.value
                            viewModel.onFavoriteToggle()
                        }) {
                            Icon(
                                imageVector = if (isFavoriteState.value) Icons.Default.Favorite
                                else Icons.Default.FavoriteBorder,
                                contentDescription = if (isFavoriteState.value) "Remove favorite" else "Add favorite",
                                tint = if (isFavoriteState.value) MaterialTheme.colorScheme.error
                                else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0)
    ) { padding ->
        when {
            state.errorMessage != null && location == null ->
                ErrorState(
                    message = state.errorMessage ?: "", onRetry = viewModel::retry,
                    modifier = Modifier.padding(padding)
                )

            location != null ->
                DetailContent(
                    location = location,
                    forecast = state.forecast,
                    temperatureUnit = unit,
                    isForecastLoading = state.isForecastLoading,
                    forecastError = state.forecastError,
                    modifier = Modifier
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                )

            else ->
                Column(
                    Modifier
                        .padding(padding)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    ShimmerBox(Modifier
                        .fillMaxWidth()
                        .height(140.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ShimmerBox(Modifier
                            .weight(1f)
                            .height(80.dp))
                        ShimmerBox(Modifier
                            .weight(1f)
                            .height(80.dp))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ShimmerBox(Modifier
                            .weight(1f)
                            .height(80.dp))
                        ShimmerBox(Modifier
                            .weight(1f)
                            .height(80.dp))
                    }
                }
        }
    }
}

// ─── Detail body ─────────────────────────────────────────────────────────────

@Composable
private fun DetailContent(
    location: SolarLocation,
    forecast: List<DailyForecast>,
    temperatureUnit: TemperatureUnit,
    isForecastLoading: Boolean,
    forecastError: String?,
    modifier: Modifier = Modifier
) {
    Column(modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SolarScoreHero(location)
        MetricsGrid(location, temperatureUnit)

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "7-DAY SOLAR FORECAST", style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            when {
                isForecastLoading -> ShimmerBox(Modifier
                    .fillMaxWidth()
                    .height(120.dp))
                forecastError != null -> Text(
                    forecastError,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )

                forecast.isEmpty() -> Text(
                    "No forecast data available.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                else -> ForecastChart(forecast, temperatureUnit)
            }
        }

        SunriseSunsetRow(location)
    }
}

// ─── Hero score ───────────────────────────────────────────────────────────────

@Composable
private fun SolarScoreHero(location: SolarLocation) {
    val color = solarScoreColor(location.solarScore)
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.linearGradient(listOf(color.copy(0.3f), color.copy(0.1f))))
            .padding(24.dp),
        Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "Solar potential score", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                "${location.solarScore}%", style = MaterialTheme.typography.displayLarge,
                color = color, fontWeight = FontWeight.Medium
            )
            Text(
                solarScoreSubtitle(location.solarScore), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center
            )
        }
    }
}

// ─── 2×2 metric grid ─────────────────────────────────────────────────────────

@Composable
private fun MetricsGrid(location: SolarLocation, unit: TemperatureUnit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            MetricCard(
                "UV Index", location.uvIndex.toInt().toString(),
                uvLabel(location.uvIndex), uvColor(location.uvIndex), Modifier.weight(1f)
            )
            MetricCard(
                "Cloud cover", "${location.cloudCover}%",
                cloudLabel(location.cloudCover), null, Modifier.weight(1f)
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            MetricCard(
                "Sunshine hours", "${"%.1f".format(location.sunshineHours)}h",
                "Today", SolarYellow, Modifier.weight(1f)
            )
            // Temperature uses the user's preferred unit
            MetricCard(
                label = "Temperature",
                value = formatTemp(location.temperature, unit),
                subtitle = "Feels ${formatTemp(location.feelsLike, unit)}",
                accent = null,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun MetricCard(
    label: String,
    value: String,
    subtitle: String,
    accent: Color?,
    modifier: Modifier
) {
    Box(
        modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(12.dp)
    ) {
        Column {
            Text(
                label, style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(2.dp))
            Text(
                value,
                style = MaterialTheme.typography.headlineMedium,
                color = accent ?: MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium
            )
            Text(
                subtitle, style = MaterialTheme.typography.labelMedium,
                color = accent ?: MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ─── 7-day forecast chart ─────────────────────────────────────────────────────

@Composable
private fun ForecastChart(forecast: List<DailyForecast>, unit: TemperatureUnit) {
    val fmt = remember { SimpleDateFormat("EEE", Locale.getDefault()) }
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.Bottom) {
        forecast.take(7).forEach { day ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    fmt.format(Date(day.dateEpoch * 1000)),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                // Max temperature for the day (unit-aware)
                Text(
                    formatTemp(day.temperatureMax, unit),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Box(
                    Modifier
                        .width(8.dp)
                        .height((day.solarScore * 80 / 100).dp.coerceAtLeast(4.dp))
                        .clip(RoundedCornerShape(4.dp))
                        .background(solarScoreColor(day.solarScore))
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "${day.solarScore}", style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

// ─── Sunrise / sunset ─────────────────────────────────────────────────────────

@Composable
private fun SunriseSunsetRow(location: SolarLocation) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SunItem(
            "Sunrise",
            formatEpoch(location.sunriseEpoch),
            Icons.Default.WbSunny,
            SolarYellow,
            Modifier.weight(1f)
        )
        SunItem(
            "Sunset",
            formatEpoch(location.sunsetEpoch),
            Icons.Default.NightlightRound,
            SolarOrange,
            Modifier.weight(1f)
        )
    }
}

@Composable
private fun SunItem(
    label: String, time: String, icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color, modifier: Modifier
) {
    Row(
        modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
        Column {
            Text(
                label, style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                time, style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

// ─── Helpers ──────────────────────────────────────────────────────────────────

private fun formatEpoch(epoch: Long): String {
    if (epoch == 0L) return "--:--"
    return SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(epoch * 1000))
}

private fun solarScoreSubtitle(score: Int) = when (score) {
    in 81..100 -> "Excellent for solar panels"
    in 61..80 -> "Good solar potential"
    in 31..60 -> "Moderate solar potential"
    else -> "Limited solar potential"
}

private fun uvLabel(uv: Double) = when (uv.toInt()) {
    in 0..2 -> "Low"; in 3..5 -> "Moderate"
    in 6..7 -> "High"; in 8..10 -> "Very High"
    else -> "Extreme"
}

private fun uvColor(uv: Double): Color = when (uv.toInt()) {
    in 0..2 -> OceanBlue; in 3..5 -> SolarYellow
    in 6..7 -> SolarAmber; in 8..10 -> SolarOrange
    else -> SolarRed
}

private fun cloudLabel(coverage: Int) = when (coverage) {
    in 0..10 -> "Clear sky"; in 11..40 -> "Partly cloudy"
    in 41..70 -> "Cloudy"; else -> "Overcast"
}
