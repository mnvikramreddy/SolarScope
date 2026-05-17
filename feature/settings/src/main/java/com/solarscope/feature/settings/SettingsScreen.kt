package com.solarscope.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.solarscope.core.domain.repository.SortOrder
import com.solarscope.core.domain.repository.TemperatureUnit
import com.solarscope.core.ui.theme.OceanBlue
import com.solarscope.core.ui.theme.SkyBlue
import com.solarscope.core.ui.theme.SolarAmber
import com.solarscope.core.ui.theme.SolarOrange
import com.solarscope.core.ui.theme.SolarRed
import com.solarscope.core.ui.theme.SolarYellow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(viewModel: SettingsViewModel = hiltViewModel()) {
    val state   by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
       viewModel.snackBarEvents.collect {
            snackbar.showSnackbar(it)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings", style = MaterialTheme.typography.titleLarge) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0)
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ── 1. App Metrics ─────────────────────────────────────────────
            SectionCard(title = "App Metrics", icon = Icons.Default.Info) {
                MetricRow(
                    icon = Icons.Default.LocationOn,
                    label = "Cities cached",
                    value = "${state.cachedLocationCount}",
                    accent = SolarAmber
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(0.4f))
                MetricRow(
                    icon = Icons.Default.Favorite,
                    label = "Favorites saved",
                    value = "${state.favoritesCount}",
                    accent = SolarOrange
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(0.4f))
                MetricRow(
                    icon = Icons.Default.Refresh,
                    label = "Last refreshed",
                    value = state.lastRefreshed,
                    accent = SkyBlue
                )
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = viewModel::refreshAll,
                    enabled = !state.isRefreshing,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    if (state.isRefreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Refreshing…")
                    } else {
                        Icon(Icons.Default.Refresh, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Refresh all locations")
                    }
                }
            }

            // ── 2. Temperature unit ────────────────────────────────────────
            SectionCard(title = "Temperature Unit", icon = Icons.Default.Thermostat) {
                TemperatureSegmentedButton(
                    selected = state.temperatureUnit,
                    onSelect = viewModel::setTemperatureUnit
                )
            }

            // ── 3. Default sort order ──────────────────────────────────────
            SectionCard(title = "Default Sort Order", icon = Icons.Default.FilterList) {
                SortOrderRadioGroup(
                    selected = state.sortOrder,
                    onSelect = viewModel::setSortOrder
                )
            }

            // ── 4. Solar score scale ───────────────────────────────────────
            SectionCard(title = "Solar Score Scale", icon = Icons.Default.WbSunny) {
                ScaleRow(label = "Excellent",  range = "81 – 100", color = SolarAmber,  barFraction = 1f)
                ScaleRow(label = "High",        range = "61 – 80",  color = SolarYellow, barFraction = 0.78f)
                ScaleRow(label = "Moderate",    range = "31 – 60",  color = SkyBlue,     barFraction = 0.55f)
                ScaleRow(label = "Low",         range = "0 – 30",   color = OceanBlue,   barFraction = 0.28f)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Score = UV (40%) + Clear sky (35%) + Daylight hours (25%)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // ── 5. UV Index reference ──────────────────────────────────────
            SectionCard(title = "UV Index Reference", icon = Icons.Default.Cloud) {
                UvRow("0 – 2",   "Low",       OceanBlue)
                UvRow("3 – 5",   "Moderate",  SkyBlue)
                UvRow("6 – 7",   "High",      SolarYellow)
                UvRow("8 – 10",  "Very High", SolarOrange)
                UvRow("11+",     "Extreme",   SolarRed)
            }

            // ── 6. About ───────────────────────────────────────────────────
            SectionCard(title = "About", icon = Icons.Default.CheckCircle) {
                AboutRow("Weather data",  "Open-Meteo (open-source, free)")
                AboutRow("City search",   "Open-Meteo Geocoding (200k+ cities)")
                AboutRow("Architecture",  "Multi-module MVVM + Paging 3")
                AboutRow("Tech",          "Compose · Hilt · Room · Coroutines")
                AboutRow("Version",       "1.0.0")
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

// ─── Section card wrapper ─────────────────────────────────────────────────────

@Composable
private fun SectionCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(0.5f))
        content()
    }
}

// ─── Metric row ───────────────────────────────────────────────────────────────

@Composable
private fun MetricRow(icon: ImageVector, label: String, value: String, accent: Color) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier.size(32.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(accent.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = accent, modifier = Modifier.size(16.dp))
        }
        Text(label, style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Medium, color = accent)
    }
}

// ─── Temperature segmented button ────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TemperatureSegmentedButton(
    selected: TemperatureUnit,
    onSelect: (TemperatureUnit) -> Unit
) {
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        TemperatureUnit.entries.forEachIndexed { index, unit ->
            SegmentedButton(
                selected = selected == unit,
                onClick  = { onSelect(unit) },
                shape    = SegmentedButtonDefaults.itemShape(index, TemperatureUnit.entries.size),
                label    = {
                    Text(if (unit == TemperatureUnit.CELSIUS) "Celsius (°C)" else "Fahrenheit (°F)")
                }
            )
        }
    }
}

// ─── Sort order radio group ───────────────────────────────────────────────────

@Composable
private fun SortOrderRadioGroup(selected: SortOrder, onSelect: (SortOrder) -> Unit) {
    val options = listOf(
        SortOrder.SOLAR_SCORE_DESC to "Solar score (highest first)",
        SortOrder.NAME_ASC          to "City name (A – Z)",
        SortOrder.TEMPERATURE_DESC  to "Temperature (warmest first)"
    )
    Column(modifier = Modifier.selectableGroup()) {
        options.forEachIndexed { index, (order, label) ->
            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(0.4f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectable(
                        selected = selected == order,
                        onClick  = { onSelect(order) },
                        role     = Role.RadioButton
                    )
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                RadioButton(
                    selected = selected == order,
                    onClick  = null,
                    colors   = RadioButtonDefaults.colors(
                        selectedColor = MaterialTheme.colorScheme.primary
                    )
                )
                Text(label, style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

// ─── Solar score scale bar ────────────────────────────────────────────────────

@Composable
private fun ScaleRow(label: String, range: String, color: Color, barFraction: Float) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier.size(10.dp).clip(CircleShape).background(color)
        )
        Text(label, style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.width(72.dp))
        Box(
            modifier = Modifier.weight(1f).height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(barFraction)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(color)
            )
        }
        Text(range, style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(60.dp))
    }
}

// ─── UV index reference row ───────────────────────────────────────────────────

@Composable
private fun UvRow(range: String, label: String, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(color.copy(alpha = 0.15f))
                .border(0.5.dp, color.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                .padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            Text(range, style = MaterialTheme.typography.labelMedium, color = color)
        }
        Text(label, style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface)
    }
}

// ─── About rows ──────────────────────────────────────────────────────────────

@Composable
private fun AboutRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(100.dp))
        Text(value, style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
    }
}
