// Path: CraftyLauncher/app_pojavlauncher/src/main/java/com/crafty/launcher/CraftyDashboardActivity.kt
package com.crafty.launcher

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.crafty.backend.MicrosoftAuthUrls
import com.crafty.launcher.theme.CraftyTheme
import com.crafty.launcher.theme.ObsidianBlack
import com.crafty.launcher.ui.MainDashboard

class CraftyDashboardActivity : ComponentActivity() {

    // Auth code received from Microsoft OAuth redirect
    var pendingAuthCode by mutableStateOf<String?>(null)
        private set

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CraftyPreferences.init(this)
        com.crafty.backend.ScopedStorageManager.init(filesDir)
        com.crafty.backend.JvmRuntimeManager.init(filesDir.resolve("runtimes/Internal-21"))
        handleAuthRedirect(intent)
        enableEdgeToEdge()
        setContent {
            CraftyTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = ObsidianBlack
                ) {
                    MainDashboard(
                        initialAuthCode = pendingAuthCode?.also { pendingAuthCode = null }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleAuthRedirect(intent)
    }

    private fun handleAuthRedirect(intent: Intent?) {
        val data = intent?.data?.toString() ?: return
        val code = MicrosoftAuthUrls.extractCode(data)
        if (code != null) {
            pendingAuthCode = code
        }
    }
}
