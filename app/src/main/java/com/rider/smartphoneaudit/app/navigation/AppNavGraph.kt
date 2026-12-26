package com.rider.smartphoneaudit.app.navigation

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController

@Composable
fun AppNavGraph(screens: Map<String, ModuleScreen>) {
    val navController = rememberNavController()
    val current = navController.currentBackStackEntryAsState().value?.destination?.route
        ?: AppDestination.startRoute

    Scaffold(
        bottomBar = {
            NavigationBar {
                AppDestination.entries.forEach { destination ->
                    NavigationBarItem(
                        selected = current == destination.route,
                        onClick = {
                            navController.navigate(destination.route) {
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {},
                        label = { Text(stringResource(destination.labelRes)) }
                    )
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = AppDestination.startRoute,
            modifier = Modifier.padding(padding)
        ) {
            AppDestination.entries.forEach { destination ->
                composable(destination.route) {
                    val screen = screens[destination.route]
                    if (screen != null) {
                        screen { requested ->
                            navController.navigate(AppDestination.resolve(requested)) {
                                launchSingleTop = true
                            }
                        }
                    } else {
                        Text(
                            text = stringResource(com.rider.smartphoneaudit.R.string.navigation_screen_unavailable),
                            modifier = Modifier.padding(PaddingValues(16.dp))
                        )
                    }
                }
            }
        }
    }
}
