// Path: Backend/src/main/java/com/crafty/backend/LaunchEngine.kt
package com.crafty.backend

import java.io.File

/** Auth session data — created by offline or Microsoft auth. */
object AuthTokenCompiler {
    fun offline(name: String): AuthSession = AuthSession(
        username = name.ifBlank { "Player" },
        uuid = "00000000-0000-0000-0000-${name.hashCode().toLong().and(0xFFFFFFFF).toString(16).padStart(12, '0')}",
        userType = "offline"
    )

    /** Creates an AuthSession from a completed Microsoft auth flow. */
    fun microsoft(session: AuthSession): AuthSession = session
}

/** Overrides player skin/cape in Mojo's asset cache. */
object SkinInjector {
    fun injectSkin(skinFile: File, mojoCacheDir: File) {
        mojoCacheDir.resolve("skins").mkdirs()
        skinFile.copyTo(mojoCacheDir.resolve("skin_${skinFile.name}"), overwrite = true)
    }

    fun injectCape(capeFile: File, mojoCacheDir: File) {
        mojoCacheDir.resolve("capes").mkdirs()
        capeFile.copyTo(mojoCacheDir.resolve("cape_${capeFile.name}"), overwrite = true)
    }
}

/** Builds the JVM launch command array for Mojo's ProcessBuilder. */
object LaunchCommandBuilder {
    fun build(
        session: AuthSession,
        version: String,
        javaBin: String,
        gameDir: String,
        classpath: List<String>,
        mainClass: String = "net.minecraft.client.main.Main",
        minHeapMb: Int = 512,
        maxHeapMb: Int = 2048
    ): List<String> = buildList {
        add(javaBin)
        add("-Xms${minHeapMb}M")
        add("-Xmx${maxHeapMb}M")
        add("-Djava.library.path=${gameDir}/natives")
        add("-Dminecraft.client.jar=${gameDir}/versions/$version/$version.jar")
        add("-cp")
        add(classpath.joinToString(File.pathSeparator))
        add(mainClass)
        add("--username")
        add(session.username)
        add("--uuid")
        add(session.uuid)
        add("--accessToken")
        add(session.accessToken ?: "0")
        add("--version")
        add(version)
        add("--gameDir")
        add(gameDir)
        add("--assetsDir")
        add("$gameDir/assets")
        add("--assetIndex")
        add(version)
        add("--userType")
        add(session.userType)
    }
}
