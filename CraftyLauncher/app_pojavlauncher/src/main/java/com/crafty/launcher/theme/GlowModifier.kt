// Path: CraftyLauncher/app_pojavlauncher/src/main/java/com/crafty/launcher/theme/GlowModifier.kt
package com.crafty.launcher.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

fun Modifier.glassSurface(
    shape: RoundedCornerShape = RoundedCornerShape(14.dp),
    backgroundColor: Color = SurfaceDarkGrey
): Modifier = this
    .clip(shape)
    .background(backgroundColor, shape)
    .border(width = 0.5.dp, color = Color(0x33FFFFFF), shape = shape)

fun Modifier.neonGlowBorder(
    shape: RoundedCornerShape = RoundedCornerShape(14.dp),
    glowColor: Color = NeonRed,
    glowWidth: Dp = 1.dp,
    blurRadius: Dp = 4.dp,
    alpha: Float = 0.6f
): Modifier = this.drawBehind {
    val strokePx = glowWidth.toPx()
    val blurPx = blurRadius.toPx()
    val cornerPx = shape.topStart.toPx(size, this)

    for (i in 3 downTo 0) {
        val layerWidth = strokePx + (i * blurPx / 3f)
        val layerAlpha = alpha / (4 - i)
        drawRoundRect(
            color = glowColor.copy(alpha = layerAlpha),
            style = Stroke(width = layerWidth),
            cornerRadius = CornerRadius(cornerPx + 2f, cornerPx + 2f)
        )
    }
}

fun Modifier.neonGlowBackground(
    shape: RoundedCornerShape = RoundedCornerShape(14.dp),
    glowColor: Color = NeonRed,
    alpha: Float = 0.08f
): Modifier = this.drawBehind {
    drawRoundRect(
        color = glowColor.copy(alpha = alpha),
        cornerRadius = CornerRadius(shape.topStart.toPx(size, this), shape.topStart.toPx(size, this))
    )
}
