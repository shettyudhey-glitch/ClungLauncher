// Path: CraftyLauncher/app_pojavlauncher/src/main/java/com/crafty/launcher/ui/MainDashboard.kt
package com.crafty.launcher.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.crafty.launcher.CraftyPreferences
import android.os.Environment
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crafty.backend.AuthSession
import com.crafty.backend.MicrosoftAuthEngine
import com.crafty.launcher.NativeBridge
import androidx.compose.ui.text.font.FontWeight
import com.crafty.launcher.navigation.NavDestination
import com.crafty.launcher.navigation.NavRail
import com.crafty.launcher.theme.NeonRed
import com.crafty.launcher.theme.ObsidianBlack
import com.crafty.launcher.theme.SurfaceCardGrey
import com.crafty.launcher.theme.TextMuted
import com.crafty.launcher.theme.TextPrimary
import com.crafty.launcher.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.kdt.pojavlaunch.CustomControlsActivity

@Composable
fun MainDashboard(
    initialAuthCode: String? = null,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf(NavDestination.Home) }
    var showSkinDialog by remember { mutableStateOf(false) }
    var showAuthDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

    // Auth state
    var authSession by remember { mutableStateOf<AuthSession?>(null) }
    var authError by remember { mutableStateOf<String?>(null) }
    var isAuthenticating by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    // .jar file picker
    val jarPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            val javaBinFile = com.crafty.backend.JvmRuntimeManager.javaBin
            if (javaBinFile == null) {
                Toast.makeText(context, "Java not found. Check Settings > Runtime.", Toast.LENGTH_LONG).show()
                return@let
            }
            val fileName = it.lastPathSegment?.substringAfterLast('/') ?: "unknown.jar"
            Toast.makeText(context, "Executing $fileName...", Toast.LENGTH_SHORT).show()
            scope.launch {
                try {
                    val jarPath = withContext(Dispatchers.IO) {
                        val tmpFile = java.io.File(context.cacheDir, fileName)
                        context.contentResolver.openInputStream(it)?.use { input ->
                            tmpFile.outputStream().use { output -> input.copyTo(output) }
                        }
                        tmpFile.absolutePath
                    }
                    val process = ProcessBuilder(javaBinFile.path, "-jar", jarPath)
                        .directory(com.crafty.backend.ScopedStorageManager.gameDir)
                        .redirectErrorStream(true)
                        .start()
                    withContext(Dispatchers.IO) {
                        process.inputStream.bufferedReader().useLines { lines ->
                            lines.forEach { line -> android.util.Log.d("JarExec", line) }
                        }
                        val exit = process.waitFor()
                        withContext(Dispatchers.Main) {
                            Toast.makeText(context, "Jar finished (exit $exit)", Toast.LENGTH_SHORT).show()
                        }
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "Jar failed: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    // Download state — drives the morphing launch button
    var isDownloading by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableFloatStateOf(0f) }

    fun onLaunch() {
        if (isDownloading) return
        val javaBinFile = com.crafty.backend.JvmRuntimeManager.javaBin
        if (javaBinFile == null) {
            Toast.makeText(context, "Java not found. Check Settings > Runtime.", Toast.LENGTH_LONG).show()
            return
        }
        isDownloading = true
        downloadProgress = 0f
        scope.launch {
            try {
                val session = authSession ?: com.crafty.backend.AuthTokenCompiler.offline(CraftyPreferences.username)
                val gameDir = com.crafty.backend.ScopedStorageManager.gameDir.absolutePath
                val version = CraftyPreferences.selectedVersion
                val minHeap = CraftyPreferences.minMemory
                val maxHeap = CraftyPreferences.maxMemory
                // Launch via JNI — JavaRunner.startJvm() handles libjvm.so loading
                NativeBridge.launchGame(
                    vmArgs = listOf("-Xmx${maxHeap}M", "-Xms${minHeap}M"),
                    classpathEntries = emptyList(),
                    mainClass = "net.kdt.pojavlaunch.PojavApplication",
                    appArgs = listOf(username)
                )
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Launch failed: ${e.message}", Toast.LENGTH_LONG).show()
                }
            } finally {
                isDownloading = false
                downloadProgress = 0f
            }
        }
    }

    fun openMicrosoftAuth(context: Context) {
        val url = com.crafty.backend.MicrosoftAuthUrls.loginUrl()
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        context.startActivity(intent)
    }

    fun handleMenuAction(option: MenuOption) {
        when (option) {
            MenuOption.About -> showAboutDialog = true
            MenuOption.OpenDirectory -> {
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    val gameDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS)
                        .resolve("mojelauncher")
                    setDataAndType(android.net.Uri.fromFile(gameDir), "resource/folder")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(Intent.createChooser(intent, "Open Game Directory"))
            }
            MenuOption.ExecuteJar -> {
                jarPickerLauncher.launch(arrayOf("application/java-archive"))
            }
            MenuOption.ShareLogs -> {
                val logcat = Runtime.getRuntime().exec("logcat -d").inputStream.bufferedReader().readText()
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, logcat)
                }
                context.startActivity(Intent.createChooser(shareIntent, "Share Logs"))
            }
            MenuOption.ControlLayouts -> {
                context.startActivity(Intent(context, CustomControlsActivity::class.java))
            }
        }
    }

    fun authenticateWithCode(code: String) {
        if (code.isBlank()) return
        isAuthenticating = true
        authError = null
        scope.launch {
            try {
                val session = withContext(Dispatchers.IO) {
                    MicrosoftAuthEngine.authenticate(code)
                }
                authSession = session
                isAuthenticating = false
                showAuthDialog = false
            } catch (e: Exception) {
                authError = e.message ?: "Authentication failed"
                isAuthenticating = false
            }
        }
    }

    // Auto-authenticate when code arrives from OAuth redirect
    LaunchedEffect(initialAuthCode) {
        initialAuthCode?.let { authenticateWithCode(it) }
    }

    Row(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        NavRail(
            selected = selectedTab,
            onSelect = { selectedTab = it },
            modifier = Modifier.padding(end = 4.dp)
        )

        // Center content
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(vertical = 12.dp)
        ) {
            when (selectedTab) {
                NavDestination.Home,
                NavDestination.Play -> CenterMenuPanel(onActionClick = ::handleMenuAction)

                NavDestination.ModrinthHub -> ModrinthScreen()

                NavDestination.Skins -> {
                    showSkinDialog = true
                    CenterMenuPanel(onActionClick = ::handleMenuAction)
                }
                NavDestination.Logs -> LogViewer()
                NavDestination.Settings -> SettingsScreen()
            }
        }

        // Right panel
        Box(
            modifier = Modifier
                .width(260.dp)
                .fillMaxHeight()
                .padding(vertical = 12.dp, horizontal = 4.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(SurfaceCardGrey)
        ) {
            ProfileActionPanel(
                isLaunching = isDownloading,
                progress = downloadProgress,
                onLaunch = ::onLaunch,
                onAvatarClick = { showAuthDialog = true },
                authSession = authSession
            )
        }
    }

    if (showSkinDialog) {
        SkinDialog(onDismiss = { showSkinDialog = false })
    }

    if (showAuthDialog) {
        AuthChoiceDialog(
            authSession = authSession,
            isAuthenticating = isAuthenticating,
            authError = authError,
            onMicrosoftLogin = { openMicrosoftAuth(context) },
            onCodeSubmit = ::authenticateWithCode,
            onOfflineLogin = { authSession = null; showAuthDialog = false },
            onDismiss = { showAuthDialog = false; authError = null }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("Crafty Launcher", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = "Version 1.0.0\n\nA modern Minecraft launcher for Android.\n\nBased on PojavLauncher / MojoLauncher.",
                    color = TextSecondary,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) {
                    Text("Close", color = NeonRed)
                }
            },
            containerColor = SurfaceCardGrey,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary
        )
    }
}

