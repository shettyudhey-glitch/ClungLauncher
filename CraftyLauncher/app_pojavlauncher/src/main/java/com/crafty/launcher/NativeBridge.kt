package com.crafty.launcher

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.kdt.pojavlaunch.multirt.MultiRTUtils
import net.kdt.pojavlaunch.utils.jre.JavaRunner

/**
 * JNI launcher — calls into native jre_launcher.c via JavaRunner.startJvm().
 * Handles runtime discovery, libjvm.so loading, and environment setup.
 */
object NativeBridge {
    private const val TAG = "NativeBridge"
    private var launched = false

    val isRunning: Boolean get() = launched

    fun kill() {
        // ponytail: no graceful kill for in-process JVM; process death handles it
        launched = false
    }

    /**
     * Launch Minecraft via JNI.
     * Reads runtime from CraftyPreferences.javaRuntime.
     * @param vmArgs additional JVM args (e.g. "-Xmx2G")
     * @param classpathEntries list of .jar classpath entries
     * @param mainClass fully qualified main class
     * @param appArgs arguments for main()
     */
    suspend fun launchGame(
        vmArgs: List<String>,
        classpathEntries: List<String>,
        mainClass: String,
        appArgs: List<String>
    ): Boolean = withContext(Dispatchers.IO) {
        launched = true
        try {
            val runtime = MultiRTUtils.read(CraftyPreferences.javaRuntime)
            Log.i(TAG, "Launching JVM: runtime=${CraftyPreferences.javaRuntime}, mainClass=$mainClass")
            JavaRunner.startJvm(runtime, ArrayList(vmArgs), ArrayList(classpathEntries), mainClass, ArrayList(appArgs))
            Log.i(TAG, "JVM exited successfully")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Launch failed", e)
            false
        } finally {
            launched = false
        }
    }
}
