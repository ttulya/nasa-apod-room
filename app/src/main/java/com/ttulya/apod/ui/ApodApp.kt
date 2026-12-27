package com.ttulya.apod.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
    val settings = remember(context.applicationContext) { AtlasPreferences(context.applicationContext) }
    androidx.compose.runtime.CompositionLocalProvider(LocalAtlasLanguage provides settings.language) {
        AtlasNavigation(settings)
    }
}

@Composable
private fun AtlasNavigation(settings: AtlasPreferences) {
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
            if (selectedRoute != DetailRoute && selectedRoute != "settings") {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    listOf(
                        TodayRoute to "Сегодня",
                        ArchiveRoute to "Архив",
                        EventsRoute to "Календарь",
                        FavoritesRoute to "Избранное"
                    ).forEach { (route, label) ->
                        NavigationBarItem(
                            selected = selectedRoute == route,
                            onClick = {
                                navController.navigate(route) {
                                    popUpTo(TodayRoute) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { AtlasIcon(route, null, androidx.compose.material3.LocalContentColor.current) },
                            label = { Text(tr(label)) }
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
                androidx.compose.foundation.layout.Column {
                    TextButton(onClick = { navController.navigate("settings") }) { Text("⚙ " + tr("Настройки")) }
                    TodayScreen(model, onOpen = { navController.navigate("detail/$it") })
                }
            }
            composable("settings") { SettingsScreen(settings) { navController.popBackStack() } }
            composable(ArchiveRoute) {
                ArchiveScreen(model, onOpen = { navController.navigate("detail/$it") })
            }
            composable(EventsRoute) {
                EventsScreen(model, onOpenPhoto = { navController.navigate("detail/$it") })
            }
            composable(FavoritesRoute) {
                FavoritesScreen(model, onOpen = { navController.navigate("detail/$it") }, onBrowse = {
                    navController.navigate(ArchiveRoute) {
                        popUpTo(TodayRoute) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                })
            }
            composable(DetailRoute) { destination ->
                val date = destination.arguments?.getString("date").orEmpty()
                DetailScreen(model, date, onBack = { navController.popBackStack() })
            }
        }
    }
}

@Composable
internal fun AtlasIcon(route: String, description: String?, tint: androidx.compose.ui.graphics.Color) {
    val icon = when (route) {
        TodayRoute -> com.ttulya.apod.R.drawable.atlas_today
        ArchiveRoute -> com.ttulya.apod.R.drawable.atlas_archive
        EventsRoute -> com.ttulya.apod.R.drawable.atlas_events
        "saved" -> com.ttulya.apod.R.drawable.atlas_saved
        else -> com.ttulya.apod.R.drawable.atlas_favorites
    }
    androidx.compose.material3.Icon(androidx.compose.ui.res.painterResource(icon), description, tint = tint)
}
