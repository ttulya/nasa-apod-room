package com.ttulya.apod.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.ttulya.apod.events.EventsScreen

private const val TodayRoute = "today"
private const val ArchiveRoute = "archive"
private const val EventsRoute = "events"
private const val DetailRoute = "detail"

@Composable
fun ApodApp() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val selectedRoute = backStackEntry?.destination?.route

    Scaffold(
        bottomBar = {
            NavigationBar {
                listOf(
                    Triple(TodayRoute, "Сегодня", "✦"),
                    Triple(ArchiveRoute, "Архив", "▦"),
                    Triple(EventsRoute, "События", "☾")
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
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = TodayRoute,
            modifier = Modifier.padding(padding)
        ) {
            composable(TodayRoute) {
                EmptyScreen(
                    title = "Сегодня",
                    message = "Фотография дня появится здесь.",
                    buttonText = "Подробнее",
                    onButtonClick = { navController.navigate(DetailRoute) }
                )
            }
            composable(ArchiveRoute) {
                EmptyScreen(
                    title = "Архив",
                    message = "Сохранённые фотографии появятся здесь.",
                    buttonText = "Подробнее",
                    onButtonClick = { navController.navigate(DetailRoute) }
                )
            }
            composable(EventsRoute) { EventsScreen() }
            composable(DetailRoute) {
                EmptyScreen(
                    title = "Подробнее",
                    message = "Описание фотографии появится здесь.",
                    buttonText = "Назад",
                    onButtonClick = { navController.popBackStack() }
                )
            }
        }
    }
}

@Composable
private fun EmptyScreen(
    title: String,
    message: String,
    buttonText: String,
    onButtonClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(text = title, style = MaterialTheme.typography.headlineLarge)
        Spacer(modifier = Modifier.size(16.dp))
        Text(text = message, style = MaterialTheme.typography.bodyLarge)
        Spacer(modifier = Modifier.size(24.dp))
        Button(onClick = onButtonClick, modifier = Modifier.fillMaxWidth()) {
            Text(buttonText)
        }
    }
}
