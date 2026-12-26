package com.rider.smartphoneaudit.app.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController

private val destinations = listOf(
    "dashboard" to "Home",
    "core_engines" to "Engines",
    "hardware_inspection" to "Inspect",
    "smart_intelligence" to "Insights",
    "device_passport" to "Passport",
    "repair_intelligence" to "Compare",
    "repair_shop" to "Shop",
    "settings_quality" to "Settings"
)

@Composable
fun AppNavGraph(screens: Map<String, ModuleScreen>) {
    val navController = rememberNavController()
    val current = navController.currentBackStackEntryAsState().value?.destination?.route ?: "dashboard"
    Scaffold(
        bottomBar = {
            NavigationBar {
                destinations.forEach { (route, label) ->
                    NavigationBarItem(
                        selected = current == route,
                        onClick = { navController.navigate(route) { launchSingleTop = true; restoreState = true } },
                        icon = {},
                        label = { Text(label) }
                    )
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = "dashboard",
            modifier = Modifier.padding(padding)
        ) {
            destinations.forEach { (route, _) ->
                composable(route) {
                    screens[route]?.invoke { destination ->
                        navController.navigate(destination) { launchSingleTop = true }
                    }
                }
            }
        }
    }
}
