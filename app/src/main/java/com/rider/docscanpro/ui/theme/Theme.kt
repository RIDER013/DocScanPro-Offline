package com.rider.docscanpro.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val DocScanColorScheme = lightColorScheme(
    primary = Primary,
    onPrimary = androidx.compose.ui.graphics.Color.White,
    secondary = AccentMint,
    background = SurfaceSoft,
    surface = androidx.compose.ui.graphics.Color.White,
    onSurface = Ink
)

@Composable
fun DocScanProTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DocScanColorScheme,
        typography = androidx.compose.material3.Typography(),
        content = content
    )
}
