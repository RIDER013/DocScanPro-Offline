package com.rider.smartphoneaudit.app.navigation

import android.content.Context
import androidx.compose.runtime.Composable
import com.rider.smartphoneaudit.R
import com.rider.smartphoneaudit.core.data.AuditDatabase
import com.rider.smartphoneaudit.core.data.SettingsRepository
import com.rider.smartphoneaudit.feature.screens.*

typealias ModuleScreen = @Composable (onNavigate: (String) -> Unit) -> Unit

enum class AppDestination(val route: String, val labelRes: Int) {
    DASHBOARD("dashboard", R.string.nav_home),
    CORE_ENGINES("core_engines", R.string.nav_engines),
    HARDWARE_INSPECTION("hardware_inspection", R.string.nav_inspect),
    SMART_INTELLIGENCE("smart_intelligence", R.string.nav_insights),
    DEVICE_PASSPORT("device_passport", R.string.nav_passport),
    REPAIR_INTELLIGENCE("repair_intelligence", R.string.nav_compare),
    REPAIR_SHOP("repair_shop", R.string.nav_shop),
    SETTINGS_QUALITY("settings_quality", R.string.nav_settings);

    companion object {
        val startRoute: String = DASHBOARD.route
        val routes: Set<String> = entries.mapTo(linkedSetOf()) { it.route }
        fun resolve(route: String): String = route.takeIf { it in routes } ?: startRoute
    }
}

fun createModuleScreenRegistry(
    database: AuditDatabase,
    settingsRepository: SettingsRepository,
    context: Context
): Map<String, ModuleScreen> = mapOf(
    AppDestination.DASHBOARD.route to { navigate -> DashboardScreen(database, navigate) },
    AppDestination.CORE_ENGINES.route to { navigate -> CoreEnginesScreen(database, navigate) },
    AppDestination.HARDWARE_INSPECTION.route to { navigate -> HardwareInspectionScreen(database, context, navigate) },
    AppDestination.SMART_INTELLIGENCE.route to { navigate -> SmartIntelligenceScreen(database, navigate) },
    AppDestination.DEVICE_PASSPORT.route to { navigate -> DevicePassportScreen(database, context, navigate) },
    AppDestination.REPAIR_INTELLIGENCE.route to { navigate -> RepairIntelligenceScreen(database, navigate) },
    AppDestination.REPAIR_SHOP.route to { navigate -> RepairShopScreen(database, context, navigate) },
    AppDestination.SETTINGS_QUALITY.route to { navigate -> SettingsQualityScreen(database, settingsRepository, context, navigate) }
)
