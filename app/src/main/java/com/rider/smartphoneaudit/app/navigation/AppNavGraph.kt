package com.rider.smartphoneaudit.app.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.ui.res.stringResource
import com.rider.smartphoneaudit.R
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController

private val destinations = listOf(
    "dashboard" to "nav_home",
    "core_engines" to "nav_engines",
    "hardware_inspection" to "nav_inspect",
    "smart_intelligence" to "nav_insights",
    "device_passport" to "nav_passport",
    "repair_intelligence" to "nav_compare",
    "repair_shop" to "nav_shop",
    "settings_quality" to "nav_settings"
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
                        label = { Text(stringResource(id = when (label) {
                            "nav_home" -> R.string.nav_home
                            "nav_engines" -> R.string.nav_engines
                            "nav_inspect" -> R.string.nav_inspect
                            "nav_insights" -> R.string.nav_insights
                            "nav_passport" -> R.string.nav_passport
                            "nav_compare" -> R.string.nav_compare
                            "nav_shop" -> R.string.nav_shop
                            else -> R.string.nav_settings
                        })) }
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
