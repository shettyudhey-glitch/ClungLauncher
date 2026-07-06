package com.crafty.launcher.ui

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crafty.launcher.theme.NeonRed
import com.crafty.launcher.theme.SurfaceCardGrey
import com.crafty.launcher.theme.TextMuted
import com.crafty.launcher.theme.TextPrimary
import com.crafty.launcher.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun FileManager(
    rootDir: File,
    onFileClick: (File) -> Unit = {},
    onBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var currentDir by remember { mutableStateOf(rootDir) }
    // Force recomposition after delete/import
    var refreshKey by remember { mutableIntStateOf(0) }
    var fileToDelete by remember { mutableStateOf<File?>(null) }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            scope.launch {
                val fileName = getFileNameFromUri(context, it) ?: "imported_file"
                val dest = File(currentDir, fileName)
                withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(it)?.use { input ->
                        dest.outputStream().use { output ->
                            input.copyTo(output)
                        }
                    }
                }
                Toast.makeText(context, "Imported: $fileName", Toast.LENGTH_SHORT).show()
                refreshKey++
            }
        }
    }

    // Delete confirmation dialog
    fileToDelete?.let { file ->
        AlertDialog(
            onDismissRequest = { fileToDelete = null },
            title = { Text("Delete", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = { Text("Delete \"${file.name}\"?", color = TextSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        withContext(Dispatchers.IO) { file.deleteRecursively() }
                        refreshKey++
                    }
                    fileToDelete = null
                }) {
                    Text("Delete", color = NeonRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { fileToDelete = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            },
            containerColor = SurfaceCardGrey
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(TextPrimary.copy(alpha = 0.03f))
                .padding(16.dp)
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(onClick = {
                    if (currentDir != rootDir) currentDir = currentDir.parentFile ?: rootDir
                    else onBack()
                }) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = NeonRed)
                }

                val path = currentDir.absolutePath.removePrefix(rootDir.absolutePath)
                Text(
                    text = if (path.isEmpty()) ".minecraft" else path.trimStart('/'),
                    color = TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium,
                    maxLines = 1, modifier = Modifier.weight(1f)
                )

                // Import button
                IconButton(onClick = { importLauncher.launch("*/*") }) {
                    Icon(Icons.Default.Add, contentDescription = "Import", tint = NeonRed)
                }

                Text(
                    text = "${refreshKey.let { currentDir.listFiles()?.size ?: 0 }} items",
                    color = TextMuted, fontSize = 12.sp
                )
            }

            Spacer(Modifier.height(8.dp))

            // File list
            val files = (refreshKey.let { currentDir.listFiles() } ?: emptyArray())
                .sortedWith(compareBy<File> { !it.isDirectory }.thenBy { it.name.lowercase() })

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                items(files, key = { it.absolutePath }) { file ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (file.isDirectory) NeonRed.copy(alpha = 0.06f) else SurfaceCardGrey)
                            .clickable {
                                if (file.isDirectory) currentDir = file
                                else onFileClick(file)
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (file.isDirectory) Icons.Default.Folder else Icons.Default.InsertDriveFile,
                            contentDescription = null,
                            tint = if (file.isDirectory) NeonRed else TextMuted,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(file.name, color = TextPrimary, fontSize = 14.sp, maxLines = 1)
                            if (file.isFile) {
                                Text(formatFileSize(file.length()), color = TextMuted, fontSize = 11.sp)
                            }
                        }
                        // Delete icon
                        IconButton(
                            onClick = { fileToDelete = file },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                Icons.Default.Delete, contentDescription = "Delete",
                                tint = TextMuted.copy(alpha = 0.6f), modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun getFileNameFromUri(context: Context, uri: android.net.Uri): String? {
    var name: String? = null
    if (uri.scheme == "content") {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) name = cursor.getString(idx)
            }
        }
    }
    if (name == null) name = uri.lastPathSegment?.substringAfterLast('/')
    return name
}

private fun formatFileSize(bytes: Long): String = when {
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> "${bytes / 1024} KB"
    else -> "${"%.1f".format(bytes / (1024.0 * 1024))} MB"
}
