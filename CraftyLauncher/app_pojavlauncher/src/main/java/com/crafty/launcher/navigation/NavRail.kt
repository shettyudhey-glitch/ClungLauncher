// Path: CraftyLauncher/app_pojavlauncher/src/main/java/com/crafty/launcher/navigation/NavRail.kt
package com.crafty.launcher.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ripple
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.crafty.launcher.theme.NavIconActive
import com.crafty.launcher.theme.NavIconInactive
import com.crafty.launcher.theme.NavRailBackground
import com.crafty.launcher.theme.NeonRed

@Composable
fun NavRail(
    selected: NavDestination,
    onSelect: (NavDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .width(64.dp)
            .fillMaxHeight()
            .background(NavRailBackground, RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp))
            .padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        NavDestination.entries.forEach { destination ->
            NavRailItem(
                destination = destination,
                isSelected = destination == selected,
                onClick = { onSelect(destination) }
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun NavRailItem(
    destination: NavDestination,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.15f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 400f),
        label = "navScale"
    )
    val iconTint by animateColorAsState(
        targetValue = if (isSelected) NavIconActive else NavIconInactive,
        animationSpec = tween(200),
        label = "navIconTint"
    )

    Box(
        modifier = Modifier
            .size(48.dp)
            .scale(scale)
            .then(
                if (isSelected) Modifier.clip(CircleShape).background(NeonRed.copy(alpha = 0.12f))
                else Modifier
            )
            .clip(CircleShape)
            .then(
                if (isSelected) Modifier.clip(CircleShape).background(NeonRed.copy(alpha = 0.12f))
                else Modifier
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, radius = 24.dp),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = destination.icon,
            contentDescription = destination.label,
            tint = iconTint,
            modifier = Modifier.size(24.dp)
        )
    }
}
