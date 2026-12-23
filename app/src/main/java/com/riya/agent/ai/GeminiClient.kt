package com.riya.agent.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
    val error: String? = null
)

class GeminiClient {

    private val http = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    suspend fun sendInteraction(
        apiKey: String,
        model: String,
        systemInstruction: String,
        input: Any, // String or JSONArray
        previousInteractionId: String? = null,
        includeTools: Boolean = true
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

        val payload = JSONObject().apply {
            put("model", model)
            put("system_instruction", systemInstruction)
            put("input", input)
            if (!previousInteractionId.isNullOrBlank()) {
                put("previous_interaction_id", previousInteractionId)
            }
            if (includeTools) {
                put("tools", AgentTools.buildToolsJson())
            }
        }

        val request = Request.Builder()
            .url(ENDPOINT)
            .addHeader("Content-Type", "application/json")
            .addHeader("x-goog-api-key", apiKey.trim())
            .post(payload.toString().toRequestBody(jsonMedia))
            .build()

        try {
            http.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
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
                        error = errMsg
                    )
                }
                parseResponse(JSONObject(rawBody))
            }
        } catch (e: Exception) {
            GeminiResponse(
                interactionId = null,
                status = "failed",
                text = "",
                functionCalls = emptyList(),
                error = e.message ?: "Network error while calling Gemini API."
            )
        }
    }

    private fun parseResponse(root: JSONObject): GeminiResponse {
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
            functionCalls = calls
        )
    }

    companion object {
        private const val ENDPOINT = "https://generativelanguage.googleapis.com/v1beta/interactions"
    }
}
