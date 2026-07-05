// Path: CraftyLauncher/app_pojavlauncher/src/main/java/com/crafty/launcher/ui/LogViewer.kt
package com.crafty.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crafty.launcher.theme.ErrorRed
import com.crafty.launcher.theme.NeonRed
import com.crafty.launcher.theme.ObsidianBlack
import com.crafty.launcher.theme.SuccessGreen
import com.crafty.launcher.theme.SurfaceCardGrey
import com.crafty.launcher.theme.TextMuted
import com.crafty.launcher.theme.TextPrimary
import com.crafty.launcher.theme.TextSecondary
import com.crafty.launcher.theme.WarningAmber
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// ponytail: log viewer reads logcat directly; fine for debug builds
// For production, pipe through a ring buffer in memory

private data class LogLine(val text: String, val level: LogLevel)

private enum class LogLevel { ERROR, WARN, INFO, DEBUG, VERBOSE, UNKNOWN }

private fun parseLevel(line: String): LogLevel {
    // logcat format: "MM-DD HH:MM:SS.mmm  PID  TID LEVEL TAG: message"
    val trimmed = line.trimStart()
    return when {
        trimmed.contains(" E ") -> LogLevel.ERROR
        trimmed.contains(" W ") -> LogLevel.WARN
        trimmed.contains(" I ") -> LogLevel.INFO
        trimmed.contains(" D ") -> LogLevel.DEBUG
        trimmed.contains(" V ") -> LogLevel.VERBOSE
        else -> LogLevel.UNKNOWN
    }
}

private fun levelColor(level: LogLevel) = when (level) {
    LogLevel.ERROR -> ErrorRed
    LogLevel.WARN -> WarningAmber
    LogLevel.INFO -> TextPrimary
    LogLevel.DEBUG -> SuccessGreen
    LogLevel.VERBOSE -> TextMuted
    LogLevel.UNKNOWN -> TextMuted
}

@Composable
fun LogViewer(modifier: Modifier = Modifier) {
    val logLines = remember { mutableStateListOf<LogLine>() }
    val listState = rememberLazyListState()
    var autoRefresh by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()

    fun readLogs() {
        scope.launch(Dispatchers.IO) {
            val process = Runtime.getRuntime().exec(arrayOf("logcat", "-d", "-s", "*:V"))
            val reader = process.inputStream.bufferedReader()
            val lines = reader.readLines()
            reader.close()
            process.destroy()
            withContext(Dispatchers.Main) {
                logLines.clear()
                logLines.addAll(lines.map { LogLine(it, parseLevel(it)) })
            }
        }
    }

    fun clearLogs() {
        scope.launch(Dispatchers.IO) {
            Runtime.getRuntime().exec(arrayOf("logcat", "-c")).waitFor()
            withContext(Dispatchers.Main) { logLines.clear() }
        }
    }

    // Initial read
    LaunchedEffect(Unit) { readLogs() }

    // Auto-refresh loop
    LaunchedEffect(autoRefresh) {
        if (autoRefresh) {
            while (true) {
                delay(2000)
                readLogs()
            }
        }
    }

    // Auto-scroll to bottom when logs change
    LaunchedEffect(logLines.size) {
        if (logLines.isNotEmpty()) {
            listState.animateScrollToItem(logLines.lastIndex)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        // Toolbar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = ::clearLogs,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SurfaceCardGrey),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Delete, contentDescription = "Clear", tint = TextSecondary)
                Text("Clear", color = TextSecondary, fontSize = 12.sp, modifier = Modifier.padding(start = 4.dp))
            }
            Button(
                onClick = ::readLogs,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SurfaceCardGrey),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = TextSecondary)
                Text("Refresh", color = TextSecondary, fontSize = 12.sp, modifier = Modifier.padding(start = 4.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Auto", color = TextMuted, fontSize = 11.sp)
                Switch(
                    checked = autoRefresh,
                    onCheckedChange = { autoRefresh = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = NeonRed,
                        uncheckedThumbColor = TextMuted
                    )
                )
            }
        }

        // Log lines
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 8.dp)
                .background(ObsidianBlack, RoundedCornerShape(8.dp))
                .padding(8.dp)
        ) {
            items(logLines) { line ->
                Text(
                    text = line.text,
                    color = levelColor(line.level),
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    lineHeight = 14.sp,
                    modifier = Modifier.padding(vertical = 1.dp)
                )
            }
        }
    }
}
