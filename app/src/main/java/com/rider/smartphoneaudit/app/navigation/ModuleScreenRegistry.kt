package com.rider.smartphoneaudit.app.navigation

import android.content.Context
import androidx.compose.runtime.Composable
import com.rider.smartphoneaudit.core.data.AuditDatabase
import com.rider.smartphoneaudit.core.data.SettingsRepository
import com.rider.smartphoneaudit.feature.screens.*

typealias ModuleScreen = @Composable (onNavigate: (String) -> Unit) -> Unit

/**
 * Single integration point for the eight product modules.
 * Every route resolves to a real Compose screen; no placeholder route is registered.
 */
fun createModuleScreenRegistry(
    database: AuditDatabase,
    settingsRepository: SettingsRepository,
    context: Context
): Map<String, ModuleScreen> = mapOf(
    "dashboard" to { navigate -> DashboardScreen(database, navigate) },
    "core_engines" to { navigate -> CoreEnginesScreen(database, navigate) },
    "hardware_inspection" to { navigate -> HardwareInspectionScreen(database, context, navigate) },
    "smart_intelligence" to { navigate -> SmartIntelligenceScreen(database, navigate) },
    "device_passport" to { navigate -> DevicePassportScreen(database, context, navigate) },
    "repair_intelligence" to { navigate -> RepairIntelligenceScreen(database, navigate) },
    "repair_shop" to { navigate -> RepairShopScreen(database, context, navigate) },
    "settings_quality" to { navigate -> SettingsQualityScreen(database, settingsRepository, context, navigate) }
)
