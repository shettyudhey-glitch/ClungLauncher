// Path: CraftyLauncher/app_pojavlauncher/src/main/java/com/crafty/launcher/ui/SettingsScreen.kt
package com.crafty.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crafty.launcher.CraftyPreferences
import com.crafty.launcher.theme.NeonRed
import com.crafty.launcher.theme.SurfaceCardGrey
import com.crafty.launcher.theme.TextMuted
import com.crafty.launcher.theme.TextPrimary
import com.crafty.launcher.theme.TextSecondary
import com.crafty.launcher.theme.glassSurface

private val Renderers = listOf("VirGL", "Zink", "ANGLE")
private val LoginMethods = listOf("offline", "microsoft", "custom")

@Composable
fun SettingsScreen(modifier: Modifier = Modifier) {
    // Load once from prefs
    var minMemory by remember { mutableStateOf(CraftyPreferences.minMemory.toString()) }
    var maxMemory by remember { mutableStateOf(CraftyPreferences.maxMemory.toString()) }
    var javaPath by remember { mutableStateOf(CraftyPreferences.javaPath) }
    var gameDir by remember { mutableStateOf(CraftyPreferences.gameDir) }
    var closeOnStart by remember { mutableStateOf(CraftyPreferences.closeOnStart) }
    var renderer by remember { mutableStateOf(CraftyPreferences.renderer) }
    var resolutionScale by remember { mutableFloatStateOf(CraftyPreferences.resolutionScale) }
    var forceFullscreen by remember { mutableStateOf(CraftyPreferences.forceFullscreen) }
    var showControls by remember { mutableStateOf(CraftyPreferences.showVirtualControls) }
    var gamepad by remember { mutableStateOf(CraftyPreferences.gamepadSupport) }
    var loginMethod by remember { mutableStateOf(CraftyPreferences.loginMethod) }
    var username by remember { mutableStateOf(CraftyPreferences.username) }
    var javaRuntime by remember { mutableStateOf(CraftyPreferences.javaRuntime) }

    androidx.compose.foundation.lazy.LazyColumn(
        modifier = modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Text("Settings", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold) }

        // Runtime
        item {
            SettingsGroup("Runtime") {
                SettingTextField("Min Memory (MB)", "Minimum JVM heap allocation", minMemory) {
                    minMemory = it; it.toIntOrNull()?.let { v -> CraftyPreferences.minMemory = v }
                }
                SettingTextField("Max Memory (MB)", "Maximum JVM heap allocation", maxMemory) {
                    maxMemory = it; it.toIntOrNull()?.let { v -> CraftyPreferences.maxMemory = v }
                }
                SettingTextField("Java Path", "Path to JRE/JDK executable", javaPath) {
                    javaPath = it; CraftyPreferences.javaPath = it
                }
                SettingTextField("Java Runtime", "Installed runtime name (e.g. Internal-21)", javaRuntime) {
                    javaRuntime = it; CraftyPreferences.javaRuntime = it
                }
            }
        }

        // Game
        item {
            SettingsGroup("Game") {
                SettingTextField("Game Directory", "Where Minecraft files are stored", gameDir) {
                    gameDir = it; CraftyPreferences.gameDir = it
                }
                SettingToggleRow("Close launcher on start", "Hide launcher when game launches", closeOnStart) {
                    closeOnStart = it; CraftyPreferences.closeOnStart = it
                }
            }
        }

        // Display
        item {
            SettingsGroup("Display") {
                SettingDropdown("Renderer", "GPU translation layer", renderer, Renderers) {
                    renderer = it; CraftyPreferences.renderer = it
                }
                SettingSliderRow(
                    label = "Resolution",
                    desc = "Game rendering resolution scale",
                    value = resolutionScale,
                    range = 0.5f..2.0f,
                    onValueChange = { resolutionScale = it; CraftyPreferences.resolutionScale = it }
                )
                SettingToggleRow("Force fullscreen", "Override game fullscreen setting", forceFullscreen) {
                    forceFullscreen = it; CraftyPreferences.forceFullscreen = it
                }
            }
        }

        // Controls
        item {
            SettingsGroup("Controls") {
                SettingToggleRow("Show virtual controls", "On-screen D-pad and buttons", showControls) {
                    showControls = it; CraftyPreferences.showVirtualControls = it
                }
                SettingToggleRow("Gamepad support", "Map physical gamepad to keyboard", gamepad) {
                    gamepad = it; CraftyPreferences.gamepadSupport = it
                }
            }
        }

        // Account
        item {
            SettingsGroup("Account") {
                SettingDropdown("Login Method", "How to authenticate", loginMethod, LoginMethods) {
                    loginMethod = it; CraftyPreferences.loginMethod = it
                }
                SettingTextField("Username", "Shown in-game", username) {
                    username = it; CraftyPreferences.username = it
                }
            }
        }
    }
}

@Composable
private fun SettingsGroup(title: String, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassSurface(shape = RoundedCornerShape(14.dp))
            .padding(16.dp)
    ) {
        Text(title, color = NeonRed, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(12.dp))
        content()
    }
}

@Composable
private fun SettingTextField(label: String, desc: String, value: String, onValueChange: (String) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, color = TextPrimary, fontSize = 13.sp)
            Text(desc, color = TextMuted, fontSize = 11.sp)
        }
        Spacer(modifier = Modifier.width(12.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            modifier = Modifier.width(160.dp).height(44.dp),
            textStyle = androidx.compose.ui.text.TextStyle(color = TextSecondary, fontSize = 12.sp),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedBorderColor = Color(0x33FFFFFF),
                focusedBorderColor = NeonRed,
                cursorColor = NeonRed
            )
        )
    }
}

@Composable
private fun SettingToggleRow(label: String, desc: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, color = TextPrimary, fontSize = 13.sp)
            Text(desc, color = TextMuted, fontSize = 11.sp)
        }
        Box(
            modifier = Modifier
                .width(40.dp)
                .height(22.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(if (checked) NeonRed.copy(alpha = 0.3f) else Color(0x1AFFFFFF))
                .clickable { onCheckedChange(!checked) },
            contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .padding(horizontal = 3.dp)
                    .size(16.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (checked) NeonRed else Color(0x66FFFFFF))
            )
        }
    }
}

@Composable
private fun SettingSliderRow(label: String, desc: String, value: Float, range: ClosedFloatingPointRange<Float>, onValueChange: (Float) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(label, color = TextPrimary, fontSize = 13.sp)
                Text(desc, color = TextMuted, fontSize = 11.sp)
            }
            Text("${(value * 100).toInt()}%", color = TextSecondary, fontSize = 12.sp)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = NeonRed,
                activeTrackColor = NeonRed,
                inactiveTrackColor = Color(0x1AFFFFFF)
            ),
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
        )
    }
}

@Composable
private fun SettingDropdown(label: String, desc: String, selected: String, options: List<String>, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, color = TextPrimary, fontSize = 13.sp)
            Text(desc, color = TextMuted, fontSize = 11.sp)
        }
        Box {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0x0DFFFFFF))
                    .border(0.5.dp, Color(0x15FFFFFF), RoundedCornerShape(8.dp))
                    .clickable { expanded = true }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(selected, color = TextSecondary, fontSize = 12.sp)
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option, fontSize = 12.sp, color = if (option == selected) NeonRed else TextPrimary) },
                        onClick = { onSelect(option); expanded = false }
                    )
                }
            }
        }
    }
}
