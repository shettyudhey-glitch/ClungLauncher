package com.crafty.launcher.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crafty.launcher.theme.NeonRed
import com.crafty.launcher.theme.ObsidianBlack
import com.crafty.launcher.theme.SurfaceCardGrey
import com.crafty.launcher.theme.TextMuted
import com.crafty.launcher.theme.TextPrimary
import com.crafty.launcher.theme.TextSecondary
import java.io.File

/**
 * Feather Client-style mod management.
 * Mods directory: .minecraft/mods/
 * Toggle by renaming .jar <-> .jar.disabled
 */
@Composable
fun ModManagerScreen(
    modsDir: File,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    // refreshKey forces recomposition after file rename
    var refreshKey by remember { mutableIntStateOf(0) }

    // Track toggle states: filename -> enabled
    val toggleStates = remember { mutableStateMapOf<String, Boolean>() }

    val files = (refreshKey.let { modsDir.listFiles() } ?: emptyArray())
        .filter { it.name.endsWith(".jar") || it.name.endsWith(".jar.disabled") }
        .sortedBy { it.name.lowercase() }

    // Initialize toggle states from actual file state
    files.forEach { file ->
        val enabled = file.name.endsWith(".jar") && !file.name.endsWith(".jar.disabled")
        if (toggleStates[file.name] == null) {
            toggleStates[file.name] = enabled
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .padding(20.dp)
    ) {
        // Header
        Text(
            text = "Mod Manager",
            color = TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold
        )
        Text(
            text = "${files.size} mods in .minecraft/mods/",
            color = TextMuted, fontSize = 13.sp
        )

        Spacer(Modifier.height(16.dp))

        if (files.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.Extension, contentDescription = null,
                        tint = TextMuted.copy(alpha = 0.3f),
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    Text("No mods installed", color = TextMuted, fontSize = 14.sp)
                    Text("Place .jar files in .minecraft/mods/", color = TextMuted, fontSize = 12.sp)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(files, key = { it.absolutePath }) { file ->
                    val isCurrentlyEnabled = toggleStates[file.name] ?: true
                    val displayName = file.name
                        .removeSuffix(".disabled")
                        .removeSuffix(".jar")

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isCurrentlyEnabled) SurfaceCardGrey else SurfaceCardGrey.copy(alpha = 0.4f))
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Extension, contentDescription = null,
                            tint = if (isCurrentlyEnabled) NeonRed else TextMuted.copy(alpha = 0.4f)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                displayName, color = TextPrimary, fontSize = 14.sp, maxLines = 1
                            )
                            Text(
                                if (isCurrentlyEnabled) "Enabled" else "Disabled",
                                color = if (isCurrentlyEnabled) NeonRed.copy(alpha = 0.7f) else TextMuted,
                                fontSize = 11.sp
                            )
                        }
                        Switch(
                            checked = isCurrentlyEnabled,
                            onCheckedChange = { newEnabled ->
                                // Toggle the file on disk
                                val renamed = if (newEnabled) {
                                    // Enable: remove .disabled suffix
                                    File(file.parent, file.name.removeSuffix(".disabled"))
                                } else {
                                    // Disable: add .disabled suffix
                                    File(file.parent, file.name + ".disabled")
                                }
                                file.renameTo(renamed)
                                toggleStates.clear()
                                refreshKey++
                                Toast.makeText(
                                    context,
                                    if (newEnabled) "Enabled: $displayName" else "Disabled: $displayName",
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = NeonRed,
                                checkedTrackColor = NeonRed.copy(alpha = 0.3f),
                                uncheckedThumbColor = TextMuted,
                                uncheckedTrackColor = SurfaceCardGrey
                            )
                        )
                    }
                }
            }
        }
    }
}
