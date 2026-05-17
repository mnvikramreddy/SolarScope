package com.solarscope.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.solarscope.MainScreen
import com.solarscope.feature.detail.DetailScreen
import kotlinx.serialization.Serializable

@Serializable
object MainRoute

@Serializable
data class DetailRoute(val locationId: String)

/**
 * Root nav graph.
 *
 * "MainRoute"     → [MainScreen]  (three-tab bottom nav — Home / Favorites / Settings)
 * "DetailRoute"   → [DetailScreen] (full-screen, bottom nav hidden)
 */
@Composable
fun SolarScopeNavGraph() {
    val rootNav = rememberNavController()

    NavHost(
        navController = rootNav,
        startDestination = MainRoute
    ) {
        composable<MainRoute> {
            MainScreen(
                onLocationClick = { id -> rootNav.navigate(DetailRoute(id)) }
            )
        }

        composable<DetailRoute> { backStackEntry ->
            val route: DetailRoute = backStackEntry.toRoute()
            DetailScreen(onBack = { rootNav.popBackStack() })
        }
    }
}
