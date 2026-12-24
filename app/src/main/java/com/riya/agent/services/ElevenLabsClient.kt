package com.riya.agent.services

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

class ElevenLabsClient(private val context: Context) {

    private val http = OkHttpClient.Builder()
        .connectionPool(ConnectionPool(3, 5, TimeUnit.MINUTES))
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    suspend fun synthesizeToFile(
        text: String,
        apiKey: String,
        voiceId: String,
        modelId: String = "eleven_flash_v2_5"
    ): Result<File> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("ElevenLabs API Key missing hai."))
        }
        val safeVoiceId = voiceId.trim().ifBlank { "21m00Tcm4TlvDq8ikWAM" }
        val url = "https://api.elevenlabs.io/v1/text-to-speech/$safeVoiceId?output_format=mp3_22050_32"

        val body = JSONObject().apply {
            put("text", text.take(500))
            put("model_id", modelId)
            put("voice_settings", JSONObject().apply {
                put("stability", 0.45)
                put("similarity_boost", 0.78)
                put("style", 0.25)
                put("use_speaker_boost", true)
            })
        }

        val request = Request.Builder()
            .url(url)
            .addHeader("xi-api-key", apiKey.trim())
            .addHeader("Content-Type", "application/json")
            .addHeader("Accept", "audio/mpeg")
            .post(body.toString().toRequestBody(jsonMedia))
            .build()

        try {
            http.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val err = response.body?.string()?.take(200).orEmpty()
                    return@withContext Result.failure(
                        IllegalStateException("ElevenLabs HTTP ${response.code}: $err")
                    )
                }
                val bytes = response.body?.bytes()
                    ?: return@withContext Result.failure(IllegalStateException("Empty audio response."))
                val outFile = File(context.cacheDir, "riya_el_tts.mp3")
                outFile.writeBytes(bytes)
                Result.success(outFile)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
