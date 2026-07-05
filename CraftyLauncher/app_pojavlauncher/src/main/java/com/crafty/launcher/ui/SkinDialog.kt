// Path: CraftyLauncher/app_pojavlauncher/src/main/java/com/crafty/launcher/ui/SkinDialog.kt
package com.crafty.launcher.ui

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.crafty.backend.ScopedStorageManager
import com.crafty.backend.SkinInjector
import com.crafty.launcher.theme.NeonRed
import com.crafty.launcher.theme.NeonRedDimmed
import com.crafty.launcher.theme.ObsidianBlack
import com.crafty.launcher.theme.SurfaceCardGrey
import com.crafty.launcher.theme.TextMuted
import com.crafty.launcher.theme.TextPrimary
import com.crafty.launcher.theme.TextSecondary
import com.crafty.launcher.theme.glassSurface
import com.crafty.launcher.theme.neonGlowBorder
import java.io.File

@Composable
fun SkinDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    var selectedSkinUri by remember { mutableStateOf<Uri?>(null) }
    var selectedSkinName by remember { mutableStateOf<String?>(null) }
    var selectedCapeUri by remember { mutableStateOf<Uri?>(null) }
    var selectedCapeName by remember { mutableStateOf<String?>(null) }

    fun copyUriToTempFile(uri: Uri, fileName: String): File {
        val tempFile = File(context.cacheDir, fileName)
        context.contentResolver.openInputStream(uri)?.use { input ->
            tempFile.outputStream().use { output -> input.copyTo(output) }
        }
        return tempFile
    }

    // Load skin face for avatar preview
    var skinFaceBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(selectedSkinUri) {
        withContext(Dispatchers.IO) {
            skinFaceBitmap = SkinFaceLoader.loadFaceSync()?.asImageBitmap()
        }
    }

    val skinLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            selectedSkinUri = it
            selectedSkinName = it.lastPathSegment?.substringAfterLast('/') ?: "skin.png"
            val skinFile = copyUriToTempFile(it, "skin_upload.png")
            SkinInjector.injectSkin(skinFile, ScopedStorageManager.cacheDir)
            SkinFaceLoader.invalidate() // force reload so profile pic updates
            Toast.makeText(context, "Skin injected successfully", Toast.LENGTH_SHORT).show()
        }
    }

    val capeLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            selectedCapeUri = it
            selectedCapeName = it.lastPathSegment?.substringAfterLast('/') ?: "cape.png"
            val capeFile = copyUriToTempFile(it, "cape_upload.png")
            SkinInjector.injectCape(capeFile, ScopedStorageManager.cacheDir)
            Toast.makeText(context, "Cape injected successfully", Toast.LENGTH_SHORT).show()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.55f)
                .glassSurface(shape = RoundedCornerShape(16.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Skin & Cape Customization",
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = TextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Avatar preview — shows skin face if available
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(CircleShape)
                    .background(SurfaceCardGrey, CircleShape)
                    .neonGlowBorder(shape = CircleShape, glowWidth = 1.5.dp, alpha = 0.4f),
                contentAlignment = Alignment.Center
            ) {
                if (skinFaceBitmap != null) {
                    Image(
                        bitmap = skinFaceBitmap!!,
                        contentDescription = "Skin preview",
                        modifier = Modifier.size(96.dp).clip(CircleShape)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = "Skin preview",
                        tint = NeonRed.copy(alpha = 0.5f),
                        modifier = Modifier.size(48.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = selectedSkinName ?: "Default Skin",
                color = if (selectedSkinUri != null) NeonRed else TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )

            Spacer(modifier = Modifier.height(20.dp))

            // 2D skin preview canvas placeholder
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.7f)
                    .height(120.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SurfaceCardGrey)
                    .border(0.5.dp, Color(0x33FFFFFF), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    // Simple flat skin preview: front + back rectangles
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SkinPreviewMiniature(label = "Front", skinLoaded = selectedSkinUri != null)
                        SkinPreviewMiniature(label = "Back", skinLoaded = selectedSkinUri != null)
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "2D Skin Preview",
                        color = TextMuted,
                        fontSize = 10.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // ponytail: this is a flat canvas; upgrade to 3D preview using a SurfaceView/OpenGL when needed

            Spacer(modifier = Modifier.height(20.dp))

            // Upload button
            Row(
                modifier = Modifier
                    .fillMaxWidth(0.7f)
                    .height(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .neonGlowBorder(alpha = 0.25f)
                    .background(Color.Transparent)
                    .clickable { skinLauncher.launch("image/*") },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.UploadFile,
                    contentDescription = null,
                    tint = NeonRed,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Upload from Gallery",
                    color = NeonRed,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Supports PNG skin files (64x32 or 64x64)",
                color = TextMuted,
                fontSize = 10.sp,
                textAlign = TextAlign.Center
            )

            // ── Cape section ──
            Spacer(modifier = Modifier.height(16.dp))
            Box(modifier = Modifier.fillMaxWidth(0.7f).height(0.5.dp).background(Color(0x15FFFFFF)))
            Spacer(modifier = Modifier.height(12.dp))
            Text("Cape", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)

            Spacer(modifier = Modifier.height(10.dp))

            // Cape preview
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.7f)
                    .height(100.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SurfaceCardGrey)
                    .border(0.5.dp, Color(0x33FFFFFF), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CapePreviewMiniature(label = "Front")
                    CapePreviewMiniature(label = "Back")
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Cape upload button
            Row(
                modifier = Modifier
                    .fillMaxWidth(0.7f)
                    .height(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .neonGlowBorder(alpha = 0.25f)
                    .background(Color.Transparent)
                    .clickable { capeLauncher.launch("image/*") },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.UploadFile,
                    contentDescription = null,
                    tint = NeonRed,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Upload Cape",
                    color = NeonRed,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Text(
                text = "Supports 22x17 PNG capes (Minecraft format)",
                color = TextMuted,
                fontSize = 10.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Done button
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth(0.5f)
                    .height(36.dp)
            ) {
                Text(
                    text = "Done",
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun CapePreviewMiniature(label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(44.dp, 60.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0x44333333))
                .border(0.5.dp, Color(0x22FFFFFF), RoundedCornerShape(4.dp)),
            contentAlignment = Alignment.TopCenter
        ) {
            // Cape body shape
            Box(
                modifier = Modifier
                    .padding(top = 8.dp)
                    .size(28.dp, 40.dp)
                    .clip(RoundedCornerShape(bottomStart = 4.dp, bottomEnd = 4.dp))
                    .background(NeonRed.copy(alpha = 0.1f))
                    .border(0.5.dp, NeonRed.copy(alpha = 0.2f), RoundedCornerShape(bottomStart = 4.dp, bottomEnd = 4.dp))
            )
        }
        Text(label, color = TextMuted, fontSize = 9.sp, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun SkinPreviewMiniature(label: String, skinLoaded: Boolean = false) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(
            modifier = Modifier
                .size(40.dp, 56.dp)
                .clip(RoundedCornerShape(4.dp))
                .border(0.5.dp, Color(0x22FFFFFF), RoundedCornerShape(4.dp))
        ) {
            drawHumanoidFigure(skinLoaded)
        }
        Text(
            text = if (skinLoaded) "$label (loaded)" else label,
            color = if (skinLoaded) NeonRed else TextMuted,
            fontSize = 9.sp,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

private fun DrawScope.drawHumanoidFigure(skinLoaded: Boolean) {
    val w = size.width
    val h = size.height
    val skinColor = if (skinLoaded) NeonRed.copy(alpha = 0.35f) else Color(0x33555555)
    val skinOutline = if (skinLoaded) NeonRed.copy(alpha = 0.5f) else Color(0x22FFFFFF)
    val skinDetail = if (skinLoaded) NeonRed.copy(alpha = 0.2f) else Color(0x22333333)

    // Head (centered top)
    val headW = w * 0.32f
    val headH = h * 0.18f
    val headX = (w - headW) / 2f
    val headY = h * 0.04f
    drawRoundRect(skinColor, Offset(headX, headY), Size(headW, headH), CornerRadius(2f))
    drawRoundRect(skinOutline, Offset(headX, headY), Size(headW, headH), CornerRadius(2f), style = androidx.compose.ui.graphics.drawscope.Stroke(0.5.dp.toPx()))
    // Eyes
    val eyeW = headW * 0.18f
    val eyeH = headH * 0.2f
    val eyeY = headY + headH * 0.35f
    drawRoundRect(skinDetail, Offset(headX + headW * 0.2f, eyeY), Size(eyeW, eyeH), CornerRadius(1f))
    drawRoundRect(skinDetail, Offset(headX + headW * 0.6f, eyeY), Size(eyeW, eyeH), CornerRadius(1f))

    // Body
    val bodyW = w * 0.3f
    val bodyH = h * 0.3f
    val bodyX = (w - bodyW) / 2f
    val bodyY = headY + headH + h * 0.02f
    drawRoundRect(skinColor, Offset(bodyX, bodyY), Size(bodyW, bodyH), CornerRadius(2f))
    drawRoundRect(skinOutline, Offset(bodyX, bodyY), Size(bodyW, bodyH), CornerRadius(2f), style = androidx.compose.ui.graphics.drawscope.Stroke(0.5.dp.toPx()))

    // Left arm
    val armW = w * 0.12f
    val armH = bodyH * 1.05f
    val armY = bodyY + h * 0.01f
    drawRoundRect(skinColor, Offset(bodyX - armW - w * 0.02f, armY), Size(armW, armH), CornerRadius(2f))
    drawRoundRect(skinOutline, Offset(bodyX - armW - w * 0.02f, armY), Size(armW, armH), CornerRadius(2f), style = androidx.compose.ui.graphics.drawscope.Stroke(0.5.dp.toPx()))

    // Right arm
    drawRoundRect(skinColor, Offset(bodyX + bodyW + w * 0.02f, armY), Size(armW, armH), CornerRadius(2f))
    drawRoundRect(skinOutline, Offset(bodyX + bodyW + w * 0.02f, armY), Size(armW, armH), CornerRadius(2f), style = androidx.compose.ui.graphics.drawscope.Stroke(0.5.dp.toPx()))

    // Legs
    val legW = w * 0.13f
    val legH = h * 0.28f
    val legY = bodyY + bodyH + h * 0.01f
    val legGap = w * 0.02f
    drawRoundRect(skinColor, Offset(bodyX + legGap, legY), Size(legW, legH), CornerRadius(2f))
    drawRoundRect(skinOutline, Offset(bodyX + legGap, legY), Size(legW, legH), CornerRadius(2f), style = androidx.compose.ui.graphics.drawscope.Stroke(0.5.dp.toPx()))
    drawRoundRect(skinColor, Offset(bodyX + bodyW - legW - legGap, legY), Size(legW, legH), CornerRadius(2f))
    drawRoundRect(skinOutline, Offset(bodyX + bodyW - legW - legGap, legY), Size(legW, legH), CornerRadius(2f), style = androidx.compose.ui.graphics.drawscope.Stroke(0.5.dp.toPx()))
}
