package com.riya.agent.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.riya.agent.RiyaApp
import com.riya.agent.data.MemoryEntity
import com.riya.agent.data.RiyaSettings
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as RiyaApp
    private val db = app.database
    private val settingsManager = app.settingsManager
    val agent = app.agentController
    val voice = app.voiceManager

    val messages = db.chatMessageDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val memories = db.memoryDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val actionLogs = db.actionLogDao().observeRecent()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings = settingsManager.settings
    val isThinking = agent.isThinking
    val statusText = agent.statusText
    val pendingConfirmation = agent.pendingConfirmation
    val isListening = voice.isListening
    val isSpeaking = voice.isSpeaking
    val partialVoiceText = voice.partialText
    val lastVoiceError = voice.lastVoiceError

    fun sendMessage(text: String, withScreenVision: Boolean = false) {
        if (text.isBlank()) return
        viewModelScope.launch {
            agent.handleUserPrompt(text, attachScreenVision = withScreenVision)
        }
    }

    fun toggleVoice(onError: (String) -> Unit) {
        if (voice.isListening.value) {
            voice.stopListening()
        } else {
            voice.startListening(
                languageMode = settings.value.languageMode,
                onResult = { spoken -> sendMessage(spoken) },
                onError = onError
            )
        }
    }

    fun testVoice(onError: (String) -> Unit) {
        voice.testVoice(settings.value, onError)
    }

    fun stopSpeaking() {
        voice.stopSpeaking()
    }

    fun clearChat() {
        viewModelScope.launch {
            db.chatMessageDao().clearAll()
            agent.resetConversation()
        }
    }

    fun addMemory(title: String, content: String, category: String, dueTime: String?) {
        viewModelScope.launch {
            db.memoryDao().insert(
                MemoryEntity(
                    title = title.trim(),
                    content = content.trim(),
                    category = category,
                    dueTimeText = dueTime?.trim()?.takeIf { it.isNotEmpty() }
                )
            )
        }
    }

    fun toggleMemoryDone(item: MemoryEntity) {
        viewModelScope.launch {
            db.memoryDao().update(item.copy(isDone = !item.isDone))
        }
    }

    fun deleteMemory(item: MemoryEntity) {
        viewModelScope.launch {
            db.memoryDao().delete(item)
        }
    }

    fun clearActionLogs() {
        viewModelScope.launch {
            db.actionLogDao().clearAll()
        }
    }

    fun updateSettings(transform: (RiyaSettings) -> RiyaSettings) {
        settingsManager.update(transform)
    }

    fun resolveConfirmation(approved: Boolean) {
        agent.resolveConfirmation(approved)
    }
}
