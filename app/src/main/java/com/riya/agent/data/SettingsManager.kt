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
    val userName: String = "Dost",
    // Voice Engine: "android" or "elevenlabs"
    val voiceEngine: String = VOICE_ENGINE_ANDROID,
    val elevenLabsApiKey: String = "",
    val elevenLabsVoiceId: String = DEFAULT_ELEVENLABS_VOICE_ID,
    val elevenLabsModelId: String = "eleven_flash_v2_5",
    val fastMode: Boolean = true
) {
    companion object {
        const val DEFAULT_MODEL = "gemini-3.5-flash-lite"
        const val VOICE_ENGINE_ANDROID = "android"
        const val VOICE_ENGINE_ELEVENLABS = "elevenlabs"
        const val DEFAULT_ELEVENLABS_VOICE_ID = "21m00Tcm4TlvDq8ikWAM" // Rachel (Female)

        val AVAILABLE_MODELS = listOf(
            "gemini-3.5-flash-lite" to "Gemini 3.5 Flash-Lite (Ultra Fast — Best Speed)",
            "gemini-helium" to "Gemini Helium (Balanced Agent)",
            "gemini-4-neon" to "Gemini 4 Neon (Deep Reasoning)"
        )

        val ELEVENLABS_FEMALE_VOICES = listOf(
            "21m00Tcm4TlvDq8ikWAM" to "Rachel — Warm & Natural Female",
            "EXAVITQu4vr4xnSDxMaL" to "Sarah — Soft & Friendly Female",
            "9BWtsMINqrJLrRacOk9x" to "Aria — Expressive Modern Female",
            "cgSgspJ2msm6clMCkdW9" to "Jessica — Crisp Assistant Female"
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
            context.getSharedPreferences("riya_prefs_fallback", Context.MODE_PRIVATE)
        }
    }

    private fun load(): RiyaSettings = RiyaSettings(
        apiKey = prefs.getString(KEY_API_KEY, "") ?: "",
        model = prefs.getString(KEY_MODEL, RiyaSettings.DEFAULT_MODEL) ?: RiyaSettings.DEFAULT_MODEL,
        languageMode = prefs.getString(KEY_LANGUAGE, "auto") ?: "auto",
        autoSpeak = prefs.getBoolean(KEY_AUTO_SPEAK, true),
        confirmSensitiveActions = prefs.getBoolean(KEY_CONFIRM_SENSITIVE, true),
        userName = prefs.getString(KEY_USER_NAME, "Dost") ?: "Dost",
        voiceEngine = prefs.getString(KEY_VOICE_ENGINE, RiyaSettings.VOICE_ENGINE_ANDROID)
            ?: RiyaSettings.VOICE_ENGINE_ANDROID,
        elevenLabsApiKey = prefs.getString(KEY_ELEVENLABS_KEY, "") ?: "",
        elevenLabsVoiceId = prefs.getString(
            KEY_ELEVENLABS_VOICE_ID,
            RiyaSettings.DEFAULT_ELEVENLABS_VOICE_ID
        ) ?: RiyaSettings.DEFAULT_ELEVENLABS_VOICE_ID,
        elevenLabsModelId = prefs.getString(KEY_ELEVENLABS_MODEL_ID, "eleven_flash_v2_5")
            ?: "eleven_flash_v2_5",
        fastMode = prefs.getBoolean(KEY_FAST_MODE, true)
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
            .putString(KEY_VOICE_ENGINE, next.voiceEngine)
            .putString(KEY_ELEVENLABS_KEY, next.elevenLabsApiKey.trim())
            .putString(
                KEY_ELEVENLABS_VOICE_ID,
                next.elevenLabsVoiceId.trim().ifBlank { RiyaSettings.DEFAULT_ELEVENLABS_VOICE_ID }
            )
            .putString(KEY_ELEVENLABS_MODEL_ID, next.elevenLabsModelId.ifBlank { "eleven_flash_v2_5" })
            .putBoolean(KEY_FAST_MODE, next.fastMode)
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
        private const val KEY_VOICE_ENGINE = "voice_engine"
        private const val KEY_ELEVENLABS_KEY = "elevenlabs_api_key"
        private const val KEY_ELEVENLABS_VOICE_ID = "elevenlabs_voice_id"
        private const val KEY_ELEVENLABS_MODEL_ID = "elevenlabs_model_id"
        private const val KEY_FAST_MODE = "fast_mode"
    }
}