@Composable
private fun AuthChoiceDialog(
    authSession: AuthSession?,
    isAuthenticating: Boolean,
    authError: String?,
    onMicrosoftLogin: () -> Unit,
    onCodeSubmit: (String) -> Unit,
    onOfflineLogin: () -> Unit,
    onDismiss: () -> Unit
) {
    var authCode by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceCardGrey,
        title = { Text("Account Login", color = TextPrimary) },
        text = {
            Column {
                if (authSession != null) {
                    Text(
                        text = "Logged in as: ${authSession.username} (${authSession.userType})",
                        color = TextPrimary,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }

                Text("Select login method:", color = TextSecondary, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = onMicrosoftLogin,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonRed)
                ) {
                    Text("Microsoft Login", color = TextPrimary)
                }

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = onOfflineLogin,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = SurfaceCardGrey)
                ) {
                    Text("Offline Mode", color = TextSecondary)
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text("Paste auth code from browser:", color = TextMuted, fontSize = 11.sp)
                Spacer(modifier = Modifier.height(4.dp))

                OutlinedTextField(
                    value = authCode,
                    onValueChange = { authCode = it },
                    placeholder = { Text("Auth code", color = TextMuted, fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonRed,
                        unfocusedBorderColor = TextMuted,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )

                if (authError != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(authError, color = NeonRed, fontSize = 11.sp)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onCodeSubmit(authCode) },
                enabled = authCode.isNotBlank() && !isAuthenticating
            ) {
                Text(if (isAuthenticating) "Authenticating..." else "Submit Code", color = NeonRed)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}
