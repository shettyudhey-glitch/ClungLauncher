// Path: CraftyLauncher/app_pojavlauncher/src/main/java/com/crafty/launcher/theme/Theme.kt
package com.crafty.launcher.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val CraftyColorScheme = darkColorScheme(
    primary = NeonRed,
    onPrimary = Color.White,
    primaryContainer = CrimsonAccent,
    onPrimaryContainer = Color.White,
    secondary = Color(0xFF555555),
    onSecondary = TextPrimary,
    surface = ObsidianBlackSurface,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceDarkGrey,
    onSurfaceVariant = TextSecondary,
    background = ObsidianBlack,
    onBackground = TextPrimary,
    outline = Color(0xFF3A3A3A),
    outlineVariant = Color(0xFF2A2A2A),
    error = ErrorRed,
    onError = Color.White
)

@Composable
fun CraftyTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CraftyColorScheme,
        shapes = CraftyShapes,
        content = content
    )
}
