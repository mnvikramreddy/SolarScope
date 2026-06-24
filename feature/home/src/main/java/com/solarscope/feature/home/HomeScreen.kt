package com.solarscope.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.solarscope.core.domain.model.SolarLocation
import com.solarscope.core.domain.model.SolarRating
import com.solarscope.core.domain.repository.SortOrder
import com.solarscope.core.domain.repository.TemperatureUnit
import com.solarscope.core.ui.components.EmptyState
import com.solarscope.core.ui.components.LocationRow
import com.solarscope.core.ui.components.ShimmerLocationRow
import com.solarscope.core.ui.components.WeatherIcon
import com.solarscope.core.ui.components.solarScoreColor
import com.solarscope.core.ui.util.formatTemp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onLocationClick: (String) -> Unit, viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // searchPagingFlow is only collected (and active) when query is non-blank
    val searchItems = viewModel.locationsPagingFlow.collectAsLazyPagingItems()
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.snackBarEvents.collect {
            snackbar.showSnackbar(it)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("SolarScope", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Tap ♥ to save · search any city worldwide",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }, actions = {
                    IconButton(
                        onClick = viewModel::refresh,
                        enabled = !state.isRefreshing
                    ) {
                        if (state.isRefreshing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        } else {
                            Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                        }
                    }
                }, colors = TopAppBarDefaults.topAppBarColors(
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
        ) {

            if (state.isOffline) OfflineBanner()

            SearchBar(
                query = state.query,
                onQueryChange = viewModel::onQueryChange,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )

            if (state.query.isBlank()) {
                FilterRow(
                    rating = state.ratingFilter,
                    sortOrder = state.sortOrder,
                    onRatingChange = viewModel::onRatingFilterChange,
                    onSortChange = viewModel::onSortOrderChange,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                BrowseContent(
                    state = state,
                    onLocationClick = onLocationClick,
                    onFavoriteToggle = viewModel::onFavoriteToggle
                )*/
            } else {
                SearchHint(searchItems)
                SearchContent(
                    state = state,
                    searchItems = searchItems,
                    onLocationClick = onLocationClick,
                    onFavoriteToggle = viewModel::onFavoriteToggle,
                    onRetry = { searchItems.retry() })
            }
            SearchContent(
                state = state,
                searchItems = searchItems,
                onLocationClick = onLocationClick,
                onFavoriteToggle = viewModel::onFavoriteToggle,
                onRetry = { searchItems.retry() })
        }
    }
}

// ─── Browse mode (plain list) ─────────────────────────────────────────────────

