// Path: CraftyLauncher/app_pojavlauncher/src/main/java/com/crafty/launcher/ui/CenterMenuPanel.kt
package com.crafty.launcher.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.ui.unit.sp
import com.crafty.launcher.theme.NeonRed
import com.crafty.launcher.theme.TextPrimary
import com.crafty.launcher.theme.TextSecondary
import com.crafty.launcher.theme.glassSurface
import com.crafty.launcher.theme.neonGlowBorder

@Composable
fun CenterMenuPanel(
    onActionClick: (MenuOption) -> Unit = {},
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxHeight()
            .padding(horizontal = 8.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { MenuSectionTitle("Quick Actions") }
        items(MenuOption.entries.size) { index ->
            MenuOptionCard(
                option = MenuOption.entries[index],
                onClick = { onActionClick(MenuOption.entries[index]) }
            )
        }
    }
}

@Composable
private fun MenuSectionTitle(title: String) {
    Text(
        text = title,
        color = TextSecondary,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 1.2.sp,
        modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
    )
}

@Composable
private fun MenuOptionCard(option: MenuOption, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .glassSurface(shape = RoundedCornerShape(14.dp))
            .neonGlowBorder(alpha = 0.15f)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = option.icon,
            contentDescription = option.label,
            tint = NeonRed,
            modifier = Modifier.padding(end = 14.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = option.label,
                color = TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = option.description,
                color = TextSecondary,
                fontSize = 11.sp
            )
        }
    }
}

enum class MenuOption(
    val label: String,
    val description: String,
    val icon: ImageVector
) {
    About("About", "Version info & credits", Icons.Filled.Info),
    ControlLayouts("Control Layouts", "Customize on-screen controls", Icons.Filled.Edit),
    OpenDirectory("Open Directory", "Browse game files", Icons.Filled.List),
    ExecuteJar("Execute .jar", "Run a JAR file directly", Icons.Filled.PlayArrow),
    ShareLogs("Share Logs", "Export debug logs", Icons.Filled.Share)
}
