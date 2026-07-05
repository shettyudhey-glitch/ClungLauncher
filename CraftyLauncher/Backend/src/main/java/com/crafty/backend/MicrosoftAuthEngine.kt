// Path: Backend/src/main/java/com/crafty/backend/MicrosoftAuthEngine.kt
package com.crafty.backend

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

// ponytail: Microsoft OAuth → Xbox Live → XSTS → Minecraft auth chain
// Client ID is the official Minecraft launcher's — works for desktop auth flows

private val client = OkHttpClient.Builder()
    .connectTimeout(15, TimeUnit.SECONDS)
    .readTimeout(30, TimeUnit.SECONDS)
    .build()

private val json = Json { ignoreUnknownKeys = true }
private const val CLIENT_ID = "00000000402b5328"
private const val REDIRECT_URI = "https://login.live.com/oauth20_desktop.srf"
private const val SCOPE = "service::user.auth.xboxlive.com::MBI_SSL"

// ── OAuth URLs ──

object MicrosoftAuthUrls {
    fun loginUrl(): String =
        "https://login.live.com/oauth20_authorize.srf?client_id=$CLIENT_ID&response_type=code&scope=$SCOPE&redirect_uri=$REDIRECT_URI"

    /** Returns the auth code from a redirect URL like `https://login.live.com/oauth20_desktop.srf?code=XXXXX`. */
    fun extractCode(redirectUrl: String): String? =
        redirectUrl.split("?").getOrNull(1)
            ?.split("&")
            ?.firstOrNull { it.startsWith("code=") }
            ?.substringAfter("code=")
}

// ── Token exchange: auth code → MS access token ──

@Serializable
private data class MsTokenResponse(
    val accessToken: String = "",
    val refreshToken: String = "",
    val expiresIn: Int = 0
)

private suspend fun exchangeCode(code: String): MsTokenResponse = withContext(Dispatchers.IO) {
    val body = FormBody.Builder()
        .add("client_id", CLIENT_ID)
        .add("code", code)
        .add("grant_type", "authorization_code")
        .add("redirect_uri", REDIRECT_URI)
        .build()
    val req = Request.Builder()
        .url("https://login.live.com/oauth20_token.srf")
        .post(body)
        .build()
    val resp = client.newCall(req).execute()
    json.decodeFromString<MsTokenResponse>(resp.body?.string() ?: error("Empty MS token response"))
}

// ── Xbox Live: MS access token → Xbox token ──

@Serializable
private data class XboxAuth(val token: String = "", val uhs: String = "")

@Serializable
private data class XboxResponse(
    @SerialName("IssueInstant") val issueInstant: String = "",
    @SerialName("NotAfter") val notAfter: String = "",
    @SerialName("Token") val token: String = "",
    @SerialName("DisplayClaims") val displayClaims: XboxClaims? = null
)

@Serializable
private data class XboxClaims(val xui: List<XboxXui>? = null)

@Serializable
private data class XboxXui(val uhs: String = "")

private suspend fun authenticateXbox(accessToken: String): XboxAuth = withContext(Dispatchers.IO) {
    val jsonBody = """{
        "Properties": {
            "AuthMethod": "RPS",
            "SiteName": "user.auth.xboxlive.com",
            "RpsTicket": "$accessToken"
        },
        "RelyingParty": "http://auth.xboxlive.com",
        "TokenType": "JWT"
    }"""
    val body = jsonBody.toRequestBody("application/json".toMediaType())
    val req = Request.Builder()
        .url("https://user.auth.xboxlive.com/user/authenticate")
        .post(body)
        .build()
    val resp = client.newCall(req).execute()
    val parsed = json.decodeFromString<XboxResponse>(resp.body?.string() ?: error("Empty Xbox response"))
    val uhs = parsed.displayClaims?.xui?.firstOrNull()?.uhs ?: ""
    XboxAuth(token = parsed.token, uhs = uhs)
}

// ── XSTS: Xbox token → XSTS token ──

@Serializable
private data class XstsResponse(
    @SerialName("Token") val token: String = "",
    @SerialName("XClaims") val xclaims: List<String>? = null
)

private suspend fun authorizeXsts(xboxToken: String): String = withContext(Dispatchers.IO) {
    val jsonBody = """{
        "Properties": {
            "SandboxId": "RETAIL",
            "UserTokens": ["$xboxToken"]
        },
        "RelyingParty": "rp://api.minecraftservices.com/",
        "TokenType": "JWT"
    }"""
    val body = jsonBody.toRequestBody("application/json".toMediaType())
    val req = Request.Builder()
        .url("https://xsts.auth.xboxlive.com/xsts/authorize")
        .post(body)
        .build()
    val resp = client.newCall(req).execute()
    json.decodeFromString<XstsResponse>(resp.body?.string() ?: error("Empty XSTS response")).token
}

// ── Minecraft: XSTS token → MC access token + profile ──

@Serializable
private data class McTokenResponse(
    val accessToken: String = "",
    val expiresInSeconds: Int = 0
)

@Serializable
data class McProfile(
    val id: String = "",
    val name: String = "",
    val skins: List<McSkin> = emptyList()
)

@Serializable
data class McSkin(
    val id: String = "",
    val state: String = "",
    val url: String = "",
    val variant: String = "CLASSIC"
)

private suspend fun loginWithXbox(uhs: String, xboxToken: String): McTokenResponse = withContext(Dispatchers.IO) {
    val body = """{"identityToken": "XBL3.0 x=$uhs;$xboxToken"}"""
        .toRequestBody("application/json".toMediaType())
    val req = Request.Builder()
        .url("https://api.minecraftservices.com/authentication/login_with_xbox")
        .post(body)
        .build()
    val resp = client.newCall(req).execute()
    json.decodeFromString(resp.body?.string() ?: error("Empty MC token response"))
}

private suspend fun fetchProfile(accessToken: String): McProfile = withContext(Dispatchers.IO) {
    val req = Request.Builder()
        .url("https://api.minecraftservices.com/minecraft/profile")
        .header("Authorization", "Bearer $accessToken")
        .build()
    val resp = client.newCall(req).execute()
    json.decodeFromString(resp.body?.string() ?: error("Empty profile response"))
}

// ── Public API ──

object MicrosoftAuthEngine {
    /**
     * Full auth chain: auth code → MS token → Xbox → XSTS → MC token → profile.
     * Returns AuthSession or throws.
     */
    suspend fun authenticate(authCode: String): AuthSession = withContext(Dispatchers.IO) {
        val msToken = exchangeCode(authCode)
        val xboxAuth = authenticateXbox(msToken.accessToken)
        val xstsToken = authorizeXsts(xboxAuth.token)
        val mcToken = loginWithXbox(xboxAuth.uhs, xstsToken)
        val profile = fetchProfile(mcToken.accessToken)
        AuthSession(
            username = profile.name,
            uuid = profile.id,
            accessToken = mcToken.accessToken,
            userType = "microsoft"
        )
    }

    /** Fetches skins for the profile (use after authenticate or on demand). */
    suspend fun fetchSkins(accessToken: String): List<McSkin> = withContext(Dispatchers.IO) {
        fetchProfile(accessToken).skins
    }
}
