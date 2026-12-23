package com.riya.agent.ai

import com.riya.agent.data.ActionLogEntity
import com.riya.agent.data.AppDatabase
import com.riya.agent.data.ChatMessageEntity
import com.riya.agent.data.SettingsManager
import com.riya.agent.services.RiyaAccessibilityService
import com.riya.agent.services.RiyaVoiceManager
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

data class PendingConfirmation(
    val toolName: String,
    val description: String,
    val argsSummary: String,
    val decision: CompletableDeferred<Boolean>
)

class AgentController(
    private val db: AppDatabase,
    private val settingsManager: SettingsManager,
    private val gemini: GeminiClient,
    private val executor: AgentToolExecutor,
    private val voiceManager: RiyaVoiceManager
) {
    private val _isThinking = MutableStateFlow(false)
    val isThinking: StateFlow<Boolean> = _isThinking.asStateFlow()

    private val _statusText = MutableStateFlow("Ready")
    val statusText: StateFlow<String> = _statusText.asStateFlow()

    private val _pendingConfirmation = MutableStateFlow<PendingConfirmation?>(null)
    val pendingConfirmation: StateFlow<PendingConfirmation?> = _pendingConfirmation.asStateFlow()

    private var lastInteractionId: String? = null

    fun resolveConfirmation(approved: Boolean) {
        val current = _pendingConfirmation.value ?: return
        _pendingConfirmation.value = null
        current.decision.complete(approved)
    }

    fun resetConversation() {
        lastInteractionId = null
        _statusText.value = "Ready"
    }

    suspend fun handleUserPrompt(userText: String, attachScreenVision: Boolean = false) {
        val clean = userText.trim()
        if (clean.isEmpty()) return

        db.chatMessageDao().insert(ChatMessageEntity(role = "user", content = clean))
        _isThinking.value = true
        _statusText.value = if (attachScreenVision) "Screen dekh rahi hoon..." else "Soch rahi hoon..."

        try {
            val settings = settingsManager.settings.value
            val systemPrompt = buildSystemPrompt(settings.userName, settings.languageMode)

            val initialInput: Any = if (attachScreenVision) {
                val svc = RiyaAccessibilityService.instance
                val base64 = svc?.captureScreenBase64Jpeg()
                val tree = svc?.readScreenTree() ?: "Accessibility Service OFF hai."
                JSONArray().apply {
                    if (base64 != null) {
                        put(JSONObject().apply {
                            put("type", "image")
                            put("mime_type", "image/jpeg")
                            put("data", base64)
                        })
                    }
                    put(JSONObject().apply {
                        put("type", "text")
                        put("text", "User command: $clean\n\nCurrent screen UI:\n$tree")
                    })
                }
            } else {
                clean
            }

            var response = gemini.sendInteraction(
                apiKey = settings.apiKey,
                model = settings.model,
                systemInstruction = systemPrompt,
                input = initialInput,
                previousInteractionId = lastInteractionId,
                includeTools = true
            )

            // Agentic tool-call loop (max 6 steps for safety)
            var steps = 0
            while (response.error == null && response.functionCalls.isNotEmpty() && steps < 6) {
                steps++
                response.interactionId?.let { lastInteractionId = it }

                if (response.text.isNotBlank()) {
                    db.chatMessageDao().insert(ChatMessageEntity(role = "assistant", content = response.text))
                }

                val resultsArray = JSONArray()
                for (call in response.functionCalls) {
                    _statusText.value = "Running: ${call.name}..."
                    val isSensitive = settings.confirmSensitiveActions && call.name in AgentTools.SENSITIVE_TOOLS

                    val result: ToolExecutionResult = if (isSensitive) {
                        val deferred = CompletableDeferred<Boolean>()
                        _pendingConfirmation.value = PendingConfirmation(
                            toolName = call.name,
                            description = executor.describeSensitiveAction(call.name, call.arguments),
                            argsSummary = call.arguments.toString(2),
                            decision = deferred
                        )
                        _statusText.value = "Confirmation ka intezaar..."
                        val approved = deferred.await()
                        if (approved) {
                            val r = executor.execute(call.name, call.arguments)
                            db.actionLogDao().insert(
                                ActionLogEntity(
                                    toolName = call.name,
                                    summary = r.message,
                                    status = if (r.ok) "confirmed" else "failed"
                                )
                            )
                            r
                        } else {
                            db.actionLogDao().insert(
                                ActionLogEntity(
                                    toolName = call.name,
                                    summary = "User cancelled action",
                                    status = "denied"
                                )
                            )
                            ToolExecutionResult(false, "User ne is action ko cancel kar diya.")
                        }
                    } else {
                        val r = executor.execute(call.name, call.arguments)
                        db.actionLogDao().insert(
                            ActionLogEntity(
                                toolName = call.name,
                                summary = r.message,
                                status = if (r.ok) "executed" else "failed"
                            )
                        )
                        r
                    }

                    db.chatMessageDao().insert(
                        ChatMessageEntity(
                            role = "tool",
                            content = result.message,
                            toolName = call.name
                        )
                    )

                    val resultJson = JSONObject().apply {
                        put("ok", result.ok)
                        put("message", result.message)
                        if (result.data.length() > 0) {
                            put("data", result.data)
                        }
                    }

                    resultsArray.put(JSONObject().apply {
                        put("type", "function_result")
                        put("call_id", call.id)
                        put("name", call.name)
                        put("result", resultJson)
                    })
                }

                _statusText.value = "Result samajh rahi hoon..."
                response = gemini.sendInteraction(
                    apiKey = settings.apiKey,
                    model = settings.model,
                    systemInstruction = systemPrompt,
                    input = resultsArray,
                    previousInteractionId = lastInteractionId,
                    includeTools = true
                )
            }

            if (response.error != null) {
                db.chatMessageDao().insert(
                    ChatMessageEntity(
                        role = "system",
                        content = "⚠️ ${response.error}"
                    )
                )
            } else {
                response.interactionId?.let { lastInteractionId = it }
                val reply = response.text.ifBlank { "Kaam ho gaya!" }
                db.chatMessageDao().insert(ChatMessageEntity(role = "assistant", content = reply))
                if (settings.autoSpeak) {
                    voiceManager.speak(reply)
                }
            }
        } finally {
            _pendingConfirmation.value = null
            _isThinking.value = false
            _statusText.value = "Ready"
        }
    }

    private fun buildSystemPrompt(userName: String, languageMode: String): String {
        val langRule = when (languageMode) {
            "hi" -> "Always reply in natural, friendly Hindi (Devanagari or easy Hindi)."
            "en" -> "Always reply in crisp, friendly English."
            else -> "Automatically match the user's language (Hinglish, Hindi, or English). Default to natural Hinglish."
        }
        return """
            You are RIYA, a futuristic, helpful, fast AI phone agent running on Android for $userName.
            You behave like ChatGPT Agent / Operator on mobile: you can plan multi-step actions, open apps, read the screen, tap buttons, type text, scroll, search the web, set alarms, save/read local memories, and prepare calls/SMS/WhatsApp messages.
            Rules:
            - $langRule
            - Keep replies short, natural, and voice-friendly (unless user asks for details).
            - Use tools whenever a real phone action is needed instead of just explaining how.
            - Before calling sensitive tools (make_call, send_sms, send_whatsapp), call the tool directly — the app will automatically ask the user for confirmation.
            - If Accessibility Service is OFF when needed, politely tell the user to turn it on in the Permissions tab.
        """.trimIndent()
    }
}
