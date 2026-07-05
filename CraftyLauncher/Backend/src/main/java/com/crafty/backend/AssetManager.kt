// Path: Backend/src/main/java/com/crafty/backend/AssetManager.kt
package com.crafty.backend

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

/** Scoped storage paths for Mojo's game directories. */
object ScopedStorageManager {
    private var _gameDir: File? = null

    fun init(gameDir: File) { _gameDir = gameDir }

    val gameDir: File get() = _gameDir ?: error("ScopedStorageManager not initialized")
    val modsDir: File get() = gameDir.resolve("mods").also { it.mkdirs() }
    val shaderpacksDir: File get() = gameDir.resolve("shaderpacks").also { it.mkdirs() }
    val resourcepacksDir: File get() = gameDir.resolve("resourcepacks").also { it.mkdirs() }
    val versionsDir: File get() = gameDir.resolve("versions").also { it.mkdirs() }
    val cacheDir: File get() = gameDir.resolve("cache").also { it.mkdirs() }
}

/** Downloader with progress reporting and optional SHA-256 integrity check. Uses OkHttp for connection pooling + proper redirects. */
object DownloadManager {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    suspend fun download(
        url: String,
        dest: File,
        expectedSha256: String? = null,
        onProgress: ((Float) -> Unit)? = null
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            val req = Request.Builder().url(url).build()
            val resp = client.newCall(req).execute()
            if (!resp.isSuccessful) return@withContext Result.failure(Exception("HTTP ${resp.code} for $url"))

            val body = resp.body ?: return@withContext Result.failure(Exception("Empty body from $url"))
            val total = body.contentLength()
            dest.parentFile?.mkdirs()
            val input = body.byteStream()
            val output = FileOutputStream(dest)
            val buf = ByteArray(8192)
            var read: Int
            var sofar = 0L

            while (input.read(buf).also { read = it } != -1) {
                output.write(buf, 0, read)
                sofar += read
                if (total > 0) onProgress?.invoke(sofar.toFloat() / total)
            }
            input.close()
            output.close()
            resp.close()

            if (expectedSha256 != null) {
                val digest = MessageDigest.getInstance("SHA-256")
                val actual = digest.digest(dest.readBytes()).joinToString("") { "%02x".format(it) }
                if (actual != expectedSha256) {
                    dest.delete()
                    return@withContext Result.failure(Exception("SHA-256 mismatch: expected $expectedSha256, got $actual"))
                }
            }
            Result.success(dest)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

/** JRE installation detection and heap config. */
object JvmRuntimeManager {
    private var jreDir: File? = null

    fun init(dir: File) { jreDir = dir }

    val javaBin: File? get() {
        val base = jreDir ?: return null
        return listOf(
            base.resolve("bin/java"),
            base.resolve("bin/java_variant"),
            base.resolve("jre/bin/java")
        ).firstOrNull { it.exists() && it.canExecute() }
    }

    var minHeapMb: Int = 512
    var maxHeapMb: Int = 2048
}
