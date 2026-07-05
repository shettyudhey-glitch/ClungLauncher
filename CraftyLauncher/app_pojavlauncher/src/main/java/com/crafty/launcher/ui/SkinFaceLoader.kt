package com.crafty.launcher.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Rect
import com.crafty.backend.ScopedStorageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Loads the cached skin PNG and crops the 8x8 face region.
 * Minecraft skin layout: face is at (8, 8) in a 64x64 texture.
 */
object SkinFaceLoader {
    private var cachedFace: Bitmap? = null

    suspend fun loadFace(): Bitmap? = withContext(Dispatchers.IO) {
        cachedFace?.let { return@withContext it }

        val skinsDir = File(ScopedStorageManager.cacheDir, "skins")
        val skinFile = skinsDir.listFiles()?.firstOrNull { it.name.endsWith(".png") }
            ?: return@withContext null

        val full = BitmapFactory.decodeFile(skinFile.absolutePath) ?: return@withContext null
        val faceSize = if (full.width >= 64) 8 else 4  // 64x64 skin = 8px face, 64x32 = 4px face
        val faceX = if (full.width >= 64) 8 else 4
        val faceY = if (full.height >= 64) 8 else 4

        val face = Bitmap.createBitmap(full, faceX, faceY, faceSize, faceSize)
        full.recycle()
        cachedFace = face
        face
    }

    /** Synchronous load for composable — calls on IO dispatcher. */
    fun loadFaceSync(): Bitmap? {
        cachedFace?.let { return it }
        val skinsDir = File(ScopedStorageManager.cacheDir, "skins")
        val skinFile = skinsDir.listFiles()?.firstOrNull { it.name.endsWith(".png") }
            ?: return null
        val full = BitmapFactory.decodeFile(skinFile.absolutePath) ?: return null
        val faceSize = if (full.width >= 64) 8 else 4
        val faceX = if (full.width >= 64) 8 else 4
        val faceY = if (full.height >= 64) 8 else 4
        val face = Bitmap.createBitmap(full, faceX, faceY, faceSize, faceSize)
        full.recycle()
        cachedFace = face
        return face
    }

    fun invalidate() { cachedFace = null }
}
