package com.riya.agent.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class RiyaSettings(
    val apiKey: String = "",
    val model: String = DEFAULT_MODEL,
    val languageMode: String = "auto", // "auto", "hi", "en"
    val autoSpeak: Boolean = true,
    val confirmSensitiveActions: Boolean = true,
    val userName: String = "Dost"
) {
    companion object {
        const val DEFAULT_MODEL = "gemini-helium"
        val AVAILABLE_MODELS = listOf(
            "gemini-helium" to "Gemini Helium (Recommended — Fast Agent)",
            "gemini-4-neon" to "Gemini 4 Neon (Frontier Reasoning)",
            "gemini-3.5-flash-lite" to "Gemini 3.5 Flash-Lite (Ultra Fast)"
        )
    }
}

class SettingsManager(context: Context) {
    private val prefs: SharedPreferences = createSecurePrefs(context)

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<RiyaSettings> = _settings.asStateFlow()

    private fun createSecurePrefs(context: Context): SharedPreferences {
        return try {
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            EncryptedSharedPreferences.create(
                context,
                "riya_secure_prefs",
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        } catch (_: Exception) {
            // Safe fallback if keystore is unavailable on some devices/emulators
            context.getSharedPreferences("riya_prefs_fallback", Context.MODE_PRIVATE)
        }
    }

    private fun load(): RiyaSettings = RiyaSettings(
        apiKey = prefs.getString(KEY_API_KEY, "") ?: "",
        model = prefs.getString(KEY_MODEL, RiyaSettings.DEFAULT_MODEL) ?: RiyaSettings.DEFAULT_MODEL,
        languageMode = prefs.getString(KEY_LANGUAGE, "auto") ?: "auto",
        autoSpeak = prefs.getBoolean(KEY_AUTO_SPEAK, true),
        confirmSensitiveActions = prefs.getBoolean(KEY_CONFIRM_SENSITIVE, true),
        userName = prefs.getString(KEY_USER_NAME, "Dost") ?: "Dost"
    )

    fun update(transform: (RiyaSettings) -> RiyaSettings) {
        val next = transform(_settings.value)
        prefs.edit()
            .putString(KEY_API_KEY, next.apiKey.trim())
            .putString(KEY_MODEL, next.model)
            .putString(KEY_LANGUAGE, next.languageMode)
            .putBoolean(KEY_AUTO_SPEAK, next.autoSpeak)
            .putBoolean(KEY_CONFIRM_SENSITIVE, next.confirmSensitiveActions)
            .putString(KEY_USER_NAME, next.userName.ifBlank { "Dost" })
            .apply()
        _settings.value = next
    }

    companion object {
        private const val KEY_API_KEY = "gemini_api_key"
        private const val KEY_MODEL = "gemini_model"
        private const val KEY_LANGUAGE = "language_mode"
        private const val KEY_AUTO_SPEAK = "auto_speak"
        private const val KEY_CONFIRM_SENSITIVE = "confirm_sensitive"
        private const val KEY_USER_NAME = "user_name"
    }
}
