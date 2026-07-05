// Path: CraftyLauncher/app_pojavlauncher/src/main/java/com/crafty/launcher/ui/ModrinthScreen.kt
package com.crafty.launcher.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import coil.compose.AsyncImage
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults.SecondaryIndicator
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crafty.backend.ModrinthHit
import com.crafty.backend.ModrinthEngine
import com.crafty.backend.DownloadManager
import com.crafty.backend.ScopedStorageManager
import com.crafty.launcher.theme.NeonRed
import com.crafty.launcher.theme.SurfaceCardGrey
import com.crafty.launcher.theme.TextMuted
import com.crafty.launcher.theme.TextPrimary
import com.crafty.launcher.theme.TextSecondary
import com.crafty.launcher.theme.glassSurface
import com.crafty.launcher.theme.neonGlowBorder
import android.widget.Toast
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private val tabs = listOf("Mods", "Modpacks", "Resource Packs", "Shaders")
private val tabTypes = listOf("mod", "modpack", "resourcepack", "shader")

private fun destDirFor(type: String): File = when (type) {
    "mod" -> ScopedStorageManager.modsDir
    "shader" -> ScopedStorageManager.shaderpacksDir
    "resourcepack" -> ScopedStorageManager.resourcepacksDir
    else -> ScopedStorageManager.gameDir // modpacks: download zip to game dir
}

