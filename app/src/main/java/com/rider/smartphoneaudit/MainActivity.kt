package com.rider.smartphoneaudit

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.remember
import com.rider.smartphoneaudit.app.navigation.AppNavGraph
import com.rider.smartphoneaudit.app.navigation.createModuleScreenRegistry
import com.rider.smartphoneaudit.core.data.SettingsRepository
import com.rider.smartphoneaudit.ui.theme.SmartphoneAuditTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as SmartphoneAuditApp
        setContent {
            val settings = remember { SettingsRepository(applicationContext) }
            val screens = remember { createModuleScreenRegistry(app.database, settings, applicationContext) }
            SmartphoneAuditTheme {
                AppNavGraph(screens = screens)
            }
        }
    }
}
