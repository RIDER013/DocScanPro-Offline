package com.rider.smartphoneaudit.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val RiderDark = darkColorScheme(
    primary = Color(0xFFFFFFFF), onPrimary = Color(0xFF000000), secondary = Color(0xFFBDBDC2),
    background = Color(0xFF000000), surface = Color(0xFF141414), surfaceVariant = Color(0xFF262629),
    onBackground = Color(0xFFFFFFFF), onSurface = Color(0xFFFFFFFF), onSurfaceVariant = Color(0xFF8E8E93),
    outline = Color(0xFF444448), outlineVariant = Color(0xFF222222), error = Color(0xFFD4D4D8)
)
private val RiderLight = lightColorScheme(
    primary = Color(0xFF111111), onPrimary = Color(0xFFFFFFFF), secondary = Color(0xFF6C6C70),
    background = Color(0xFFFFFFFF), surface = Color(0xFFF2F2F7), surfaceVariant = Color(0xFFE9E9EE),
    onBackground = Color(0xFF111111), onSurface = Color(0xFF111111), onSurfaceVariant = Color(0xFF6C6C70),
    outline = Color(0xFFBFC0C5), outlineVariant = Color(0xFFE5E5EA), error = Color(0xFF3A3A3C)
)
private val SquareShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp), small = RoundedCornerShape(2.dp),
    medium = RoundedCornerShape(2.dp), large = RoundedCornerShape(2.dp), extraLarge = RoundedCornerShape(2.dp)
)

@Composable
fun SmartphoneAuditTheme(themeMode: String = "DARK", content: @Composable () -> Unit) {
    val dark = when (themeMode) { "LIGHT" -> false; "SYSTEM" -> isSystemInDarkTheme(); else -> true }
    MaterialTheme(colorScheme = if (dark) RiderDark else RiderLight, shapes = SquareShapes, content = content)
}
