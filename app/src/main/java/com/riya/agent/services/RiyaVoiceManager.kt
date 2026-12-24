package com.riya.agent.services

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.riya.agent.data.RiyaSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

class RiyaVoiceManager(private val context: Context) {

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _partialText = MutableStateFlow("")
    val partialText: StateFlow<String> = _partialText.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _lastVoiceError = MutableStateFlow<String?>(null)
    val lastVoiceError: StateFlow<String?> = _lastVoiceError.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val elevenLabsClient = ElevenLabsClient(context.applicationContext)

    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var mediaPlayer: MediaPlayer? = null

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
            if (ttsReady) {
                tts?.language = Locale("hi", "IN")
                tts?.setSpeechRate(1.06f)
                tts?.setPitch(1.05f)
                preferFemaleAndroidVoice()
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _isSpeaking.value = true
                    }

                    override fun onDone(utteranceId: String?) {
                        _isSpeaking.value = false
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _isSpeaking.value = false
                    }
                })
            }
        }
    }

    private fun preferFemaleAndroidVoice() {
        try {
            val voices = tts?.voices ?: return
            val candidate = voices.firstOrNull { v ->
                val langOk = v.locale.language == "hi" || (v.locale.language == "en" && v.locale.country == "IN")
                val name = v.name.lowercase()
                langOk && (name.contains("female") || name.contains("hia") || name.contains("hid") || name.contains("wavenet-a") || name.contains("wavenet-d"))
            }
            if (candidate != null) {
                tts?.voice = candidate
            }
        } catch (_: Exception) {
        }
    }

    fun startListening(
        languageMode: String = "auto",
        onResult: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        stopSpeaking()
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onError("Voice recognition is device par available nahi hai.")
            return
        }

        if (recognizer == null) {
            recognizer = SpeechRecognizer.createSpeechRecognizer(context)
        } else {
            try {
                recognizer?.cancel()
            } catch (_: Exception) {
            }
        }

        val localeTag = when (languageMode) {
            "en" -> "en-IN"
            "hi" -> "hi-IN"
            else -> "en-IN"
        }

        recognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                _isListening.value = true
                _partialText.value = ""
            }

            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                _isListening.value = false
            }

            override fun onError(error: Int) {
                _isListening.value = false
                val msg = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH -> "Samajh nahi aaya, dobara bolo."
                    SpeechRecognizer.ERROR_AUDIO -> "Mic audio error."
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Mic permission chahiye."
                    SpeechRecognizer.ERROR_NETWORK -> "Network error (voice)."
                    else -> "Voice input ruk gaya ($error)."
                }
                onError(msg)
            }

            override fun onResults(results: Bundle?) {
                _isListening.value = false
                val text = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                _partialText.value = ""
                if (text.isNotEmpty()) {
                    onResult(text)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val text = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    .orEmpty()
                _partialText.value = text
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 900L)
        }
        recognizer?.startListening(intent)
    }

    fun stopListening() {
        _isListening.value = false
        try {
            recognizer?.stopListening()
        } catch (_: Exception) {
        }
    }

    fun speak(text: String, settings: RiyaSettings) {
        val cleaned = text.replace(Regex("[*_`#]+"), "").trim().take(500)
        if (cleaned.isBlank()) return
        _lastVoiceError.value = null

        val useElevenLabs = settings.voiceEngine == RiyaSettings.VOICE_ENGINE_ELEVENLABS &&
            settings.elevenLabsApiKey.isNotBlank()

        if (useElevenLabs) {
            stopSpeaking()
            _isSpeaking.value = true
            scope.launch {
                val result = elevenLabsClient.synthesizeToFile(
                    text = cleaned,
                    apiKey = settings.elevenLabsApiKey,
                    voiceId = settings.elevenLabsVoiceId,
                    modelId = settings.elevenLabsModelId
                )
                result.onSuccess { audioFile ->
                    playAudioFile(audioFile)
                }.onFailure { err ->
                    _lastVoiceError.value = err.message
                    // Smooth fallback to Android TTS so user always hears a reply
                    speakWithAndroidTts(cleaned)
                }
            }
        } else {
            speakWithAndroidTts(cleaned)
        }
    }

    fun testVoice(settings: RiyaSettings, onError: (String) -> Unit) {
        val sample = "Namaste ${settings.userName}! Main RIYA hoon. Meri nayi voice kaisi lag rahi hai?"
        if (settings.voiceEngine == RiyaSettings.VOICE_ENGINE_ELEVENLABS &&
            settings.elevenLabsApiKey.isBlank()
        ) {
            onError("Pehle ElevenLabs API Key paste karke Save karein.")
            return
        }
        speak(sample, settings)
    }

    private fun speakWithAndroidTts(cleaned: String) {
        if (!ttsReady) {
            _isSpeaking.value = false
            return
        }
        val hasDevanagari = cleaned.any { it in '\u0900'..'\u097F' }
        tts?.language = if (hasDevanagari) Locale("hi", "IN") else Locale("en", "IN")
        _isSpeaking.value = true
        tts?.speak(cleaned, TextToSpeech.QUEUE_FLUSH, null, "riya_utt_${System.currentTimeMillis()}")
    }

    private suspend fun playAudioFile(file: File) = withContext(Dispatchers.Main) {
        try {
            releaseMediaPlayer()
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(file.absolutePath)
                setOnCompletionListener {
                    _isSpeaking.value = false
                    releaseMediaPlayer()
                }
                setOnErrorListener { _, _, _ ->
                    _isSpeaking.value = false
                    releaseMediaPlayer()
                    true
                }
                prepare()
                start()
            }
            mediaPlayer = mp
            _isSpeaking.value = true
        } catch (_: Exception) {
            _isSpeaking.value = false
            releaseMediaPlayer()
        }
    }

    private fun releaseMediaPlayer() {
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
    }

    fun stopSpeaking() {
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
        releaseMediaPlayer()
        _isSpeaking.value = false
    }

    fun release() {
        try {
            scope.cancel()
            releaseMediaPlayer()
            recognizer?.destroy()
            tts?.shutdown()
        } catch (_: Exception) {
        }
    }
}
