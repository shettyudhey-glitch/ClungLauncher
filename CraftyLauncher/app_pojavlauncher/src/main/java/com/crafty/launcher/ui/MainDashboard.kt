// Path: CraftyLauncher/app_pojavlauncher/src/main/java/com/crafty/launcher/ui/MainDashboard.kt
package com.crafty.launcher.ui

import android.content.Intent
import android.widget.Toast
import com.crafty.launcher.CraftyPreferences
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
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    // Restore persisted session on boot
    var authSession by remember {
        mutableStateOf<AuthSession?>(
            if (CraftyPreferences.hasActiveSession) AuthSession(
                username = CraftyPreferences.sessionUsername,
                uuid = CraftyPreferences.sessionUuid,
                accessToken = CraftyPreferences.sessionAccessToken.ifBlank { null },
                userType = CraftyPreferences.sessionUserType
            ) else null
        )
    }

    // If no session, show AuthScreen instead of dashboard
    if (authSession == null) {
        AuthScreen(
            onLoginSuccess = { session -> authSession = session },
            modifier = modifier
        )
        return
    }

    var selectedTab by remember { mutableStateOf(NavDestination.Home) }
    var showSkinDialog by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showFileManager by remember { mutableStateOf(false) }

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
        isDownloading = true
        downloadProgress = 0f
        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    // Ensure MojoLauncher infrastructure is initialized
                    val toolsClazz = Class.forName("net.kdt.pojavlaunch.Tools")
                    val dirCacheField = toolsClazz.getField("DIR_CACHE")
                    val dirCache = dirCacheField.get(null) as? java.io.File
                        ?: context.filesDir.resolve("cache").also { it.mkdirs() }
                    if (!dirCache.exists()) dirCache.mkdirs()

                    // Set TMPDIR for native processes via reflection (hidden API)
                    try {
                        val spClazz = Class.forName("android.os.SystemProperties")
                        val setMethod = spClazz.getMethod("set", String::class.java, String::class.java)
                        setMethod.invoke(null, "TMPDIR", dirCache.absolutePath)
                    } catch (_: Exception) {}

                    // Ensure Instances dir exists so loadSelectedInstance works
                    val instancesDir = java.io.File(dirCache.parentFile, "instances")
                    instancesDir.mkdirs()

                    // Write a default instance if none exists (so MojoLauncher pipeline can run)
                    val selectedVersion = CraftyPreferences.selectedVersion
                    val instanceFile = java.io.File(instancesDir, "Default.json")
                    if (!instanceFile.exists()) {
                        instanceFile.writeText(org.json.JSONObject().apply {
                            put("name", "Default")
                            put("versionId", selectedVersion)
                            put("renderer", "opengles2")
                        }.toString())
                    }

                    // Ensure LauncherPreferences are loaded
                    val lpClazz = Class.forName("net.kdt.pojavlaunch.prefs.LauncherPreferences")
                    val defaultPrefsField = lpClazz.getField("PREF_DEFAULTCTRL")
                    if (defaultPrefsField.get(null) == null || (defaultPrefsField.get(null) as? String).isNullOrBlank()) {
                        defaultPrefsField.set(null, java.io.File(dirCache, "controls/default.json").absolutePath)
                    }
                    val ramField = lpClazz.getField("PREF_RAM_ALLOCATION")
                    ramField.set(null, CraftyPreferences.maxMemory)
                }

                // Use MojoLauncher's native MoJsonDownloader to fetch game files, assets, libraries, and JRE
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Preparing game files...", Toast.LENGTH_SHORT).show()
                }
                downloadProgress = 0.1f

                val downloaderClazz = Class.forName("net.kdt.pojavlaunch.tasks.MoJsonDownloader")
                val downloader = downloaderClazz.newInstance()

                // Get the version info from the version manifest
                val selectedVersion = CraftyPreferences.selectedVersion
                val extraCoreClazz = Class.forName("net.kdt.pojavlaunch.ExtraCore")
                val extraConstantsClazz = Class.forName("net.kdt.pojavlaunch.ExtraConstants")
                val releaseTableField = extraConstantsClazz.getField("RELEASE_TABLE")
                val releaseTable = extraCoreClazz.getMethod("getValue", String::class.java)
                    .invoke(null, releaseTableField.get(null) as String)

                // Get version list and find our version
                val versionListClazz = Class.forName("net.kdt.pojavlaunch.tasks.AsyncVersionList")
                val moJsonExtrasClazz = Class.forName("net.kdt.pojavlaunch.tasks.MoJsonExtras")

                // Use MoJsonExtras to normalize and find the version
                val normalizeMethod = moJsonExtrasClazz.getMethod("normalizeVersionId", String::class.java)
                val normalizedId = normalizeMethod.invoke(null, selectedVersion) as String
                val getListedMethod = moJsonExtrasClazz.getMethod("getListedVersion", String::class.java)
                val mcVersion = getListedMethod.invoke(null, normalizedId)

                if (mcVersion == null) {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "Version $selectedVersion not found in manifest", Toast.LENGTH_LONG).show()
                    }
                    return@launch
                }

                // Create a done listener that launches the game after download completes
                val activity = withContext(Dispatchers.Main) {
                    val contextExecutorClazz = Class.forName("net.kdt.pojavlaunch.lifecycle.ContextExecutor")
                    val getActivityMethod = contextExecutorClazz.getMethod("getActivity")
                    getActivityMethod.invoke(null) as? android.app.Activity
                }

                // Start MoJsonDownloader — it downloads game JSON, assets, libraries, JRE natively
                // Pass null for AssetManager (we don't need progress UI from old system)
                val startMethod = downloaderClazz.getMethod(
                    "start",
                    android.content.res.AssetManager::class.java,
                    Class.forName("net.kdt.pojavlaunch.tasks.JVersionList\$Version"),
                    String::class.java,
                    Class.forName("net.kdt.pojavlaunch.downloader.Downloader.DoneListener")
                )

                // Create a DoneListener that launches GameRunner when download completes
                val doneListenerProxy = java.lang.reflect.Proxy.newProxyInstance(
                    Class.forName("net.kdt.pojavlaunch.downloader.Downloader.DoneListener").classLoader,
                    arrayOf(Class.forName("net.kdt.pojavlaunch.downloader.Downloader.DoneListener"))
                ) { _, method, args ->
                    if (method.name == "onDone") {
                        // Download complete — launch the game via GameRunner
                        downloadProgress = 0.9f
                        scope.launch(Dispatchers.IO) {
                            try {
                                val gameRunnerClazz = Class.forName("net.kdt.pojavlaunch.utils.jre.GameRunner")
                                val launchMethod = gameRunnerClazz.getMethod(
                                    "launchGame",
                                    androidx.appcompat.app.AppCompatActivity::class.java,
                                    Class.forName("net.kdt.pojavlaunch.accounts.Account"),
                                    Class.forName("net.kdt.pojavlaunch.instances.Instance"),
                                    String::class.java,
                                    Array<java.io.File>::class.java,
                                    String::class.java
                                )

                                // Get instance and account from MojoLauncher state
                                val instancesClazz = Class.forName("net.kdt.pojavlaunch.instances.Instances")
                                val loadMethod = instancesClazz.getMethod("loadSelectedInstance")
                                val instance = loadMethod.invoke(null)

                                val accountsClazz = Class.forName("net.kdt.pojavlaunch.accounts.Accounts")
                                val getCurrentMethod = accountsClazz.getMethod("getCurrent")
                                val account = getCurrentMethod.invoke(null)

                                val versionInfoClazz = Class.forName("net.kdt.pojavlaunch.Tools")
                                val getVersionMethod = versionInfoClazz.getMethod("getVersionInfo", String::class.java)
                                val versionInfo = getVersionMethod.invoke(null, CraftyPreferences.selectedVersion)

                                // Build classpath from libraries
                                val classpathClazz = Class.forName("net.kdt.pojavlaunch.tasks.MoJsonExtras")
                                val getClasspathMethod = classpathClazz.getMethod("getClassPath", String::class.java)
                                val classpathStr = getClasspathMethod.invoke(null, CraftyPreferences.selectedVersion) as? String
                                val classpathFiles = classpathStr?.split(java.io.File.pathSeparator)
                                    ?.filter { it.isNotBlank() }
                                    ?.map { java.io.File(it) }
                                    ?.toTypedArray()
                                    ?: emptyArray()

                                withContext(Dispatchers.Main) {
                                    if (activity is androidx.appcompat.app.AppCompatActivity && account != null && instance != null) {
                                        launchMethod.invoke(null, activity, account, instance, CraftyPreferences.selectedVersion, classpathFiles, "opengles2")
                                    } else {
                                        // Fallback: launch via NativeBridge if MojoLauncher state isn't fully set up
                                        Toast.makeText(context, "Launching game...", Toast.LENGTH_SHORT).show()
                                        NativeBridge.launchGame(
                                            vmArgs = listOf("-Xmx${CraftyPreferences.maxMemory}M", "-Xms${CraftyPreferences.minMemory}M"),
                                            classpathEntries = classpathFiles.map { it.absolutePath },
                                            mainClass = "net.kdt.pojavlaunch.PojavApplication",
                                            appArgs = listOf(CraftyPreferences.username)
                                        )
                                    }
                                }
                            } catch (e: Exception) {
                                withContext(Dispatchers.Main) {
                                    Toast.makeText(context, "Launch failed: ${e.message}", Toast.LENGTH_LONG).show()
                                }
                            }
                        }
                    }
                    null
                }

                startMethod.invoke(downloader, null, mcVersion, normalizedId, doneListenerProxy)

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

    fun handleMenuAction(option: MenuOption) {
        when (option) {
            MenuOption.About -> showAboutDialog = true
            MenuOption.OpenDirectory -> {
                showFileManager = true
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
        scope.launch {
            try {
                val session = withContext(Dispatchers.IO) {
                    MicrosoftAuthEngine.authenticate(code)
                }
                authSession = session
                CraftyPreferences.saveSession(session.username, session.uuid, session.accessToken, session.userType)
            } catch (_: Exception) { }
        }
    }

    // Auto-authenticate when code arrives from OAuth redirect
    LaunchedEffect(initialAuthCode) {
        initialAuthCode?.let { authenticateWithCode(it) }
    }

    // Full-screen sub-screens replace the entire dashboard
    if (showFileManager) {
        FileManager(
            rootDir = com.crafty.backend.ScopedStorageManager.gameDir,
            onFileClick = { file ->
                Toast.makeText(context, file.name, Toast.LENGTH_SHORT).show()
            },
            onBack = { showFileManager = false },
            modifier = Modifier.fillMaxSize().background(ObsidianBlack)
        )
    } else {
        // Normal dashboard layout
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
                        LaunchedEffect(Unit) { showSkinDialog = true }
                        CenterMenuPanel(onActionClick = ::handleMenuAction)
                    }
                    NavDestination.Mods -> ModManagerScreen(
                        modsDir = com.crafty.backend.ScopedStorageManager.gameDir.resolve("mods")
                    )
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
                    onAvatarClick = { showLogoutDialog = true },
                    authSession = authSession
                )
            }
        }
    }

    if (showSkinDialog) {
        SkinDialog(onDismiss = { showSkinDialog = false })
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            containerColor = SurfaceCardGrey,
            title = { Text("Account", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("Logged in as: ${authSession?.username}", color = TextSecondary, fontSize = 13.sp)
                    Text("Type: ${authSession?.userType}", color = TextMuted, fontSize = 12.sp)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    authSession = null
                    CraftyPreferences.clearSession()
                    showLogoutDialog = false
                }) {
                    Text("Logout", color = NeonRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("Close", color = TextSecondary)
                }
            }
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
