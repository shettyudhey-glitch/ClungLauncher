// Path: CraftyLauncher/app_pojavlauncher/src/main/java/com/crafty/launcher/navigation/NavDestination.kt
package com.crafty.launcher.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.ui.graphics.vector.ImageVector

enum class NavDestination(
    val label: String,
    val icon: ImageVector
) {
    Home("Home", Icons.Default.Home),
    Play("Play", Icons.Default.PlayArrow),
    ModrinthHub("Modrinth", Icons.Default.ShoppingCart),
    Skins("Skins", Icons.Default.Person),
    Mods("Mods", Icons.Default.Extension),
    Logs("Logs", Icons.Default.Terminal),
    Settings("Settings", Icons.Default.Settings)
}
