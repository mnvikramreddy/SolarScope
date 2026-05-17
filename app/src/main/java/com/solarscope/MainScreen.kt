package com.solarscope

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.solarscope.feature.favorites.FavoritesScreen
import com.solarscope.feature.home.HomeScreen
import com.solarscope.feature.settings.SettingsScreen
import kotlinx.serialization.Serializable
import kotlin.reflect.KClass

// ─── Tab route declarations ────────────────────────────────────────────────────
// Each tab is a @Serializable object — no string literals, no typo risk.

@Serializable object HomeRoute
@Serializable object FavoritesRoute
@Serializable object SettingsRoute

// ─── Tab UI model ─────────────────────────────────────────────────────────────

sealed class Tab(
    val route:        Any,
    val routeClass:   KClass<*>,
    val label:        String,
    val icon:         ImageVector,
    val selectedIcon: ImageVector
) {
    data object Home : Tab(
        route        = HomeRoute,
        routeClass   = HomeRoute::class,
        label        = "Home",
        icon         = Icons.Outlined.Home,
        selectedIcon = Icons.Filled.Home
    )
    data object Favorites : Tab(
        route        = FavoritesRoute,
        routeClass   = FavoritesRoute::class,
        label        = "Favorites",
        icon         = Icons.Default.FavoriteBorder,
        selectedIcon = Icons.Default.Favorite
    )
    data object Settings : Tab(
        route        = SettingsRoute,
        routeClass   = SettingsRoute::class,
        label        = "Settings",
        icon         = Icons.Outlined.Settings,
        selectedIcon = Icons.Filled.Settings
    )

    companion object {
        val all = listOf(Home, Favorites, Settings)
    }
}

// ─── MainScreen ───────────────────────────────────────────────────────────────

@Composable
fun MainScreen(onLocationClick: (String) -> Unit) {
    val tabNav = rememberNavController()

    Scaffold(
        bottomBar        = { SolarBottomBar(tabNav) },
        containerColor   = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.navigationBars
    ) { padding ->
        NavHost(
            navController    = tabNav,
            startDestination = HomeRoute,           // type-safe start destination
            modifier         = Modifier.padding(padding)
        ) {
            composable<HomeRoute> {
                HomeScreen(onLocationClick = onLocationClick)
            }
            composable<FavoritesRoute> {
                FavoritesScreen(onLocationClick = onLocationClick)
            }
            composable<SettingsRoute> {
                SettingsScreen()
            }
        }
    }
}

// ─── Bottom bar ───────────────────────────────────────────────────────────────

@Composable
private fun SolarBottomBar(navController: NavHostController) {
    val backStack      by navController.currentBackStackEntryAsState()
    val currentDest     = backStack?.destination

    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp
    ) {
        Tab.all.forEach { tab ->
            val selected = currentDest?.hierarchy
                ?.any { it.hasRoute(tab.routeClass) }
                ?: false

            NavigationBarItem(
                selected = selected,
                onClick  = {
                    navController.navigate(tab.route) {
                        popUpTo(navController.graph.startDestinationId) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState    = true
                    }
                },
                icon  = {
                    Icon(
                        imageVector        = if (selected) tab.selectedIcon else tab.icon,
                        contentDescription = tab.label
                    )
                },
                label = {
                    Text(tab.label, style = MaterialTheme.typography.labelMedium)
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor   = MaterialTheme.colorScheme.primary,
                    selectedTextColor   = MaterialTheme.colorScheme.primary,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    indicatorColor      = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                )
            )
        }
    }
}