// Path: Backend/src/main/java/com/crafty/backend/ApiEngines.kt
package com.crafty.backend

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

// ponytail: OkHttp handles redirects, connection pooling, timeouts properly
private val client = OkHttpClient.Builder()
    .connectTimeout(15, TimeUnit.SECONDS)
    .readTimeout(30, TimeUnit.SECONDS)
    .followRedirects(true)
    .build()

private val json = Json { ignoreUnknownKeys = true }

private fun String.fetch(): String = client.newCall(Request.Builder().url(this).build())
    .execute().use { it.body?.string() ?: error("Empty response from $this") }

object PistonMetaEngine {
    private const val MANIFEST_URL = "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json"

    suspend fun fetchManifest(): VersionManifest = withContext(Dispatchers.IO) {
        json.decodeFromString(MANIFEST_URL.fetch())
    }

    suspend fun fetchVersionJson(url: String): Map<String, Any> = withContext(Dispatchers.IO) {
        @Suppress("UNCHECKED_CAST")
        json.decodeFromString<Map<String, Any>>(url.fetch())
    }

    suspend fun releases(manifest: VersionManifest? = null): List<VersionEntry> =
        (manifest ?: fetchManifest()).versions.filter { it.type == "release" }.take(50)
}

object ModrinthEngine {
    private const val SEARCH_API = "https://api.modrinth.com/v2/search"

    suspend fun search(
        query: String,
        type: String = "mod",
        limit: Int = 20,
        offset: Int = 0
    ): ModrinthSearchResult = withContext(Dispatchers.IO) {
        val q = java.net.URLEncoder.encode(query, "UTF-8")
        json.decodeFromString("$SEARCH_API?query=$q&facets=[[\"project_type:$type\"]]&limit=$limit&offset=$offset".fetch())
    }

    suspend fun versions(projectId: String): List<ModrinthVersion> = withContext(Dispatchers.IO) {
        json.decodeFromString("https://api.modrinth.com/v2/project/$projectId/version".fetch())
    }
}
