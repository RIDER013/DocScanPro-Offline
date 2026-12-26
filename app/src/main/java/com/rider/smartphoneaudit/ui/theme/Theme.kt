package com.rider.smartphoneaudit.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.graphics.Color

private val RiderDark = darkColorScheme(
    primary = Color(0xFF57D8E8),
    secondary = Color(0xFF9AA9FF),
    background = Color(0xFF08111F),
    surface = Color(0xFF101D2D),
    surfaceVariant = Color(0xFF1A2B3D),
    onPrimary = Color(0xFF00232A),
    onBackground = Color(0xFFEAF4FA),
    onSurface = Color(0xFFEAF4FA)
)
private val RiderLight = lightColorScheme(
    primary = Color(0xFF006B78),
    secondary = Color(0xFF4856A8),
    background = Color(0xFFF4F8FB),
    surface = Color.White,
    onBackground = Color(0xFF111B26),
    onSurface = Color(0xFF111B26)
)

@Composable
fun SmartphoneAuditTheme(themeMode: String = "DARK", content: @Composable () -> Unit) {
    val dark = when (themeMode) {
        "LIGHT" -> false
        "SYSTEM" -> isSystemInDarkTheme()
        else -> true
    }
    MaterialTheme(colorScheme = if (dark) RiderDark else RiderLight, content = content)
}
