package com.crafty.launcher.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crafty.backend.AuthSession
import com.crafty.backend.MicrosoftAuthEngine
import com.crafty.backend.MicrosoftAuthUrls
import com.crafty.launcher.CraftyPreferences
import com.crafty.launcher.theme.NeonRed
import com.crafty.launcher.theme.ObsidianBlack
import com.crafty.launcher.theme.SurfaceCardGrey
import com.crafty.launcher.theme.TextMuted
import com.crafty.launcher.theme.TextPrimary
import com.crafty.launcher.theme.TextSecondary
import com.crafty.launcher.theme.glassSurface
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun AuthScreen(
    onLoginSuccess: (AuthSession) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showOfflineDialog by remember { mutableStateOf(false) }
    var showCustomAuthDialog by remember { mutableStateOf(false) }
    var isAuthenticating by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    fun handleMicrosoftLogin() {
        val url = MicrosoftAuthUrls.loginUrl()
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }

    fun handleOfflineLogin(username: String) {
        if (username.isBlank()) return
        val session = AuthSession(
            username = username,
            uuid = java.util.UUID.nameUUIDFromBytes(username.toByteArray()).toString(),
            accessToken = null,
            userType = "offline"
        )
        CraftyPreferences.saveSession(session.username, session.uuid, session.accessToken, session.userType)
        onLoginSuccess(session)
    }

    fun handleCustomAuth(email: String, password: String, serverUrl: String) {
        if (email.isBlank() || password.isBlank() || serverUrl.isBlank()) return
        isAuthenticating = true
        authError = null
        scope.launch {
            try {
                val session = withContext(Dispatchers.IO) {
                    authenticateWithCustomServer(email, password, serverUrl)
                }
                CraftyPreferences.saveSession(session.username, session.uuid, session.accessToken, session.userType)
                isAuthenticating = false
                onLoginSuccess(session)
            } catch (e: Exception) {
                authError = e.message ?: "Custom auth failed"
                isAuthenticating = false
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Title
        Text(
            text = "Crafty Launcher",
            color = NeonRed,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Sign in to play Minecraft",
            color = TextSecondary,
            fontSize = 14.sp
        )

        Spacer(modifier = Modifier.height(48.dp))

        // Microsoft Login
        AuthButton(
            icon = { Icon(Icons.Default.Language, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(20.dp)) },
            label = "Microsoft Login",
            description = "Xbox Live / Mojang account",
            onClick = { handleMicrosoftLogin() }
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Offline Login
        AuthButton(
            icon = { Icon(Icons.Default.Person, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(20.dp)) },
            label = "Play Offline",
            description = "No account required",
            onClick = { showOfflineDialog = true }
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Custom Auth (Authlib)
        AuthButton(
            icon = { Icon(Icons.Default.VpnKey, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(20.dp)) },
            label = "Custom Server",
            description = "Authlib / Yggdrasil login",
            onClick = { showCustomAuthDialog = true }
        )

        if (authError != null) {
            Spacer(modifier = Modifier.height(16.dp))
            Text(authError!!, color = NeonRed, fontSize = 12.sp, textAlign = TextAlign.Center)
        }
    }

    // Offline Login Dialog
    if (showOfflineDialog) {
        OfflineLoginDialog(
            onConfirm = { username -> handleOfflineLogin(username) },
            onDismiss = { showOfflineDialog = false }
        )
    }

    // Custom Auth Dialog
    if (showCustomAuthDialog) {
        CustomAuthDialog(
            isAuthenticating = isAuthenticating,
            onConfirm = { email, pass, url -> handleCustomAuth(email, pass, url) },
            onDismiss = { showCustomAuthDialog = false; authError = null }
        )
    }
}

@Composable
private fun AuthButton(
    icon: @Composable () -> Unit,
    label: String,
    description: String,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp),
        colors = ButtonDefaults.buttonColors(containerColor = SurfaceCardGrey),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            icon()
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                Text(label, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text(description, color = TextMuted, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun OfflineLoginDialog(
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var username by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceCardGrey,
        title = { Text("Offline Login", color = TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text("Enter a username to play offline.", color = TextSecondary, fontSize = 13.sp)
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("Username", color = TextMuted) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonRed,
                        unfocusedBorderColor = TextMuted,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(username) },
                enabled = username.isNotBlank()
            ) {
                Text("Login", color = NeonRed)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}

@Composable
private fun CustomAuthDialog(
    isAuthenticating: Boolean,
    onConfirm: (String, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var serverUrl by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceCardGrey,
        title = { Text("Custom Server Login", color = TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text("Login via Authlib / Yggdrasil server.", color = TextSecondary, fontSize = 13.sp)
                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email / Username", color = TextMuted) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonRed,
                        unfocusedBorderColor = TextMuted,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password", color = TextMuted) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonRed,
                        unfocusedBorderColor = TextMuted,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = serverUrl,
                    onValueChange = { serverUrl = it },
                    label = { Text("Auth Server URL", color = TextMuted) },
                    placeholder = { Text("https://auth.example.com", color = TextMuted, fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonRed,
                        unfocusedBorderColor = TextMuted,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(email, password, serverUrl) },
                enabled = email.isNotBlank() && password.isNotBlank() && serverUrl.isNotBlank() && !isAuthenticating
            ) {
                Text(if (isAuthenticating) "Logging in..." else "Login", color = NeonRed)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}

/**
 * Yggdrasil custom auth: authenticate against a third-party auth server.
 * POST {serverUrl}/authenticate with payload, return AuthSession.
 */
private suspend fun authenticateWithCustomServer(
    email: String,
    password: String,
    serverUrl: String
): AuthSession = withContext(Dispatchers.IO) {
    val client = okhttp3.OkHttpClient.Builder()
        .connectTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
        .readTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
        .build()

    val json = org.json.JSONObject().apply {
        put("agent", org.json.JSONObject().apply {
            put("name", "Minecraft")
            put("version", 1)
        })
        put("username", email)
        put("password", password)
    }

    val body = json.toString()
        .toRequestBody("application/json".toMediaType())

    val req = okhttp3.Request.Builder()
        .url("${serverUrl.trimEnd('/')}/authenticate")
        .post(body)
        .build()

    val resp = client.newCall(req).execute()
    if (!resp.isSuccessful) {
        throw java.io.IOException("Auth server returned ${resp.code}: ${resp.body?.string()}")
    }

    val response = org.json.JSONObject(resp.body?.string() ?: error("Empty auth response"))
    val profile = response.optJSONObject("selectedProfile")

    AuthSession(
        username = profile?.getString("name") ?: email,
        uuid = profile?.getString("id") ?: java.util.UUID.nameUUIDFromBytes(email.toByteArray()).toString(),
        accessToken = response.getString("accessToken"),
        userType = "custom"
    )
}
