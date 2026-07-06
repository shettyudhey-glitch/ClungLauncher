// Path: CraftyLauncher/app_pojavlauncher/src/main/java/com/crafty/launcher/CraftyPreferences.kt
package com.crafty.launcher

import android.content.Context
import android.content.SharedPreferences

/**
 * SharedPreferences wrapper for all launcher settings.
 * Call init(context) once from the Activity before using.
 */
object CraftyPreferences {
    private lateinit var prefs: SharedPreferences

    private const val FILE = "crafty_launcher_prefs"

    // Keys
    private const val KEY_MIN_MEMORY = "min_memory"
    private const val KEY_MAX_MEMORY = "max_memory"
    private const val KEY_JAVA_PATH = "java_path"
    private const val KEY_GAME_DIR = "game_dir"
    private const val KEY_CLOSE_ON_START = "close_on_start"
    private const val KEY_RENDERER = "renderer"
    private const val KEY_RESOLUTION_SCALE = "resolution_scale"
    private const val KEY_FORCE_FULLSCREEN = "force_fullscreen"
    private const val KEY_MOUSE_SENSITIVITY = "mouse_sensitivity"
    private const val KEY_SHOW_VIRTUAL_CONTROLS = "show_virtual_controls"
    private const val KEY_GAMEPAD_SUPPORT = "gamepad_support"
    private const val KEY_LOGIN_METHOD = "login_method"
    private const val KEY_USERNAME = "username"
    private const val KEY_SELECTED_VERSION = "selected_version"
    private const val KEY_JAVA_RUNTIME = "java_runtime"

    fun init(context: Context) {
        prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
    }

    // Memory
    var minMemory: Int
        get() = prefs.getInt(KEY_MIN_MEMORY, 512)
        set(v) = prefs.edit().putInt(KEY_MIN_MEMORY, v).apply()

    var maxMemory: Int
        get() = prefs.getInt(KEY_MAX_MEMORY, 2048)
        set(v) = prefs.edit().putInt(KEY_MAX_MEMORY, v).apply()

    // Paths
    var javaPath: String
        get() = prefs.getString(KEY_JAVA_PATH, "") ?: ""
        set(v) = prefs.edit().putString(KEY_JAVA_PATH, v).apply()

    var gameDir: String
        get() = prefs.getString(KEY_GAME_DIR, "/storage/emulated/0/games/minecraft") ?: ""
        set(v) = prefs.edit().putString(KEY_GAME_DIR, v).apply()

    // Game
    var closeOnStart: Boolean
        get() = prefs.getBoolean(KEY_CLOSE_ON_START, true)
        set(v) = prefs.edit().putBoolean(KEY_CLOSE_ON_START, v).apply()

    // Display
    // ponytail: enum for renderer stored as string, upgrade to enum ordinal if this list grows
    var renderer: String
        get() = prefs.getString(KEY_RENDERER, "VirGL") ?: "VirGL"
        set(v) = prefs.edit().putString(KEY_RENDERER, v).apply()

    var resolutionScale: Float
        get() = prefs.getFloat(KEY_RESOLUTION_SCALE, 1.0f)
        set(v) = prefs.edit().putFloat(KEY_RESOLUTION_SCALE, v).apply()

    var forceFullscreen: Boolean
        get() = prefs.getBoolean(KEY_FORCE_FULLSCREEN, false)
        set(v) = prefs.edit().putBoolean(KEY_FORCE_FULLSCREEN, v).apply()

    // Controls
    var virtualMouseSensitivity: Int
        get() = prefs.getInt(KEY_MOUSE_SENSITIVITY, 50)
        set(v) = prefs.edit().putInt(KEY_MOUSE_SENSITIVITY, v).apply()

    var showVirtualControls: Boolean
        get() = prefs.getBoolean(KEY_SHOW_VIRTUAL_CONTROLS, true)
        set(v) = prefs.edit().putBoolean(KEY_SHOW_VIRTUAL_CONTROLS, v).apply()

    var gamepadSupport: Boolean
        get() = prefs.getBoolean(KEY_GAMEPAD_SUPPORT, true)
        set(v) = prefs.edit().putBoolean(KEY_GAMEPAD_SUPPORT, v).apply()

    // Account
    var loginMethod: String
        get() = prefs.getString(KEY_LOGIN_METHOD, "offline") ?: "offline"
        set(v) = prefs.edit().putString(KEY_LOGIN_METHOD, v).apply()

    var username: String
        get() = prefs.getString(KEY_USERNAME, "Steve") ?: "Steve"
        set(v) = prefs.edit().putString(KEY_USERNAME, v).apply()

    // Persisted session — survives app restarts
    var sessionUsername: String
        get() = prefs.getString("session_username", "") ?: ""
        set(v) = prefs.edit().putString("session_username", v).apply()

    var sessionUuid: String
        get() = prefs.getString("session_uuid", "") ?: ""
        set(v) = prefs.edit().putString("session_uuid", v).apply()

    var sessionAccessToken: String
        get() = prefs.getString("session_access_token", "") ?: ""
        set(v) = prefs.edit().putString("session_access_token", v).apply()

    var sessionUserType: String
        get() = prefs.getString("session_user_type", "") ?: ""
        set(v) = prefs.edit().putString("session_user_type", v).apply()

    val hasActiveSession: Boolean
        get() = sessionUsername.isNotBlank() && sessionUserType.isNotBlank()

    fun saveSession(username: String, uuid: String, accessToken: String?, userType: String) {
        sessionUsername = username
        sessionUuid = uuid
        sessionAccessToken = accessToken ?: ""
        sessionUserType = userType
        this.username = username
    }

    fun clearSession() {
        sessionUsername = ""
        sessionUuid = ""
        sessionAccessToken = ""
        sessionUserType = ""
    }

    // Version
    var selectedVersion: String
        get() = prefs.getString(KEY_SELECTED_VERSION, "1.20.4") ?: "1.20.4"
        set(v) = prefs.edit().putString(KEY_SELECTED_VERSION, v).apply()

    var javaRuntime: String
        get() = prefs.getString(KEY_JAVA_RUNTIME, "Internal-21") ?: "Internal-21"
        set(v) = prefs.edit().putString(KEY_JAVA_RUNTIME, v).apply()
}
