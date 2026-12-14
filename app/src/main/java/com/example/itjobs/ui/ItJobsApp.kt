package com.example.itjobs.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.itjobs.R
import com.example.itjobs.ui.details.VacancyDetailsScreen
import com.example.itjobs.ui.favorites.FavoritesScreen
import com.example.itjobs.ui.navigation.FavoritesRoute
import com.example.itjobs.ui.navigation.VacanciesRoute
import com.example.itjobs.ui.navigation.VacancyDetailsRoute
import com.example.itjobs.ui.vacancies.VacanciesScreen
import kotlin.reflect.KClass

private enum class TopLevelTab(
    val route: Any,
    val routeClass: KClass<*>,
    @param:StringRes val label: Int,
    val selectedIcon: ImageVector,
    val icon: ImageVector
) {
    Vacancies(VacanciesRoute, VacanciesRoute::class, R.string.tab_vacancies, Icons.Filled.Work, Icons.Outlined.WorkOutline),
    Favorites(FavoritesRoute, FavoritesRoute::class, R.string.tab_favorites, Icons.Filled.Star, Icons.Outlined.StarOutline)
}

@Composable
fun ItJobsApp() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination
    val showBottomBar = TopLevelTab.entries.any { destination.isOn(it) }

    // Внешний Scaffold отвечает только за нижнюю панель, отступы сверху каждый экран берет сам.
    Scaffold(
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    TopLevelTab.entries.forEach { tab ->
                        val selected = destination.isOn(tab)
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(if (selected) tab.selectedIcon else tab.icon, contentDescription = null)
                            },
                            label = { Text(stringResource(tab.label)) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = VacanciesRoute,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable<VacanciesRoute> {
                VacanciesScreen(
                    onVacancyClick = { vacancy ->
                        navController.navigate(VacancyDetailsRoute(vacancy.id, vacancy.title))
                    }
                )
            }
            composable<FavoritesRoute> {
                FavoritesScreen(
                    onVacancyClick = { vacancy ->
                        navController.navigate(VacancyDetailsRoute(vacancy.id, vacancy.title))
                    }
                )
            }
            composable<VacancyDetailsRoute> {
                VacancyDetailsScreen(onBack = { navController.navigateUp() })
            }
        }
    }
}

private fun NavDestination?.isOn(tab: TopLevelTab): Boolean =
    this?.hierarchy?.any { it.hasRoute(tab.routeClass) } == true