@Composable
fun ModrinthScreen(modifier: Modifier = Modifier) {
    var tab by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }
    var projects by remember { mutableStateOf(listOf<ModrinthHit>()) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var installingId by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    // Single debounced search triggered by query or tab changes.
    // LaunchedEffect cancels the previous coroutine when either key changes.
    LaunchedEffect(query, tab) {
        delay(350)
        isLoading = true
        errorMessage = null
        try {
            val result = ModrinthEngine.search(query = query, type = tabTypes[tab], limit = 40, offset = 0)
            projects = result.hits
        } catch (e: Exception) {
            errorMessage = e.message ?: "Search failed"
            projects = emptyList()
        } finally {
            isLoading = false
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Search bar — glassmorphic pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp)
                .height(44.dp)
                .glassSurface(shape = RoundedCornerShape(22.dp))
                .padding(start = 16.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Search, contentDescription = null, tint = TextMuted, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(10.dp))
            TextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search Modrinth...", color = TextMuted, fontSize = 13.sp) },
                modifier = Modifier.weight(1f),
                textStyle = TextStyle(color = TextPrimary, fontSize = 13.sp),
                singleLine = true,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    cursorColor = NeonRed,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                )
            )
        }

        // Tab row
        TabRow(
            selectedTabIndex = tab,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            containerColor = Color.Transparent,
            contentColor = NeonRed,
            indicator = { pos ->
                if (tab < pos.size) SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(pos[tab]),
                    height = 2.dp, color = NeonRed
                )
            },
            divider = {}
        ) {
            tabs.forEachIndexed { i, label ->
                val isSel = i == tab
                val c by animateColorAsState(targetValue = if (isSel) NeonRed else TextMuted, animationSpec = tween(200), label = "tc")
                Tab(selected = isSel, onClick = { tab = i }, text = {
                    Text(label, color = c, fontSize = 13.sp, fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Normal)
                })
            }
        }

        // Content
        when {
            isLoading -> ShimmerGrid()
            errorMessage != null -> ErrorState(message = errorMessage!!) {
                // Re-trigger LaunchedEffect by briefly changing query (will settle back)
                scope.launch {
                    isLoading = true
                    errorMessage = null
                    try {
                        val result = ModrinthEngine.search(query = query, type = tabTypes[tab], limit = 40, offset = 0)
                        projects = result.hits
                    } catch (e: Exception) {
                        errorMessage = e.message ?: "Search failed"
                        projects = emptyList()
                    } finally {
                        isLoading = false
                    }
                }
            }
            else -> LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 170.dp),
                contentPadding = PaddingValues(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize().padding(top = 4.dp)
            ) {
                if (projects.isEmpty()) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(top = 48.dp), contentAlignment = Alignment.Center) {
                            Text("No results found", color = TextMuted, fontSize = 14.sp)
                        }
                    }
                }
                items(projects, key = { it.project_id }) { hit ->
                    val isInstalling = installingId == hit.project_id
                    ProjectCard(
                        hit = hit,
                        isInstalling = isInstalling,
                        onInstall = {
                            installingId = hit.project_id
                            scope.launch {
                                try {
                                    val versions = ModrinthEngine.versions(hit.project_id)
                                    val latest = versions.firstOrNull()
                                    val primaryFile = latest?.files?.firstOrNull()
                                    if (primaryFile != null) {
                                        val dest = destDirFor(hit.project_type).resolve(primaryFile.filename)
                                        DownloadManager.download(primaryFile.url, dest)
                                        withContext(kotlinx.coroutines.Dispatchers.Main) {
                                            Toast.makeText(context, "Installed ${hit.title}", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                } catch (e: Exception) {
                                    withContext(kotlinx.coroutines.Dispatchers.Main) {
                                        Toast.makeText(context, "Install failed: ${e.message ?: "unknown error"}", Toast.LENGTH_LONG).show()
                                    }
                                } finally {
                                    installingId = null
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ShimmerGrid() {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val alpha by transition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.7f,
        animationSpec = infiniteRepeatable(tween(600, easing = LinearEasing), RepeatMode.Reverse),
        label = "shimmerAlpha"
    )
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 170.dp),
        contentPadding = PaddingValues(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        userScrollEnabled = false,
        modifier = Modifier.fillMaxSize().padding(top = 4.dp)
    ) {
        items(8) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassSurface(shape = RoundedCornerShape(14.dp))
                    .padding(12.dp)
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth().height(90.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(SurfaceCardGrey.copy(alpha = alpha))
                )
                Spacer(Modifier.height(8.dp))
                Box(Modifier.height(14.dp).fillMaxWidth(0.6f).clip(RoundedCornerShape(4.dp)).background(SurfaceCardGrey.copy(alpha = alpha)))
                Spacer(Modifier.height(4.dp))
                Box(Modifier.height(10.dp).fillMaxWidth(0.9f).clip(RoundedCornerShape(4.dp)).background(SurfaceCardGrey.copy(alpha = alpha)))
                Spacer(Modifier.height(4.dp))
                Box(Modifier.height(10.dp).fillMaxWidth(0.7f).clip(RoundedCornerShape(4.dp)).background(SurfaceCardGrey.copy(alpha = alpha)))
            }
        }
    }
}

@Composable
private fun ErrorState(message: String, onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(top = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Default.Refresh, contentDescription = null, tint = TextMuted, modifier = Modifier.size(36.dp))
        Spacer(Modifier.height(12.dp))
        Text(message, color = TextMuted, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = onRetry,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = NeonRed, contentColor = Color.White),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp)
        ) {
            Text("Retry", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun ProjectCard(hit: ModrinthHit, isInstalling: Boolean, onInstall: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassSurface(shape = RoundedCornerShape(14.dp))
            .neonGlowBorder(alpha = 0.1f)
            .padding(12.dp)
    ) {
        // Thumbnail — load icon from Modrinth, fallback to first-letter
        Box(
            modifier = Modifier.fillMaxWidth().height(90.dp).clip(RoundedCornerShape(10.dp)).background(SurfaceCardGrey),
            contentAlignment = Alignment.Center
        ) {
            if (!hit.icon_url.isNullOrBlank()) {
                AsyncImage(
                    model = hit.icon_url,
                    contentDescription = hit.title,
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp)),
                    contentScale = ContentScale.Crop
                )
            } else {
                Text(hit.title.take(1), color = NeonRed.copy(alpha = 0.4f), fontSize = 28.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(hit.title, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(hit.description, color = TextSecondary, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Download, contentDescription = null, tint = TextMuted, modifier = Modifier.size(12.dp))
                Spacer(Modifier.width(4.dp))
                Text(formatCount(hit.downloads), color = TextMuted, fontSize = 10.sp)
            }
            Button(
                onClick = onInstall,
                modifier = Modifier.height(28.dp),
                enabled = !isInstalling,
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NeonRed, contentColor = Color.White)
            ) {
                if (isInstalling) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        color = Color.White,
                        strokeWidth = 1.5.dp
                    )
                } else {
                    Text("Install", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

private fun formatCount(n: Long) = when {
    n >= 1_000_000 -> "${n / 1_000_000}M"
    n >= 1_000 -> "${n / 1_000}K"
    else -> n.toString()
}
