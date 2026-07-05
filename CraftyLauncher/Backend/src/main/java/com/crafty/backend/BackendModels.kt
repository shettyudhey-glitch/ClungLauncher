// Path: Backend/src/main/java/com/crafty/backend/BackendModels.kt
package com.crafty.backend

import kotlinx.serialization.Serializable

/** Minecraft version manifest from piston-meta. */
@Serializable
data class VersionManifest(
    val latest: LatestVersions,
    val versions: List<VersionEntry>
)

@Serializable
data class LatestVersions(val release: String, val snapshot: String)

@Serializable
data class VersionEntry(
    val id: String,
    val type: String,       // "release" | "snapshot" | "old_beta" | "old_alpha"
    val url: String,
    val time: String,
    val releaseTime: String
)

/** Modrinth search result from api.modrinth.com/v2/search. */
@Serializable
data class ModrinthHit(
    val project_id: String,
    val title: String,
    val description: String,
    val icon_url: String? = null,
    val downloads: Long = 0,
    val project_type: String,   // "mod" | "modpack" | "resourcepack" | "shader"
    val versions: List<String> = emptyList(),
    val client_side: String = "required",
    val server_side: String = "required"
)

@Serializable
data class ModrinthSearchResult(val hits: List<ModrinthHit>)

@Serializable
data class ModrinthVersion(
    val id: String,
    val project_id: String,
    val version_number: String,
    val files: List<ModrinthFile>
)

@Serializable
data class ModrinthFile(
    val url: String,
    val filename: String,
    val hashes: Map<String, String> = emptyMap()   // sha1, sha512
)

/** Auth session passed to the JVM launcher. */
data class AuthSession(
    val username: String,
    val uuid: String,
    val accessToken: String? = null,
    val userType: String = "mojang"     // "mojang" | "microsoft" | "offline"
)
