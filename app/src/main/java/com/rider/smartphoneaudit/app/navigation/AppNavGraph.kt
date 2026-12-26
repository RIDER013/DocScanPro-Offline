package com.rider.smartphoneaudit.app.navigation

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DisplaySettings
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.HomeRepairService
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.rider.smartphoneaudit.R
import com.rider.smartphoneaudit.core.data.AuditDatabase
import com.rider.smartphoneaudit.core.data.SettingsRepository
import com.rider.smartphoneaudit.feature.screens.*
import kotlinx.coroutines.launch

private data class AuditShortcut(val title: String, val detail: String, val icon: ImageVector)

private fun localized(language: String, en: String, hi: String, mr: String): String = when (language) { "HINDI" -> hi; "MARATHI" -> mr; else -> en }

@Composable
fun AppNavGraph(screens: Map<String, ModuleScreen>, settingsRepository: SettingsRepository, database: AuditDatabase) {
    val navController = rememberNavController()
    val current = navController.currentBackStackEntryAsState().value?.destination?.route ?: AppDestination.startRoute
    val settings by settingsRepository.settings.collectAsState(initial = com.rider.smartphoneaudit.core.data.AppSettings())
    val scope = rememberCoroutineScope()
    val tabs = listOf(
        Triple(AppDestination.DASHBOARD.route, localized(settings.language, "Audit", "ऑडिट", "ऑडिट"), Icons.Default.Assessment),
        Triple(AppDestination.HARDWARE_INSPECTION.route, localized(settings.language, "Tests", "टेस्ट", "चाचण्या"), Icons.Default.DisplaySettings),
        Triple(AppDestination.DEVICE_PASSPORT.route, localized(settings.language, "Passport", "पासपोर्ट", "पासपोर्ट"), Icons.Default.Assessment),
        Triple(AppDestination.REPAIR_SHOP.route, localized(settings.language, "Shop", "शॉप", "दुकान"), Icons.Default.HomeRepairService)
    )
    val activeTab = when (current) {
        AppDestination.HARDWARE_INSPECTION.route -> AppDestination.HARDWARE_INSPECTION.route
        AppDestination.DEVICE_PASSPORT.route -> AppDestination.DEVICE_PASSPORT.route
        AppDestination.REPAIR_SHOP.route -> AppDestination.REPAIR_SHOP.route
        else -> AppDestination.DASHBOARD.route
    }
    val isDark = settings.theme != "LIGHT"

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background)
                    .padding(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = {
                        val next = when (settings.language) {
                            "SYSTEM", "MARATHI" -> "ENGLISH"
                            "ENGLISH" -> "HINDI"
                            else -> "MARATHI"
                        }
                        scope.launch { settingsRepository.setLanguage(next) }
                    },
                    contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp),
                    colors = ButtonDefaults.textButtonColors(containerColor = MaterialTheme.colorScheme.surface, contentColor = MaterialTheme.colorScheme.onSurface)
                ) {
                    Text(when (settings.language) { "HINDI" -> "HI"; "MARATHI" -> "MR"; "ENGLISH" -> "EN"; else -> "EN / HI / MR" },
                        style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = { scope.launch { settingsRepository.setTheme(if (isDark) "LIGHT" else "DARK") } },
                        contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp),
                        colors = ButtonDefaults.textButtonColors(containerColor = MaterialTheme.colorScheme.surface, contentColor = MaterialTheme.colorScheme.onSurface)
                    ) {
                        Icon(if (isDark) Icons.Default.LightMode else Icons.Default.NightsStay, null, Modifier.size(14.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(if (isDark) localized(settings.language, "Day", "दिन", "दिवस") else localized(settings.language, "Night", "रात", "रात्र"), style = MaterialTheme.typography.labelSmall)
                    }
                    IconButton(onClick = { navController.navigate(AppDestination.SETTINGS_QUALITY.route) { launchSingleTop = true } }, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        },
        bottomBar = {
            Row(
                Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background)
                    .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                    .padding(top = 5.dp, bottom = 7.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                tabs.forEach { (route, title, icon) ->
                    val selected = activeTab == route
                    Column(
                        Modifier.weight(1f).clickable {
                            navController.navigate(route) {
                                launchSingleTop = true
                                restoreState = true
                                popUpTo(AppDestination.startRoute) { saveState = true }
                            }
                        }.padding(vertical = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Box(Modifier.size(30.dp).background(if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent, RoundedCornerShape(2.dp)), contentAlignment = Alignment.Center) {
                            Icon(icon, null, Modifier.size(16.dp), tint = if (selected) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(title, style = MaterialTheme.typography.labelSmall, color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    ) { padding ->
        NavHost(navController, startDestination = AppDestination.startRoute, modifier = Modifier.padding(padding)) {
            composable(AppDestination.DASHBOARD.route) {
                AuditHomeScreen(database, settings.language) { requested -> navController.navigate(AppDestination.resolve(requested)) { launchSingleTop = true } }
            }
            composable(AppDestination.HARDWARE_INSPECTION.route) {
                TestsHubScreen(settings.language) {
                    val screen = screens[AppDestination.HARDWARE_INSPECTION.route]
                    if (screen != null) screen { requested -> navController.navigate(AppDestination.resolve(requested)) { launchSingleTop = true } }
                }
            }
            AppDestination.entries.filter { it.route !in setOf(AppDestination.DASHBOARD.route, AppDestination.HARDWARE_INSPECTION.route) }.forEach { destination ->
                composable(destination.route) {
                    val screen = screens[destination.route]
                    if (screen != null) screen { requested -> navController.navigate(AppDestination.resolve(requested)) { launchSingleTop = true } }
                    else Text("Screen unavailable", Modifier.padding(16.dp))
                }
            }
        }
    }
}

@Composable
private fun AuditHomeScreen(database: AuditDatabase, language: String, navigate: (String) -> Unit) {
    val sessions by database.inspectionDao().observeAll().collectAsState(initial = emptyList())
    val records by database.auditTestRecordDao().observeAll().collectAsState(initial = emptyList())
    var query by remember { mutableStateOf("") }
    val shortcuts = listOf(
        AuditShortcut(localized(language, "Display", "डिस्प्ले", "डिस्प्ले"), localized(language, "Dead pixel & colour check", "डेड पिक्सेल और रंग जांच", "डेड पिक्सेल आणि रंग तपासणी"), Icons.Default.DisplaySettings),
        AuditShortcut(localized(language, "Touch Grid (30)", "टच ग्रिड (30)", "टच ग्रिड (30)"), localized(language, "5 × 6 full-screen touch test", "5 × 6 फुल-स्क्रीन टच टेस्ट", "5 × 6 फुल-स्क्रीन टच टेस्ट"), Icons.Default.TouchApp),
        AuditShortcut(localized(language, "Camera", "कैमरा", "कॅमेरा"), localized(language, "Front, rear and flash check", "फ्रंट, रियर और फ्लैश जांच", "फ्रंट, रिअर आणि फ्लॅश तपासणी"), Icons.Default.CameraAlt),
        AuditShortcut(localized(language, "Audio & Mic", "ऑडियो और माइक", "ऑडिओ आणि माइक"), localized(language, "Speaker, earpiece and microphone", "स्पीकर, ईयरपीस और माइक्रोफोन", "स्पीकर, इअरपीस आणि मायक्रोफोन"), Icons.Default.GraphicEq),
        AuditShortcut(localized(language, "Sensors & Battery", "सेंसर और बैटरी", "सेन्सर आणि बॅटरी"), localized(language, "Battery readings and sensor inventory", "बैटरी रीडिंग और सेंसर सूची", "बॅटरी रीडिंग आणि सेन्सर यादी"), Icons.Default.BatteryChargingFull),
        AuditShortcut(localized(language, "Connectivity", "कनेक्टिविटी", "कनेक्टिव्हिटी"), localized(language, "Wi-Fi, Bluetooth, GPS and network", "वाई-फाई, ब्लूटूथ, जीपीएस और नेटवर्क", "वाय-फाय, ब्लूटूथ, जीपीएस आणि नेटवर्क"), Icons.Default.Wifi)
    )
    val filtered = shortcuts.filter { (it.title + it.detail).contains(query, ignoreCase = true) }
    val measured = records.count { it.status == "MEASURED" }
    val review = records.count { it.status == "INCONCLUSIVE" || it.status == "NOT_TESTED" }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(5.dp))
        Text(localized(language, "Audit", "ऑडिट", "ऑडिट"), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(13.dp))
        OutlinedTextField(
            value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(localized(language, "Search diagnostics", "डायग्नोस्टिक्स खोजें", "डायग्नोस्टिक्स शोधा"), color = MaterialTheme.colorScheme.onSurfaceVariant) },
            leadingIcon = { Icon(Icons.Default.Assessment, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
            singleLine = true, shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedBorderColor = Color.Transparent,
                focusedBorderColor = MaterialTheme.colorScheme.outline
            )
        )
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth().clickable { navigate(AppDestination.HARDWARE_INSPECTION.route) }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(46.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(2.dp)), contentAlignment = Alignment.Center) {
                Text(records.size.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(Build.MANUFACTURER + " " + Build.MODEL, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(sessions.size.toString() + " saved inspections · " + measured + " measured results · " + review + " needing review", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("›", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        filtered.forEachIndexed { index, item ->
            Row(Modifier.fillMaxWidth().clickable { navigate(AppDestination.HARDWARE_INSPECTION.route) }.padding(vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(36.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(2.dp)), contentAlignment = Alignment.Center) {
                    Icon(item.icon, null, Modifier.size(17.dp), tint = MaterialTheme.colorScheme.onSurface)
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
                    Text(item.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(localized(language, "Open", "खोलें", "उघडा"), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(7.dp))
                Text("›", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (index < filtered.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(start = 50.dp))
        }
        Spacer(Modifier.height(14.dp))
        Button(onClick = { navigate(AppDestination.HARDWARE_INSPECTION.route) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(2.dp)) { Text(localized(language, "Run Full Audit", "पूरा ऑडिट चलाएं", "संपूर्ण ऑडिट सुरू करा")) }
        Spacer(Modifier.height(12.dp))
        Text(localized(language, "MORE TOOLS", "अन्य टूल", "अधिक टूल्स"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.SemiBold)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { navigate(AppDestination.CORE_ENGINES.route) }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(2.dp)) { Text(localized(language, "Engines", "इंजन", "इंजिन्स")) }
            OutlinedButton(onClick = { navigate(AppDestination.SMART_INTELLIGENCE.route) }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(2.dp)) { Text(localized(language, "Insights", "इनसाइट्स", "इनसाइट्स")) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { navigate(AppDestination.REPAIR_INTELLIGENCE.route) }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(2.dp)) { Text(localized(language, "Compare", "तुलना", "तुलना")) }
            OutlinedButton(onClick = { navigate(AppDestination.SETTINGS_QUALITY.route) }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(2.dp)) { Text(localized(language, "Settings", "सेटिंग्स", "सेटिंग्ज")) }
        }
        Text(localized(language, "Recent inspections", "हाल के निरीक्षण", "अलीकडील तपासण्या"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        if (sessions.isEmpty()) Text(localized(language, "No inspections saved yet.", "अभी तक कोई निरीक्षण सहेजा नहीं गया।", "अद्याप कोणतीही तपासणी जतन केलेली नाही."), color = MaterialTheme.colorScheme.onSurfaceVariant)
        sessions.take(4).forEach { session ->
            Text(session.title + " · " + localized(language, if (session.isCompleted) "Completed" else "In progress", if (session.isCompleted) "पूरा हुआ" else "जारी है", if (session.isCompleted) "पूर्ण" else "सुरू आहे"), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 4.dp))
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun TestsHubScreen(language: String, content: @Composable () -> Unit) {
    var showDisplay by remember { mutableStateOf(false) }
    var showTouch by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { showDisplay = true }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(2.dp)) { Text(localized(language, "Display Uniformity", "डिस्प्ले जांच", "डिस्प्ले तपासणी")) }
            OutlinedButton(onClick = { showTouch = true }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(2.dp)) { Text(localized(language, "Touch Grid (30)", "टच ग्रिड (30)", "टच ग्रिड (30)")) }
        }
        Box(Modifier.weight(1f)) { content() }
    }
    if (showDisplay) DisplayUniformityDialog { showDisplay = false }
    if (showTouch) TouchGridDialog { showTouch = false }
}

@Composable
private fun DisplayUniformityDialog(onClose: () -> Unit) {
    val colours = listOf(Color.Black, Color.White, Color(0xFFEF4444), Color(0xFF22C55E), Color(0xFF3B82F6))
    val labels = listOf("BLACK", "WHITE", "RED", "GREEN", "BLUE")
    var index by remember { mutableIntStateOf(0) }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(colours[index]).clickable { index = (index + 1) % colours.size }) {
            Row(Modifier.align(Alignment.BottomCenter).padding(bottom = 28.dp).background(Color.Black.copy(alpha = 0.78f), RoundedCornerShape(2.dp)).padding(horizontal = 14.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(labels[index], color = Color.White, style = MaterialTheme.typography.labelLarge)
                Text("· Tap to cycle", color = Color.White, style = MaterialTheme.typography.labelSmall)
                Text("Exit", color = Color.Black, modifier = Modifier.background(Color.White, RoundedCornerShape(2.dp)).clickable { onClose() }.padding(horizontal = 12.dp, vertical = 5.dp), fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun TouchGridDialog(onClose: () -> Unit) {
    var touched by remember { mutableStateOf(setOf<Int>()) }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            LazyVerticalGrid(columns = GridCells.Fixed(5), modifier = Modifier.weight(1f).fillMaxWidth()) {
                items((1..30).toList()) { cell ->
                    Box(Modifier.fillMaxWidth().aspectRatio(1f).border(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        .background(if (cell in touched) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.surface)
                        .clickable { touched = touched + cell }, contentAlignment = Alignment.Center) {
                        Text(cell.toString(), color = if (cell in touched) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Row(Modifier.fillMaxWidth().background(Color.Black.copy(alpha = 0.85f)).padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                Text(touched.size.toString() + " / 30", color = Color.White, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.width(18.dp))
                Text("Reset", color = Color.White, modifier = Modifier.clickable { touched = emptySet() }.padding(8.dp))
                Text("Exit", color = Color.Black, modifier = Modifier.background(Color.White, RoundedCornerShape(2.dp)).clickable { onClose() }.padding(horizontal = 12.dp, vertical = 7.dp), fontWeight = FontWeight.Bold)
            }
        }
    }
}
