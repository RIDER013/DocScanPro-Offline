package com.rider.smartphoneaudit

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.activity.compose.setContent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import com.rider.smartphoneaudit.app.navigation.AppNavGraph
import com.rider.smartphoneaudit.app.navigation.createModuleScreenRegistry
import com.rider.smartphoneaudit.core.data.AppSettings
import com.rider.smartphoneaudit.core.data.SettingsRepository
import com.rider.smartphoneaudit.ui.theme.SmartphoneAuditTheme

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as SmartphoneAuditApp
        setContent {
            val settingsRepository = remember { SettingsRepository(applicationContext) }
            val settings by settingsRepository.settings.collectAsState(initial = AppSettings())
            val screens = remember { createModuleScreenRegistry(app.database, settingsRepository, applicationContext) }

            LaunchedEffect(settings.language) {
                val languageTag = when (settings.language) {
                    "ENGLISH" -> "en"
                    "HINDI" -> "hi"
                    "MARATHI" -> "mr"
                    else -> ""
                }
                val requested = if (languageTag.isBlank()) LocaleListCompat.getEmptyLocaleList()
                    else LocaleListCompat.forLanguageTags(languageTag)
                if (AppCompatDelegate.getApplicationLocales().toLanguageTags() != requested.toLanguageTags()) {
                    AppCompatDelegate.setApplicationLocales(requested)
                }
            }

            SmartphoneAuditTheme(themeMode = settings.theme) {
                AppNavGraph(screens = screens, settingsRepository = settingsRepository, database = app.database)
            }
        }
    }
}