@Composable
private fun BrowseContent(
    state: HomeUiState, onLocationClick: (String) -> Unit, onFavoriteToggle: (String) -> Unit
) {
    when {
        state.isLoading && state.locations.isEmpty() -> LoadingList()

        state.locations.isEmpty() && state.errorMessage != null -> ErrorContent(
            state.errorMessage ?: "", state.isOffline, onRetry = {})

        state.locations.isEmpty() -> EmptyState("No locations yet", "Pull to refresh.")

        else -> LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {

            // Favorites horizontal cards
            if (state.favorites.isNotEmpty()) {
                item { SectionLabel("Favorites") }
                item {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(vertical = 4.dp, horizontal = 2.dp)
                    ) {
                        items(state.favorites, key = { "fav-${it.id}" }) { loc ->
                            FavoriteCard(
                                location = loc,
                                temperatureUnit = state.temperatureUnit,
                                onClick = { onLocationClick(loc.id) },
                                onRemove = { onFavoriteToggle(loc.id) })
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }
            }

            item { SectionLabel("All locations") }
            itemsIndexed(
                state.locations,
                key = { _, it -> it.id }
            ) { index, location ->
                LocationRow(
                    location = location,
                    onClick = { onLocationClick(location.id) },
                    temperatureUnit = state.temperatureUnit,
                    onFavoriteToggle = onFavoriteToggle
                )
                if (index < state.locations.lastIndex) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(0.4f),
                        thickness = 0.5.dp
                    )
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

// ─── Search mode (paginated) ──────────────────────────────────────────────────

@Composable
private fun SearchContent(
    state: HomeUiState,
    searchItems: LazyPagingItems<SolarLocation>,
    onLocationClick: (String) -> Unit,
    onFavoriteToggle: (String) -> Unit,
    onRetry: () -> Unit
) {
    val refresh = searchItems.loadState.refresh
    when {
        refresh is LoadState.Loading && searchItems.itemCount == 0 -> LoadingList()
        refresh is LoadState.Error && searchItems.itemCount == 0 -> ErrorContent(
            (refresh as LoadState.Error).error.message ?: "Error", state.isOffline, onRetry
        )

        searchItems.itemCount == 0 -> EmptyState(
            title = "No cities found",
            subtitle = "No results for \"${state.query}\" — try a different spelling."
        )

        else -> LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
          //  item { SectionLabel("Search results") }

            // Favorites horizontal cards
            if (state.favorites.isNotEmpty()) {
                item { SectionLabel("Favorites") }
                item {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(vertical = 4.dp, horizontal = 2.dp)
                    ) {
                        items(state.favorites, key = { "fav-${it.id}" }) { loc ->
                            FavoriteCard(
                                location = loc,
                                temperatureUnit = state.temperatureUnit,
                                onClick = { onLocationClick(loc.id) },
                                onRemove = { onFavoriteToggle(loc.id) })
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }
            }

            item { SectionLabel("All locations") }
            items(count = searchItems.itemCount, key = searchItems.itemKey { it.id }) { index ->
                val location = searchItems[index]
                if (location != null) {
                    LocationRow(
                        location = location,
                        onClick = { onLocationClick(location.id) },
                        temperatureUnit = state.temperatureUnit,
                        onFavoriteToggle = onFavoriteToggle
                    )
                } else {
                    ShimmerLocationRow()
                }
                if (index < searchItems.itemCount - 1) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(0.4f),
                        thickness = 0.5.dp
                    )
                }
            }

            when (val append = searchItems.loadState.append) {
                is LoadState.Loading -> item {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(16.dp), Alignment.Center
                    ) {
                        CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                    }
                }

                is LoadState.Error -> item {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        Arrangement.Center,
                        Alignment.CenterVertically
                    ) {
                        Text(
                            "Failed to load more",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(Modifier.width(8.dp))
                        TextButton(onClick = onRetry) { Text("Retry") }
                    }
                }

                else -> Unit
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

// ─── Search hint line ─────────────────────────────────────────────────────────

@Composable
private fun SearchHint(items: LazyPagingItems<SolarLocation>) {
    val loading = items.loadState.refresh is LoadState.Loading
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (loading) CircularProgressIndicator(Modifier.size(12.dp), strokeWidth = 1.5.dp)
        Text(
            text = if (loading) "Searching cities worldwide…"
            else if (items.itemCount > 0) "${items.itemCount}+ results — scroll for more"
            else "",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// ─── Favorite card ────────────────────────────────────────────────────────────

@Composable
private fun FavoriteCard(
    location: SolarLocation,
    temperatureUnit: TemperatureUnit,
    onClick: () -> Unit,
    onRemove: () -> Unit
) {
    val accent = solarScoreColor(location.solarScore)
    Column(
        modifier = Modifier
            .width(160.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(accent.copy(alpha = 0.12f))
            .clickable(onClick = onClick)
            .padding(12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            WeatherIcon(
                iconCode = location.weatherIcon, tint = accent, modifier = Modifier.size(22.dp)
            )
            Box(
                Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onRemove),
                Alignment.Center
            ) {
                Icon(
                    Icons.Default.Favorite,
                    "Remove",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            location.name,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
        // Temperature displayed in user's preferred unit
        Text(
            "${formatTemp(location.temperature, temperatureUnit)} · UV ${location.uvIndex.toInt()}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
        Spacer(Modifier.height(8.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surface.copy(0.6f))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            Arrangement.SpaceBetween,
            Alignment.CenterVertically
        ) {
            Text(
                "${location.solarScore}%",
                style = MaterialTheme.typography.headlineMedium,
                color = accent,
                fontWeight = FontWeight.Medium
            )
            Text(
                "Solar\nscore",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        TextButton(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 0.dp)
        ) {
            Text("View details →", style = MaterialTheme.typography.labelMedium, color = accent)
        }
    }
}

// ─── Shared sub-composables ───────────────────────────────────────────────────

@Composable
private fun SectionLabel(text: String) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 12.dp, bottom = 6.dp)
    )
}

@Composable
private fun OfflineBanner() {
    Row(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.errorContainer.copy(0.25f))
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Default.WifiOff,
            null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(14.dp)
        )
        Text(
            "Offline — showing cached data",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchBar(query: String, onQueryChange: (String) -> Unit, modifier: Modifier) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier.fillMaxWidth(),
        placeholder = {
            Text(
                "Search any city worldwide…", color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        leadingIcon = {
            Icon(
                Icons.Default.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        trailingIcon = {
            if (query.isNotEmpty()) IconButton(onClick = { onQueryChange("") }) {
                Icon(
                    Icons.Default.Close, "Clear"
                )
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            focusedIndicatorColor = MaterialTheme.colorScheme.primary,
            unfocusedIndicatorColor = Color.Transparent
        )
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterRow(
    rating: SolarRating?,
    sortOrder: SortOrder,
    onRatingChange: (SolarRating?) -> Unit,
    onSortChange: (SortOrder) -> Unit,
    modifier: Modifier = Modifier
) {
    var sortMenuOpen by remember { mutableStateOf(false) }
    Row(modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
        LazyRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            item { FilterChip(rating == null, { onRatingChange(null) }, label = { Text("All") }) }
            item {
                FilterChip(
                    rating == SolarRating.EXCELLENT,
                    { onRatingChange(if (rating == SolarRating.EXCELLENT) null else SolarRating.EXCELLENT) },
                    label = { Text("Excellent") })
            }
            item {
                FilterChip(
                    rating == SolarRating.HIGH,
                    { onRatingChange(if (rating == SolarRating.HIGH) null else SolarRating.HIGH) },
                    label = { Text("High") })
            }
            item {
                FilterChip(
                    rating == SolarRating.MODERATE,
                    { onRatingChange(if (rating == SolarRating.MODERATE) null else SolarRating.MODERATE) },
                    label = { Text("Moderate") })
            }
        }
        Box {
            IconButton(onClick = { sortMenuOpen = true }) { Icon(Icons.Default.FilterList, "Sort") }
            DropdownMenu(sortMenuOpen, { sortMenuOpen = false }) {
                DropdownMenuItem(
                    text = { Text("Solar score ↓") },
                    onClick = { onSortChange(SortOrder.SOLAR_SCORE_DESC); sortMenuOpen = false })
                DropdownMenuItem(
                    text = { Text("Name A–Z") },
                    onClick = { onSortChange(SortOrder.NAME_ASC); sortMenuOpen = false })
                DropdownMenuItem(
                    text = { Text("Temperature ↓") },
                    onClick = { onSortChange(SortOrder.TEMPERATURE_DESC); sortMenuOpen = false })
            }
        }
    }
}

@Composable
private fun LoadingList() {
    LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
        items(12) { ShimmerLocationRow() }
    }
}

@Composable
private fun ErrorContent(message: String, isOffline: Boolean, onRetry: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(24.dp), Arrangement.Center, Alignment.CenterHorizontally
    ) {
        Text(
            if (isOffline) "You're offline" else "Couldn't load cities",
            style = MaterialTheme.typography.titleLarge
        )
        Spacer(Modifier.height(8.dp))
        Text(
            message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = onRetry) { Text("Try again") }
    }
}
