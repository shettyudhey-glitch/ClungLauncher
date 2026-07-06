// Path: CraftyLauncher/app_pojavlauncher/src/main/java/com/crafty/launcher/ui/ProfileActionPanel.kt
package com.crafty.launcher.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crafty.backend.AuthSession
import com.crafty.launcher.CraftyPreferences
import com.crafty.launcher.theme.NeonRed
import com.crafty.launcher.theme.NeonRedDimmed
import com.crafty.launcher.theme.SuccessGreen
import com.crafty.launcher.theme.TextMuted
import com.crafty.launcher.theme.TextPrimary
import androidx.compose.ui.graphics.ImageBitmap
import com.crafty.launcher.theme.TextSecondary
import com.crafty.launcher.theme.neonGlowBorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val Versions = listOf("1.20", "1.20.1", "1.21", "1.21.1", "1.21.11")

@Composable
fun ProfileActionPanel(
    username: String = CraftyPreferences.username,
    isLaunching: Boolean = false,
    progress: Float = 0f,
    onLaunch: () -> Unit = {},
    onVersionSelected: (String) -> Unit = {},
    onAvatarClick: () -> Unit = {},
    authSession: AuthSession? = null,
    modifier: Modifier = Modifier
) {
    val displayName = authSession?.username ?: username
    val userTypeLabel = authSession?.let { " (${it.userType})" } ?: ""

    // Load skin face on first composition
    var skinFaceBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            skinFaceBitmap = SkinFaceLoader.loadFaceSync()?.asImageBitmap()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top: Profile avatar — click to open auth dialog
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onAvatarClick() },
            horizontalArrangement = Arrangement.Start
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color(0x0DFFFFFF))
                    .drawBehind {
                        drawRoundRect(
                            color = NeonRed.copy(alpha = 0.12f),
                            cornerRadius = CornerRadius(22f)
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                // Neon red border ring
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color.Transparent, CircleShape)
                        .drawBehind {
                            drawCircle(
                                color = NeonRed.copy(alpha = 0.8f),
                                radius = size.minDimension / 2f,
                                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.5.dp.toPx())
                            )
                        }
                )
                if (skinFaceBitmap != null) {
                    Image(
                        bitmap = skinFaceBitmap!!,
                        contentDescription = "Skin face",
                        modifier = Modifier.size(44.dp).clip(CircleShape)
                    )
                } else {
                    // Default Steve head when no custom skin uploaded
                    Image(
                        bitmap = SkinFaceLoader.getDefaultFace().asImageBitmap(),
                        contentDescription = "Steve head",
                        modifier = Modifier.size(44.dp).clip(CircleShape)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    "$displayName$userTypeLabel",
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    CraftyPreferences.selectedVersion,
                    color = TextMuted,
                    fontSize = 11.sp
                )
            }
        }

        // Center: Version selector
        VersionSelector(
            selectedVersion = CraftyPreferences.selectedVersion,
            onVersionSelected = { CraftyPreferences.selectedVersion = it; onVersionSelected(it) }
        )

        // Bottom: Launch button
        Button(
            onClick = onLaunch,
            enabled = !isLaunching,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .neonGlowBorder(
                    shape = RoundedCornerShape(14.dp),
                    glowColor = NeonRed,
                    glowWidth = 1.2.dp,
                    blurRadius = 8.dp,
                    alpha = if (isLaunching) 0.4f else 0.8f
                ),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = NeonRed.copy(alpha = if (isLaunching) 0.3f else 0.9f),
                contentColor = Color.White
            )
        ) {
            AnimatedVisibility(
                visible = isLaunching,
                enter = fadeIn(tween(300)),
                exit = fadeOut(tween(300))
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .align(Alignment.BottomCenter),
                        color = NeonRed,
                        trackColor = NeonRedDimmed,
                        strokeCap = StrokeCap.Round
                    )
                }
            }
            Text(
                text = when {
                    isLaunching && progress <= 0f -> "CHECKING..."
                    isLaunching && progress in 0f..0.99f -> "DOWNLOADING RUNTIME..."
                    isLaunching -> "LAUNCHING..."
                    else -> "LAUNCH"
                },
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.sp
            )
        }
    }
}

@Composable
private fun VersionSelector(selectedVersion: String, onVersionSelected: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "VERSION",
            color = TextMuted,
            fontSize = 10.sp,
            letterSpacing = 1.5.sp,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Box {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0x0DFFFFFF))
                    .clickable { expanded = true }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    selectedVersion,
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = "Select version",
                    tint = NeonRed,
                    modifier = Modifier.size(20.dp)
                )
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                Versions.forEach { version ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                version,
                                fontSize = 13.sp,
                                color = if (version == selectedVersion) NeonRed else TextPrimary
                            )
                        },
                        onClick = {
                            onVersionSelected(version)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}
