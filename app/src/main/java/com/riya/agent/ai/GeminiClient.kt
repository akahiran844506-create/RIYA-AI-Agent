package com.riya.agent.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class GeminiFunctionCall(
    val id: String,
    val name: String,
    val arguments: JSONObject
)

data class GeminiResponse(
    val interactionId: String?,
    val status: String,
    val text: String,
    val functionCalls: List<GeminiFunctionCall>,
    val latencyMs: Long = 0L,
    val error: String? = null
)

class GeminiClient {

    // Optimized OkHttp client with HTTP/2 keep-alive connection pool & faster timeouts
    private val http = OkHttpClient.Builder()
        .connectionPool(ConnectionPool(5, 5, TimeUnit.MINUTES))
        .retryOnConnectionFailure(true)
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    // Cached once so we never rebuild 15 tool JSON schemas on every turn
    private val cachedToolsJson: JSONArray by lazy { AgentTools.buildToolsJson() }

    suspend fun sendInteraction(
        apiKey: String,
        model: String,
        systemInstruction: String,
        input: Any,
        previousInteractionId: String? = null,
        includeTools: Boolean = true,
        fastMode: Boolean = true
    ): GeminiResponse = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext GeminiResponse(
                interactionId = null,
                status = "failed",
                text = "",
                functionCalls = emptyList(),
                error = "Gemini API Key missing hai. Settings tab mein apni API key add karein."
            )
        }

        val start = System.currentTimeMillis()
        val payload = JSONObject().apply {
            put("model", model)
            put("system_instruction", systemInstruction)
            put("input", input)
            if (!previousInteractionId.isNullOrBlank()) {
                put("previous_interaction_id", previousInteractionId)
            }
            if (includeTools) {
                put("tools", cachedToolsJson)
            }
            if (fastMode) {
                put("generation_config", JSONObject().apply {
                    put("max_output_tokens", 320)
                })
            }
        }

        val request = Request.Builder()
            .url(ENDPOINT)
            .addHeader("Content-Type", "application/json")
            .addHeader("x-goog-api-key", apiKey.trim())
            .addHeader("Connection", "keep-alive")
            .post(payload.toString().toRequestBody(jsonMedia))
            .build()

        try {
            http.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                val elapsed = System.currentTimeMillis() - start
                if (!response.isSuccessful) {
                    val errMsg = try {
                        val errJson = JSONObject(rawBody)
                        errJson.optJSONObject("error")?.optString("message") ?: rawBody.take(240)
                    } catch (_: Exception) {
                        "HTTP ${response.code}: ${rawBody.take(200)}"
                    }
                    return@withContext GeminiResponse(
                        interactionId = null,
                        status = "failed",
                        text = "",
                        functionCalls = emptyList(),
                        latencyMs = elapsed,
                        error = errMsg
                    )
                }
                parseResponse(JSONObject(rawBody), elapsed)
            }
        } catch (e: Exception) {
            GeminiResponse(
                interactionId = null,
                status = "failed",
                text = "",
                functionCalls = emptyList(),
                latencyMs = System.currentTimeMillis() - start,
                error = e.message ?: "Network error while calling Gemini API."
            )
        }
    }

    private fun parseResponse(root: JSONObject, elapsedMs: Long): GeminiResponse {
        val id = root.optString("id").takeIf { it.isNotBlank() }
        val status = root.optString("status", "completed")
        val steps = root.optJSONArray("steps") ?: JSONArray()

        val texts = mutableListOf<String>()
        val calls = mutableListOf<GeminiFunctionCall>()

        for (i in 0 until steps.length()) {
            val step = steps.optJSONObject(i) ?: continue
            when (step.optString("type")) {
                "model_output" -> {
                    val contentArr = step.optJSONArray("content") ?: continue
                    for (j in 0 until contentArr.length()) {
                        val item = contentArr.optJSONObject(j) ?: continue
                        if (item.optString("type") == "text") {
                            val t = item.optString("text")
                            if (t.isNotBlank()) texts.add(t)
                        }
                    }
                }
                "function_call" -> {
                    val callId = step.optString("id", "call_$i")
                    val name = step.optString("name")
                    val args = step.optJSONObject("arguments") ?: JSONObject()
                    if (name.isNotBlank()) {
                        calls.add(GeminiFunctionCall(id = callId, name = name, arguments = args))
                    }
                }
            }
        }

        return GeminiResponse(
            interactionId = id,
            status = status,
            text = texts.joinToString("\n").trim(),
            functionCalls = calls,
            latencyMs = elapsedMs
        )
    }

    companion object {
        private const val ENDPOINT = "https://generativelanguage.googleapis.com/v1beta/interactions"
    }
}
