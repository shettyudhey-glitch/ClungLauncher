package com.crafty.launcher.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import com.crafty.backend.ScopedStorageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Loads the cached skin PNG and crops the 8x8 face region.
 * Minecraft skin layout: face is at (8, 8) in a 64x64 texture.
 * Uses nearest-neighbor scaling to preserve pixel art crispness.
 */
object SkinFaceLoader {
    private var cachedFace: Bitmap? = null
    private const val DISPLAY_SIZE = 128 // display the 8x8 face at 128x128

    /** Default Steve head — 8x8 pixel art face. */
    private val steveHead: Bitmap by lazy {
        val s = 8
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        // Classic Steve face colors
        val skin = Color.rgb(196, 152, 98)
        val hair = Color.rgb(74, 43, 15)
        val eyeWhite = Color.WHITE
        val eyePupil = Color.rgb(50, 30, 10)
        val mouth = Color.rgb(74, 43, 15)
        val nose = Color.rgb(160, 120, 78)

        // Row 0: Hair top
        val row0 = intArrayOf(hair, hair, hair, hair, hair, hair, hair, hair)
        // Row 1: Hair + forehead
        val row1 = intArrayOf(hair, skin, skin, skin, skin, skin, skin, hair)
        // Row 2: Eyes row
        val row2 = intArrayOf(skin, eyeWhite, eyePupil, skin, skin, eyeWhite, eyePupil, skin)
        // Row 3: Nose
        val row3 = intArrayOf(skin, skin, skin, nose, nose, skin, skin, skin)
        // Row 4: Mouth
        val row4 = intArrayOf(skin, skin, skin, mouth, mouth, mouth, skin, skin)
        // Row 5: Chin
        val row5 = intArrayOf(skin, skin, skin, skin, skin, skin, skin, skin)
        // Row 6: Neck
        val row6 = intArrayOf(skin, skin, skin, skin, skin, skin, skin, skin)
        // Row 7: Shirt collar
        val row7 = intArrayOf(Color.rgb(58, 100, 170), Color.rgb(58, 100, 170), skin, skin, skin, skin, Color.rgb(58, 100, 170), Color.rgb(58, 100, 170))

        val rows = arrayOf(row0, row1, row2, row3, row4, row5, row6, row7)
        for (y in 0 until s) for (x in 0 until s) bmp.setPixel(x, y, rows[y][x])

        // Nearest-neighbor scale to display size
        Bitmap.createScaledBitmap(bmp, DISPLAY_SIZE, DISPLAY_SIZE, false)
    }

    /** Returns the Steve head bitmap — used as fallback when no custom skin uploaded. */
    fun getDefaultFace(): Bitmap = steveHead

    suspend fun loadFace(): Bitmap? = withContext(Dispatchers.IO) {
        cachedFace?.let { return@withContext it }
        loadAndScale()
    }

    /** Synchronous load for composable — calls on IO dispatcher. */
    fun loadFaceSync(): Bitmap? {
        cachedFace?.let { return it }
        return loadAndScale()
    }

    fun invalidate() { cachedFace = null }

    private fun loadAndScale(): Bitmap? {
        val skinsDir = File(ScopedStorageManager.cacheDir, "skins")
        val skinFile = skinsDir.listFiles()?.firstOrNull { it.name.endsWith(".png") }
            ?: return null

        val full = BitmapFactory.decodeFile(skinFile.absolutePath) ?: return null
        // 64x64 skin: face at (8,8) size 8x8. 64x32 legacy: face at (4,4) size 4x4.
        val faceSize = if (full.width >= 64 && full.height >= 64) 8 else 4
        val faceX = if (full.width >= 64) 8 else 4
        val faceY = if (full.height >= 64) 8 else 4

        val face = Bitmap.createBitmap(full, faceX, faceY, faceSize, faceSize)
        full.recycle()

        // Nearest-neighbor scale to display size — keeps pixels sharp
        val scaled = Bitmap.createScaledBitmap(face, DISPLAY_SIZE, DISPLAY_SIZE, false)
        if (scaled !== face) face.recycle()

        cachedFace = scaled
        return scaled
    }
}
