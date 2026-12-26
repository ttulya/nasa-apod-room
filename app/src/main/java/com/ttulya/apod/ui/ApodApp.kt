package com.ttulya.apod.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.ttulya.apod.domain.ApodRepositoryFactory
import com.ttulya.apod.events.EventsScreen

private const val TodayRoute = "today"
private const val ArchiveRoute = "archive"
private const val EventsRoute = "events"
private const val FavoritesRoute = "favorites"
private const val DetailRoute = "detail/{date}"

@Composable
fun ApodApp() {
    val context = LocalContext.current
    val repository = remember(context.applicationContext) {
        ApodRepositoryFactory.create(context.applicationContext)
    }
    val model: ApodViewModel = viewModel(factory = remember(repository) { ApodViewModel.factory(repository) })
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val selectedRoute = backStackEntry?.destination?.route

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (selectedRoute != DetailRoute) {
                NavigationBar {
                    listOf(
                        Triple(TodayRoute, "Сегодня", "✦"),
                        Triple(ArchiveRoute, "Архив", "▦"),
                        Triple(EventsRoute, "Календарь", "☾"),
                        Triple(FavoritesRoute, "Избранное", "♥")
                    ).forEach { (route, label, symbol) ->
                        NavigationBarItem(
                            selected = selectedRoute == route,
                            onClick = {
                                navController.navigate(route) {
                                    popUpTo(TodayRoute) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Text(symbol) },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = TodayRoute,
            modifier = Modifier.padding(padding)
        ) {
            composable(TodayRoute) {
                TodayScreen(model, onOpen = { navController.navigate("detail/$it") })
            }
            composable(ArchiveRoute) {
                ArchiveScreen(model, onOpen = { navController.navigate("detail/$it") })
            }
            composable(EventsRoute) { EventsScreen() }
            composable(FavoritesRoute) {
                FavoritesScreen(model, onOpen = { navController.navigate("detail/$it") })
            }
            composable(DetailRoute) { destination ->
                val date = destination.arguments?.getString("date").orEmpty()
                DetailScreen(model, date, onBack = { navController.popBackStack() })
            }
        }
    }
}
